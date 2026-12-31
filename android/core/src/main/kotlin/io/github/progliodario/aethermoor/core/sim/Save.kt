package io.github.progliodario.aethermoor.core.sim

import io.github.progliodario.aethermoor.core.vector.f
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

// Save files. Spec: docs/spec/12-save-format.md. Schema: schemas/save.schema.json.
// Keep this file in step with desktop/src/sim/save.cpp.

const val SAVE_VERSION = 1

/** A spawner whose enemy was killed, with the world tick of the death. */
class ClearedSpawner(val x: Int, val y: Int, val died: Long)

class SaveEnemy(
    val x: Float,
    val y: Float,
    val hp: Long,
    val state: EnemyState,
    val stateTick: Int,
    /** Streamed worlds only: the spawner tile of the enemy. */
    val spawner: Pair<Int, Int>? = null,
)

/** Everything that changes while playing. */
data class SaveState(
    val x: Float,
    val y: Float,
    val facingX: Float,
    val facingY: Float,
    val facingLeft: Boolean,
    val moving: Boolean,
    val clipTick: Int,
    val hp: Long,
    val level: Long,
    val xp: Long,
    val deaths: Int,
    val kills: Int,
    val iframes: Int,
    val cooldown: Int,
    val phase: AttackPhase,
    val phaseTick: Int,
    val hitSet: List<Boolean>,
    val combatState: ULong,
    val combatInc: ULong,
    val lootState: ULong,
    val lootInc: ULong,
    val enemies: List<SaveEnemy>,
    /** Streamed worlds only: the spawners whose enemy was killed. */
    val cleared: List<ClearedSpawner> = emptyList(),
    /** -1: not in the save (a new game starts at the world's start tick). */
    val worldTicks: Long = -1,
    /** Streamed worlds only: explored world map cells. */
    val explored: List<Pair<Int, Int>> = emptyList(),
    /** Streamed worlds only: tiles of the Threshold Stones that were used, in order. */
    val stones: List<Pair<Int, Int>> = emptyList(),
    /** The bestiary (spec 11): creature id -> kills. */
    val bestiary: Map<String, Int> = emptyMap(),
    /** The counters of spec 11: gathered, crafted, parried. */
    val counters: Map<String, Int> = emptyMap(),
    /** The talents learned (spec 11): talent id -> rank. */
    val talents: Map<String, Int> = emptyMap(),
    /** The sown plots (spec 06, "Farming"), in order. */
    val plots: List<PlotSave> = emptyList(),
    /** What the chests hold (spec 06, "Chests"). */
    val chest: Map<String, Long> = emptyMap(),
    /** The runes engraved on the weapons (spec 06, "Runes"): weapon item -> rune item. */
    val runes: Map<String, String> = emptyMap(),
    /** The rolled affixes of the pieces found (spec 06, "Rolled affixes"): item -> percent. */
    val rolls: Map<String, Long> = emptyMap(),
    /** The furniture of the home (spec 06, "Furniture"), in order of the spots. */
    val furniture: List<FurnitureSave> = emptyList(),
    /** The tag worn (spec 11, "Tags"); empty: none. */
    val tag: String = "",
    /** The companion (spec 10): x, y and cooldown; null: no companion in the save. */
    val companion: Triple<Float, Float, Int>? = null,
    /** The companion was told to stay, and the creatures it has killed (spec 10). */
    val companionStay: Boolean = false,
    val companionBond: Int = 0,
    /** The party (spec 10, "The party"): the companion that follows and the party, when not the ones of the start; the bonds that wait. */
    val companionId: String = "",
    val party: List<String> = emptyList(),
    val bonds: Map<String, Int> = emptyMap(),
    /** The rules of the game (spec 04); 100 everywhere when the save has none. */
    val rules: Rules = Rules(),
    /** The tamed friend (spec 10): its creature, where it is and its cooldown; null: none. */
    val tamedFriend: FriendSave? = null,
    /** The item ids worn (spec 06); null: not in the save (the starting weapon, no armor). */
    val equippedWeapon: String? = null,
    val equippedArmor: String = "",
    /** The accessory worn (spec 06); empty: none, and then not written. */
    val equippedAccessory: String = "",
    val inventory: Map<String, Long>,
    val story: StoryState,
)

