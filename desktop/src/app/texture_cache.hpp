#pragma once

// Bakes vector recipes away from the render thread; SDL textures are still uploaded on the render thread.

#include <SDL3/SDL.h>

#include <algorithm>
#include <atomic>
#include <condition_variable>
#include <cstddef>
#include <cstdint>
#include <deque>
#include <mutex>
#include <string>
#include <string_view>
#include <thread>
#include <unordered_map>
#include <unordered_set>
#include <vector>

#include "app/texture_cache_key.hpp"
#include "data/pack.hpp"

namespace aether {

struct Sprite {
    SDL_Texture* texture = nullptr;
    float width = 0.0F;  // art units
    float height = 0.0F;
    float origin_x = 0.0F;
    float origin_y = 0.0F;
    bool faces_left = false;  // the picture looks to the left (spec 13, "Facing")
    int px_w = 0;             // the size of the texture, in pixels
    int px_h = 0;
    float sway = 0.0F;  // how far the top moves in the wind, in art units (spec 13, "Sway")
};

struct TextureCacheStats {
    std::size_t entries = 0;
    std::size_t pending = 0;
    std::uint64_t raster_jobs = 0;
    std::uint64_t raster_nanos = 0;
    std::uint64_t raster_max_nanos = 0;
    std::uint64_t parse_jobs = 0;
    std::uint64_t parse_nanos = 0;
    std::uint64_t parse_max_nanos = 0;
    std::uint64_t rasterize_jobs = 0;
    std::uint64_t rasterize_nanos = 0;
    std::uint64_t rasterize_max_nanos = 0;
    std::string rasterize_slowest_key;
    std::uint64_t upload_jobs = 0;
    std::uint64_t upload_nanos = 0;
    std::uint64_t upload_max_nanos = 0;
    std::uint64_t failed_jobs = 0;
    std::uint64_t deferred_keys = 0;
};

class TextureCache {
public:
    TextureCache(SDL_Renderer* renderer, const Pack& pack);
    ~TextureCache();
    TextureCache(const TextureCache&) = delete;
    TextureCache& operator=(const TextureCache&) = delete;

    // Sprite for recipe_id; nullptr while its CPU bitmap is being baked or its texture is waiting for upload.
    const Sprite* get(const std::string& recipe_id, int tile_px, std::string_view variant = {});

    // Queue important art before drawing the first frame (normally the current protagonist's rig).
    void prefetch(const std::vector<std::string>& recipe_ids, int tile_px, std::string_view variant = {});

    // Uploads completed prefetched textures while a loading screen is shown; call only on the SDL thread.
    void prepare_frame() { upload_ready(); }

    // How long the render thread may spend uploading ready textures in this frame, in milliseconds.
    void set_budget(int milliseconds) {
        m_budget_ns_ = milliseconds < 0 ? -1 : static_cast<Sint64>(milliseconds) * 1000000;
        m_spent_ns_ = 0;
    }

    // Destroys textures baked for other scale buckets than the one used by tile_px.
    void release_other_buckets(int tile_px);

    // The largest bucket the textures are baked at (spec 13).
    void set_bucket_cap(int cap) { m_bucket_cap_ = cap; }

    std::size_t size() const { return m_entries_.size(); }
    TextureCacheStats take_stats();

    static int bucket_for(int tile_px);

private:
    int capped_bucket(int tile_px) const { return std::min(bucket_for(tile_px), m_bucket_cap_); }

    struct Entry {
        Sprite sprite;
        int bucket = 0;
        bool pending = false;
        bool failed = false;
        bool discard = false;
    };

    struct BakeTask {
        TextureCacheKey key;
    };

    struct BakedRecipe {
        TextureCacheKey key;
        bool failed = false;
        std::string error;
        float width = 0.0F;
        float height = 0.0F;
        float origin_x = 0.0F;
        float origin_y = 0.0F;
        bool faces_left = false;
        float sway = 0.0F;
        int px_w = 0;
        int px_h = 0;
        std::vector<std::uint8_t> rgba;
    };

    void request(const std::string& recipe_id, int bucket, std::string_view variant);
    void worker_loop();
    BakedRecipe bake(const BakeTask& task);
    void upload_ready();

    static constexpr int kRasterWorkers = 2;
    static constexpr std::size_t kMaxOutstanding = 8;

    int m_bucket_cap_ = 256;
    Sint64 m_budget_ns_ = -1;
    Sint64 m_spent_ns_ = 0;
    SDL_Renderer* m_renderer_;
    const Pack& m_pack_;
    std::unordered_map<TextureCacheKey, Entry, TextureCacheKeyHash, TextureCacheKeyEqual> m_entries_;
    std::unordered_set<TextureCacheKey, TextureCacheKeyHash, TextureCacheKeyEqual> m_deferred_;
    std::size_t m_inflight_ = 0;  // queued, rasterizing, and completed-but-not-uploaded work

    std::mutex m_work_mutex_;
    std::condition_variable m_work_ready_;
    std::deque<BakeTask> m_tasks_;
    std::deque<BakedRecipe> m_completed_;
    bool m_stopping_ = false;
    std::vector<std::thread> m_workers_;

    std::atomic<std::uint64_t> m_raster_jobs_{0};
    std::atomic<std::uint64_t> m_raster_nanos_{0};
    std::atomic<std::uint64_t> m_raster_max_nanos_{0};
    std::atomic<std::uint64_t> m_parse_jobs_{0};
    std::atomic<std::uint64_t> m_parse_nanos_{0};
    std::atomic<std::uint64_t> m_parse_max_nanos_{0};
    std::atomic<std::uint64_t> m_rasterize_jobs_{0};
    std::atomic<std::uint64_t> m_rasterize_nanos_{0};
    std::mutex m_rasterize_max_mutex_;
    std::uint64_t m_rasterize_max_nanos_ = 0;
    std::string m_rasterize_slowest_key_;
    std::atomic<std::uint64_t> m_upload_jobs_{0};
    std::atomic<std::uint64_t> m_upload_nanos_{0};
    std::atomic<std::uint64_t> m_upload_max_nanos_{0};
    std::atomic<std::uint64_t> m_failed_jobs_{0};
    std::atomic<std::uint64_t> m_deferred_keys_{0};
};

}  // namespace aether
