#include <catch2/catch_test_macros.hpp>

#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <filesystem>
#include <fstream>
#include <map>
#include <optional>
#include <string>
#include <unordered_map>
#include <utility>
#include <vector>

#include "data/pack.hpp"
#include "data/world_data.hpp"
#include "app/texture_cache_key.hpp"
#include "sim/chunk_store.hpp"
#include "sim/combat_loader.hpp"
#include "sim/world.hpp"
#include "sim/world_map.hpp"
#include "vector/quality.hpp"
#include "vector/raster.hpp"
#include "vector/recipe.hpp"

// The budgets of the simulation (docs/design/performance.md; item C4.2 of the operating program). The budgets are wide:
// they catch a change that makes the generation of the world or a tick many times slower, not a few percent. The
// numbers go to performance.txt in the folder of the build, which the CI prints.
TEST_CASE("performance: the world and the ticks stay within their budgets", "[performance]") {
    using Clock = std::chrono::steady_clock;
    constexpr int kWarmUpWindows = 4;
    constexpr int kWindows = 12;
    constexpr int kChunksPerWindow = 25;
    constexpr int kWarmUpTicks = 120;
    constexpr int kTicks = 600;
    constexpr int kPackLoadSamples = 5;
    constexpr double kChunkBudgetMs = 25.0;  // wide budgets: a frame of 60 Hz is 16.7 ms
    constexpr double kTickBudgetMs = 4.0;

    const std::filesystem::path root = AETHER_REPO_ROOT;
    const std::filesystem::path base_pack = root / "data" / "base";

    // Compare the generated index with the compatible legacy scan on the exact same pack contents.
    const auto temp_root = std::filesystem::temp_directory_path() /
                           ("aethermoor-pack-index-" + std::to_string(Clock::now().time_since_epoch().count()));
    const auto scan_pack = temp_root / "base";
    std::filesystem::create_directories(temp_root);
    std::filesystem::copy(base_pack, scan_pack, std::filesystem::copy_options::recursive);
    std::filesystem::remove(scan_pack / "document-index.json");
    std::vector<double> indexed_samples;
    std::vector<double> scan_samples;
    std::map<std::string, std::string, std::less<>> indexed_documents;
    for (int sample = 0; sample < kPackLoadSamples; ++sample) {
        for (const auto& [path, samples] :
             {std::pair{base_pack, &indexed_samples}, std::pair{scan_pack, &scan_samples}}) {
            std::vector<std::string> load_errors;
            const auto start = Clock::now();
            const auto loaded = aether::load_pack(path, load_errors);
            const double elapsed = std::chrono::duration<double, std::milli>(Clock::now() - start).count();
            REQUIRE(load_errors.empty());
            REQUIRE(loaded.has_value());
            samples->push_back(elapsed);
            if (sample == 0 && path == base_pack) {
                indexed_documents = loaded->document_paths;
            } else if (sample == 0) {
                REQUIRE(loaded->document_paths == indexed_documents);
            }
        }
    }
    std::filesystem::remove_all(temp_root);
    std::sort(indexed_samples.begin(), indexed_samples.end());
    std::sort(scan_samples.begin(), scan_samples.end());
    const double indexed_pack_ms = indexed_samples[kPackLoadSamples / 2];
    const double scan_pack_ms = scan_samples[kPackLoadSamples / 2];
    REQUIRE(indexed_pack_ms < scan_pack_ms);

    constexpr int kCacheKeySamples = 5;
    constexpr int kCacheKeyLookups = 200'000;
    std::unordered_map<std::string, int> legacy_cache;
    std::unordered_map<aether::TextureCacheKey, int, aether::TextureCacheKeyHash, aether::TextureCacheKeyEqual>
        keyed_cache;
    std::vector<std::string> recipes;
    std::vector<std::string> variants;
    for (int i = 0; i < 256; ++i) {
        recipes.push_back("base:art/recipe-" + std::to_string(i));
        variants.push_back(i % 2 == 0 ? "" : "winter");
        legacy_cache.emplace(recipes.back() + "|" + variants.back() + "|128", i);
        keyed_cache.emplace(aether::TextureCacheKey{recipes.back(), variants.back(), 128}, i);
    }
    int cache_sink = 0;
    const auto measure_legacy_keys = [&] {
        const auto start = Clock::now();
        for (int i = 0; i < kCacheKeyLookups; ++i) {
            const auto& recipe = recipes[static_cast<std::size_t>(i) % recipes.size()];
            const auto& variant = variants[static_cast<std::size_t>(i) % variants.size()];
            cache_sink += legacy_cache.at(recipe + "|" + variant + "|128");
        }
        return std::chrono::duration<double, std::milli>(Clock::now() - start).count();
    };
    const auto measure_structured_keys = [&] {
        const auto start = Clock::now();
        for (int i = 0; i < kCacheKeyLookups; ++i) {
            const auto index = static_cast<std::size_t>(i) % recipes.size();
            cache_sink += keyed_cache.find(aether::TextureCacheKeyView{recipes[index], variants[index], 128})->second;
        }
        return std::chrono::duration<double, std::milli>(Clock::now() - start).count();
    };
    measure_legacy_keys();
    measure_structured_keys();
    std::vector<double> legacy_key_ms;
    std::vector<double> structured_key_ms;
    for (int sample = 0; sample < kCacheKeySamples; ++sample) {
        legacy_key_ms.push_back(measure_legacy_keys());
        structured_key_ms.push_back(measure_structured_keys());
    }
    std::sort(legacy_key_ms.begin(), legacy_key_ms.end());
    std::sort(structured_key_ms.begin(), structured_key_ms.end());
    const double legacy_key_median = legacy_key_ms[kCacheKeySamples / 2];
    const double structured_key_median = structured_key_ms[kCacheKeySamples / 2];
    REQUIRE(cache_sink > 0);

    std::vector<std::string> errors;
    auto pack = aether::load_pack(base_pack, errors);
    REQUIRE(errors.empty());
    REQUIRE(pack.has_value());
    std::string error;
    const std::vector<std::string> raster_ids{
        "base:art/tile/sand", "base:art/tile/road", "base:art/tile/grass_b",
        "base:art/tile/grass_d", "base:art/tile/grass_f", "base:art/tile/water",
    };
    std::string raster_line = "vector raster bucket 128:";
    for (const std::string& id : raster_ids) {
        const auto text = pack->read_document(id);
        REQUIRE(text.has_value());
        const auto recipe = aether::parse_recipe(*text, error);
        INFO(error);
        REQUIRE(recipe.has_value());
        const auto raster_start = Clock::now();
        const aether::Bitmap bitmap = aether::rasterize(*recipe, 4.0F);
        const double raster_ms = std::chrono::duration<double, std::milli>(Clock::now() - raster_start).count();
        const int expected_width = std::max(1, static_cast<int>(std::ceil(recipe->width * 4.0F)));
        const int expected_height = std::max(1, static_cast<int>(std::ceil(recipe->height * 4.0F)));
        REQUIRE(bitmap.width == expected_width);
        REQUIRE(bitmap.height == expected_height);
        REQUIRE(bitmap.rgba.size() == static_cast<std::size_t>(expected_width) * static_cast<std::size_t>(expected_height) * 4U);
        char entry[96];
        std::snprintf(entry, sizeof(entry), " %s %.3f ms;", id.c_str(), raster_ms);
        raster_line += entry;
    }
    INFO(raster_line);
    auto params = aether::load_world_params(*pack, "base:world/overworld", error);
    INFO(error);
    REQUIRE(params.has_value());
    auto tileset = aether::parse_tileset(*pack->read_document("base:tileset/overworld"), error);
    REQUIRE(tileset.has_value());

    // the chunks: windows of 5 x 5 chunks far from each other, so that every chunk is generated anew
    aether::ChunkStore store(*params, 42, *tileset);
    for (int i = 0; i < kWarmUpWindows; ++i) {
        store.keep_around(100 + i * 5, 60);
    }
    const auto chunk_start = Clock::now();
    for (int i = 0; i < kWindows; ++i) {
        store.keep_around(160 + i * 5, 80);
    }
    const double chunk_ms = std::chrono::duration<double, std::milli>(Clock::now() - chunk_start).count() /
                            static_cast<double>(kWindows * kChunksPerWindow);

    // Combat/world setup is measured separately from the simulation ticks.
    const aether::TileMap map = aether::make_stream_map(*params);
    const auto setup_start = Clock::now();
    auto setup = aether::load_combat_setup(*pack, map, "base:protagonist/ren", 42, error);
    INFO(error);
    REQUIRE(setup.has_value());
    for (const std::string& enemy : aether::world_enemy_ids(*params)) {
        auto def = aether::load_enemy_def(*pack, enemy, error);
        REQUIRE(def.has_value());
        setup->stream_enemies.emplace(enemy, std::move(*def));
    }
    const double combat_setup_ms = std::chrono::duration<double, std::milli>(Clock::now() - setup_start).count();
    aether::WorldSim sim(map, *tileset, 0.0F, *setup, aether::StreamConfig{*params, 42});
    for (int i = 0; i < kWarmUpTicks; ++i) {
        sim.tick(1.0F, 0.0F, false);
    }
    const auto tick_start = Clock::now();
    for (int i = 0; i < kTicks; ++i) {
        sim.tick(1.0F, 0.0F, false);
    }
    const double tick_ms =
        std::chrono::duration<double, std::milli>(Clock::now() - tick_start).count() / static_cast<double>(kTicks);

    char line[384];
    std::snprintf(line, sizeof(line),
                  "desktop: pack %.3f ms indexed / %.3f ms scan (median %d), cache keys %.3f ms structured / %.3f ms "
                  "string (%d lookups, median %d), combat setup %.3f ms, %.3f ms a chunk (%d chunks), %.3f ms a tick (%d ticks walking)",
                  indexed_pack_ms, scan_pack_ms, kPackLoadSamples, structured_key_median, legacy_key_median,
                  kCacheKeyLookups, kCacheKeySamples, combat_setup_ms, chunk_ms, kWindows * kChunksPerWindow, tick_ms, kTicks);
    std::ofstream out("performance.txt");
    out << line << "\n" << raster_line << "\n";
    INFO(line);
    INFO(raster_line);
    REQUIRE(chunk_ms < kChunkBudgetMs);
    REQUIRE(tick_ms < kTickBudgetMs);
}