class SaveMeta(
    val gameVersion: String,
    val dataFormatVersion: Int,
    val protagonist: String,
    val seed: ULong,
    /** "world" (generated from the seed) or "demo" (the hand-made map). */
    val map: String = "",
)

/** The seed and map name of a save, read without building a world (to rebuild the same world first). */
/** [weapon]: the weapon in hand, for the heirloom of a reincarnation (spec 11). */
class SavePeek(val seed: ULong, val map: String, val level: Int = 1, val gold: Long = 0, val weapon: String = "")

/** A sown plot (spec 06, "Farming"): where (hundredths of a tile), the seed and the tick it is ripe. */
class PlotSave(val x: Int, val y: Int, val seed: String, val ripe: Long)

/** A piece of furniture on the spot at (x100, y100). */
class FurnitureSave(val x: Int, val y: Int, val item: String)

/** What a save keeps of the tamed friend (spec 10, "The tamed friend"). */
class FriendSave(val enemy: String, val x: Float, val y: Float, val cooldown: Int, val stay: Boolean = false)

fun savePeek(text: String): Result<SavePeek> =
    runCatching {
        val j = Json.parseToJsonElement(text).jsonObject
        val player = j["player"] as? JsonObject
        val story = j["story"] as? JsonObject
        val equipped = j["equipped"] as? JsonObject
        SavePeek(
            parseHex64(j.getValue("seed")),
            (j["map"] as? JsonPrimitive)?.content ?: "",
            (player?.get("level") as? JsonPrimitive)?.int ?: 1,
            (story?.get("gold") as? JsonPrimitive)?.long ?: 0L,
            (equipped?.get("weapon") as? JsonPrimitive)?.takeIf { it.isString }?.content ?: "",
        )
    }

private fun hex64(value: ULong) = "0x" + value.toString(16).padStart(16, '0')

private fun parseHex64(element: JsonElement): ULong = element.jsonPrimitive.content.removePrefix("0x").toULong(16)

private fun phaseName(phase: AttackPhase) = phase.name.lowercase()

private fun parsePhase(name: String): AttackPhase = AttackPhase.valueOf(name.uppercase())

private fun parseEnemyState(name: String): EnemyState =
    EnemyState.values().firstOrNull { it.id == name } ?: throw IllegalArgumentException("unknown enemy state $name")

private fun JsonObjectBuilder.putPlayerState(s: SaveState) {
    put(
        "player",
        buildJsonObject {
            put("x", s.x)
            put("y", s.y)
            put("facing", JsonArray(listOf(JsonPrimitive(s.facingX), JsonPrimitive(s.facingY))))
            put("facing_left", s.facingLeft)
            put("moving", s.moving)
            put("clip_tick", s.clipTick)
            put("hp", s.hp)
            put("level", s.level)
            put("xp", s.xp)
            put("deaths", s.deaths)
            put("kills", s.kills)
            put("iframes", s.iframes)
            put("cooldown", s.cooldown)
            put("phase", phaseName(s.phase))
            put("phase_tick", s.phaseTick)
            put("hit_set", JsonArray(s.hitSet.map { JsonPrimitive(it) }))
        },
    )
}

private fun JsonObjectBuilder.putRandomStates(s: SaveState) {
    put(
        "rng",
        buildJsonObject {
            put(
                "combat",
                buildJsonObject {
                    put("state", hex64(s.combatState))
                    put("inc", hex64(s.combatInc))
                },
            )
            put(
                "loot",
                buildJsonObject {
                    put("state", hex64(s.lootState))
                    put("inc", hex64(s.lootInc))
                },
            )
        },
    )
}

private fun JsonObjectBuilder.putEnemyList(enemies: List<SaveEnemy>) {
    put(
        "enemies",
        JsonArray(
            enemies.map {
                buildJsonObject {
                    put("x", it.x)
                    put("y", it.y)
                    put("hp", it.hp)
                    put("state", it.state.id)
                    put("state_tick", it.stateTick)
                    it.spawner?.let { spawner ->
                        put("spawner", JsonArray(listOf(JsonPrimitive(spawner.first), JsonPrimitive(spawner.second))))
                    }
                }
            },
        ),
    )
}

private fun JsonObjectBuilder.putEquippedItems(s: SaveState) {
    put(
        "equipped",
        buildJsonObject {
            put("weapon", s.equippedWeapon ?: "")
            put("armor", s.equippedArmor)
            if (s.equippedAccessory.isNotEmpty()) put("accessory", s.equippedAccessory)
        },
    )
}

