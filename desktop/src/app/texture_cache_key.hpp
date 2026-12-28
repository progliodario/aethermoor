#pragma once

#include <cstddef>
#include <functional>
#include <string>
#include <string_view>

namespace aether {

struct TextureCacheKey {
    std::string recipe_id;
    std::string variant;
    int bucket = 0;
};

struct TextureCacheKeyView {
    std::string_view recipe_id;
    std::string_view variant;
    int bucket = 0;
};

struct TextureCacheKeyHash {
    using is_transparent = void;

    std::size_t operator()(const TextureCacheKey& key) const noexcept {
        return (*this)(TextureCacheKeyView{key.recipe_id, key.variant, key.bucket});
    }

    std::size_t operator()(TextureCacheKeyView key) const noexcept {
        std::size_t hash = std::hash<std::string_view>{}(key.recipe_id);
        hash ^= std::hash<std::string_view>{}(key.variant) + 0x9e3779b9U + (hash << 6U) + (hash >> 2U);
        hash ^= std::hash<int>{}(key.bucket) + 0x9e3779b9U + (hash << 6U) + (hash >> 2U);
        return hash;
    }
};

struct TextureCacheKeyEqual {
    using is_transparent = void;

    bool operator()(const TextureCacheKey& left, const TextureCacheKey& right) const noexcept {
        return (*this)(TextureCacheKeyView{left.recipe_id, left.variant, left.bucket},
                       TextureCacheKeyView{right.recipe_id, right.variant, right.bucket});
    }

    bool operator()(const TextureCacheKey& left, TextureCacheKeyView right) const noexcept {
        return (*this)(TextureCacheKeyView{left.recipe_id, left.variant, left.bucket}, right);
    }

    bool operator()(TextureCacheKeyView left, const TextureCacheKey& right) const noexcept {
        return (*this)(left, TextureCacheKeyView{right.recipe_id, right.variant, right.bucket});
    }

    bool operator()(TextureCacheKeyView left, TextureCacheKeyView right) const noexcept {
        return left.recipe_id == right.recipe_id && left.variant == right.variant && left.bucket == right.bucket;
    }
};

}  // namespace aether
