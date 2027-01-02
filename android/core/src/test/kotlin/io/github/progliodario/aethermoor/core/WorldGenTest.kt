package io.github.progliodario.aethermoor.core

import io.github.progliodario.aethermoor.core.sim.ACTIVE_RADIUS
import io.github.progliodario.aethermoor.core.sim.CombatSetup
import io.github.progliodario.aethermoor.core.sim.Effect
import io.github.progliodario.aethermoor.core.sim.Prop
import io.github.progliodario.aethermoor.core.sim.SaveMeta
import io.github.progliodario.aethermoor.core.sim.StreamConfig
import io.github.progliodario.aethermoor.core.sim.TileMap
import io.github.progliodario.aethermoor.core.sim.Tileset
import io.github.progliodario.aethermoor.core.sim.WorldSim
import io.github.progliodario.aethermoor.core.sim.chunkOf
import io.github.progliodario.aethermoor.core.sim.loadCombatSetup
import io.github.progliodario.aethermoor.core.sim.makeStreamMap
import io.github.progliodario.aethermoor.core.sim.parseTileset
import io.github.progliodario.aethermoor.core.sim.questFromOffer
import io.github.progliodario.aethermoor.core.sim.saveFromJson
import io.github.progliodario.aethermoor.core.sim.saveToJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

class WorldGenTest {
    private val repoRoot = File(System.getProperty("aether.repoRoot") ?: error("aether.repoRoot is not set"))

    private data class OverworldFixture(
        val params: WorldParams,
        val map: TileMap,
        val tileset: Tileset,
        val setup: CombatSetup,
        val sim: WorldSim,
    )

    private fun hex(text: String): ULong = text.removePrefix("0x").toULong(16)

    @Test
    fun worldgenSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/worldgen.json").readText()).jsonObject
        val cases = doc.getValue("cases").jsonArray
        assertFalse(cases.isEmpty())
        for (case in cases) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val want = c.getValue("expect").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val world = generateWorld(hex(input.getValue("seed").jsonPrimitive.content), params)

