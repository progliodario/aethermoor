package io.github.progliodario.aethermoor.core.audio

import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// The sound director: from a snapshot of the game each frame, the sound events to play, and the gain of the looping ambience of
// a place. Spec: docs/spec/14-audio.md ("What plays when"). Headless and free of randomness.

/** Something a creature did this frame (the simulation reports it): [kind] is hit, hurt, die, aggro or attack. */
data class SoundCue(
    val kind: String,
    val family: String,
    val x: Double,
    val y: Double,
    val crit: Boolean = false,
    val weak: Boolean = false,
)

data class PlayerSound(
    val hp: Long = 1,
    val maxHp: Long = 1,
    val level: Long = 1,
    /** 0 none, otherwise startup, active or recovery of an attack. */
    val phase: Int = 0,
    val strike: Boolean = false,
    val dodge: Boolean = false,
    val moving: Boolean = false,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val surface: String = "grass",
    val saveCd: Long = 0,
)

data class PanelsOpen(
    val bag: Boolean = false,
    val map: Boolean = false,
    val journal: Boolean = false,
    val shop: Boolean = false,
    val board: Boolean = false,
    val travel: Boolean = false,
) {
    fun any() = bag || map || journal || shop || board || travel
}

data class SoundSnapshot(
    val frame: Long = 0,
    val player: PlayerSound = PlayerSound(),
    val cues: List<SoundCue> = emptyList(),
    /** How many things are in the bag. */
    val items: Long = 0,
    val gold: Long = 0,
    val mp: Long = 0,
    val weapon: String = "",
    val armor: String = "",
    val panels: PanelsOpen = PanelsOpen(),
    val dialogue: Boolean = false,
    /** Grows with every line of dialogue. */
    val line: Long = 0,
    /** The sum of the cursors of the menus. */
    val cursor: Long = 0,
    val questsStarted: Long = 0,
    val questsDone: Long = 0,
    val stones: Long = 0,
    val region: String = "",
    val todPm: Int = 0,
    val rainPm: Int = 0,
)

data class SoundEvent(val event: String, val volumePm: Int = 1000)

class SoundDirector {
    private var prev: SoundSnapshot? = null
    private var walked = 0.0
    private var sinceHeartbeat = HEARTBEAT_FRAMES

    /** One frame: the events to play. */
    fun update(s: SoundSnapshot): List<SoundEvent> {
        val out = ArrayList<SoundEvent>()
        appendCueEvents(s, out)
        prev?.let { before ->
            appendPlayerEvents(s.player, before.player, out)
            appendBagEvents(s, before, out)
            appendPanelEvents(s, before, out)
            appendWorldEvents(s, before, out)
        }
        prev = s
        return out
    }

    private fun appendCueEvents(s: SoundSnapshot, out: MutableList<SoundEvent>) {
        val p = s.player
        for (cue in s.cues) {
            val dist = hypot(cue.x - p.x, cue.y - p.y)
            val volume = max(0, min(1000, 1000 - floor(dist * FALLOFF_PM_PER_TILE + 0.5).toInt()))
            when {
                cue.kind == "hurt" -> emit(out, "player.hurt")
                cue.kind == "parry" -> emit(out, "player.parry")
                cue.kind == "gather" -> emit(out, "gather.${cue.family}")
                cue.kind == "craft" -> emit(out, "craft")
                cue.kind == "lightning" -> emit(out, "thunder")
                volume >= MIN_AUDIBLE_PM -> emit(out, "enemy.${cue.family}.${cue.kind}", volume)
            }
            if (cue.kind == "hit") {
                if (cue.crit) emit(out, "crit")
                if (cue.weak) emit(out, "weak")
            }
        }
    }

    private fun appendPlayerEvents(p: PlayerSound, pp: PlayerSound, out: MutableList<SoundEvent>) {
        if (p.phase != 0 && pp.phase == 0) emit(out, if (p.strike) "power" else "swing")
        if (p.dodge && !pp.dodge) emit(out, "dodge")
        if (p.level > pp.level) emit(out, "level_up")
        if (p.hp <= 0 && pp.hp > 0) emit(out, "player.death")
        if (p.saveCd > pp.saveCd) emit(out, "death_save")
        updateFootsteps(p, pp, out)
        updateHeartbeat(p, out)
    }

    private fun updateFootsteps(p: PlayerSound, pp: PlayerSound, out: MutableList<SoundEvent>) {
        if (p.moving) {
            walked += hypot(p.x - pp.x, p.y - pp.y)
            if (walked >= STRIDE_TILES) {
                walked -= STRIDE_TILES
                emit(out, "step.${p.surface}", 700)
            }
        } else {
            walked = 0.0
        }
    }

    private fun updateHeartbeat(p: PlayerSound, out: MutableList<SoundEvent>) {
        if (p.hp > 0 && p.hp * 4 < p.maxHp) {
            sinceHeartbeat++
            if (sinceHeartbeat >= HEARTBEAT_FRAMES) {
                sinceHeartbeat = 0
                emit(out, "heartbeat", 800)
            }
        } else {
            sinceHeartbeat = HEARTBEAT_FRAMES
        }
    }