private fun JsonObjectBuilder.putStorageSections(s: SaveState) {
    if (s.chest.isNotEmpty()) {
        put("chest", buildJsonObject { for ((item, qty) in s.chest.toSortedMap()) put(item, qty) })
    }
    if (s.plots.isNotEmpty()) {
        put("plots", JsonArray(s.plots.map { p -> JsonArray(listOf(JsonPrimitive(p.x), JsonPrimitive(p.y), JsonPrimitive(p.seed), JsonPrimitive(p.ripe))) }))
    }
    if (s.rolls.isNotEmpty()) put("rolls", buildJsonObject { for ((item, pct) in s.rolls.toSortedMap()) put(item, pct) })
    if (s.runes.isNotEmpty()) put("runes", buildJsonObject { for ((weapon, rune) in s.runes.toSortedMap()) put(weapon, rune) })
    if (s.tag.isNotEmpty()) put("tag", s.tag)
    if (s.furniture.isNotEmpty()) {
        put("furniture", JsonArray(s.furniture.map { f -> JsonArray(listOf(JsonPrimitive(f.x), JsonPrimitive(f.y), JsonPrimitive(f.item))) }))
    }
}

private fun JsonObjectBuilder.putBestiarySections(s: SaveState) {
    if (s.talents.isNotEmpty()) put("talents", buildJsonObject { for ((id, rank) in s.talents) put(id, rank) })
    if (s.counters.isNotEmpty()) put("counters", buildJsonObject { for ((name, count) in s.counters) put(name, count) })
    if (s.bestiary.isNotEmpty()) put("bestiary", buildJsonObject { for ((id, count) in s.bestiary) put(id, count) })
}

private fun JsonObjectBuilder.putTamedFriend(s: SaveState) {
    s.tamedFriend?.let { friend ->
        put(
            "friend",
            buildJsonObject {
                put("enemy", friend.enemy)
                put("x", friend.x)
                put("y", friend.y)
                put("cooldown", friend.cooldown)
                if (friend.stay) put("stay", true)
            },
        )
    }
}

private fun JsonObjectBuilder.putCompanionState(s: SaveState) {
    s.companion?.let { companion ->
        put(
            "companion",
            buildJsonObject {
                put("x", companion.first)
                put("y", companion.second)
                put("cooldown", companion.third)
                if (s.companionStay) put("stay", true)
                if (s.companionBond > 0) put("bond", s.companionBond)
                if (s.companionId.isNotEmpty()) put("id", s.companionId)
            },
        )
    }
}

private fun JsonObjectBuilder.putPartyAndRules(s: SaveState) {
    if (s.party.isNotEmpty()) put("party", JsonArray(s.party.map { JsonPrimitive(it) })) // spec 10, "The party"
    if (s.bonds.isNotEmpty()) put("bonds", JsonObject(s.bonds.mapValues { JsonPrimitive(it.value) }))
    if (!s.rules.isDefault) put("rules", rulesJson(s.rules)) // spec 04: only values that are not 100
}

private fun JsonObjectBuilder.putWorldProgress(s: SaveState, meta: SaveMeta) {
    if (meta.map == "world") {
        put("explored", JsonArray(s.explored.map { JsonArray(listOf(JsonPrimitive(it.first), JsonPrimitive(it.second))) }))
        put("stones", JsonArray(s.stones.map { JsonArray(listOf(JsonPrimitive(it.first), JsonPrimitive(it.second))) }))
    }
}

private fun JsonObjectBuilder.putStoryState(story: StoryState) {
    put(
        "story",
        buildJsonObject {
            put("flags", buildJsonObject { for ((flag, value) in story.flags) put(flag, value) })
            put("gold", story.gold)
            put("guild_points", story.guildPoints)
            put(
                "quests",
                buildJsonObject {
                    for ((id, quest) in story.quests) {
                        put(
                            id,
                            buildJsonObject {
                                put("stage", quest.stage)
                                put("progress", JsonArray(quest.progress.map { JsonPrimitive(it) }))
                                put("done", quest.done)
                                if (quest.day > 0L) put("day", quest.day) // spec 07, "Timed quests"
                            },
                        )
                    }
                },
            )
            if (story.dialogueActive) {
                put(
                    "dialogue",
                    buildJsonObject {
                        put("id", story.dialogueId)
                        put("node", story.node)
                        if (story.dialogueArgs.isNotEmpty()) {
                            put("args", buildJsonObject { for ((key, value) in story.dialogueArgs) put(key, value) })
                        }
                    },
                )
            } else {
                put("dialogue", JsonNull)
            }
        },
    )
}