// The memory budget of the quality levels (spec 13, "Quality"): every recipe of the art of the pack, baked once at the
// largest bucket of a level (four bytes a pixel, the size the rasterizer gives), fits in the budget of that level.
TEST_CASE("quality: all the art baked once at the largest bucket of a level fits its budget", "[performance]") {
    const std::filesystem::path root = AETHER_REPO_ROOT;
    std::vector<std::string> errors;
    auto pack = aether::load_pack(root / "data" / "base", errors);
    REQUIRE(pack.has_value());
    int recipes = 0;
    for (const aether::QualityLevel& level : aether::kQualityLevels) {
        std::int64_t bytes = 0;
        recipes = 0;
        for (const auto& [id, relative] : pack->document_paths) {
            std::string path = relative;
            std::replace(path.begin(), path.end(), '\\', '/');
            if (path.rfind("art/", 0) != 0 || path.rfind("art/rigs/", 0) == 0 || path.rfind("art/clips/", 0) == 0) {
                continue;
            }
            const auto text = pack->read_document(id);
            std::string error;
            const auto recipe = text ? aether::parse_recipe(*text, error) : std::nullopt;
            if (!recipe) {
                continue;
            }
            const float scale = static_cast<float>(level.bucket_cap) / 32.0F;
            const std::int64_t w = std::max(1, static_cast<int>(std::ceil(recipe->width * scale)));
            const std::int64_t h = std::max(1, static_cast<int>(std::ceil(recipe->height * scale)));
            bytes += w * h * 4;
            ++recipes;
        }
        INFO(std::string(level.id) << ": " << bytes / (1024 * 1024) << " MiB of " << recipes << " recipes");
        REQUIRE(bytes <= static_cast<std::int64_t>(level.texture_budget_mib) * 1024 * 1024);
    }
    REQUIRE(recipes > 100);
}

