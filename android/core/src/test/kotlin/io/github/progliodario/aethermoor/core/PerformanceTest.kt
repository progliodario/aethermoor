package io.github.progliodario.aethermoor.core

import io.github.progliodario.aethermoor.core.sim.ChunkStore
import io.github.progliodario.aethermoor.core.sim.KEEP_RADIUS
import io.github.progliodario.aethermoor.core.sim.StreamConfig
import io.github.progliodario.aethermoor.core.sim.WorldSim
import io.github.progliodario.aethermoor.core.sim.loadCombatSetup
import io.github.progliodario.aethermoor.core.sim.makeStreamMap
import io.github.progliodario.aethermoor.core.sim.parseTileset
import io.github.progliodario.aethermoor.core.vector.QUALITY_LEVELS
import io.github.progliodario.aethermoor.core.vector.TextureCacheKey
import io.github.progliodario.aethermoor.core.vector.parseRecipe
import io.github.progliodario.aethermoor.core.vector.rasterize
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.math.ceil
import kotlin.math.max

/**
 * The budgets of the simulation on the JVM (docs/design/performance.md; item C4.2 of the operating program). The budgets are wide: they
 * catch a change that makes the generation of the world or a tick many times slower, not a few percent. The numbers go to
 * `build/performance.txt`, which the CI prints.
 */
class PerformanceTest {
    private val repoRoot = File(System.getProperty("aether.repoRoot") ?: error("aether.repoRoot is not set"))

    @Test
    fun theWorldAndTheTicksStayWithinTheirBudgets() {
        val source = FileSystemPackSource(File(repoRoot, "data/base"))
        val indexedSamples = measurePackLoads(source)
        val scanSamples = measurePackLoads(WithoutDocumentIndex(source))
        val indexedPackMs = indexedSamples.sorted()[PACK_LOAD_SAMPLES / 2]
        val scanPackMs = scanSamples.sorted()[PACK_LOAD_SAMPLES / 2]
        assertTrue(indexedPackMs < scanPackMs, "indexed pack load $indexedPackMs ms is not faster than scan $scanPackMs ms")
        val (structuredKeyMs, legacyKeyMs) = measureTextureCacheKeys()
        val pack = loadBasePack(repoRoot)
        val rasterRecipes = listOf(
            "base:art/tile/sand",
            "base:art/tile/road",
            "base:art/tile/grass_b",
            "base:art/tile/grass_d",
            "base:art/tile/grass_f",
            "base:art/tile/water",
        )
        val rasterLine = rasterRecipes.joinToString(prefix = "vector raster bucket 128: ") { id ->
            val recipe = parseRecipe(requireNotNull(pack.readDocument(id))).getOrThrow()
            val started = System.nanoTime()
            val bitmap = rasterize(recipe, 4f)
            val elapsedMs = (System.nanoTime() - started) / 1e6
            val expectedWidth = max(1, ceil(recipe.width * 4f).toInt())
            val expectedHeight = max(1, ceil(recipe.height * 4f).toInt())
            assertEquals(expectedWidth, bitmap.width, "$id width")
            assertEquals(expectedHeight, bitmap.height, "$id height")
            assertEquals(expectedWidth * expectedHeight * 4, bitmap.rgba.size, "$id RGBA bytes")
            "$id %.3f ms".format(elapsedMs)
        }
        println(rasterLine)
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        val tileset = parseTileset(requireNotNull(pack.readDocument("base:tileset/overworld"))).getOrThrow()

        // the chunks: windows of 5 x 5 chunks far from each other, so that every chunk is generated anew
        val store = ChunkStore(params, 42uL, tileset)
        repeat(WARM_UP_WINDOWS) { store.keepAround(100 + it * 5, 60) }
        val chunkStart = System.nanoTime()
        repeat(WINDOWS) { store.keepAround(160 + it * 5, 80) }
        val chunkMs = (System.nanoTime() - chunkStart) / 1e6 / (WINDOWS * CHUNKS_PER_WINDOW)

        // the ticks: the player walks east through the streamed world for ten seconds
        val map = makeStreamMap(params)
        val setupStarted = System.nanoTime()
        val setup = loadCombatSetup(pack, map, "base:protagonist/ren", 42uL, worldEnemyIds(params)).getOrThrow()
        val combatSetupMs = (System.nanoTime() - setupStarted) / 1e6
        val sim = WorldSim(map, tileset, 0f, setup, StreamConfig(params, 42uL))
        repeat(WARM_UP_TICKS) { sim.tick(1f, 0f, false) }
        val tickStart = System.nanoTime()
        repeat(TICKS) { sim.tick(1f, 0f, false) }
        val tickMs = (System.nanoTime() - tickStart) / 1e6 / TICKS

        val line = "jvm: pack %.3f ms indexed / %.3f ms scan (median %d), cache keys %.3f ms structured / %.3f ms string (%d lookups, median %d), combat setup %.3f ms, %.3f ms a chunk (%d chunks), %.3f ms a tick (%d ticks walking)".format(
            indexedPackMs,
            scanPackMs,
            PACK_LOAD_SAMPLES,
            structuredKeyMs,
            legacyKeyMs,
            CACHE_KEY_LOOKUPS,
            CACHE_KEY_SAMPLES,
            combatSetupMs,
            chunkMs,
            WINDOWS * CHUNKS_PER_WINDOW,
            tickMs,
            TICKS,
        )
        println(line)
        File("build").mkdirs()
        File("build/performance.txt").writeText(line + "\n" + rasterLine + "\n")
        assertTrue(chunkMs < CHUNK_BUDGET_MS, "a chunk takes $chunkMs ms, the budget is $CHUNK_BUDGET_MS")
        assertTrue(tickMs < TICK_BUDGET_MS, "a tick takes $tickMs ms, the budget is $TICK_BUDGET_MS")
    }

