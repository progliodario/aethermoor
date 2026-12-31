package io.github.progliodario.aethermoor.game

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.PixmapTextureData
import io.github.progliodario.aethermoor.core.Pack
import io.github.progliodario.aethermoor.core.vector.Bitmap
import io.github.progliodario.aethermoor.core.vector.Recipe
import io.github.progliodario.aethermoor.core.vector.parseRecipe
import io.github.progliodario.aethermoor.core.vector.rasterize
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/** A baked recipe. Sizes and origin are in art units; the region is flipped for a y-down projection. */
class Sprite(
    val region: TextureRegion,
    val width: Float,
    val height: Float,
    val originX: Float,
    val originY: Float,
    /** The picture looks to the left (spec 13, "Facing"). */
    val facesLeft: Boolean = false,
    /** How far the top moves in the wind, in art units (spec 13, "Sway"). */
    val sway: Float = 0f,
)

/** A bounded snapshot of the work done by the texture cache since the previous diagnostic window. */
data class TextureCacheStats(
    val entries: Int,
    val pending: Int,
    /** Estimated CPU pixmap plus GPU texture bytes. */
    val estimatedBytes: Long,
    val rasterJobs: Long,
    val rasterNanos: Long,
    val rasterMaxNanos: Long,
    val parseJobs: Long,
    val parseNanos: Long,
    val parseMaxNanos: Long,
    val rasterizeJobs: Long,
    val rasterizeNanos: Long,
    val rasterizeMaxNanos: Long,
    val rasterizeSlowestKey: String,
    val uploadJobs: Long,
    val uploadNanos: Long,
    val uploadMaxNanos: Long,
    val failedJobs: Long,
    val rejectedJobs: Long,
)

/**
 * Bakes vector recipes away from the render thread, then creates managed GL textures on the render thread.
 * Two bounded raster workers permit CPU parallelism while limiting outstanding results: a completed bitmap is retained
 * until its texture is uploaded, so an unbounded queue would trade frame stalls for heap spikes.
 */
class TextureCache(private val pack: Pack) {
    private class Entry(
        var future: Future<BakedRecipe>?,
        var reserved: Boolean,
        var sprite: Sprite? = null,
        var texture: Texture? = null,
        var pixmap: Pixmap? = null,
        var failed: Boolean = false,
    )

    private class BakedRecipe(val recipe: Recipe, val bitmap: Bitmap)
    private data class RejectedKey(val recipeId: String, val variant: String, val bucket: Int)

    private val entries = HashMap<String, MutableMap<String, Array<Entry?>>>()
    private val rejectedKeys = HashSet<RejectedKey>()
    private val outstanding = AtomicInteger()
    private val rasterJobs = AtomicLong()
    private val rasterNanos = AtomicLong()
    private val rasterMaxNanos = AtomicLong()
    private val parseJobs = AtomicLong()
    private val parseNanos = AtomicLong()
    private val parseMaxNanos = AtomicLong()
    private val rasterizeJobs = AtomicLong()
    private val rasterizeNanos = AtomicLong()
    private val rasterizeMaxLock = Any()
    private var rasterizeMaxNanos = 0L
    private var rasterizeSlowestKey = ""
    private val uploadJobs = AtomicLong()
    private val uploadNanos = AtomicLong()
    private val uploadMaxNanos = AtomicLong()
    private val failedJobs = AtomicLong()
    private val rejectedJobs = AtomicLong()

    private val workerIds = AtomicInteger()
    private val rasterizer = Executors.newFixedThreadPool(RASTER_WORKERS) { task ->
        Thread(task, "aether-art-raster-${workerIds.incrementAndGet()}").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }

    val size: Int
        get() {
            var count = 0
            for (variants in entries.values) {
                for (buckets in variants.values) count += buckets.count { it != null }
            }
            return count
        }

    private var budgetNanos = -1L

    /** The largest bucket the textures are baked at, from the quality of the graphics (spec 13, "Quality"). */
    var bucketCap = 256
    private var spentNanos = 0L

