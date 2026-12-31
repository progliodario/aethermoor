#include "app/texture_cache.hpp"

#include <array>
#include <chrono>
#include <exception>
#include <utility>

#include "vector/raster.hpp"
#include "vector/recipe.hpp"

namespace aether {

namespace {

constexpr std::array<int, 8> kBuckets = {32, 48, 64, 80, 96, 128, 192, 256};

void update_max(std::atomic<std::uint64_t>& target, std::uint64_t value) {
    std::uint64_t previous = target.load(std::memory_order_relaxed);
    while (value > previous &&
           !target.compare_exchange_weak(previous, value, std::memory_order_relaxed, std::memory_order_relaxed)) {
    }
}

}  // namespace

TextureCache::TextureCache(SDL_Renderer* renderer, const Pack& pack) : m_renderer_(renderer), m_pack_(pack) {
    m_workers_.reserve(kRasterWorkers);
    for (int i = 0; i < kRasterWorkers; ++i) {
        m_workers_.emplace_back([this] { worker_loop(); });
    }
}

TextureCache::~TextureCache() {
    {
        const std::lock_guard lock(m_work_mutex_);
        m_stopping_ = true;
        m_tasks_.clear();
    }
    m_work_ready_.notify_all();
    for (std::thread& worker : m_workers_) {
        if (worker.joinable()) {
            worker.join();
        }
    }
    for (auto& [key, entry] : m_entries_) {
        if (entry.sprite.texture != nullptr) {
            SDL_DestroyTexture(entry.sprite.texture);
        }
    }
}

int TextureCache::bucket_for(int tile_px) {
    for (const int bucket : kBuckets) {
        if (tile_px <= bucket) {
            return bucket;
        }
    }
    return kBuckets.back();
}

void TextureCache::request(const std::string& recipe_id, int bucket, std::string_view variant) {
    TextureCacheKey key{recipe_id, std::string(variant), bucket};
    if (m_entries_.find(key) != m_entries_.end()) {
        return;
    }
    if (m_inflight_ >= kMaxOutstanding) {
        if (m_deferred_.insert(key).second) {
            m_deferred_keys_.fetch_add(1, std::memory_order_relaxed);
        }
        return;
    }
    Entry entry;
    entry.bucket = bucket;
    entry.pending = true;
    m_entries_.emplace(key, std::move(entry));
    m_deferred_.erase(key);
    {
        const std::lock_guard lock(m_work_mutex_);
        m_tasks_.push_back(BakeTask{std::move(key)});
        ++m_inflight_;
    }
    m_work_ready_.notify_one();
}

const Sprite* TextureCache::get(const std::string& recipe_id, int tile_px, std::string_view variant) {
    upload_ready();
    const int bucket = capped_bucket(tile_px);
    const TextureCacheKeyView view{recipe_id, variant, bucket};
    const auto found = m_entries_.find(view);
    if (found != m_entries_.end()) {
        return found->second.failed || found->second.sprite.texture == nullptr ? nullptr : &found->second.sprite;
    }
    request(recipe_id, bucket, variant);
    return nullptr;
}

void TextureCache::prefetch(const std::vector<std::string>& recipe_ids, int tile_px, std::string_view variant) {
    const int bucket = capped_bucket(tile_px);
    for (const std::string& recipe_id : recipe_ids) {
        if (!recipe_id.empty()) {
            request(recipe_id, bucket, variant);
        }
    }
}

TextureCache::BakedRecipe TextureCache::bake(const BakeTask& task) {
    BakedRecipe baked;
    baked.key = task.key;
    const Uint64 parse_started = SDL_GetTicksNS();
    const auto text = m_pack_.read_document(task.key.recipe_id);
    if (!text) {
        const std::uint64_t elapsed = SDL_GetTicksNS() - parse_started;
        m_parse_jobs_.fetch_add(1, std::memory_order_relaxed);
        m_parse_nanos_.fetch_add(elapsed, std::memory_order_relaxed);
        update_max(m_parse_max_nanos_, elapsed);
        baked.failed = true;
        baked.error = "missing art recipe";
        return baked;
    }
    std::string error;
    const auto recipe = parse_recipe(*text, error);
    const std::uint64_t parse_elapsed = SDL_GetTicksNS() - parse_started;
    m_parse_jobs_.fetch_add(1, std::memory_order_relaxed);
    m_parse_nanos_.fetch_add(parse_elapsed, std::memory_order_relaxed);
    update_max(m_parse_max_nanos_, parse_elapsed);
    if (!recipe) {
        baked.failed = true;
        baked.error = std::move(error);
        return baked;
    }
    const Uint64 rasterize_started = SDL_GetTicksNS();
    const Bitmap bitmap = rasterize(*recipe, static_cast<float>(task.key.bucket) / 32.0F, task.key.variant);
    const std::uint64_t rasterize_elapsed = SDL_GetTicksNS() - rasterize_started;
    m_rasterize_jobs_.fetch_add(1, std::memory_order_relaxed);
    m_rasterize_nanos_.fetch_add(rasterize_elapsed, std::memory_order_relaxed);
    {
        const std::lock_guard lock(m_rasterize_max_mutex_);
        if (rasterize_elapsed > m_rasterize_max_nanos_) {
            m_rasterize_max_nanos_ = rasterize_elapsed;
            m_rasterize_slowest_key_ = task.key.recipe_id + "|" + task.key.variant + "|" + std::to_string(task.key.bucket);
        }
    }
    baked.width = recipe->width;
    baked.height = recipe->height;
    baked.origin_x = recipe->origin_x;
    baked.origin_y = recipe->origin_y;
    baked.faces_left = recipe->faces_left;
    baked.sway = recipe->sway;
    baked.px_w = bitmap.width;
    baked.px_h = bitmap.height;
    baked.rgba = bitmap.rgba;
    return baked;
}

void TextureCache::worker_loop() {
    for (;;) {
        BakeTask task;
        {
            std::unique_lock lock(m_work_mutex_);
            m_work_ready_.wait(lock, [this] { return m_stopping_ || !m_tasks_.empty(); });
            if (m_stopping_ && m_tasks_.empty()) {
                return;
            }
            task = std::move(m_tasks_.front());
            m_tasks_.pop_front();
        }

        const Uint64 started = SDL_GetTicksNS();
        BakedRecipe baked;
        try {
            baked = bake(task);
        } catch (const std::exception& error) {
            baked.key = std::move(task.key);
            baked.failed = true;
            baked.error = error.what();
        } catch (...) {
            baked.key = std::move(task.key);
            baked.failed = true;
            baked.error = "unknown rasterizer failure";
        }
        const std::uint64_t elapsed = SDL_GetTicksNS() - started;
        m_raster_jobs_.fetch_add(1, std::memory_order_relaxed);
        m_raster_nanos_.fetch_add(elapsed, std::memory_order_relaxed);
        update_max(m_raster_max_nanos_, elapsed);

        {
            const std::lock_guard lock(m_work_mutex_);
            if (!m_stopping_) {
                m_completed_.push_back(std::move(baked));
            }
        }
    }
}

void TextureCache::upload_ready() {
    for (;;) {
        if (m_budget_ns_ >= 0 && m_spent_ns_ >= m_budget_ns_) {
            return;
        }
        BakedRecipe baked;
        {
            const std::lock_guard lock(m_work_mutex_);
            if (m_completed_.empty()) {
                return;
            }
            baked = std::move(m_completed_.front());
            m_completed_.pop_front();
        }

        const Uint64 started = SDL_GetTicksNS();
        const auto found = m_entries_.find(baked.key);
        if (found != m_entries_.end()) {
            Entry& entry = found->second;
            entry.pending = false;
            if (m_inflight_ > 0) {
                --m_inflight_;
            }
            if (entry.discard) {
                m_entries_.erase(found);
            } else if (baked.failed) {
                entry.failed = true;
                SDL_Log("Cannot bake art recipe '%s': %s", baked.key.recipe_id.c_str(), baked.error.c_str());
                m_failed_jobs_.fetch_add(1, std::memory_order_relaxed);
            } else {
                SDL_Surface* surface = SDL_CreateSurfaceFrom(
                    baked.px_w, baked.px_h, SDL_PIXELFORMAT_RGBA32, baked.rgba.data(), baked.px_w * 4);
                SDL_Texture* texture = surface != nullptr ? SDL_CreateTextureFromSurface(m_renderer_, surface) : nullptr;
                if (surface != nullptr) {
                    SDL_DestroySurface(surface);
                }
                if (texture == nullptr) {
                    entry.failed = true;
                    SDL_Log("Cannot upload art recipe '%s': %s", baked.key.recipe_id.c_str(), SDL_GetError());
                    m_failed_jobs_.fetch_add(1, std::memory_order_relaxed);
                } else {
                    SDL_SetTextureScaleMode(texture, SDL_SCALEMODE_LINEAR);
                    SDL_SetTextureBlendMode(texture, SDL_BLENDMODE_BLEND);
                    entry.sprite.texture = texture;
                    entry.sprite.width = baked.width;
                    entry.sprite.height = baked.height;
                    entry.sprite.origin_x = baked.origin_x;
                    entry.sprite.origin_y = baked.origin_y;
                    entry.sprite.faces_left = baked.faces_left;
                    entry.sprite.px_w = baked.px_w;
                    entry.sprite.px_h = baked.px_h;
                    entry.sprite.sway = baked.sway;
                    entry.failed = false;
                }
            }
        } else if (m_inflight_ > 0) {
            --m_inflight_;
        }
        const std::uint64_t elapsed = SDL_GetTicksNS() - started;
        m_spent_ns_ += static_cast<Sint64>(elapsed);
        m_upload_jobs_.fetch_add(1, std::memory_order_relaxed);
        m_upload_nanos_.fetch_add(elapsed, std::memory_order_relaxed);
        update_max(m_upload_max_nanos_, elapsed);
    }
}

void TextureCache::release_other_buckets(int tile_px) {
    const int bucket = capped_bucket(tile_px);
    for (auto it = m_entries_.begin(); it != m_entries_.end();) {
        if (it->second.bucket != bucket) {
            if (it->second.pending) {
                it->second.discard = true;  // the worker owns the bake; discard it after it returns
                ++it;
                continue;
            }
            if (it->second.sprite.texture != nullptr) {
                SDL_DestroyTexture(it->second.sprite.texture);
            }
            it = m_entries_.erase(it);
        } else {
            ++it;
        }
    }
    for (auto it = m_deferred_.begin(); it != m_deferred_.end();) {
        if (it->bucket == bucket) { ++it; } else { it = m_deferred_.erase(it); }
    }
}

TextureCacheStats TextureCache::take_stats() {
    TextureCacheStats stats;
    stats.entries = m_entries_.size();
    stats.pending = m_inflight_;
    stats.raster_jobs = m_raster_jobs_.exchange(0, std::memory_order_relaxed);
    stats.raster_nanos = m_raster_nanos_.exchange(0, std::memory_order_relaxed);
    stats.raster_max_nanos = m_raster_max_nanos_.exchange(0, std::memory_order_relaxed);
    stats.parse_jobs = m_parse_jobs_.exchange(0, std::memory_order_relaxed);
    stats.parse_nanos = m_parse_nanos_.exchange(0, std::memory_order_relaxed);
    stats.parse_max_nanos = m_parse_max_nanos_.exchange(0, std::memory_order_relaxed);
    stats.rasterize_jobs = m_rasterize_jobs_.exchange(0, std::memory_order_relaxed);
    stats.rasterize_nanos = m_rasterize_nanos_.exchange(0, std::memory_order_relaxed);
    {
        const std::lock_guard lock(m_rasterize_max_mutex_);
        stats.rasterize_max_nanos = m_rasterize_max_nanos_;
        stats.rasterize_slowest_key = std::move(m_rasterize_slowest_key_);
        m_rasterize_max_nanos_ = 0;
        m_rasterize_slowest_key_.clear();
    }
    stats.upload_jobs = m_upload_jobs_.exchange(0, std::memory_order_relaxed);
    stats.upload_nanos = m_upload_nanos_.exchange(0, std::memory_order_relaxed);
    stats.upload_max_nanos = m_upload_max_nanos_.exchange(0, std::memory_order_relaxed);
    stats.failed_jobs = m_failed_jobs_.exchange(0, std::memory_order_relaxed);
    stats.deferred_keys = m_deferred_keys_.exchange(0, std::memory_order_relaxed);
    return stats;
}

}  // namespace aether
