package io.github.progliodario.aethermoor.core

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Local, bounded diagnostic trace. Writes run away from the render and simulation threads. */
class DiagnosticLog(
    private val file: File,
    version: String = "unknown",
    private val maxBytes: Long = 2L * 1024 * 1024,
    private val queueCapacity: Int = 4096,
) : AutoCloseable {
    private val queue = ArrayBlockingQueue<String>(queueCapacity)
    private val dropped = java.util.concurrent.atomic.AtomicLong()
    private val writer = Executors.newSingleThreadExecutor { task ->
        Thread(task, "aether-diagnostics").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }
    }

    @Volatile private var closed = false

    init {
        writer.execute {
            while (!closed || queue.isNotEmpty()) {
                val line = queue.poll(250, TimeUnit.MILLISECONDS) ?: continue
                rotateIfNeeded(line.length.toLong() + 1)
                file.parentFile?.mkdirs()
                file.appendText(line + "\n", Charsets.UTF_8)
            }
        }
        event("diagnostics", "started", "version" to version)
    }

    fun event(category: String, name: String, vararg fields: Pair<String, Any?>) {
        if (closed) return
        val now = System.currentTimeMillis()
        val payload = fields.joinToString(" ") { (key, value) -> "$key=${clean(value.toString())}" }
        val line = "$now $category/$name${if (payload.isEmpty()) "" else " $payload"}"
        if (!queue.offer(line)) dropped.incrementAndGet()
    }

    fun timing(category: String, name: String, elapsedNanos: Long, thresholdMillis: Long = 0) {
        val elapsedMs = elapsedNanos / 1_000_000.0
        if (elapsedMs >= thresholdMillis) event(category, name, "ms" to "%.3f".format(java.util.Locale.ROOT, elapsedMs))
    }

    fun flush() {
        val omitted = dropped.getAndSet(0)
        if (omitted > 0) event("diagnostics", "events_dropped", "count" to omitted)
    }

    fun exportArchive(target: File, context: String): Boolean = runCatching {
        event("export", "requested")
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
        while (queue.isNotEmpty() && System.nanoTime() < deadline) Thread.sleep(25)
        target.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(target)).use { zip ->
            zip.putNextEntry(ZipEntry("device.txt"))
            zip.write(context.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            for (source in listOf(file, File(file.parentFile, file.nameWithoutExtension + ".previous.log"))) {
                if (!source.isFile) continue
                zip.putNextEntry(ZipEntry(source.name))
                source.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }.isSuccess

    private fun rotateIfNeeded(nextLineBytes: Long) {
        if (!file.exists() || file.length() + nextLineBytes <= maxBytes) return
        val old = File(file.parentFile, file.nameWithoutExtension + ".previous.log")
        old.delete()
        file.renameTo(old)
    }

    private fun clean(value: String): String = value.replace(Regex("[\\r\\n\\t ]+"), "_").take(256)

    override fun close() {
        closed = true
        writer.shutdown()
        writer.awaitTermination(2, TimeUnit.SECONDS)
    }
}