    /**
     * The memory budget of the quality levels (spec 13, "Quality"): every recipe of the art of the pack, baked once at the largest bucket
     * of a level (four bytes a pixel, the size the rasterizer gives), fits in the budget of that level. Android keeps a copy of every
     * picture on the CPU for a lost context (risk R6), so it uses twice the bytes counted here.
     */
    @Test
    fun combatSetupDoesNotReadArtDocuments() {
        val counting = CountingPackSource(FileSystemPackSource(File(repoRoot, "data/base")))
        val errors = ArrayList<String>()
        val pack = requireNotNull(loadPack(counting, errors)) { "pack failed to load: $errors" }
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        val map = makeStreamMap(params)
        counting.readPaths.clear()

        val result = loadCombatSetup(pack, map, "base:protagonist/ren", 42uL, worldEnemyIds(params))
        assertTrue(result.isSuccess, "combat setup failed: ${result.exceptionOrNull()?.message}")
        val artReads = counting.readPaths.filter { it.startsWith("art/") }
        assertTrue(artReads.isEmpty(), "combat setup read unused art documents: ${artReads.take(8)}")
    }

    @Test
    fun allTheArtBakedOnceAtTheLargestBucketOfALevelFitsItsBudget() {
        val pack = loadBasePack(repoRoot)
        val recipes = pack.documentPaths.filter { (_, path) ->
            path.startsWith("art/") && !path.startsWith("art/rigs/") && !path.startsWith("art/clips/")
        }.keys.mapNotNull { id -> pack.readDocument(id)?.let { parseRecipe(it).getOrNull() } }
        assertTrue(recipes.size > 100, "only ${recipes.size} recipes of art")
        for (level in QUALITY_LEVELS) {
            val scale = level.bucketCap / 32f
            val bytes = recipes.sumOf { r -> max(1, ceil(r.width * scale).toInt()).toLong() * max(1, ceil(r.height * scale).toInt()) * 4L }
            val mib = bytes / (1024 * 1024)
            println("quality ${level.id}: $mib MiB of ${recipes.size} recipes")
            assertTrue(bytes <= level.textureBudgetMib * 1024L * 1024L, "quality ${level.id}: $mib MiB, the budget is ${level.textureBudgetMib}")
        }
    }

    /**
     * The chunks made ahead on the thread of the chunk store (spec 09, "Streaming"; item C4.1) are exactly the chunks made at once: a store
     * with the thread and one without walk the same way, and every chunk of every window is the same.
     */
    @Test
    fun startingPrefetchAfterTheInitialWindowPreparesTheFirstBorder() {
        val pack = loadBasePack(repoRoot)
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        val tileset = parseTileset(requireNotNull(pack.readDocument("base:tileset/overworld"))).getOrThrow()
        val store = ChunkStore(params, 42uL, tileset)

        // WorldSim builds its first active window before the Android launcher starts prefetch.
        store.keepAround(250, 250)
        store.startPrefetch()
        store.awaitPrefetched()
        store.keepAround(251, 250)

        assertTrue(store.prefetchedTaken >= 5, "the first neighbouring window was generated synchronously")
    }

