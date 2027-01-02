package io.github.progliodario.aethermoor.core

import io.github.progliodario.aethermoor.core.sim.ArmorStats
import io.github.progliodario.aethermoor.core.sim.BehaviorDef
import io.github.progliodario.aethermoor.core.sim.CombatSetup
import io.github.progliodario.aethermoor.core.sim.CompanionDef
import io.github.progliodario.aethermoor.core.sim.DodgeDef
import io.github.progliodario.aethermoor.core.sim.DropDef
import io.github.progliodario.aethermoor.core.sim.EnemyDef
import io.github.progliodario.aethermoor.core.sim.EnemySpawn
import io.github.progliodario.aethermoor.core.sim.FarmCrop
import io.github.progliodario.aethermoor.core.sim.FarmingDef
import io.github.progliodario.aethermoor.core.sim.GatherDrop
import io.github.progliodario.aethermoor.core.sim.GatherNode
import io.github.progliodario.aethermoor.core.sim.GiftDef
import io.github.progliodario.aethermoor.core.sim.ItemDef
import io.github.progliodario.aethermoor.core.sim.ItemEffect
import io.github.progliodario.aethermoor.core.sim.PlayerSetup
import io.github.progliodario.aethermoor.core.sim.Prop
import io.github.progliodario.aethermoor.core.sim.RecipeDef
import io.github.progliodario.aethermoor.core.sim.ShopDef
import io.github.progliodario.aethermoor.core.sim.SkillDef
import io.github.progliodario.aethermoor.core.sim.StorySetup
import io.github.progliodario.aethermoor.core.sim.StrikeDef
import io.github.progliodario.aethermoor.core.sim.TalentDef
import io.github.progliodario.aethermoor.core.sim.TileDef
import io.github.progliodario.aethermoor.core.sim.TileMap
import io.github.progliodario.aethermoor.core.sim.Tileset
import io.github.progliodario.aethermoor.core.sim.TitleDef
import io.github.progliodario.aethermoor.core.sim.WeaponStats
import io.github.progliodario.aethermoor.core.sim.WorldSim
import io.github.progliodario.aethermoor.core.sim.accessoryOf
import io.github.progliodario.aethermoor.core.sim.furnitureOf
import io.github.progliodario.aethermoor.core.sim.homeRoomsOf
import io.github.progliodario.aethermoor.core.sim.parseDefense
import io.github.progliodario.aethermoor.core.sim.parseRules
import io.github.progliodario.aethermoor.core.sim.parseStorySetup
import io.github.progliodario.aethermoor.core.sim.runeOf
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import kotlin.math.abs

// Shared helpers of the scenario-based conformance tests (suites combat, story and save).

internal class ScenarioWorld(val map: TileMap, val tileset: Tileset, val combat: CombatSetup, val startGold: Long = 0L)

internal fun JsonElement.num(): Float = jsonPrimitive.double.toFloat()

private fun JsonObject.long(key: String) = getValue(key).jsonPrimitive.long

private fun primary(s: JsonObject) =
    Primary(s.long("str"), s.long("vit"), s.long("dex"), s.long("agi"), s.long("int"), s.long("wis"), s.long("luk"))

