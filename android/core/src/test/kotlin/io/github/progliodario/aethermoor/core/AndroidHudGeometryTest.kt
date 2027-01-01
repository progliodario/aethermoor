package io.github.progliodario.aethermoor.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AndroidHudGeometryTest {
    @Test
    fun portraitSettingsKeepsItsTopNavigationPosition() {
        assertEquals(HudButtonSlot(0, 4), AndroidHudMetrics.settingsSlot(393f, 852f, precedingControls = 2))
    }

    @Test
    fun landscapeSettingsFollowsCompanionAndAbilityControls() {
        assertEquals(HudButtonSlot(1, 2), AndroidHudMetrics.settingsSlot(1536f, 709f, precedingControls = 2))
        assertEquals(HudButtonSlot(1, 3), AndroidHudMetrics.settingsSlot(1536f, 709f, precedingControls = 3))
        assertEquals(HudButtonSlot(2, 1), AndroidHudMetrics.settingsSlot(1536f, 709f, precedingControls = 6))
    }

    @Test
    fun landscapeNavigationRowsIncludeTheSettingsButton() {
        assertEquals(0, AndroidHudMetrics.additionalNavigationRows(1536f, 709f, controlCount = 2))
        assertEquals(1, AndroidHudMetrics.additionalNavigationRows(1536f, 709f, controlCount = 6))
        assertEquals(0, AndroidHudMetrics.additionalNavigationRows(393f, 852f, controlCount = 5))
        assertEquals(1, AndroidHudMetrics.additionalNavigationRows(393f, 852f, controlCount = 6))
    }

    @Test
    fun portraitHudUsesSeparateHeaderColumnsAndMovesNavigationBelowThem() {
        val hud = AndroidHudMetrics.forViewport(393f, 852f)
        assertTrue(hud.portrait)
        assertTrue(hud.healthBarWidthDp <= 152f)
        assertTrue(hud.clockXdp >= hud.healthBarWidthDp + 18f)
        assertTrue(hud.clockXdp + hud.clockWidthDp <= 393f)
        assertTrue(hud.rowTopDp >= 100f)
        assertTrue(hud.minimapTopDp == hud.rowTopDp + 72f)
        assertTrue(hud.trackerXdp >= 92f)
        assertTrue(hud.trackerXdp + hud.trackerWidthDp <= 393f)
    }

    @Test
    fun narrowPortraitKeepsEnoughWidthForClockAndRegion() {
        val hud = AndroidHudMetrics.forViewport(320f, 740f)
        assertTrue(hud.portrait)
        assertTrue(hud.clockXdp >= hud.healthBarWidthDp + 18f)
        assertTrue(hud.clockWidthDp >= 150f)
        assertTrue(hud.clockXdp + hud.clockWidthDp <= 320f)
    }

    @Test
    fun landscapeKeepsTheWideHeaderAndMovesMinimapBelowNavigation() {
        val hud = AndroidHudMetrics.forViewport(852f, 393f)
        assertFalse(hud.portrait)
        assertEquals(220f, hud.healthBarWidthDp)
        assertEquals(70f, hud.rowTopDp)
        assertEquals(142f, hud.minimapTopDp)
        assertTrue(hud.showMinimap)
    }

    @Test
    fun anOverflowingAbilityRowMovesTheMinimapUnderAThirdNavigationRow() {
        val portrait = AndroidHudMetrics.forViewport(393f, 852f, additionalRows = 1)
        assertEquals(224f, portrait.minimapTopDp)
        assertTrue(portrait.showMinimap)
        val landscape = AndroidHudMetrics.forViewport(852f, 393f, additionalRows = 1)
        assertEquals(178f, landscape.minimapTopDp)
        assertTrue(landscape.showMinimap)
    }

    @Test
    fun extraNavigationRowsHideTheMinimapOnShortLandscape() {
        val hud = AndroidHudMetrics.forViewport(760f, 300f, additionalRows = 1)
        assertFalse(hud.showMinimap)
    }

    @Test
    fun shortLandscapeHidesTheMinimapRatherThanCoveringCombatControls() {
        val hud = AndroidHudMetrics.forViewport(760f, 300f)
        assertFalse(hud.portrait)
        assertFalse(hud.showMinimap)
    }

    @Test
    fun tutorialCardFitsPortraitWithoutTouchActionOverlap() {
        val actions = listOf(
            HudRectDp(209f, 764f, 64f, 64f),
            HudRectDp(285f, 744f, 84f, 84f),
            HudRectDp(276f, 660f, 72f, 72f),
            HudRectDp(276f, 524f, 64f, 64f),
        )
        val card = AndroidHudMetrics.tutorialCard(393f, 852f, { 48f }, actions)
        assertNotNull(card)
        assertEquals(180f, card!!.width)
        assertTrue(card.y > 700f)
        assertTrue(card.bottom <= 822f)
        assertTrue(actions.none { card.intersects(it, 6f) })
    }

    @Test
    fun tutorialCardShrinksToClearThePlayerSilhouetteOnALongPortraitHint() {
        val player = AndroidHudMetrics.playerExclusionRect(
            feetXdp = 196.5f,
            feetYdp = 450f,
            tileSizeDp = 32f,
        )
        val card = AndroidHudMetrics.tutorialCard(
            widthDp = 393f,
            heightDp = 852f,
            contentHeightDp = { 390f },
            actionRects = emptyList(),
            excludedRects = listOf(player),
        )
        assertNotNull(card)
        assertTrue(card!!.width < 180f)
        assertFalse(card.intersects(player, 6f))
    }

    @Test
    fun tutorialCardYieldsWhenNoWidthClearsThePlayerSilhouette() {
        val player = AndroidHudMetrics.playerExclusionRect(
            feetXdp = 48f,
            feetYdp = 450f,
            tileSizeDp = 48f,
        )
        val card = AndroidHudMetrics.tutorialCard(
            widthDp = 393f,
            heightDp = 852f,
            contentHeightDp = { 390f },
            actionRects = emptyList(),
            excludedRects = listOf(player),
        )
        assertNull(card)
    }

    @Test
    fun tutorialCardFitsLandscapeAndStaysInsideTheFooterSafeArea() {
        val actions = listOf(HudRectDp(744f, 285f, 84f, 84f), HudRectDp(668f, 305f, 64f, 64f))
        val card = AndroidHudMetrics.tutorialCard(852f, 393f, { 48f }, actions)
        assertNotNull(card)
        assertEquals(360f, card!!.width)
        assertTrue(card.bottom <= 363f)
        assertTrue(actions.none { card.intersects(it, 6f) })
    }

    @Test
    fun narrowPortraitTutorialShrinksClearOfRightSideActions() {
        val actions = listOf(
            HudRectDp(136f, 652f, 64f, 64f),
            HudRectDp(236f, 632f, 72f, 72f),
        )
        val card = AndroidHudMetrics.tutorialCard(320f, 740f, { 80f }, actions)
        assertNotNull(card)
        assertTrue(card!!.width < 180f)
        assertTrue(actions.none { card.intersects(it, 6f) })
        assertTrue(card.bottom <= 710f)
    }

    @Test
    fun tutorialGeometryUsesDensityIndependentCoordinates() {
        val card = AndroidHudMetrics.tutorialCard(393f, 852f, { 48f }, emptyList())
        assertNotNull(card)
        val density = 3.5f
        val physicalWidth = 393f * density
        val physicalRight = card!!.right * density
        val physicalMargin = (393f - card.right) * density
        assertEquals(physicalWidth, card.x * density + card.width * density + physicalMargin, 0.001f)
        assertTrue(physicalRight <= physicalWidth)
    }

    @Test
    fun tutorialCardYieldsWhenReservedHudAndMinimapLeaveNoSafeRegion() {
        val reserved = listOf(
            HudRectDp(0f, 0f, 393f, 188f),
            HudRectDp(12f, 188f, 80f, 80f),
            HudRectDp(104f, 188f, 277f, 160f),
        )
        val card = AndroidHudMetrics.tutorialCard(
            widthDp = 393f,
            heightDp = 400f,
            contentHeightDp = { 48f },
            actionRects = emptyList(),
            excludedRects = reserved,
        )
        assertNull(card)
    }

    @Test
    fun tutorialCardYieldsWhenAnEditedControlLeavesNoSafeSpace() {
        val actions = listOf(HudRectDp(12f, 700f, 180f, 120f))
        val card = AndroidHudMetrics.tutorialCard(393f, 852f, { 48f }, actions)
        assertNull(card)
    }

    @Test
    fun renderBoundsIncludeTallSpritesButExcludeDistantEntities() {
        val portrait = WorldRenderBounds.aroundCamera(20f, 40f, 6f, 14f)
        assertTrue(portrait.contains(18.5f, 35f))
        assertTrue(portrait.contains(26f, 58f))
        assertFalse(portrait.contains(40f, 50f))
        val landscape = WorldRenderBounds.aroundCamera(20f, 40f, 18f, 7f)
        assertTrue(landscape.contains(39f, 48f))
        assertFalse(landscape.contains(50f, 48f))
    }

    @Test
    fun mapLabelsProgressFromSettlementsToPointsOfInterest() {
        assertTrue(shouldLabelMapMarker("town", 0))
        assertTrue(shouldLabelMapMarker("village", 0))
        assertFalse(shouldLabelMapMarker("hamlet", 2))
        assertTrue(shouldLabelMapMarker("hamlet", 3))
        assertFalse(shouldLabelMapMarker("dungeon", 3))
        assertTrue(shouldLabelMapMarker("dungeon", 4))
        assertFalse(shouldLabelMapMarker("lair", 2))
    }
}