// Starting prefetch after the initial window must prepare the first border around the current player position.
TEST_CASE("streaming: starting prefetch after the initial window prepares its first border", "[streaming]") {
    const std::filesystem::path root = AETHER_REPO_ROOT;
    std::vector<std::string> errors;
    auto pack = aether::load_pack(root / "data" / "base", errors);
    REQUIRE(pack.has_value());
    std::string error;
    auto params = aether::load_world_params(*pack, "base:world/overworld", error);
    REQUIRE(params.has_value());
    auto tileset = aether::parse_tileset(*pack->read_document("base:tileset/overworld"), error);
    REQUIRE(tileset.has_value());

    aether::ChunkStore store(*params, 42, *tileset);
    store.keep_around(250, 250);  // the constructor has already built the initial active window
    store.start_prefetch();       // the worker must pick up that existing centre
    store.wait_prefetched();
    store.keep_around(251, 250);  // five chunks cross the eastern border
    REQUIRE(store.prefetched_taken() >= 5);
}

// The chunks made ahead on the thread of the chunk store (spec 09, "Streaming"; item C4.1) are exactly the chunks made
// at once: a store with the thread and one without walk the same way, and every chunk of every window is the same. The
// nightly workflow runs this test with ThreadSanitizer.
TEST_CASE("streaming: the chunks made ahead on a thread are the chunks made at once", "[streaming]") {
    const std::filesystem::path root = AETHER_REPO_ROOT;
    std::vector<std::string> errors;
    auto pack = aether::load_pack(root / "data" / "base", errors);
    REQUIRE(pack.has_value());
    std::string error;
    auto params = aether::load_world_params(*pack, "base:world/overworld", error);
    REQUIRE(params.has_value());
    auto tileset = aether::parse_tileset(*pack->read_document("base:tileset/overworld"), error);
    REQUIRE(tileset.has_value());
    aether::ChunkStore plain(*params, 42, *tileset);
    aether::ChunkStore threaded(*params, 42, *tileset);
    threaded.start_prefetch();
    for (int step = 0; step < 16; ++step) {
        const int cx = 250 + step;
        const int cy = 250 + step / 3;
        plain.keep_around(cx, cy);
        threaded.keep_around(cx, cy);
        REQUIRE(plain.loaded() == threaded.loaded());
        for (int j = cy - aether::kKeepRadius; j <= cy + aether::kKeepRadius; ++j) {
            for (int i = cx - aether::kKeepRadius; i <= cx + aether::kKeepRadius; ++i) {
                const aether::Chunk* a = plain.find(i, j);
                const aether::Chunk* b = threaded.find(i, j);
                REQUIRE((a == nullptr) == (b == nullptr));
                if (a == nullptr) {
                    continue;
                }
                REQUIRE(a->tiles == b->tiles);
                REQUIRE(a->solid == b->solid);
                REQUIRE(a->spawners == b->spawners);
                REQUIRE(a->people.size() == b->people.size());
                REQUIRE(a->props.size() == b->props.size());
                for (std::size_t k = 0; k < a->props.size(); ++k) {
                    REQUIRE(a->props[k].art == b->props[k].art);
                    REQUIRE(a->props[k].x == b->props[k].x);
                    REQUIRE(a->props[k].y == b->props[k].y);
                    REQUIRE(a->props[k].radius == b->props[k].radius);
                }
            }
        }
        threaded.wait_prefetched();  // the next step finds its new column ready
    }
    REQUIRE(threaded.prefetched_taken() > 0);
}