    @Test
    fun theChunksMadeAheadOnAThreadAreTheChunksMadeAtOnce() {
        val pack = loadBasePack(repoRoot)
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        val tileset = parseTileset(requireNotNull(pack.readDocument("base:tileset/overworld"))).getOrThrow()
        val plain = ChunkStore(params, 42uL, tileset)
        val threaded = ChunkStore(params, 42uL, tileset)
        threaded.startPrefetch()
        repeat(16) { step ->
            val cx = 250 + step
            val cy = 250 + step / 3
            plain.keepAround(cx, cy)
            threaded.keepAround(cx, cy)
            assertEquals(plain.loaded, threaded.loaded)
            assertSameChunks(plain, threaded, cx, cy)
            threaded.awaitPrefetched() // the next step finds its new column ready
        }
        assertTrue(threaded.prefetchedTaken > 0, "no chunk was taken from the thread")
    }

    private fun assertSameChunks(plain: ChunkStore, threaded: ChunkStore, cx: Int, cy: Int) {
        for (j in cy - KEEP_RADIUS..cy + KEEP_RADIUS) {
            for (i in cx - KEEP_RADIUS..cx + KEEP_RADIUS) {
                val a = plain.find(i, j)
                val b = threaded.find(i, j)
                assertEquals(a == null, b == null, "chunk $i, $j")
                if (a == null || b == null) continue
                assertArrayEquals(a.tiles, b.tiles)
                assertArrayEquals(a.solid, b.solid)
                assertEquals(a.props, b.props)
                assertEquals(a.spawners, b.spawners)
                assertEquals(a.people.size, b.people.size)
            }
        }
    }

    private fun measurePackLoads(source: PackSource): List<Double> = List(PACK_LOAD_SAMPLES) {
        val errors = ArrayList<String>()
        val start = System.nanoTime()
        val pack = loadPack(source, errors)
        val elapsed = (System.nanoTime() - start) / 1e6
        assertTrue(pack != null && errors.isEmpty(), "pack failed to load: $errors")
        elapsed
    }

    private fun measureTextureCacheKeys(): Pair<Double, Double> {
        val recipes = List(256) { "base:art/recipe-$it" }
        val variants = List(256) { if (it % 2 == 0) "" else "winter" }
        val legacy = recipes.indices.associate { recipes[it] + "|" + variants[it] + "|128" to it }
        val structured = recipes.indices.associate { TextureCacheKey(recipes[it], variants[it], 128) to it }
        var sink = 0
        val legacySamples = ArrayList<Double>()
        val structuredSamples = ArrayList<Double>()
        repeat(CACHE_KEY_LOOKUPS) { i ->
            val index = i % recipes.size
            sink += legacy.getValue(recipes[index] + "|" + variants[index] + "|128")
            sink += structured.getValue(TextureCacheKey(recipes[index], variants[index], 128))
        }
        repeat(CACHE_KEY_SAMPLES) {
            var start = System.nanoTime()
            repeat(CACHE_KEY_LOOKUPS) { i ->
                val index = i % recipes.size
                sink += legacy.getValue(recipes[index] + "|" + variants[index] + "|128")
            }
            legacySamples += (System.nanoTime() - start) / 1e6
            start = System.nanoTime()
            repeat(CACHE_KEY_LOOKUPS) { i ->
                val index = i % recipes.size
                sink += structured.getValue(TextureCacheKey(recipes[index], variants[index], 128))
            }
            structuredSamples += (System.nanoTime() - start) / 1e6
        }
        check(sink >= 0)
        return structuredSamples.sorted()[CACHE_KEY_SAMPLES / 2] to legacySamples.sorted()[CACHE_KEY_SAMPLES / 2]
    }

    private class CountingPackSource(private val delegate: PackSource) : PackSource {
        val readPaths = ArrayList<String>()

        override fun listJson(dir: String): List<String> = delegate.listJson(dir)

        override fun readText(path: String): String? {
            readPaths.add(path)
            return delegate.readText(path)
        }
    }

    private class WithoutDocumentIndex(private val delegate: PackSource) : PackSource {
        override fun listJson(dir: String): List<String> = delegate.listJson(dir)

        override fun readText(path: String): String? =
            if (path == "document-index.json") null else delegate.readText(path)
    }

    private companion object {
        const val WARM_UP_WINDOWS = 4
        const val WINDOWS = 12
        const val CHUNKS_PER_WINDOW = 25
        const val WARM_UP_TICKS = 120
        const val TICKS = 600
        const val PACK_LOAD_SAMPLES = 5
        const val CACHE_KEY_SAMPLES = 5
        const val CACHE_KEY_LOOKUPS = 200_000

        /** Wide budgets (docs/design/performance.md): a frame of 60 Hz is 16.7 ms. */
        const val CHUNK_BUDGET_MS = 25.0
        const val TICK_BUDGET_MS = 4.0
    }
}
