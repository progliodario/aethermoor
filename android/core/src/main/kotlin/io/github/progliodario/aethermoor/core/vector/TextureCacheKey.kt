package io.github.progliodario.aethermoor.core.vector

/** Cache identity for a baked recipe; each dimension remains distinct even when values contain separators. */
data class TextureCacheKey(val recipeId: String, val variant: String, val bucket: Int)