    private fun appendBagEvents(s: SoundSnapshot, before: SoundSnapshot, out: MutableList<SoundEvent>) {
        val dItems = s.items - before.items
        val dGold = s.gold - before.gold
        val dHp = s.player.hp - before.player.hp
        val shop = s.panels.shop
        when {
            dGold > 0 && dItems < 0 && shop -> emit(out, "shop.sell")
            dGold < 0 && dItems > 0 -> emit(out, "shop.buy")
            dGold > 0 -> emit(out, "coin")
            dItems > 0 -> emit(out, "pickup")
            dItems < 0 && dHp > 0 -> emit(out, "use.heal")
            dItems < 0 && s.mp > before.mp -> emit(out, "use.mana")
            dItems < 0 && !shop -> emit(out, "use.other")
        }
        if (s.weapon != before.weapon) emit(out, "equip.weapon")
        if (s.armor != before.armor) emit(out, "equip.armor")
    }

    private fun appendPanelEvents(s: SoundSnapshot, before: SoundSnapshot, out: MutableList<SoundEvent>) {
        appendPanelEvent(out, "bag", s.panels.bag, before.panels.bag)
        appendPanelEvent(out, "map", s.panels.map, before.panels.map)
        appendPanelEvent(out, "journal", s.panels.journal, before.panels.journal)
        appendPanelEvent(out, "shop", s.panels.shop, before.panels.shop)
        appendPanelEvent(out, "board", s.panels.board, before.panels.board)
        appendPanelEvent(out, "travel", s.panels.travel, before.panels.travel)
        if (s.dialogue != before.dialogue) {
            emit(out, if (s.dialogue) "dialogue.open" else "dialogue.close")
        } else if (s.dialogue && s.line != before.line) {
            emit(out, "dialogue.next")
        }
        if (s.cursor != before.cursor && (s.dialogue || s.panels.any())) emit(out, "ui.move")
    }

    private fun appendPanelEvent(out: MutableList<SoundEvent>, name: String, now: Boolean, was: Boolean) {
        if (now != was) emit(out, "ui.${if (now) "open" else "close"}.$name")
    }

    private fun appendWorldEvents(s: SoundSnapshot, before: SoundSnapshot, out: MutableList<SoundEvent>) {
        if (s.questsStarted > before.questsStarted) emit(out, "quest.accept")
        if (s.questsDone > before.questsDone) emit(out, "quest.complete")
        if (s.stones > before.stones) emit(out, "stone.wake")
        if (s.region != before.region) emit(out, "region.enter")
        appendWeatherEvents(s, before, out)
        if (before.todPm < 250 && s.todPm >= 250) emit(out, "dawn")
        if (before.todPm < 750 && s.todPm >= 750) emit(out, "nightfall")
    }

    private fun appendWeatherEvents(s: SoundSnapshot, before: SoundSnapshot, out: MutableList<SoundEvent>) {
        if (before.rainPm == 0 && s.rainPm > 0) {
            emit(out, "rain.start")
        } else if (s.rainPm == 0 && before.rainPm > 0) {
            emit(out, "rain.stop")
        }
        if (s.rainPm >= 700 && s.frame % THUNDER_PERIOD == THUNDER_AT) emit(out, "thunder")
    }

    private fun emit(out: MutableList<SoundEvent>, event: String, volume: Int = 1000) {
        out.add(SoundEvent(event, volume))
    }

    private companion object {
        const val STRIDE_TILES = 0.85
        const val HEARTBEAT_FRAMES = 70
        const val THUNDER_PERIOD = 1200L
        const val THUNDER_AT = 600L
        const val MIN_AUDIBLE_PM = 60
        const val FALLOFF_PM_PER_TILE = 70.0
    }
}

data class AmbienceEntry(val sound: String, val gainPm: Int, val `when`: String = "always")

class AmbienceRules(
    val rainLight: String,
    val rainHeavy: String,
    val silences: List<String>,
    val regions: Map<String, List<AmbienceEntry>>,
)

/** The gain (permille) of every looping sound for a place and a moment; silent loops are left out. */
fun ambienceGains(region: String, todPm: Int, rainPm: Int, rules: AmbienceRules): Map<String, Int> {
    val gains = LinkedHashMap<String, Int>()
    val day = todPm in 250..750
    for (entry in rules.regions[region] ?: emptyList()) {
        if ((entry.`when` == "day" && !day) || (entry.`when` == "night" && day)) continue
        gains[entry.sound] = max(gains[entry.sound] ?: 0, entry.gainPm)
    }
    if (rainPm > 0) {
        gains[rules.rainLight] = min(1000, rainPm)
        val heavy = max(0, rainPm - 500) * 2
        if (heavy > 0) gains[rules.rainHeavy] = min(1000, heavy)
        for (sound in gains.keys.toList()) {
            if (sound in rules.silences) gains[sound] = 0
        }
    }
    return gains.filterValues { it > 0 }
}