/** Writes a save document in the stable field order of spec 12. */
fun saveToJson(s: SaveState, meta: SaveMeta): String =
    buildJsonObject {
        put("save_version", SAVE_VERSION)
        put("game_version", meta.gameVersion)
        put("data_format_version", meta.dataFormatVersion)
        put("protagonist", meta.protagonist)
        put("seed", hex64(meta.seed))
        put("map", meta.map)
        putPlayerState(s)
        putRandomStates(s)
        putEnemyList(s.enemies)
        if (meta.map == "world") {
            put(
                "cleared_spawners",
                JsonArray(s.cleared.map { JsonArray(listOf(JsonPrimitive(it.x), JsonPrimitive(it.y), JsonPrimitive(it.died))) }),
            )
        }
        put("world_ticks", s.worldTicks)
        putEquippedItems(s)
        putStorageSections(s)
        putBestiarySections(s)
        putTamedFriend(s)
        putCompanionState(s)
        putPartyAndRules(s)
        putWorldProgress(s, meta)
        put("inventory", buildJsonObject { for ((item, quantity) in s.inventory) put(item, quantity) })
        putStoryState(s.story)
    }.toString() + "\n"

private data class WorldSaveFields(
    val cleared: List<ClearedSpawner>,
    val worldTicks: Long,
    val explored: List<Pair<Int, Int>>,
    val stones: List<Pair<Int, Int>>,
)

private data class EquipmentSaveFields(
    val weapon: String?,
    val armor: String,
    val accessory: String,
)

private data class CompanionSaveFields(
    val companion: Triple<Float, Float, Int>?,
    val stay: Boolean,
    val bond: Int,
    val id: String,
    val friend: FriendSave?,
)

private data class ItemSaveFields(
    val talents: Map<String, Int>,
    val chest: Map<String, Long>,
    val plots: List<PlotSave>,
    val tag: String,
    val runes: Map<String, String>,
    val rolls: Map<String, Long>,
    val furniture: List<FurnitureSave>,
)

private data class SocialSaveFields(
    val counters: Map<String, Int>,
    val party: List<String>,
    val bonds: Map<String, Int>,
    val rules: Rules,
    val bestiary: Map<String, Int>,
    val inventory: Map<String, Long>,
)

private fun parseStoryState(element: JsonElement): StoryState {
    if (element is JsonNull) return StoryState(emptyMap(), 0, emptyMap(), false, "", "")
    val story = element.jsonObject
    val dialogue = story.getValue("dialogue")
    val active = dialogue !is JsonNull
    val dialogueObject = if (dialogue is JsonNull) null else dialogue.jsonObject
    return StoryState(
        flags = story.getValue("flags").jsonObject.mapValues { it.value.jsonPrimitive.boolean },
        gold = story.getValue("gold").jsonPrimitive.long,
        guildPoints = story["guild_points"]?.jsonPrimitive?.long ?: 0L,
        quests = story.getValue("quests").jsonObject.mapValues { (_, value) ->
            val quest = value.jsonObject
            QuestProgress(
                quest.getValue("stage").jsonPrimitive.content,
                LongArray(quest.getValue("progress").jsonArray.size) { quest.getValue("progress").jsonArray[it].jsonPrimitive.long },
                quest.getValue("done").jsonPrimitive.boolean,
                quest["day"]?.jsonPrimitive?.long ?: 0L,
            )
        },
        dialogueActive = active,
        dialogueId = dialogueObject?.getValue("id")?.jsonPrimitive?.content ?: "",
        node = dialogueObject?.getValue("node")?.jsonPrimitive?.content ?: "",
        dialogueArgs = dialogueObject?.get("args")?.let { args ->
            (args as? JsonObject)?.mapValues { it.value.jsonPrimitive.content }
        } ?: emptyMap(),
    )
}