    /**
     * How long [get] may spend creating and uploading GL textures in this frame, in milliseconds.
     * CPU parsing and rasterization are always performed by the background worker.
     */
    fun setBudget(milliseconds: Int) {
        budgetNanos = if (milliseconds < 0) -1L else milliseconds * 1_000_000L
        spentNanos = 0L
    }

    fun get(recipeId: String, tilePx: Int, variant: String? = null): Sprite? {
        val bucket = min(bucketFor(tilePx), bucketCap)
        val variantKey = variant.orEmpty()
        val existing = entry(recipeId, variantKey, bucket)
        if (existing != null) return uploadWhenReady(existing, recipeId)
        scheduleBake(recipeId, bucket, variant)
        return null
    }

    /**
     * Queues important art before the first scene is drawn. The bounded queue prevents this warm-up from
     * replacing the old frame stall with an unbounded bitmap backlog.
     */
    fun prefetch(recipeIds: Iterable<String>, tilePx: Int, variant: String? = null) {
        val bucket = min(bucketFor(tilePx), bucketCap)
        recipeIds.asSequence().filter { it.isNotEmpty() }.distinct().forEach { recipeId ->
            if (entry(recipeId, variant.orEmpty(), bucket) == null) scheduleBake(recipeId, bucket, variant)
        }
    }

    private fun entry(recipeId: String, variant: String, bucket: Int): Entry? {
        val bucketIndex = BUCKETS.indexOf(bucket)
        return entries[recipeId]?.get(variant)?.get(bucketIndex)
    }

    private fun scheduleBake(recipeId: String, bucket: Int, variant: String?) {
        val variantKey = variant.orEmpty()
        val bucketIndex = BUCKETS.indexOf(bucket)
        if (entry(recipeId, variantKey, bucket) != null) return
        val rejectedKey = RejectedKey(recipeId, variantKey, bucket)
        if (!reserveBake()) {
            if (rejectedKeys.add(rejectedKey)) rejectedJobs.incrementAndGet()
            return
        }
        val future = try {
            rasterizer.submit(Callable { rasterizeRecipe(recipeId, bucket, variant) })
        } catch (_: RejectedExecutionException) {
            outstanding.decrementAndGet()
            if (rejectedKeys.add(rejectedKey)) rejectedJobs.incrementAndGet()
            return
        }
        rejectedKeys.remove(rejectedKey)
        val buckets = entries.getOrPut(recipeId) { HashMap() }
            .getOrPut(variantKey) { arrayOfNulls(BUCKETS.size) }
        buckets[bucketIndex] = Entry(future, true)
    }

    /** Uploads completed prefetched recipes while a loading screen is shown; call only on the GL thread. */
    fun uploadReady() {
        for ((recipeId, variants) in entries) {
            if (budgetNanos >= 0L && spentNanos >= budgetNanos) return
            variants.values.forEach { buckets -> uploadBucketEntries(recipeId, buckets) }
        }
    }

    private fun uploadBucketEntries(recipeId: String, buckets: Array<Entry?>) {
        buckets.forEach { entry ->
            if (budgetNanos >= 0L && spentNanos >= budgetNanos) return
            if (entry != null) uploadWhenReady(entry, recipeId)
        }
    }

    private fun reserveBake(): Boolean {
        while (true) {
            val current = outstanding.get()
            if (current >= MAX_OUTSTANDING_BAKES) return false
            if (outstanding.compareAndSet(current, current + 1)) return true
        }
    }