            assertEquals(want.getValue("tile_count").jsonPrimitive.long, world.tiles.size.toLong(), "$label tiles")
            for (probe in want.getValue("probes").jsonArray) {
                val p = probe.jsonArray
                val x = p[0].jsonPrimitive.content.toInt()
                val y = p[1].jsonPrimitive.content.toInt()
                assertEquals(p[2].jsonPrimitive.content.toInt(), world.tiles[y * world.width + x], "$label probe $x,$y")
            }
            for (row in want.getValue("row_digests").jsonArray) {
                val r = row.jsonArray
                val y = r[0].jsonPrimitive.content.toInt()
                assertEquals(hex(r[1].jsonPrimitive.content), digestTileRow(world.tiles, world.width, y), "$label row $y")
            }
            assertEquals(want.getValue("prop_count").jsonPrimitive.long, world.props.size.toLong(), "$label props")
            assertEquals(hex(want.getValue("prop_digest").jsonPrimitive.content), digestProps(world.props), "$label prop digest")
            assertEquals(want.getValue("spawner_count").jsonPrimitive.long, world.spawners.size.toLong(), "$label spawners")
            assertEquals(hex(want.getValue("spawner_digest").jsonPrimitive.content), digestSpawners(world.spawners), "$label spawner digest")
            val spawn = want.getValue("spawn").jsonArray
            assertEquals(spawn[0].jsonPrimitive.content.toInt(), world.spawnX256, "$label spawn x")
            assertEquals(spawn[1].jsonPrimitive.content.toInt(), world.spawnY256, "$label spawn y")
            val npcs = want.getValue("npcs").jsonArray
            assertEquals(npcs.size, world.npcs.size, "$label npc count")
            for ((i, n) in npcs.withIndex()) {
                assertEquals(n.jsonArray[0].jsonPrimitive.content, world.npcs[i].key, "$label npc $i key")
                assertEquals(n.jsonArray[1].jsonPrimitive.content.toInt(), world.npcs[i].x256, "$label npc $i x")
                assertEquals(n.jsonArray[2].jsonPrimitive.content.toInt(), world.npcs[i].y256, "$label npc $i y")
            }
            val histogram = world.tiles.groupBy { it }.mapValues { it.value.size.toLong() }
            val wantHistogram = want.getValue("gid_histogram").jsonObject
            assertEquals(wantHistogram.size, histogram.size, "$label histogram size")
            for ((gid, count) in wantHistogram) assertEquals(count.jsonPrimitive.long, histogram[gid.toInt()], "$label gid $gid")
        }
    }

    @Test
    fun worldgenChunksSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/worldgen_chunks.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            assertEquals(CHUNK_SIZE, input.getValue("chunk_size").jsonPrimitive.content.toInt(), "$label chunk size")
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            for (entry in c.getValue("expect").jsonObject.getValue("chunks").jsonArray) {
                val want = entry.jsonObject
                val at = want.getValue("chunk").jsonArray
                val cx = at[0].jsonPrimitive.content.toInt()
                val cy = at[1].jsonPrimitive.content.toInt()
                val name = "$label chunk $cx,$cy"
                val chunk = generateChunk(seed, params, cx, cy)
                assertEquals(CHUNK_SIZE * CHUNK_SIZE, chunk.tiles.size, name)
                for (probe in want.getValue("probes").jsonArray) {
                    val p = probe.jsonArray
                    val x = p[0].jsonPrimitive.content.toInt()
                    val y = p[1].jsonPrimitive.content.toInt()
                    assertEquals(p[2].jsonPrimitive.content.toInt(), chunk.tiles[y * CHUNK_SIZE + x], "$name probe $x,$y")
                }
                assertEquals(hex(want.getValue("tile_digest").jsonPrimitive.content), digestTiles(chunk.tiles), "$name tiles")
                assertEquals(want.getValue("prop_count").jsonPrimitive.long, chunk.props.size.toLong(), "$name props")
                assertEquals(hex(want.getValue("prop_digest").jsonPrimitive.content), digestProps(chunk.props), "$name prop digest")
                assertEquals(want.getValue("spawner_count").jsonPrimitive.long, chunk.spawners.size.toLong(), "$name spawners")
                assertEquals(hex(want.getValue("spawner_digest").jsonPrimitive.content), digestSpawners(chunk.spawners), "$name spawner digest")
                val people = want.getValue("people").jsonArray
                assertEquals(people.size, chunk.people.size, "$name people")
                for ((i, entry) in people.withIndex()) {
                    val e = entry.jsonArray
                    val got = chunk.people[i]
                    val who = "$name person $i"
                    assertEquals(e[0].jsonPrimitive.content, got.key, "$who key")
                    assertEquals(e[1].jsonPrimitive.content, got.role, "$who role")
                    assertEquals(e[2].jsonPrimitive.int, got.x256, "$who x")
                    assertEquals(e[3].jsonPrimitive.int, got.y256, "$who y")
                    assertEquals(e[4].jsonPrimitive.content, got.name, "$who name")
                    assertEquals(e[5].jsonPrimitive.content, got.variant, "$who variant")
                    assertEquals(e[6].jsonPrimitive.content, got.tone, "$who tone")
                    assertEquals(e[7].jsonPrimitive.content, got.dialogue, "$who dialogue")
                    assertEquals(e[8].jsonPrimitive.content, got.place, "$who place")
                    assertEquals(e[9].jsonPrimitive.content, got.region, "$who region")
                    assertEquals(e[10].jsonPrimitive.content, got.quirk, "$who quirk")
                    assertEquals(e[11].jsonPrimitive.int, got.plazaX256, "$who plaza x")
                    assertEquals(e[12].jsonPrimitive.int, got.plazaY256, "$who plaza y")
                    // the condition of its presence (spec 09, "Settlement people"), compared as JSON
                    assertEquals(e.getOrNull(13)?.takeIf { it !is JsonNull }, got.whenJson.takeIf { it.isNotEmpty() }?.let { Json.parseToJsonElement(it) }, "$who when")
                }
                val histogram = chunk.tiles.groupBy { it }.mapValues { it.value.size.toLong() }
                val wantHistogram = want.getValue("gid_histogram").jsonObject
                assertEquals(wantHistogram.size, histogram.size, "$name histogram size")
                for ((gid, count) in wantHistogram) assertEquals(count.jsonPrimitive.long, histogram[gid.toInt()], "$name gid $gid")
            }
        }
    }

    @Test
    fun chunksAreTheRestrictionOfTheWorld() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/worldgen.json").readText()).jsonObject
        val input = doc.getValue("cases").jsonArray[1].jsonObject.getValue("input").jsonObject // 80 x 72 tiles, border 2
        val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
        val seed = hex(input.getValue("seed").jsonPrimitive.content)
        val world = generateWorld(seed, params)
        var props = 0
        var spawners = 0
        for (cy in -1..3) {
            for (cx in -1..3) {
                val chunk = generateChunk(seed, params, cx, cy)
                for (i in chunk.tiles.indices) {
                    val x = cx * CHUNK_SIZE + i % CHUNK_SIZE
                    val y = cy * CHUNK_SIZE + i / CHUNK_SIZE
                    val inside = x in 0 until params.width && y in 0 until params.height
                    assertEquals(if (inside) world.tiles[y * params.width + x] else params.tileWater, chunk.tiles[i], "tile $x,$y")
                }
                props += chunk.props.size
                spawners += chunk.spawners.size
            }
        }
        assertEquals(world.props.size, props)
        assertEquals(world.spawners.size, spawners)
    }

    private data class SpawnerEntry(val x: Int, val y: Int, var dead: Boolean)

    /**
     * Test model of the active 5x5 chunk window (spec 09, "Streaming").
     * Kept separate from the vector runner so each state transition is easy to inspect.
     */
    private inner class SpawnerWindow(
        private val seed: ULong,
        private val params: WorldParams,
        startX: Int,
        startY: Int,
    ) {
        private var enemies = ArrayList<SpawnerEntry>()
        private val cleared = HashMap<Pair<Int, Int>, Long>() // spawner tile -> world tick of the death
        private var now = params.time.startTick
        private var curX = startX
        private var curY = startY

        init {
            enterWindow(curX, curY)
        }

        private fun enterWindow(cx: Int, cy: Int) {
            for (j in cy - 2..cy + 2) {
                for (i in cx - 2..cx + 2) enter(i, j)
            }
        }

        private fun enter(cx: Int, cy: Int) {
            for ((x, y) in generateChunk(seed, params, cx, cy).spawners) {
                val died = cleared[Pair(x, y)]
                if (died != null) {
                    if (now - died < params.spawnerRespawnTicks) continue
                    cleared.remove(Pair(x, y))
                }
                enemies.add(SpawnerEntry(x, y, false))
            }
        }

        private fun inside(i: Int, j: Int, wx: Int, wy: Int) = max(abs(i - wx), abs(j - wy)) <= 2

        private fun digest(): ULong {
            var hash = 0uL
            for (enemy in enemies) {
                hash = hash64(hash, enemy.x.toLong(), enemy.y.toLong(), if (enemy.dead) 1L else 0L)
            }
            return hash
        }

        private fun move(nx: Int, ny: Int) {
            enemies = ArrayList(enemies.filter { inside(it.x shr 5, it.y shr 5, nx, ny) })
            enterWindowDelta(nx, ny)
            curX = nx
            curY = ny
        }

        private fun enterWindowDelta(nx: Int, ny: Int) {
            for (j in ny - 2..ny + 2) {
                for (i in nx - 2..nx + 2) {
                    if (!inside(i, j, curX, curY)) enter(i, j)
                }
            }
        }

        private fun waitTicks(ticks: Long) {
            now += ticks
        }

        private fun kill(index: Int) {
            val enemy = enemies[index]
            enemy.dead = true
            cleared[Pair(enemy.x, enemy.y)] = now
        }

        fun apply(step: kotlinx.serialization.json.JsonArray) {
            when (step[0].jsonPrimitive.content) {
                "move" -> move(step[1].jsonPrimitive.int, step[2].jsonPrimitive.int)
                "wait" -> waitTicks(step[1].jsonPrimitive.long)
                else -> kill(step[1].jsonPrimitive.int)
            }
        }

        fun assertMatches(want: kotlinx.serialization.json.JsonObject, label: String) {
            assertEquals(want.getValue("count").jsonPrimitive.int, enemies.size, label)
            assertEquals(hex(want.getValue("digest").jsonPrimitive.content), digest(), "$label digest")
        }
    }

    @Test
    fun chunkWindowSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/chunk_window.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            val after = c.getValue("expect").jsonObject.getValue("after").jsonArray
            val start = input.getValue("start").jsonArray
            val window = SpawnerWindow(seed, params, start[0].jsonPrimitive.int, start[1].jsonPrimitive.int)

            window.assertMatches(after[0].jsonObject, "$label start")
            for ((index, step) in input.getValue("steps").jsonArray.withIndex()) {
                window.apply(step.jsonArray)
                window.assertMatches(after[index + 1].jsonObject, "$label step ${index + 1}")
            }
        }
    }

    @Test
    fun routinesSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/routines.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            val people = input.getValue("chunks").jsonArray.flatMap { chunk ->
                generateChunk(seed, params, chunk.jsonArray[0].jsonPrimitive.int, chunk.jsonArray[1].jsonPrimitive.int).people
            }
            val times = input.getValue("times").jsonArray
            val present = c.getValue("expect").jsonObject.getValue("present").jsonArray
            assertEquals(present.size, times.size, "$label times")
            for ((t, time) in times.withIndex()) {
                val tod = time.jsonPrimitive.int
                val got = people.mapNotNull { person ->
                    personPlacement(params, person, tod)?.let { "${person.key}|${it.state}|${it.x256}|${it.y256}" }
                }
                val want = present[t].jsonArray.map { row ->
                    val r = row.jsonArray
                    "${r[0].jsonPrimitive.content}|${r[1].jsonPrimitive.content}|${r[2].jsonPrimitive.int}|${r[3].jsonPrimitive.int}"
                }
                assertEquals(want, got, "$label time of day $tod")
            }
        }
    }

    @Test
    fun faunaSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/fauna.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            val tiles = input.getValue("tiles").jsonArray
            val want = c.getValue("expect").jsonObject.getValue("spawners").jsonArray
            assertEquals(want.size, tiles.size, "$label count")
            for ((i, tile) in tiles.withIndex()) {
                val x = tile.jsonArray[0].jsonPrimitive.int
                val y = tile.jsonArray[1].jsonPrimitive.int
                val e = want[i].jsonArray
                val who = "$label spawner $x,$y"
                assertEquals(e[2].jsonPrimitive.int, regionAt(params, x, y), "$who region")
                assertEquals(e[3].jsonPrimitive.content, spawnerEnemyAt(seed, params, x, y), "$who enemy")
                assertEquals(e[4].jsonPrimitive.content, if (stampSpawnerAt(seed, params, x, y) != null) "" else faunaAt(seed, params, x, y).drop, "$who drop")
                val seasonal = e[5].jsonArray // the enemy on a day of every season (spec 09, "Seasonal visitors")
                assertEquals(params.time.seasons.size, seasonal.size, "$who seasons")
                for ((s, season) in params.time.seasons.withIndex()) {
                    assertEquals(seasonal[s].jsonPrimitive.content, spawnerEnemyAt(seed, params, x, y, season.id), "$who in ${season.id}")
                }
            }
        }
    }

    private fun assertGuildRanks(params: WorldParams, ranks: kotlinx.serialization.json.JsonArray, label: String) {
        for (rank in ranks) {
            val row = rank.jsonArray
            assertEquals(row[1].jsonPrimitive.int, rankIndex(params.guild, row[0].jsonPrimitive.long), "$label rank of ${row[0]}")
        }
    }

    private fun assertGuildOffer(
        seed: ULong,
        params: WorldParams,
        offer: Offer,
        expected: kotlinx.serialization.json.JsonArray,
        questExpected: kotlinx.serialization.json.JsonObject,
        label: String,
        index: Int,
    ) {
        val who = "$label offer $index"
        assertEquals(expected[0].jsonPrimitive.content, offer.id, "$who id")
        assertEquals(expected[1].jsonPrimitive.int, offer.minRank, "$who min rank")
        assertEquals(expected[2].jsonPrimitive.content, offer.template, "$who template")
        assertEquals(expected[3].jsonPrimitive.content, offer.type, "$who type")
        assertEquals(expected[4].jsonPrimitive.content, offer.target, "$who target")
        assertEquals(expected[5].jsonPrimitive.int, offer.count, "$who count")
        assertEquals(expected[6].jsonPrimitive.long, offer.gold, "$who gold")
        assertEquals(expected[7].jsonPrimitive.long, offer.xp, "$who xp")
        assertEquals(expected[8].jsonPrimitive.long, offer.points, "$who points")
        assertEquals(expected[9].jsonPrimitive.content, offer.place, "$who place")
        assertEquals(expected[10].jsonPrimitive.content, offer.tone, "$who tone")
        val quest = questFromOffer(offer)
        assertEquals(questExpected.getValue("id").jsonPrimitive.content, quest.id, "$who quest id")
        assertEquals(questExpected.getValue("name").jsonPrimitive.content, quest.name, "$who quest name")
        val stage = questExpected.getValue("stages").jsonArray[0].jsonObject
        assertEquals(stage.getValue("journal").jsonPrimitive.content, quest.stages[0].journal, "$who journal")
        assertEquals(
            stage.getValue("objectives").jsonArray[0].jsonObject.getValue("count").jsonPrimitive.long,
            quest.stages[0].objectives[0].count,
            "$who objective",
        )
        for ((key, value) in questExpected.getValue("args").jsonObject) {
            assertEquals(value.jsonPrimitive.content, quest.args[key], "$who arg $key")
        }
        assertEquals(
            questExpected.getValue("rewards").jsonArray[1].jsonObject.getValue("amount").jsonPrimitive.long,
            (quest.rewards[1] as Effect.AddGold).amount,
            "$who reward gold",
        )
        assertEquals(
            questExpected.getValue("rewards").jsonArray[2].jsonObject.getValue("amount").jsonPrimitive.long,
            (quest.rewards[2] as Effect.AddGuildPoints).amount,
            "$who reward points",
        )
        assertEquals(offer.gold, resolveOffer(seed, params, offer.id)?.gold, "$who rebuild")
    }

    private fun assertGuildSiteOffers(
        seed: ULong,
        params: WorldParams,
        siteX: Int,
        siteY: Int,
        days: kotlinx.serialization.json.JsonArray,
        offersExpected: kotlinx.serialization.json.JsonArray,
        questsExpected: kotlinx.serialization.json.JsonArray,
        label: String,
        startIndex: Int,
    ): Int {
        val settlement = requireNotNull(settlementSite(seed, params, siteX, siteY))
        var index = startIndex
        for (day in days) {
            for (offer in offersFor(seed, params, settlement, day.jsonPrimitive.long)) {
                assertGuildOffer(
                    seed,
                    params,
                    offer,
                    offersExpected[index].jsonArray,
                    questsExpected[index].jsonObject,
                    label,
                    index,
                )
                index++
            }
        }
        return index
    }

    private fun assertGuildOffers(seed: ULong, params: WorldParams, input: kotlinx.serialization.json.JsonObject, want: kotlinx.serialization.json.JsonObject, label: String) {
        val days = input.getValue("days").jsonArray
        val offersExpected = want.getValue("offers").jsonArray
        val questsExpected = want.getValue("quests").jsonArray
        var index = 0
        for (site in input.getValue("sites").jsonArray) {
            val coords = site.jsonArray
            index = assertGuildSiteOffers(
                seed,
                params,
                coords[0].jsonPrimitive.int,
                coords[1].jsonPrimitive.int,
                days,
                offersExpected,
                questsExpected,
                label,
                index,
            )
        }
        assertEquals(offersExpected.size, index, "$label offers")
    }

    @Test
    fun guildSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/guild.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val want = c.getValue("expect").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            assertGuildRanks(params, want.getValue("ranks").jsonArray, label)
            assertGuildOffers(seed, params, input, want, label)
        }
    }

    @Test
    fun settlementsSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/settlements.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val want = c.getValue("expect").jsonObject
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            val block = input.getValue("block").jsonArray.map { it.jsonPrimitive.int }
            val found = settlementsIn(seed, params, block[0], block[1], block[2], block[3])
            assertEquals(want.getValue("count").jsonPrimitive.int, found.size, "$label count")
            for ((i, s) in want.getValue("settlements").jsonArray.withIndex()) {
                val e = s.jsonArray
                val got = found[i]
                val name = "$label settlement $i"
                assertEquals(e[0].jsonPrimitive.int, got.x, "$name x")
                assertEquals(e[1].jsonPrimitive.int, got.y, "$name y")
                assertEquals(e[2].jsonPrimitive.int, got.px, "$name px")
                assertEquals(e[3].jsonPrimitive.int, got.py, "$name py")
                assertEquals(e[4].jsonPrimitive.content, got.kind, "$name kind")
                assertEquals(e[5].jsonPrimitive.content, got.stamp, "$name stamp")
                assertEquals(e[6].jsonPrimitive.content, got.name, "$name name")
                assertEquals(e[7].jsonPrimitive.int, got.region, "$name region")
            }
            for (sample in want.getValue("regions").jsonArray) {
                val s = sample.jsonArray
                assertEquals(s[2].jsonPrimitive.int, regionAt(params, s[0].jsonPrimitive.int, s[1].jsonPrimitive.int), "$label region")
            }
            for (marker in want.getValue("markers").jsonArray) {
                val m = marker.jsonArray
                val s = settlementMarker(seed, params, m[0].jsonPrimitive.int, m[1].jsonPrimitive.int)
                assertEquals(m[2].jsonPrimitive.content, s?.name, "$label marker ${m[0]},${m[1]}")
            }
        }
    }

    @Test
    fun worldmapSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/worldmap.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val want = c.getValue("expect").jsonObject
            assertEquals(MAP_CELL, input.getValue("cell").jsonPrimitive.int, "$label cell")
            val params = parseWorldParams(input.getValue("params").toString()).getOrThrow()
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            val cells = HashSet<Pair<Int, Int>>()
            for (position in input.getValue("positions").jsonArray) {
                explore(cells, params, position.jsonArray[0].jsonPrimitive.int, position.jsonArray[1].jsonPrimitive.int)
            }
            assertEquals(want.getValue("explored_count").jsonPrimitive.int, cells.size, "$label explored")
            assertEquals(hex(want.getValue("explored_digest").jsonPrimitive.content), digestCells(cells), "$label digest")
            for (sample in want.getValue("biomes").jsonArray) {
                val s = sample.jsonArray
                val cx = s[0].jsonPrimitive.int
                val cy = s[1].jsonPrimitive.int
                assertEquals(s[2].jsonPrimitive.int, biomeCode(seed, params, cx, cy), "$label cell $cx,$cy")
            }
            for (sample in want.getValue("tile_biomes").jsonArray) {
                val s = sample.jsonArray
                val tx = s[0].jsonPrimitive.int
                val ty = s[1].jsonPrimitive.int
                assertEquals(s[2].jsonPrimitive.int, biomeCodeAt(seed, params, tx, ty), "$label tile $tx,$ty")
            }
            for (sample in want.getValue("map_codes").jsonArray) {
                val s = sample.jsonArray
                val tx = s[0].jsonPrimitive.int
                val ty = s[1].jsonPrimitive.int
                assertEquals(s[3].jsonPrimitive.int, mapCodeAt(seed, params, tx, ty, s[2].jsonPrimitive.int), "$label map $tx,$ty")
            }
        }
    }

    @Test
    fun worldtimeSuite() {
        val doc = Json.parseToJsonElement(File(repoRoot, "tests/conformance/worldtime.json").readText()).jsonObject
        for (case in doc.getValue("cases").jsonArray) {
            val c = case.jsonObject
            val label = c.getValue("name").jsonPrimitive.content
            val input = c.getValue("input").jsonObject
            val params = parseTimeParams(input.getValue("time").jsonObject)
            val seed = hex(input.getValue("seed").jsonPrimitive.content)
            for (sample in c.getValue("expect").jsonObject.getValue("samples").jsonArray) {
                val want = sample.jsonObject
                val ticks = want.getValue("ticks").jsonPrimitive.long
                val got = sampleTime(seed, params, ticks)
                val name = "$label ticks $ticks"
                assertEquals(want.getValue("day").jsonPrimitive.long, got.day, "$name day")
                assertEquals(want.getValue("tod_pm").jsonPrimitive.int, got.todPm, "$name tod")
                assertEquals(want.getValue("light_pm").jsonPrimitive.int, got.lightPm, "$name light")
                assertEquals(want.getValue("kind").jsonPrimitive.content, got.kind, "$name kind")
                assertEquals(want.getValue("rain_pm").jsonPrimitive.int, got.rainPm, "$name rain")
                assertEquals(want.getValue("dim_pm").jsonPrimitive.int, got.dimPm, "$name dim")
                assertEquals(want["wind_pm"]?.jsonPrimitive?.int ?: 0, got.windPm, "$name wind")
                assertEquals(want["fog_pm"]?.jsonPrimitive?.int ?: 0, got.fogPm, "$name fog")
                assertEquals(want.getValue("effective_light_pm").jsonPrimitive.int, got.effectiveLightPm, "$name effective light")
                assertEquals(want.getValue("season").jsonPrimitive.content, if (got.seasonIndex >= 0) params.seasons[got.seasonIndex].id else "", "$name season")
            }
        }
    }

    @Test
    fun streamedPropRectangleKeepsChunkAndPropOrder() {
        val pack = loadBasePack(repoRoot)
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        val map = makeStreamMap(params)
        val setup = loadCombatSetup(pack, map, "base:protagonist/ren", 42uL, worldEnemyIds(params)).getOrThrow()
        val tileset = parseTileset(requireNotNull(pack.readDocument("base:tileset/overworld"))).getOrThrow()
        val sim = WorldSim(map, tileset, 0f, setup, StreamConfig(params, 42uL))
        sim.teleport(8230.5f, 8232.7f)
        sim.tick(0f, 0f, false)
        val store = requireNotNull(sim.chunks)
        val x0 = 8220f
        val y0 = 8210f
        val x1 = 8250f
        val y1 = 8245f

        val actual = mutableListOf<Prop>()
        sim.forEachProp(x0, y0, x1, y1) { actual.add(it) }
        val cx0 = chunkOf(floor(x0).toInt())
        val cx1 = chunkOf(floor(x1).toInt())
        val cy0 = chunkOf(floor(y0).toInt())
        val cy1 = chunkOf(floor(y1).toInt())
        assertEquals(cx0 + 1, cx1)
        assertEquals(cy0 + 1, cy1)
        val expected = listOf(
            store.find(cx0, cy0),
            store.find(cx1, cy0),
            store.find(cx0, cy1),
            store.find(cx1, cy1),
        ).filterNotNull().flatMap { it.props }.filter {
            it.x >= x0 && it.x <= x1 && it.y >= y0 && it.y <= y1
        }

        assertTrue(expected.isNotEmpty())
        assertEquals(expected, actual)
    }

    @Test
    fun theOverworldIsStreamedFromTheContentPackAndIsPlayable() {
        val fixture = createOverworldFixture()
        assertInitialSpawnIsPlayable(fixture)
        assertStreamingWindow(fixture)
        moveAcrossChunkBoundary(fixture)
        visitHomeElder(fixture)
        buyHomeVillageWeapon(fixture)
        verifyGuildBoard(fixture)
        verifyThresholdStones(fixture)
        verifyHomeVillageRoutines(fixture)
        assertWorldSaveRoundTrip(fixture)
    }

    private fun createOverworldFixture(): OverworldFixture {
        val pack = loadBasePack(repoRoot)
        val params = loadWorldParams(pack, "base:world/overworld").getOrThrow()
        assertEquals(8, params.regions.size)
        assertEquals(56, params.stamps.size) // with the eight sanctums of the Echoes, the Guest's cottage and Gideon's Dungeon
        assertEquals(72, params.homeRadius)
        assertEquals(16384, params.width)
        val map = makeStreamMap(params)
        assertEquals(0, map.ground.size)
        assertEquals(58, map.npcs.size) // Mira, Pip, eight wayfarers, eight outpost people, eight pedlars, Fenwick (with Nana Brin), Aldermere (with Wendel and Corvin), Old Tam, eight residents, Odo, Brannoc, Lark, the eight people of the side stories, Garrick and Grubb
        assertEquals("base:art/prop/odo_wagon", map.npcs.single { it.key == "caravan_master_odo" }.vehicleArt)
        assertEquals("guild_clerk_mira", map.npcs[0].key)
        val setup = loadCombatSetup(pack, map, "base:protagonist/ren", 42uL, worldEnemyIds(params)).getOrThrow()
        val tileset = parseTileset(requireNotNull(pack.readDocument("base:tileset/overworld"))).getOrThrow()
        val sim = WorldSim(map, tileset, 0f, setup, StreamConfig(params, 42uL))
        assertTrue(requireNotNull(sim.chunks).loaded >= 25)
        return OverworldFixture(params, map, tileset, setup, sim)
    }

    private fun assertInitialSpawnIsPlayable(fixture: OverworldFixture) {
        val sim = fixture.sim
        // The spawn clearing is walkable plains, and Mira stands next to it.
        val gid = sim.gidAt(fixture.map.width / 2, fixture.map.height / 2)
        assertTrue(gid == 1 || gid == 2 || gid in 15..18) // a meadow tile
        repeat(120) { sim.tick(0f, 0f, false) }
        assertTrue(sim.story.npcInRange() != null)
        assertEquals(fixture.params.time.startTick + 120, sim.worldTicks) // the world clock runs with the ticks
        assertEquals((sim.worldTicks * 1000 / fixture.params.time.dayTicks).toInt(), sim.time()?.todPm)
        assertEquals(25, sim.explored.size) // the cell of the spawn and the two rings around it
    }

    private fun expectedSpawnersInWindow(params: WorldParams, pcx: Int, pcy: Int): Set<Pair<Int, Int>> {
        val expected = HashSet<Pair<Int, Int>>()
        for (j in pcy - ACTIVE_RADIUS..pcy + ACTIVE_RADIUS) {
            for (i in pcx - ACTIVE_RADIUS..pcx + ACTIVE_RADIUS) {
                expected.addAll(generateChunk(42uL, params, i, j).spawners)
            }
        }
        return expected
    }

    private fun assertStreamingWindow(fixture: OverworldFixture) {
        val sim = fixture.sim
        // The enemies are exactly those of the spawners in the 5 x 5 chunks around the player.
        val pcx = chunkOf(floor(sim.player.position.x).toInt())
        val pcy = chunkOf(floor(sim.player.position.y).toInt())
        val expected = expectedSpawnersInWindow(fixture.params, pcx, pcy)
        val found = HashSet<Pair<Int, Int>>()
        for (enemy in sim.enemies) assertTrue(found.add(Pair(enemy.spawnerX, enemy.spawnerY)))
        assertEquals(expected, found)
        assertTrue(requireNotNull(sim.chunks).loaded <= 49)
    }

    private fun moveAcrossChunkBoundary(fixture: OverworldFixture) {
        val sim = fixture.sim
        // The spawn is at the left edge of its chunk: a few steps to the left enter the next chunk and the window moves.
        repeat(90) { sim.tick(-1f, 0f, false) }
        assertEquals(fixture.map.width / 2 / 32 - 1, chunkOf(floor(sim.player.position.x).toInt()))
        assertStreamingWindow(fixture)
    }

    private fun returnToSpawn(fixture: OverworldFixture) {
        fixture.sim.teleport(fixture.map.width / 2 + 0.5f, fixture.map.height / 2 + 0.5f)
        fixture.sim.tick(0f, 0f, false)
        assertStreamingWindow(fixture)
    }

    private fun visitHomeElder(fixture: OverworldFixture) {
        val sim = fixture.sim
        // The home village has people: walk up to its elder and talk (spec 07 and 09).
        sim.teleport(8228.5f, 8234.5f)
        sim.tick(0f, 0f, false)
        assertTrue(sim.story.dynamicNpcs.isNotEmpty())
        val elder = requireNotNull(sim.story.npcInRange())
        assertTrue(elder.name.isNotEmpty())
        assertTrue(elder.dialogue.startsWith("base:dialogue/role/"))
        assertTrue(elder.args.containsKey("place"))
        sim.story.interact()
        assertTrue(sim.story.dialogueActive)
        val spoken = sim.story.dialogueView()
        assertEquals("npc", spoken.speaker)
        assertEquals(elder.name, spoken.args["npc"])
        sim.story.advance() // the elder has a menu (errand, news, goodbye): pick goodbye (the last choice)
        sim.story.choose(sim.story.dialogueView().choices.size - 1)
        assertFalse(sim.story.dialogueActive)
        returnToSpawn(fixture)
    }

    private fun buyHomeVillageWeapon(fixture: OverworldFixture) {
        val sim = fixture.sim
        // The shopkeeper of the home village sells the wares of Verdalis (spec 06): open the shop from the dialogue, buy, equip.
        sim.teleport(8236.5f, 8229.5f)
        sim.tick(0f, 0f, false)
        assertTrue(sim.story.npcInRange() != null)
        sim.story.interact()
        assertTrue(sim.story.dialogueActive)
        sim.story.advance()
        sim.story.choose(0) // "show me your wares"
        assertFalse(sim.story.dialogueActive)
        assertTrue(sim.shop != null)
        assertFalse(sim.buy("base:item/iron_sword")) // no gold yet
        sim.story.gold = 1000
        val attackBefore = sim.derived.atk
        assertTrue(sim.buy("base:item/iron_sword"))
        assertEquals(1000 - sim.buyPrice("base:item/iron_sword"), sim.story.gold)
        assertFalse(sim.buy("base:item/iron_sword")) // one is the limit for a weapon
        assertFalse(sim.buy("base:item/steel_sword")) // not sold in Verdalis
        assertTrue(sim.equip("base:item/iron_sword"))
        assertTrue(sim.derived.atk > attackBefore)
        assertFalse(sim.sell("base:item/iron_sword")) // the last copy of a worn item stays
        sim.closeShop()
        assertTrue(sim.shop == null)
        returnToSpawn(fixture)
    }

    private fun verifyGuildBoard(fixture: OverworldFixture) {
        val sim = fixture.sim
        val params = fixture.params
        // The guild board of a town (spec 07, "Guild"): talk to a clerk, see the offers, accept one and keep it across a save.
        val clerkTown = settlementsIn(42uL, params, 0, 0, 63, 63).first { settlement ->
            settlement.slots.values.any { it.second == "guild_clerk" }
        }
        val clerkTile = clerkTown.slots.entries.first { it.value.second == "guild_clerk" }.key
        sim.teleport(clerkTile.first + 0.5f, clerkTile.second + 1.4f)
        sim.tick(0f, 0f, false)
        assertTrue(requireNotNull(sim.story.npcInRange()).dialogue.contains("guild_clerk"))
        sim.story.interact()
        sim.story.advance()
        sim.story.choose(0) // "show me the board"
        assertFalse(sim.story.dialogueActive)
        val board = requireNotNull(sim.board)
        assertEquals(params.guild.offersPerDay, board.offers.size)
        assertEquals(0, sim.guildRank())
        assertTrue(sim.acceptOffer(0))
        assertFalse(sim.acceptOffer(0)) // already taken
        assertFalse(sim.acceptOffer(3)) // needs a higher rank
        val questId = board.offers[0].id
        assertTrue(questId in sim.story.quests)
        val reloaded = WorldSim(fixture.map, fixture.tileset, 0f, fixture.setup, StreamConfig(params, 42uL))
        reloaded.restore(
            saveFromJson(
                saveToJson(sim.capture(), SaveMeta("test", 1, "base:protagonist/ren", 42uL, "world")),
            ).getOrThrow(),
        ).getOrThrow()
        assertTrue(questId in reloaded.story.quests)
        sim.closeBoard()
        returnToSpawn(fixture)
    }

    private fun findSettlementStone(params: WorldParams, settlement: Settlement): Pair<Float, Float> {
        for (cy in settlement.y / 32..(settlement.y + settlement.h - 1) / 32) {
            findSettlementStoneInRow(params, settlement, cy)?.let { return it }
        }
        return Pair(-1f, -1f)
    }

    private fun findSettlementStoneInRow(params: WorldParams, settlement: Settlement, cy: Int): Pair<Float, Float>? {
        for (cx in settlement.x / 32..(settlement.x + settlement.w - 1) / 32) {
            findSettlementStoneInChunk(params, settlement, cx, cy)?.let { return it }
        }
        return null
    }

    private fun findSettlementStoneInChunk(
        params: WorldParams,
        settlement: Settlement,
        cx: Int,
        cy: Int,
    ): Pair<Float, Float>? {
        for (prop in generateChunk(42uL, params, cx, cy).props) {
            val tx = prop.x256 / 256
            val ty = prop.y256 / 256
            if (prop.art == params.stoneArt &&
                tx >= settlement.x &&
                tx < settlement.x + settlement.w &&
                ty >= settlement.y &&
                ty < settlement.y + settlement.h
            ) {
                return Pair(prop.x256 / 256f, prop.y256 / 256f)
            }
        }
        return null
    }

    private fun verifyThresholdStones(fixture: OverworldFixture) {
        val sim = fixture.sim
        val params = fixture.params
        // Threshold Stones (spec 09): wake the stone of the home village and the one of a town, then travel between them.
        sim.teleport(8230.5f, 8232.7f)
        sim.tick(0f, 0f, false)
        assertTrue(sim.stoneNear() != null)
        assertTrue(sim.useStone())
        val first = requireNotNull(sim.travel)
        assertTrue(first.fresh)
        assertEquals(1, first.stops.size)
        assertEquals(0, first.here)
        assertTrue(first.stops[0].place.isNotEmpty())
        assertFalse(sim.travelTo(0)) // never to the stone in use
        sim.closeTravel()
        assertTrue(sim.useStone()) // the second time the stone is not new
        assertFalse(requireNotNull(sim.travel).fresh)
        sim.closeTravel()

        val town = settlementsIn(42uL, params, 0, 0, 63, 63).first { it.kind == "town" }
        val stone = findSettlementStone(params, town)
        assertTrue(stone.first > 0f)
        sim.teleport(stone.first, stone.second + 0.9f)
        sim.tick(0f, 0f, false)
        assertTrue(sim.useStone())
        val second = requireNotNull(sim.travel)
        assertTrue(second.fresh)
        assertEquals(2, second.stops.size)
        assertEquals(1, second.here)
        assertEquals(town.name, second.stops[1].place)
        assertTrue(sim.travelTo(0))
        assertTrue(sim.travel == null)
        assertTrue(abs(sim.player.position.x - 8230.5f) < 1f)
        assertTrue(abs(sim.player.position.y - 8232.75f) < 1f)
        assertEquals(2, sim.stones.size)
        val saved = saveFromJson(
            saveToJson(sim.capture(), SaveMeta("test", 1, "base:protagonist/ren", 42uL, "world")),
        ).getOrThrow()
        assertEquals(sim.stones.toList(), saved.stones)
        returnToSpawn(fixture)
    }

    private fun setWorldTimeOfDay(sim: WorldSim, dayTicks: Long, todPm: Int) {
        val state = sim.capture()
        sim.restore(state.copy(worldTicks = (state.worldTicks / dayTicks) * dayTicks + dayTicks * todPm / 1000)).getOrThrow()
    }

    private fun verifyHomeVillageRoutines(fixture: OverworldFixture) {
        val sim = fixture.sim
        // Routines (spec 08): the shopkeeper of the home village is at the counter by day and indoors at night.
        sim.teleport(8236.5f, 8229.5f)
        sim.tick(0f, 0f, false)
        val dayTicks = fixture.params.time.dayTicks.toLong()
        setWorldTimeOfDay(sim, dayTicks, 500)
        assertTrue(sim.story.npcInRange() != null)
        setWorldTimeOfDay(sim, dayTicks, 100)
        assertTrue(sim.story.npcInRange() == null)
        setWorldTimeOfDay(sim, dayTicks, 500)
        assertTrue(sim.story.npcInRange() != null)
        returnToSpawn(fixture)
    }

    private fun assertWorldSaveRoundTrip(fixture: OverworldFixture) {
        val sim = fixture.sim
        // Saving and loading into a fresh world of the same seed gives the same enemies.
        val state = sim.capture()
        assertEquals(sim.enemies.size, state.enemies.size)
        val json = saveToJson(state, SaveMeta("test", 1, "base:protagonist/ren", 42uL, "world"))
        val reread = saveFromJson(json).getOrThrow()
        val fresh = WorldSim(fixture.map, fixture.tileset, 0f, fixture.setup, StreamConfig(fixture.params, 42uL))
        fresh.restore(reread).getOrThrow()
        assertEquals(sim.enemies.size, fresh.enemies.size)
        assertEquals(sim.player.position.x, fresh.player.position.x)
        assertEquals(sim.worldTicks, fresh.worldTicks)
        assertEquals("base:item/iron_sword", fresh.equippedWeapon)
        assertEquals(sim.derived.atk, fresh.derived.atk)
        assertEquals(sim.explored.toList(), fresh.explored.toList())
    }
}