private fun parseEnemy(element: JsonElement): SaveEnemy {
    val enemy = element.jsonObject
    return SaveEnemy(
        enemy.getValue("x").f(),
        enemy.getValue("y").f(),
        enemy.getValue("hp").jsonPrimitive.long,
        parseEnemyState(enemy.getValue("state").jsonPrimitive.content),
        enemy.getValue("state_tick").jsonPrimitive.int,
        enemy["spawner"]?.jsonArray?.let { Pair(it[0].jsonPrimitive.int, it[1].jsonPrimitive.int) },
    )
}

private fun parseEnemies(document: JsonObject): List<SaveEnemy> =
    document.getValue("enemies").jsonArray.map(::parseEnemy)

private fun parseWorldSaveFields(document: JsonObject): WorldSaveFields =
    WorldSaveFields(
        cleared = (document["cleared_spawners"] as? JsonArray)?.map { element ->
            val item = element.jsonArray
            ClearedSpawner(item[0].jsonPrimitive.int, item[1].jsonPrimitive.int, if (item.size > 2) item[2].jsonPrimitive.long else 0L)
        } ?: emptyList(),
        worldTicks = document["world_ticks"]?.jsonPrimitive?.long ?: -1L,
        explored = (document["explored"] as? JsonArray)?.map { Pair(it.jsonArray[0].jsonPrimitive.int, it.jsonArray[1].jsonPrimitive.int) }
            ?: emptyList(),
        stones = (document["stones"] as? JsonArray)?.map { Pair(it.jsonArray[0].jsonPrimitive.int, it.jsonArray[1].jsonPrimitive.int) }
            ?: emptyList(),
    )

private fun parseEquipmentSaveFields(document: JsonObject): EquipmentSaveFields {
    val equipped = document["equipped"] as? JsonObject
    return EquipmentSaveFields(
        weapon = equipped?.let { (it["weapon"] as? JsonPrimitive)?.content ?: "" },
        armor = equipped?.let { (it["armor"] as? JsonPrimitive)?.content } ?: "",
        accessory = equipped?.let { (it["accessory"] as? JsonPrimitive)?.content } ?: "",
    )
}

private fun parseCompanionSaveFields(document: JsonObject): CompanionSaveFields {
    val companion = document["companion"] as? JsonObject
    val friend = document["friend"] as? JsonObject
    return CompanionSaveFields(
        companion = companion?.let {
            Triple(it.getValue("x").jsonPrimitive.float, it.getValue("y").jsonPrimitive.float, it.getValue("cooldown").jsonPrimitive.int)
        },
        stay = companion?.get("stay")?.let { (it as? JsonPrimitive)?.content == "true" } ?: false,
        bond = companion?.get("bond")?.let { (it as? JsonPrimitive)?.content?.toIntOrNull() } ?: 0,
        id = companion?.get("id")?.let { (it as? JsonPrimitive)?.content } ?: "",
        friend = friend?.let {
            FriendSave(
                it.getValue("enemy").jsonPrimitive.content,
                it.getValue("x").jsonPrimitive.float,
                it.getValue("y").jsonPrimitive.float,
                it.getValue("cooldown").jsonPrimitive.int,
                (it["stay"] as? JsonPrimitive)?.content == "true",
            )
        },
    )
}

private fun JsonObject.intMap(key: String): Map<String, Int> =
    (this[key] as? JsonObject)?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap()

private fun JsonObject.longMap(key: String): Map<String, Long> =
    (this[key] as? JsonObject)?.mapValues { it.value.jsonPrimitive.long } ?: emptyMap()

private fun JsonObject.stringMap(key: String): Map<String, String> =
    (this[key] as? JsonObject)?.mapValues { it.value.jsonPrimitive.content } ?: emptyMap()

private fun parseItemSaveFields(document: JsonObject): ItemSaveFields =
    ItemSaveFields(
        talents = document.intMap("talents"),
        chest = document.longMap("chest"),
        plots = (document["plots"] as? JsonArray)?.map {
            val item = it.jsonArray
            PlotSave(item[0].jsonPrimitive.int, item[1].jsonPrimitive.int, item[2].jsonPrimitive.content, item[3].jsonPrimitive.long)
        } ?: emptyList(),
        tag = (document["tag"] as? JsonPrimitive)?.content ?: "",
        runes = document.stringMap("runes"),
        rolls = document.longMap("rolls"),
        furniture = (document["furniture"] as? JsonArray)?.map {
            val item = it.jsonArray
            FurnitureSave(item[0].jsonPrimitive.int, item[1].jsonPrimitive.int, item[2].jsonPrimitive.content)
        } ?: emptyList(),
    )