private fun enemyDef(d: JsonObject): EnemyDef {
    val b = d.getValue("behavior").jsonObject
    return EnemyDef(
        id = (d["id"] as? JsonPrimitive)?.content ?: "",
        hp = d.long("hp"), atk = d.long("atk"), def = d.long("def"), level = d.long("level"), xp = d.long("xp"),
        radiusX100 = d.getValue("radius_x100").jsonPrimitive.int, speedX100 = d.getValue("speed_x100").jsonPrimitive.int,
        element = d["element"]?.jsonPrimitive?.content ?: "none",
        staggerPct = d["stagger_pct"]?.jsonPrimitive?.long ?: 40L,
        sound = d["sound"]?.jsonPrimitive?.content ?: "",
        seasonBonus = d["season_bonus"]?.jsonObject?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap(),
        weaknessesPm = d["weaknesses_pm"]?.jsonObject?.mapValues { it.value.jsonPrimitive.long } ?: emptyMap(),
        drops = d.getValue("drops").jsonArray.map {
            val o = it.jsonObject
            DropDef(o.getValue("item").jsonPrimitive.content, o.long("qty_min"), o.long("qty_max"), o.long("weight_pm"), o["pick"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList())
        },
        behavior = BehaviorDef(
            b.getValue("aggro_x100").jsonPrimitive.int,
            b.getValue("leash_x100").jsonPrimitive.int,
            b.getValue("attack_range_x100").jsonPrimitive.int,
            b.getValue("hit_range_x100").jsonPrimitive.int,
            b.getValue("windup_ticks").jsonPrimitive.int,
            b.getValue("recovery_ticks").jsonPrimitive.int,
        ),
    )
}

private fun JsonObject?.intOrDefault(key: String, fallback: Int): Int =
    this?.get(key)?.jsonPrimitive?.int ?: fallback

private fun JsonObject?.longOrDefault(key: String, fallback: Long): Long =
    this?.get(key)?.jsonPrimitive?.long ?: fallback

private fun JsonObject?.textOrDefault(key: String, fallback: String): String =
    this?.get(key)?.jsonPrimitive?.content ?: fallback

private fun scenarioLongMap(source: JsonObject?): Map<String, Long> =
    source?.mapValues { it.value.jsonPrimitive.long } ?: emptyMap()

private fun scenarioStringList(source: JsonArray?): List<String> =
    source?.map { it.jsonPrimitive.content } ?: emptyList()

private data class ScenarioMapData(val map: TileMap, val tileset: Tileset)

/** The world described by a scenario input (see tools/conformance_m3.py). */
internal fun scenarioFromJson(input: JsonObject): ScenarioWorld {
    val player = input.getValue("player").jsonObject
    val world = scenarioMapFromJson(input, player)
    val combat = scenarioCombatFromJson(input, player)
    return ScenarioWorld(world.map, world.tileset, combat, input.longOrDefault("start_gold", 0L))
}

private fun scenarioMapFromJson(input: JsonObject, player: JsonObject): ScenarioMapData {
    val rows = input.getValue("grid").jsonArray.map { it.jsonPrimitive.content }
    val width = rows[0].length
    val ground = IntArray(rows.size * width) { if (rows[it / width][it % width] == '#') 5 else 1 }
    val start = player.getValue("start").jsonArray
    val gatherProps = input["gather_props"]?.jsonArray?.map { element ->
        val prop = element.jsonObject
        Prop(
            prop.getValue("art").jsonPrimitive.content,
            prop.getValue("x").num(),
            prop.getValue("y").num(),
            prop.getValue("radius").num(),
        )
    } ?: emptyList()
    val map = TileMap(width, rows.size, "", ground, start[0].num(), start[1].num(), gatherProps)
    val tileset = Tileset("", mapOf(1 to TileDef("floor", false), 5 to TileDef("wall", true)))
    return ScenarioMapData(map, tileset)
}

private fun scenarioPlayerSetup(player: JsonObject): PlayerSetup = PlayerSetup(
    primary(player.getValue("base_stats").jsonObject),
    primary(player.getValue("growth_pm").jsonObject),
    player.long("weapon_atk"),
    player.long("weapon_matk"),
)

private fun scenarioSkill(source: JsonObject): SkillDef = SkillDef(
    source.getValue("startup").jsonPrimitive.int,
    source.getValue("active").jsonPrimitive.int,
    source.getValue("recovery").jsonPrimitive.int,
    source.getValue("cooldown").jsonPrimitive.int,
    source.long("power_pct"),
    source.getValue("radius_x100").jsonPrimitive.int,
    source.getValue("angle_deg").jsonPrimitive.int,
    source["kind"]?.jsonPrimitive?.content == "magical",
    source["element"]?.jsonPrimitive?.content ?: "none",
)

private fun scenarioTitle(source: JsonObject): TitleDef = TitleDef(
    source.getValue("id").jsonPrimitive.content,
    source.getValue("name").jsonPrimitive.content,
    source.getValue("kind").jsonPrimitive.content,
    source.long("count"),
    source.textOrDefault("enemy", ""),
    source.longOrDefault("atk_pct", 0L),
    source.longOrDefault("gather_bonus", 0L),
    source.longOrDefault("craft_bonus", 0L),
    source.longOrDefault("parry_bonus", 0L),
    source.longOrDefault("xp_pct", 0L),
    finePm = source.longOrDefault("fine_pm", 0L),
)

private fun scenarioTitles(source: JsonArray?): List<TitleDef> =
    source?.map { scenarioTitle(it.jsonObject) } ?: emptyList()

private fun scenarioGift(source: JsonObject?): GiftDef = source?.let {
    GiftDef(
        mpRegenPct = it.intOrDefault("mp_regen_pct", 100),
        aggroPct = it.intOrDefault("aggro_pct", 100),
        healPct = it.intOrDefault("heal_pct", 100),
        dodgeCooldownPct = it.intOrDefault("dodge_cooldown_pct", 100),
        deathSaveTicks = it.intOrDefault("death_save_ticks", 0),
        companionAtkPct = it.intOrDefault("companion_atk_pct", 100),
        bondGain = it.intOrDefault("bond_gain", 1),
        tameHpPct = it.intOrDefault("tame_hp_pct", 0),
        tameRangeX100 = it.intOrDefault("tame_range_x100", 0),
        tameBond = it.intOrDefault("tame_bond", 0),
        pocketKeepPm = it.intOrDefault("pocket_keep_pm", 0),
        friendAtkPct = it.intOrDefault("friend_atk_pct", 0),
    )
} ?: GiftDef()

private fun scenarioStrike(source: JsonObject?): StrikeDef = source?.let {
    StrikeDef(
        enabled = true,
        mp = it.long("mp"),
        skill = scenarioSkill(it),
    )
} ?: StrikeDef()

private fun scenarioDodge(source: JsonObject?): DodgeDef = source?.let {
    DodgeDef(
        enabled = true,
        ticks = it.getValue("ticks").jsonPrimitive.int,
        speedMultX100 = it.getValue("speed_mult_x100").jsonPrimitive.int,
        iframes = it.getValue("iframes").jsonPrimitive.int,
        cooldown = it.getValue("cooldown").jsonPrimitive.int,
    )
} ?: DodgeDef()

private fun scenarioEnemySpawns(source: JsonArray): List<EnemySpawn> =
    source.map { element ->
        val enemy = element.jsonObject
        val position = enemy.getValue("pos").jsonArray
        EnemySpawn(enemyDef(enemy.getValue("def").jsonObject), position[0].num(), position[1].num())
    }

private fun scenarioTalent(source: JsonObject): TalentDef = TalentDef(
    source.getValue("id").jsonPrimitive.content,
    source.getValue("name").jsonPrimitive.content,
    source.getValue("stat").jsonPrimitive.content,
    source.long("pct_per_rank"),
    source.getValue("max_rank").jsonPrimitive.int,
    source["requires"]?.jsonObject?.getValue("talent")?.jsonPrimitive?.content ?: "",
    source["requires"]?.jsonObject?.getValue("rank")?.jsonPrimitive?.int ?: 0,
    hasActive = source["active"] != null,
    activeMp = source["active"]?.jsonObject?.get("mp")?.jsonPrimitive?.long ?: 0L,
    activeCooldown = source["active"]?.jsonObject?.get("cooldown_ticks")?.jsonPrimitive?.int ?: 0,
    activeRadiusX100 = source["active"]?.jsonObject?.get("radius_x100")?.jsonPrimitive?.int ?: 0,
)

private fun scenarioTalents(source: JsonArray?): List<TalentDef> =
    source?.map { scenarioTalent(it.jsonObject) } ?: emptyList()

private fun scenarioRecipe(source: JsonObject): RecipeDef = RecipeDef(
    source.getValue("id").jsonPrimitive.content,
    source.getValue("output").jsonObject.getValue("item").jsonPrimitive.content,
    source.getValue("output").jsonObject.long("qty"),
    source.getValue("inputs").jsonArray.map { input ->
        Pair(input.jsonObject.getValue("item").jsonPrimitive.content, input.jsonObject.long("qty"))
    },
    source["station"]?.jsonPrimitive?.content ?: "",
    finePm = source.longOrDefault("fine_pm", 0L),
    fineItem = source.textOrDefault("fine_item", ""),
    requiresFlag = source.textOrDefault("requires_flag", ""),
)

private fun scenarioRecipes(source: JsonArray?): List<RecipeDef> =
    source?.map { scenarioRecipe(it.jsonObject) } ?: emptyList()

private fun scenarioFarming(source: JsonObject?): FarmingDef? = source?.let {
    FarmingDef(
        it.getValue("plot").jsonPrimitive.content,
        it.getValue("reach_x100").jsonPrimitive.int,
        it.getValue("crops").jsonArray.map { crop ->
            val definition = crop.jsonObject
            FarmCrop(
                definition.getValue("seed").jsonPrimitive.content,
                definition.getValue("crop").jsonPrimitive.content,
                definition.long("qty_min"),
                definition.long("qty_max"),
                definition.long("grow_ticks"),
            )
        },
        it.intOrDefault("rain_grow_cut_pm", 0),
        it["season_grow_pm"]?.jsonObject?.mapValues { value -> value.value.jsonPrimitive.int } ?: emptyMap(),
    )
}

private fun scenarioGatherDrop(source: JsonObject): GatherDrop = GatherDrop(
    source.getValue("item").jsonPrimitive.content,
    source.long("qty_min"),
    source.long("qty_max"),
    source.long("weight_pm"),
)

private fun scenarioGatherNode(source: JsonObject): GatherNode = GatherNode(
    source.getValue("sound").jsonPrimitive.content,
    source.getValue("cooldown_ticks").jsonPrimitive.int,
    source.getValue("reach_x100").jsonPrimitive.int,
    source.getValue("drops").jsonArray.map { scenarioGatherDrop(it.jsonObject) },
    source["season_bonus"]?.jsonObject?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap(),
)

private fun scenarioGatherNodes(source: JsonArray?): Map<String, GatherNode> =
    source?.associate { element ->
        val node = element.jsonObject
        node.getValue("prop").jsonPrimitive.content to scenarioGatherNode(node)
    } ?: emptyMap()

private fun scenarioItemEffect(source: JsonObject): ItemEffect = ItemEffect(
    source.getValue("effect").jsonPrimitive.content,
    source.longOrDefault("amount", 0L),
    source.intOrDefault("ticks", 0),
)

private fun scenarioItemEffects(source: JsonArray?): List<ItemEffect> =
    source?.map { scenarioItemEffect(it.jsonObject) } ?: emptyList()

private fun scenarioWeapon(source: JsonObject?): WeaponStats? = source?.let {
    WeaponStats(it.long("atk"), it.long("matk"), it.textOrDefault("element", "none"))
}

private fun scenarioArmor(source: JsonObject?): ArmorStats? = source?.let {
    ArmorStats(it.long("def"), it.long("mdef"))
}

private fun scenarioAccessory(source: JsonObject?): Any? = source?.let { accessoryOf(it) }

private fun scenarioRune(source: JsonObject?): Any? = source?.let { runeOf(it) }

private fun scenarioFurniture(source: JsonObject?): Any? = source?.let { furnitureOf(it) }

private fun scenarioAffixRoll(source: JsonObject?): Pair<Int, Int>? = source?.let {
    Pair(it.getValue("min_pct").jsonPrimitive.int, it.getValue("max_pct").jsonPrimitive.int)
}

private fun scenarioStation(source: JsonObject?): String = source.textOrDefault("station", "")

private fun scenarioItem(source: JsonObject): ItemDef = ItemDef(
    effects = scenarioItemEffects(source["effects"]?.jsonArray),
    kind = source.textOrDefault("kind", ""),
    price = source.longOrDefault("price", 0L),
    stackMax = source.intOrDefault("stack_max", 0),
    weapon = scenarioWeapon(source["weapon"]?.jsonObject),
    armor = scenarioArmor(source["armor"]?.jsonObject),
    accessory = scenarioAccessory(source["accessory"]?.jsonObject),
    rune = scenarioRune(source["rune"]?.jsonObject),
    affix = scenarioAccessory(source["affix"]?.jsonObject),
    affixRoll = scenarioAffixRoll(source["affix_roll"]?.jsonObject),
    furniture = scenarioFurniture(source["furniture"]?.jsonObject),
    temperStation = scenarioStation(source["temper"]?.jsonObject),
    reforgeStation = scenarioStation(source["reforge"]?.jsonObject),
    affixFamily = source.textOrDefault("affix_family", ""),
)

private fun scenarioItems(source: JsonObject?): Map<String, ItemDef> =
    source?.mapValues { scenarioItem(it.value.jsonObject) } ?: emptyMap()

private fun scenarioShop(source: JsonObject?): ShopDef? = source?.let {
    ShopDef(
        it.getValue("price_pm").jsonPrimitive.int,
        it.getValue("stock").jsonArray.map { item -> item.jsonPrimitive.content },
        it.intOrDefault("renown_step_pm", 0),
        it.intOrDefault("renown_max_pm", 0),
        it.intOrDefault("market_swing_pm", 0),
        it["renown_stock"]?.jsonArray?.map { item ->
            Pair(item.jsonObject.getValue("item").jsonPrimitive.content, item.jsonObject.getValue("renown").jsonPrimitive.int)
        } ?: emptyList(),
        glutStepPm = it.intOrDefault("glut_step_pm", 0),
        glutFloorPm = it.intOrDefault("glut_floor_pm", 1000),
    )
}

private fun scenarioFarShops(source: JsonObject?): Map<String, ShopDef> =
    source?.mapValues { (_, far) ->
        ShopDef(
            far.jsonObject.getValue("price_pm").jsonPrimitive.int,
            far.jsonObject.getValue("stock").jsonArray.map { it.jsonPrimitive.content },
        )
    } ?: emptyMap()

private fun scenarioDefense(source: JsonObject?) = source?.let { defense ->
    parseDefense(defense).copy(
        enemies = defense.getValue("enemies").jsonObject.mapValues { enemyDef(it.value.jsonObject) },
    )
}

private fun scenarioStory(source: JsonElement?) = source?.let { parseStorySetup(it) } ?: StorySetup()

private fun scenarioCompanions(source: JsonObject?) =
    source?.mapValues { companionOf(it.value.jsonObject) } ?: emptyMap()

private fun scenarioCombatFromJson(input: JsonObject, player: JsonObject): CombatSetup {
    val weather = input["weather"]?.jsonObject
    val storage = input["storage"]?.jsonObject
    val home = input["home"]?.jsonObject
    val equipped = input["equipped"]?.jsonObject
    return CombatSetup(
        enabled = true,
        player = scenarioPlayerSetup(player),
        skill = scenarioSkill(input.getValue("skill").jsonObject),
        echoPct = input.intOrDefault("echo_pct", 0),
        rules = parseRules(input["rules"] as? JsonObject), // the rules of the game (spec 04)
        rainPm = weather.intOrDefault("rain_pm", 0),
        rainAggroCutPm = weather.intOrDefault("rain_aggro_cut_pm", 0),
        rainSlowPm = weather.intOrDefault("rain_slow_pm", 0),
        lightPm = weather.intOrDefault("light_pm", 1000),
        nightAggroCutPm = weather.intOrDefault("night_aggro_cut_pm", 0),
        season = input.textOrDefault("season", ""),
        seasonStock = scenarioStringList(input["season_stock"]?.jsonArray),
        weatherGoods = parseWeatherGoods(weather?.get("weather_goods")?.jsonObject),
        windPm = weather.intOrDefault("wind_pm", 0),
        windHastePm = weather.intOrDefault("wind_haste_pm", 0),
        fogPm = weather.intOrDefault("fog_pm", 0),
        fogAggroCutPm = weather.intOrDefault("fog_aggro_cut_pm", 0),
        seasonSlowPm = weather.intOrDefault("season_slow_pm", 0),
        seasonAggroCutPm = weather.intOrDefault("season_aggro_cut_pm", 0),
        lightningTicks = weather.intOrDefault("lightning_ticks", 0),
        lightningPct = weather.intOrDefault("lightning_pct", 0),
        lightningRangeX100 = weather.intOrDefault("lightning_range_x100", 0),
        tags = scenarioTitles(input["tags"]?.jsonArray),
        gift = scenarioGift(input["gift"]?.jsonObject),
        strike = scenarioStrike(input["strike"]?.jsonObject),
        dodge = scenarioDodge(input["dodge"]?.jsonObject),
        spawns = scenarioEnemySpawns(input.getValue("enemies").jsonArray),
        xpTable = input.getValue("xp_table").jsonArray.map { it.jsonPrimitive.long },
        seed = input.getValue("seed").jsonPrimitive.content.removePrefix("0x").toULong(16),
        startLevel = player.getValue("level").jsonPrimitive.int,
        story = scenarioStory(input["story"]),
        startInventory = scenarioLongMap(input["inventory"]?.jsonObject),
        companion = input["companion"]?.jsonObject?.let { companionOf(it) },
        companions = scenarioCompanions(input["companions"]?.jsonObject),
        defense = scenarioDefense(input["defense"]?.jsonObject),
        talents = scenarioTalents(input["talents"]?.jsonArray),
        talentPointsPerLevel = input.intOrDefault("talent_points_per_level", 1),
        titles = scenarioTitles(input["titles"]?.jsonArray),
        recipes = scenarioRecipes(input["recipes"]?.jsonArray),
        chestArt = storage.textOrDefault("chest", ""),
        chestReachX100 = storage.intOrDefault("reach_x100", 200),
        homeSpot = home.textOrDefault("spot", ""),
        homeReachX100 = home.intOrDefault("reach_x100", 200),
        homeRooms = home?.let { homeRoomsOf(it) } ?: emptyList(),
        farming = scenarioFarming(input["farming"]?.jsonObject),
        gatherNodes = scenarioGatherNodes(input["gather_nodes"]?.jsonArray),
        items = scenarioItems(input["items"]?.jsonObject),
        startWeapon = equipped.textOrDefault("weapon", ""),
        startArmor = equipped.textOrDefault("armor", ""),
        shop = scenarioShop(input["shop"]?.jsonObject),
        region = input.textOrDefault("region", ""),
        dayTicks = input.intOrDefault("day_ticks", 0),
        farShops = scenarioFarShops(input["far_shops"]?.jsonObject),
    )
}

internal fun newSim(world: ScenarioWorld) =
    WorldSim(world.map, world.tileset, 0f, world.combat).also { it.story.gold = world.startGold }

/** A companion of a scenario (spec 10). */
private fun companionOf(c: JsonObject): CompanionDef = CompanionDef(
    id = c["id"]?.jsonPrimitive?.content ?: "",
    atkBase = c.long("atk_base"),
    atkPerLevel = c.long("atk_per_level"),
    rangeX100 = c.getValue("range_x100").jsonPrimitive.int,
    cooldownTicks = c.getValue("cooldown_ticks").jsonPrimitive.int,
    speedX100 = c.getValue("speed_x100").jsonPrimitive.int,
    followX100 = c.getValue("follow_x100").jsonPrimitive.int,
    careBond = c["care_bond"]?.jsonPrimitive?.int ?: 0,
    careTicks = c["care_ticks"]?.jsonPrimitive?.int ?: 0,
    carePct = c["care_pct"]?.jsonPrimitive?.int ?: 0,
    duoBond = c["duo_bond"]?.jsonPrimitive?.int ?: 0,
    duoPct = c["duo_pct"]?.jsonPrimitive?.int ?: 0,
    duoRangeX100 = c["duo_range_x100"]?.jsonPrimitive?.int ?: 0,
    duoCooldownTicks = c["duo_cooldown_ticks"]?.jsonPrimitive?.int ?: 0,
)

/** Chooses an affix (spec 06, "Choosing an affix"): the `piece` of the command, or the offer of now at its index `offer`. */
private fun chooseAffix(sim: WorldSim, cmd: JsonObject) {
    val offers = sim.affixOffers()
    val index = cmd["offer"]?.jsonPrimitive?.int ?: -1
    val piece = cmd["piece"]?.jsonPrimitive?.content ?: offers.getOrElse(index) { "" }
    sim.chooseAffix(cmd.getValue("item").jsonPrimitive.content, piece)
}

/** Runs the story commands of a script segment, then its ticks. */
internal fun runSegment(sim: WorldSim, segment: JsonObject) {
    val move = segment.getValue("move").jsonArray
    val attack = segment.getValue("attack").jsonPrimitive.boolean
    val dodge = segment["dodge"]?.jsonPrimitive?.boolean ?: false
    val strike = segment["strike"]?.jsonPrimitive?.boolean ?: false
    val parry = segment["parry"]?.jsonPrimitive?.boolean ?: false
    for (command in segment["do"]?.jsonArray ?: JsonArray(emptyList())) {
        val cmd = command.jsonObject
        when (cmd.getValue("cmd").jsonPrimitive.content) {
            "start_quest" -> sim.story.startQuest(cmd.getValue("quest").jsonPrimitive.content)
            "use" -> sim.useItem(cmd.getValue("item").jsonPrimitive.content)
            "choose_affix" -> chooseAffix(sim, cmd)
            "gather" -> sim.gather()
            "talent" -> sim.learnTalent(cmd.getValue("talent").jsonPrimitive.content)
            "companion_stay" -> sim.companionStay()
            "companion_recall" -> sim.companionRecall()
            "companion_switch" -> sim.companionSwitch()
            "ability" -> sim.useAbility(cmd.getValue("kind").jsonPrimitive.content)
            "craft" -> sim.craft(cmd.getValue("recipe").jsonPrimitive.content)
            "equip" -> sim.equip(cmd.getValue("item").jsonPrimitive.content)
            "buy" -> sim.buy(cmd.getValue("item").jsonPrimitive.content)
            "sell" -> sim.sell(cmd.getValue("item").jsonPrimitive.content)
            "open_shop" -> {
                val region = cmd["region"]?.jsonPrimitive?.content ?: ""
                if (region.isEmpty()) sim.openShop() else sim.openShopOf(region, cmd["markup_pct"]?.jsonPrimitive?.long ?: 100L)
            }
            "tame" -> sim.tame()
            "wear_tag" -> sim.wearTag(cmd.getValue("tag").jsonPrimitive.content)
            "tend" -> sim.tend()
            "open_chest" -> sim.openChest()
            "close_chest" -> sim.closeChest()
            "chest_put" -> sim.chestPut(cmd.getValue("item").jsonPrimitive.content)
            "chest_take" -> sim.chestTake(cmd.getValue("item").jsonPrimitive.content)
            "close_shop" -> sim.closeShop()
            "rules" -> sim.setRules(parseRules(cmd.getValue("rules").jsonObject)) // the rules changed in the middle of the game (spec 04)
            "interact" -> sim.story.interact()
            "advance" -> sim.story.advance()
            "choose" -> sim.story.choose(cmd.getValue("index").jsonPrimitive.int)
        }
    }
    repeat(segment.getValue("ticks").jsonPrimitive.int) { sim.tick(move[0].num(), move[1].num(), attack, dodge, strike, parry) }
}

private fun assertNear(wanted: Float, actual: Float, tol: Float, message: String) {
    assertTrue(abs(wanted - actual) <= tol, "$message: expected $wanted, got $actual")
}

internal fun assertCheckpoint(sim: WorldSim, want: JsonObject, tol: Float, at: String) {
    assertCheckpointPlayer(sim, want, tol, at)
    assertCheckpointTalents(sim, want, at)
    assertCheckpointChest(sim, want, at)
    assertCheckpointPlots(sim, want, at)
    assertCheckpointDerived(sim, want, at)
    assertCheckpointTags(sim, want, at)
    assertCheckpointFurniture(sim, want, at)
    assertCheckpointDefense(sim, want, at)
    assertCheckpointParty(sim, want, at)
    assertCheckpointAffixOffers(sim, want, at)
    assertCheckpointRolls(sim, want, at)
    assertCheckpointRunes(sim, want, at)
    assertCheckpointFriend(sim, want, tol, at)
    assertCheckpointCompanion(sim, want, tol, at)
    assertCheckpointBestiary(sim, want, at)
    assertCheckpointEquipped(sim, want, at)
    assertCheckpointInventory(sim, want, at)
    want["story"]?.jsonObject?.let { assertStory(it, sim, at) }
}

private fun assertCheckpointPlayer(sim: WorldSim, want: JsonObject, tol: Float, at: String) {
    val player = want.getValue("player").jsonObject
    assertEquals(player.long("hp"), sim.player.hp, "$at hp")
    assertEquals(player.long("level"), sim.player.level, "$at level")
    assertEquals(player.long("xp"), sim.player.xp, "$at xp")
    assertEquals(player.getValue("deaths").jsonPrimitive.int, sim.player.deaths, "$at deaths")
    assertNear(player.getValue("x").num(), sim.player.position.x, tol, "$at x")
    assertNear(player.getValue("y").num(), sim.player.position.y, tol, "$at y")
    assertEquals(want.getValue("kills").jsonPrimitive.int, sim.player.kills, "$at kills")
    val enemies = want.getValue("enemies").jsonArray
    assertEquals(enemies.size, sim.enemies.size, "$at enemy count")
    for ((i, enemy) in sim.enemies.withIndex()) {
        val expected = enemies[i].jsonObject
        assertEquals(expected.long("hp"), enemy.hp, "$at enemy $i hp")
        assertEquals(expected.getValue("state").jsonPrimitive.content, enemy.state.id, "$at enemy $i state")
        assertNear(expected.getValue("x").num(), enemy.position.x, tol, "$at enemy $i x")
        assertNear(expected.getValue("y").num(), enemy.position.y, tol, "$at enemy $i y")
    }
}

private fun assertCheckpointTalents(sim: WorldSim, want: JsonObject, at: String) {
    want["talents"]?.jsonObject?.let { talents ->
        assertEquals(talents.mapValues { it.value.jsonPrimitive.int }, sim.talents.toMap(), "$at talents")
        assertEquals(want.getValue("talent_points").jsonPrimitive.int, sim.talentPoints(), "$at talent points")
        assertEquals(want.long("max_hp"), sim.derived.maxHp, "$at max hp")
        assertEquals(want.long("max_mp"), sim.derived.maxMp, "$at max mp")
        assertEquals(want.long("matk"), sim.derived.matk, "$at matk")
        assertEquals(want.long("crit_chance_pm"), sim.derived.critChancePm, "$at crit")
        assertEquals(want.long("move_speed_x100"), sim.derived.moveSpeedX100, "$at speed")
    }
}

private fun assertCheckpointChest(sim: WorldSim, want: JsonObject, at: String) {
    want["chest"]?.jsonObject?.let { chest ->
        // what the chests hold (spec 06, "Chests")
        assertEquals(chest.mapValues { it.value.jsonPrimitive.long }, sim.chest.toMap(), "$at chest")
        assertEquals(want.getValue("chest_open").jsonPrimitive.boolean, sim.chestOpen, "$at chest open")
    }
}

private fun assertCheckpointPlots(sim: WorldSim, want: JsonObject, at: String) {
    want["plots"]?.jsonArray?.let { plots ->
        // the sown plots (spec 06, "Farming")
        val actual = sim.plots.map { (key, plot) -> listOf(key.first.toString(), key.second.toString(), plot.first, plot.second.toString()) }
        assertEquals(plots.map { plot -> plot.jsonArray.map { it.jsonPrimitive.content } }, actual, "$at plots")
    }
}

private fun assertCheckpointDerived(sim: WorldSim, want: JsonObject, at: String) {
    want["derived"]?.jsonObject?.let { derived ->
        // the derived stats with the affixes (spec 06, "Affixes")
        assertEquals(derived.long("atk"), sim.derived.atk, "$at atk")
        assertEquals(derived.long("matk"), sim.derived.matk, "$at matk")
        assertEquals(derived.long("def"), sim.derived.def, "$at def")
        assertEquals(derived.long("mdef"), sim.derived.mdef, "$at mdef")
        assertEquals(derived.long("max_hp"), sim.derived.maxHp, "$at max hp")
        assertEquals(derived.long("crit_chance_pm"), sim.derived.critChancePm, "$at crit")
        if (derived.containsKey("max_mp")) { // with the rules of the game (spec 04)
            assertEquals(derived.long("max_mp"), sim.derived.maxMp, "$at max mp")
            assertEquals(derived.long("move_speed_x100"), sim.derived.moveSpeedX100, "$at move speed")
        }
    }
}

private fun assertCheckpointTags(sim: WorldSim, want: JsonObject, at: String) {
    want["tags"]?.jsonArray?.let { tags ->
        // the tags earned and the one worn (spec 11, "Tags")
        assertEquals(tags.map { it.jsonPrimitive.content }, sim.earnedTags(), "$at tags")
        assertEquals(want.getValue("tag").jsonPrimitive.content, sim.wornTag, "$at tag worn")
    }
}

private fun assertCheckpointFurniture(sim: WorldSim, want: JsonObject, at: String) {
    want["furniture"]?.jsonArray?.let { furniture ->
        // the furniture of the home (spec 06, "Furniture")
        val actual = sim.furniture.map { (key, item) -> listOf(key.first.toString(), key.second.toString(), item) }
        assertEquals(furniture.map { item -> item.jsonArray.map { it.jsonPrimitive.content } }, actual, "$at furniture")
    }
}

private fun assertCheckpointDefense(sim: WorldSim, want: JsonObject, at: String) {
    want["defense"]?.jsonObject?.let { defense ->
        // Gideon's Dungeon (spec 18)
        assertEquals(defense.getValue("active").jsonPrimitive.boolean, sim.defenseActive, "$at defense active")
        assertEquals(defense.getValue("wave").jsonPrimitive.int, sim.defenseWave, "$at defense wave")
        assertEquals(defense.getValue("clock").jsonPrimitive.int, sim.defenseClock, "$at defense clock")
    }
}

private fun assertCheckpointParty(sim: WorldSim, want: JsonObject, at: String) {
    want["party"]?.jsonArray?.let { party ->
        // the party and the bonds that wait (spec 10, "The party")
        assertEquals(party.map { it.jsonPrimitive.content }, sim.party.toList(), "$at party")
        assertEquals(want.getValue("bonds").jsonObject.mapValues { it.value.jsonPrimitive.int }, sim.waitingBonds.toMap(), "$at bonds")
    }
}

private fun assertCheckpointAffixOffers(sim: WorldSim, want: JsonObject, at: String) {
    want["affix_offers"]?.jsonArray?.let { offers ->
        // the offers of now (spec 06, "Choosing an affix")
        assertEquals(offers.map { it.jsonPrimitive.content }, sim.affixOffers(), "$at affix_offers")
    }
}

private fun assertCheckpointRolls(sim: WorldSim, want: JsonObject, at: String) {
    want["rolls"]?.jsonObject?.let { rolls ->
        // the rolls of the pieces found (spec 06, "Rolled affixes")
        assertEquals(rolls.mapValues { it.value.jsonPrimitive.long }, sim.rolls.toMap(), "$at rolls")
    }
}

private fun assertCheckpointRunes(sim: WorldSim, want: JsonObject, at: String) {
    want["runes"]?.jsonObject?.let { runes ->
        // the runes engraved on the weapons (spec 06, "Runes")
        assertEquals(runes.mapValues { it.value.jsonPrimitive.content }, sim.runes.toMap(), "$at runes")
        assertEquals(want.long("atk"), sim.derived.atk, "$at atk")
    }
}

private fun assertCheckpointFriend(sim: WorldSim, want: JsonObject, tol: Float, at: String) {
    val friend = want["friend"]?.jsonObject
    if (friend != null) {
        val actual = sim.tamedFriend ?: error("$at no tamed friend")
        assertEquals(friend.getValue("enemy").jsonPrimitive.content, actual.def.id, "$at friend enemy")
        assertNear(friend.getValue("x").num(), actual.position.x, tol, "$at friend x")
        assertNear(friend.getValue("y").num(), actual.position.y, tol, "$at friend y")
        assertEquals(friend.getValue("stay").jsonPrimitive.boolean, actual.stay, "$at friend stay")
    } else {
        assertTrue(sim.tamedFriend == null, "$at no friend expected")
    }
}

private fun assertCheckpointCompanion(sim: WorldSim, want: JsonObject, tol: Float, at: String) {
    want["companion"]?.jsonObject?.let { companion ->
        val position = sim.companionPosition ?: error("$at no companion")
        assertNear(companion.getValue("x").num(), position.x, tol, "$at companion x")
        assertNear(companion.getValue("y").num(), position.y, tol, "$at companion y")
        assertEquals(companion.getValue("stay").jsonPrimitive.boolean, sim.companionStaying, "$at companion stay")
        assertEquals(companion.getValue("bond").jsonPrimitive.int, sim.companionBond, "$at companion bond")
        companion["id"]?.let { assertEquals(it.jsonPrimitive.content, sim.companionDef?.id, "$at companion id") } // spec 10, "The party"
    }
}

private fun assertCheckpointBestiary(sim: WorldSim, want: JsonObject, at: String) {
    want["bestiary"]?.jsonObject?.let { bestiary ->
        assertEquals(bestiary.size, sim.bestiary.size, "$at bestiary size")
        for ((id, count) in bestiary) assertEquals(count.jsonPrimitive.int, sim.bestiary[id], "$at bestiary $id")
        assertEquals(want.getValue("counters").jsonObject.mapValues { it.value.jsonPrimitive.int }, sim.counters.toMap(), "$at counters")
        assertEquals(want.getValue("titles").jsonArray.map { it.jsonPrimitive.content }, sim.earnedTitles(), "$at titles")
    }
}

private fun assertCheckpointEquipped(sim: WorldSim, want: JsonObject, at: String) {
    want["equipped"]?.jsonObject?.let { equipped ->
        assertEquals(equipped.getValue("weapon").jsonPrimitive.content, sim.equippedWeapon, "$at equipped weapon")
        assertEquals(equipped.getValue("armor").jsonPrimitive.content, sim.equippedArmor, "$at equipped armor")
        assertEquals(equipped["accessory"]?.jsonPrimitive?.content ?: "", sim.equippedAccessory, "$at equipped accessory")
    }
}

private fun assertCheckpointInventory(sim: WorldSim, want: JsonObject, at: String) {
    val inventory = want.getValue("inventory").jsonObject
    assertEquals(inventory.size, sim.inventory.size, "$at inventory size")
    for ((item, quantity) in inventory) {
        assertEquals(quantity.jsonPrimitive.long, sim.inventory[item], "$at inventory $item")
    }
}

/** Where the travellers are (spec 07, "Travellers walk"): the NPCs with a route, in order. */
private fun assertTravellers(want: JsonArray, sim: WorldSim, at: String) {
    val travellers = sim.story.setup.npcs.filter { it.route.isNotEmpty() }
    assertEquals(want.size, travellers.size, "$at travellers")
    for ((i, npc) in travellers.withIndex()) {
        val w = want[i].jsonArray
        assertEquals(w[0].num(), npc.x, 1e-4f, "$at traveller ${npc.key} x")
        assertEquals(w[1].num(), npc.y, 1e-4f, "$at traveller ${npc.key} y")
    }
}

private fun assertStory(ws: JsonObject, sim: WorldSim, at: String) {
    val story = sim.story
    ws["travellers"]?.let { assertTravellers(it.jsonArray, sim, at) }
    assertEquals(ws.long("gold"), story.gold, "$at gold")
    ws["guild_points"]?.let { assertEquals(it.jsonPrimitive.long, story.guildPoints, "$at guild points") }
    val wantFlags = ws.getValue("flags").jsonObject
    assertEquals(wantFlags.size, story.flags.size, "$at flags size")
    for ((flag, value) in wantFlags) assertEquals(value.jsonPrimitive.boolean, story.flags[flag], "$at flag $flag")
    val wantQuests = ws.getValue("quests").jsonObject
    assertEquals(wantQuests.size, story.quests.size, "$at quests size")
    for ((questId, wq) in wantQuests) {
        val q = story.quests.getValue(questId)
        val w = wq.jsonObject
        assertEquals(w.getValue("stage").jsonPrimitive.content, q.stage, "$at $questId stage")
        assertEquals(w.getValue("done").jsonPrimitive.boolean, q.done, "$at $questId done")
        assertEquals(w.getValue("progress").jsonArray.map { it.jsonPrimitive.long }, q.progress.toList(), "$at $questId progress")
    }
    val view = story.dialogueView()
    val wd = ws.getValue("dialogue")
    if (wd is JsonNull) {
        assertFalse(view.active, "$at dialogue should be closed")
    } else {
        val d = wd.jsonObject
        assertTrue(view.active, "$at dialogue should be open")
        assertEquals(d.getValue("type").jsonPrimitive.content == "choice", view.isChoice, "$at dialogue type")
        if (view.isChoice) {
            assertEquals(d.getValue("choices").jsonArray.map { it.jsonPrimitive.content }, view.choices, "$at choices")
        } else {
            assertEquals(d.getValue("speaker").jsonPrimitive.content, view.speaker, "$at speaker")
            assertEquals(d.getValue("text").jsonPrimitive.content, view.text, "$at text")
        }
    }
}