    private fun rasterizeRecipe(recipeId: String, bucket: Int, variant: String?): BakedRecipe {
        val started = System.nanoTime()
        var parseAttempted = false
        var parseElapsed = 0L
        var rasterizeAttempted = false
        var rasterizeElapsed = 0L
        try {
            parseAttempted = true
            val parseStarted = System.nanoTime()
            val recipe = try {
                val text = pack.readDocument(recipeId) ?: throw IllegalArgumentException("missing art recipe")
                parseRecipe(text).getOrThrow()
            } finally {
                parseElapsed = System.nanoTime() - parseStarted
            }

            rasterizeAttempted = true
            val rasterizeStarted = System.nanoTime()
            val bitmap = try {
                rasterize(recipe, bucket / 32f, variant)
            } finally {
                rasterizeElapsed = System.nanoTime() - rasterizeStarted
            }
            return BakedRecipe(recipe, bitmap)
        } finally {
            if (parseAttempted) {
                parseJobs.incrementAndGet()
                parseNanos.addAndGet(parseElapsed)
                updateMax(parseMaxNanos, parseElapsed)
            }
            if (rasterizeAttempted) {
                rasterizeJobs.incrementAndGet()
                rasterizeNanos.addAndGet(rasterizeElapsed)
                synchronized(rasterizeMaxLock) {
                    if (rasterizeElapsed > rasterizeMaxNanos) {
                        rasterizeMaxNanos = rasterizeElapsed
                        rasterizeSlowestKey = "$recipeId|${variant.orEmpty()}|$bucket"
                    }
                }
            }
            val elapsed = System.nanoTime() - started
            rasterJobs.incrementAndGet()
            rasterNanos.addAndGet(elapsed)
            updateMax(rasterMaxNanos, elapsed)
        }
    }

    /** Called only by the render thread: GL texture creation must never run on the raster worker. */
    private fun uploadWhenReady(entry: Entry, recipeId: String): Sprite? {
        entry.sprite?.let { return it }
        if (entry.failed) return null
        val future = entry.future ?: return null
        if (!future.isDone || (budgetNanos >= 0L && spentNanos >= budgetNanos)) return null

        val started = System.nanoTime()
        var pixmap: Pixmap? = null
        var texture: Texture? = null
        try {
            val baked = future.get()
            pixmap = Pixmap(baked.bitmap.width, baked.bitmap.height, Pixmap.Format.RGBA8888)
            pixmap.pixels.clear()
            pixmap.pixels.put(baked.bitmap.rgba)
            pixmap.pixels.rewind()
            texture = Texture(PixmapTextureData(pixmap, null, false, false, true))
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            val region = TextureRegion(texture)
            region.flip(false, true)
            entry.pixmap = pixmap
            entry.texture = texture
            entry.sprite = Sprite(
                region,
                baked.recipe.width,
                baked.recipe.height,
                baked.recipe.originX,
                baked.recipe.originY,
                baked.recipe.facesLeft,
                baked.recipe.sway,
            )
            pixmap = null
            texture = null
        } catch (error: java.util.concurrent.ExecutionException) {
            markUploadFailed(entry, recipeId, error.cause ?: error, pixmap, texture)
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            markUploadFailed(entry, recipeId, error, pixmap, texture)
        } catch (error: java.util.concurrent.CancellationException) {
            markUploadFailed(entry, recipeId, error, pixmap, texture)
        } catch (error: com.badlogic.gdx.utils.GdxRuntimeException) {
            markUploadFailed(entry, recipeId, error, pixmap, texture)
        } catch (error: IllegalArgumentException) {
            markUploadFailed(entry, recipeId, error, pixmap, texture)
        } catch (error: IllegalStateException) {
            markUploadFailed(entry, recipeId, error, pixmap, texture)
        } finally {
            entry.future = null
            releaseReservation(entry)
            val elapsed = System.nanoTime() - started
            spentNanos += elapsed
            uploadJobs.incrementAndGet()
            uploadNanos.addAndGet(elapsed)
            updateMax(uploadMaxNanos, elapsed)
        }
        return entry.sprite
    }

    private fun markUploadFailed(
        entry: Entry,
        recipeId: String,
        error: Throwable,
        pixmap: Pixmap?,
        texture: Texture?,
    ) {
        texture?.dispose()
        pixmap?.dispose()
        entry.failed = true
        failedJobs.incrementAndGet()
        Gdx.app.error(TAG, "Cannot bake art recipe '$recipeId': ${error.message}")
    }