private fun parseSocialSaveFields(document: JsonObject): SocialSaveFields =
    SocialSaveFields(
        counters = document.intMap("counters"),
        party = (document["party"] as? JsonArray)?.map { it.jsonPrimitive.content } ?: emptyList(),
        bonds = document.intMap("bonds"),
        rules = parseRules(document["rules"] as? JsonObject),
        bestiary = document.intMap("bestiary"),
        inventory = document.getValue("inventory").jsonObject.mapValues { it.value.jsonPrimitive.long },
    )

/** Parses a save document; the failure carries the reason (invalid JSON, missing field, newer save_version). */
fun saveFromJson(text: String): Result<SaveState> =
    runCatching {
        val document = Json.parseToJsonElement(text).jsonObject
        require(document.getValue("save_version").jsonPrimitive.int <= SAVE_VERSION) {
            "this save was written by a newer version of the game"
        }
        val player = document.getValue("player").jsonObject
        val rng = document.getValue("rng").jsonObject
        val combat = rng.getValue("combat").jsonObject
        val loot = rng.getValue("loot").jsonObject
        val world = parseWorldSaveFields(document)
        val equipment = parseEquipmentSaveFields(document)
        val companion = parseCompanionSaveFields(document)
        val items = parseItemSaveFields(document)
        val social = parseSocialSaveFields(document)
        SaveState(
            x = player.getValue("x").f(),
            y = player.getValue("y").f(),
            facingX = player.getValue("facing").jsonArray[0].f(),
            facingY = player.getValue("facing").jsonArray[1].f(),
            facingLeft = player.getValue("facing_left").jsonPrimitive.boolean,
            moving = player.getValue("moving").jsonPrimitive.boolean,
            clipTick = player.getValue("clip_tick").jsonPrimitive.int,
            hp = player.getValue("hp").jsonPrimitive.long,
            level = player.getValue("level").jsonPrimitive.long,
            xp = player.getValue("xp").jsonPrimitive.long,
            deaths = player.getValue("deaths").jsonPrimitive.int,
            kills = player.getValue("kills").jsonPrimitive.int,
            iframes = player.getValue("iframes").jsonPrimitive.int,
            cooldown = player.getValue("cooldown").jsonPrimitive.int,
            phase = parsePhase(player.getValue("phase").jsonPrimitive.content),
            phaseTick = player.getValue("phase_tick").jsonPrimitive.int,
            hitSet = player.getValue("hit_set").jsonArray.map { it.jsonPrimitive.boolean },
            combatState = parseHex64(combat.getValue("state")),
            combatInc = parseHex64(combat.getValue("inc")),
            lootState = parseHex64(loot.getValue("state")),
            lootInc = parseHex64(loot.getValue("inc")),
            enemies = parseEnemies(document),
            cleared = world.cleared,
            worldTicks = world.worldTicks,
            equippedWeapon = equipment.weapon,
            equippedArmor = equipment.armor,
            equippedAccessory = equipment.accessory,
            explored = world.explored,
            companion = companion.companion,
            talents = items.talents,
            chest = items.chest,
            plots = items.plots,
            tag = items.tag,
            runes = items.runes,
            rolls = items.rolls,
            furniture = items.furniture,
            companionStay = companion.stay,
            companionBond = companion.bond,
            companionId = companion.id,
            counters = social.counters,
            party = social.party,
            bonds = social.bonds,
            rules = social.rules,
            tamedFriend = companion.friend,
            bestiary = social.bestiary,
            stones = world.stones,
            inventory = social.inventory,
            story = parseStoryState(document.getValue("story")),
        )
    }

/** The rules of the game of a save or a scenario (spec 04): 100 for what is not given, every value kept within the bounds. */
fun parseRules(j: JsonObject?): Rules =
    if (j == null) Rules() else Rules(Rule.entries.map { (j[it.key] as? JsonPrimitive)?.content?.toIntOrNull() ?: 100 }).clamped()

/** The rules of the game as the save writes them: only those that are not 100. */
fun rulesJson(r: Rules): JsonObject = JsonObject(Rule.entries.filter { r[it] != 100 }.associate { it.key to JsonPrimitive(r[it]) })
