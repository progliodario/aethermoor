#include <catch2/catch_test_macros.hpp>

#include <string>
#include <unordered_map>

#include "app/texture_cache_key.hpp"

TEST_CASE("texture cache keys keep recipe, variant and bucket distinct", "[performance]") {
    using aether::TextureCacheKey;
    using aether::TextureCacheKeyEqual;
    using aether::TextureCacheKeyHash;
    using aether::TextureCacheKeyView;

    const TextureCacheKey key{"base:art/hero", "winter", 128};
    const TextureCacheKeyEqual equal;
    REQUIRE(equal(key, TextureCacheKeyView{"base:art/hero", "winter", 128}));
    REQUIRE_FALSE(equal(key, TextureCacheKeyView{"base:art/other", "winter", 128}));
    REQUIRE_FALSE(equal(key, TextureCacheKeyView{"base:art/hero", "summer", 128}));
    REQUIRE_FALSE(equal(key, TextureCacheKeyView{"base:art/hero", "winter", 192}));
    REQUIRE_FALSE(equal(TextureCacheKey{"a|b", "c", 32}, TextureCacheKey{"a", "b|c", 32}));

    std::unordered_map<TextureCacheKey, std::string, TextureCacheKeyHash, TextureCacheKeyEqual> entries;
    entries.emplace(key, "sprite");
    const auto found = entries.find(TextureCacheKeyView{"base:art/hero", "winter", 128});
    REQUIRE(found != entries.end());
    REQUIRE(found->second == "sprite");
}