    private fun releaseReservation(entry: Entry) {
        if (entry.reserved) {
            entry.reserved = false
            outstanding.decrementAndGet()
        }
    }

    private fun updateMax(target: AtomicLong, value: Long) {
        var previous = target.get()
        while (value > previous) {
            if (target.compareAndSet(previous, value)) return
            previous = target.get()
        }
    }

    /** Disposes textures and cancels pending work from other scale buckets than the one in use. */
    private fun releaseOtherBucketEntries(buckets: Array<Entry?>, keepIndex: Int) {
        buckets.forEachIndexed { index, entry ->
            if (index != keepIndex && entry != null) {
                release(entry)
                buckets[index] = null
            }
        }
    }

    fun releaseOtherBuckets(tilePx: Int) {
        val bucket = min(bucketFor(tilePx), bucketCap)
        val bucketIndex = BUCKETS.indexOf(bucket)
        entries.values.asSequence()
            .flatMap { variants -> variants.values.asSequence() }
            .forEach { buckets -> releaseOtherBucketEntries(buckets, bucketIndex) }
        entries.values.forEach { variants ->
            variants.entries.removeAll { (_, buckets) -> buckets.all { it == null } }
        }
        entries.entries.removeAll { (_, variants) -> variants.isEmpty() }
    }

    private fun release(entry: Entry) {
        entry.future?.cancel(true)
        entry.future = null
        releaseReservation(entry)
        entry.texture?.dispose()
        entry.pixmap?.dispose()
    }

    /** Resets interval counters and reports the current retained cache footprint. */
    fun takeStats(): TextureCacheStats {
        val retained = entries.values.asSequence()
            .flatMap { variants -> variants.values.asSequence() }
            .flatMap { buckets -> buckets.asSequence() }
            .filterNotNull()
            .toList()
        val retainedBytes = retained.sumOf { entry ->
            val pixmap = entry.pixmap
            if (pixmap == null) 0L else pixmap.width.toLong() * pixmap.height.toLong() * 8L
        }
        val rasterizeMaximum = synchronized(rasterizeMaxLock) {
            val snapshot = rasterizeMaxNanos to rasterizeSlowestKey
            rasterizeMaxNanos = 0L
            rasterizeSlowestKey = ""
            snapshot
        }
        return TextureCacheStats(
            entries = retained.size,
            pending = outstanding.get(),
            estimatedBytes = retainedBytes,
            rasterJobs = rasterJobs.getAndSet(0),
            rasterNanos = rasterNanos.getAndSet(0),
            rasterMaxNanos = rasterMaxNanos.getAndSet(0),
            parseJobs = parseJobs.getAndSet(0),
            parseNanos = parseNanos.getAndSet(0),
            parseMaxNanos = parseMaxNanos.getAndSet(0),
            rasterizeJobs = rasterizeJobs.getAndSet(0),
            rasterizeNanos = rasterizeNanos.getAndSet(0),
            rasterizeMaxNanos = rasterizeMaximum.first,
            rasterizeSlowestKey = rasterizeMaximum.second,
            uploadJobs = uploadJobs.getAndSet(0),
            uploadNanos = uploadNanos.getAndSet(0),
            uploadMaxNanos = uploadMaxNanos.getAndSet(0),
            failedJobs = failedJobs.getAndSet(0),
            rejectedJobs = rejectedJobs.getAndSet(0),
        )
    }

    fun dispose() {
        rasterizer.shutdownNow()
        for (variants in entries.values) {
            for (buckets in variants.values) {
                for (entry in buckets) entry?.let(::release)
            }
        }
        entries.clear()
    }

    companion object {
        private const val TAG = "TextureCache"
        private const val RASTER_WORKERS = 2
        private const val MAX_OUTSTANDING_BAKES = 8
        private val BUCKETS = intArrayOf(32, 48, 64, 80, 96, 128, 192, 256)

        fun bucketFor(tilePx: Int): Int = BUCKETS.firstOrNull { tilePx <= it } ?: BUCKETS.last()
    }
}
