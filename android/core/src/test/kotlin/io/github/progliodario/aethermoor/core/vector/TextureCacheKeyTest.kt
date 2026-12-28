package io.github.progliodario.aethermoor.core.vector

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class TextureCacheKeyTest {
    @Test
    fun allDimensionsDefineCacheIdentity() {
        val key = TextureCacheKey("base:art/hero", "winter", 128)
        assertEquals(key, TextureCacheKey("base:art/hero", "winter", 128))
        assertNotEquals(key, key.copy(recipeId = "base:art/other"))
        assertNotEquals(key, key.copy(variant = "summer"))
        assertNotEquals(key, key.copy(bucket = 192))
        assertNotEquals(TextureCacheKey("a|b", "c", 32), TextureCacheKey("a", "b|c", 32))
    }

    @Test
    fun structuredKeyFindsExistingEntry() {
        val entries = hashMapOf(TextureCacheKey("base:art/hero", "", 64) to "sprite")
        assertEquals("sprite", entries[TextureCacheKey("base:art/hero", "", 64)])
    }
}
