package io.github.progliodario.aethermoor.core

import kotlin.math.max
import kotlin.math.min

/** A rectangle in Android's y-down, density-independent UI coordinate space. */
data class HudRectDp(val x: Float, val y: Float, val width: Float, val height: Float) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    fun intersects(other: HudRectDp, gap: Float = 0f): Boolean {
        val horizontalOverlap = x < other.right + gap && other.x < right + gap
        val verticalOverlap = y < other.bottom + gap && other.y < bottom + gap
        return horizontalOverlap && verticalOverlap
    }
}

/** A logical row and slot in the compact Android navigation area. */
data class HudButtonSlot(val row: Int, val slot: Int)

/** Responsive screen regions shared by every Android HUD layer. */
data class AndroidHudMetrics(
    val portrait: Boolean,
    val healthBarWidthDp: Float,
    val clockXdp: Float,
    val clockWidthDp: Float,
    val rowTopDp: Float,
    val minimapTopDp: Float,
    val trackerXdp: Float,
    val trackerTopDp: Float,
    val trackerWidthDp: Float,
    val abilityPipsTopDp: Float,
    val showMinimap: Boolean,
) {
    companion object {
        /** Keep Options out of the protagonist's center lane in landscape, after active companion/ability controls. */
        fun settingsSlot(widthDp: Float, heightDp: Float, precedingControls: Int): HudButtonSlot {
            if (heightDp > widthDp) return HudButtonSlot(0, 4)
            val index = precedingControls.coerceAtLeast(0)
            return HudButtonSlot(1 + index / 5, index % 5)
        }

        /** Extra navigation rows required by companion/ability controls and the landscape Options button. */
        fun additionalNavigationRows(widthDp: Float, heightDp: Float, controlCount: Int): Int {
            val landscape = heightDp <= widthDp
            val usedSlots = controlCount.coerceAtLeast(0) + if (landscape) 1 else 0
            return ((usedSlots + 4) / 5 - 1).coerceIn(0, 2)
        }

        fun forViewport(widthDp: Float, heightDp: Float, additionalRows: Int = 0): AndroidHudMetrics {
            val width = max(1f, widthDp)
            val height = max(1f, heightDp)
            val extraRows = additionalRows.coerceIn(0, 2)
            val portrait = height > width
            if (portrait) {
                val barWidth = min(152f, max(120f, width * 0.39f)).coerceAtMost(width - 24f)
                val clockX = max(barWidth + 18f, width * 0.43f).coerceAtMost(width * 0.58f)
                val rowTop = 116f
                val minimapTop = rowTop + (2 + extraRows) * 36f
                val trackerX = 104f.coerceAtMost(width * 0.31f)
                return AndroidHudMetrics(
                    portrait = true,
                    healthBarWidthDp = barWidth,
                    clockXdp = clockX,
                    clockWidthDp = max(48f, width - clockX - 12f),
                    rowTopDp = rowTop,
                    minimapTopDp = minimapTop,
                    trackerXdp = trackerX,
                    trackerTopDp = minimapTop,
                    trackerWidthDp = max(1f, width - trackerX - 12f),
                    abilityPipsTopDp = 78f,
                    showMinimap = width >= 320f && height >= minimapTop + 200f,
                )
            }
            val rowTop = 70f
            val minimapTop = rowTop + (2 + extraRows) * 36f
            return AndroidHudMetrics(
                portrait = false,
                healthBarWidthDp = min(220f, width - 24f),
                clockXdp = 0f,
                clockWidthDp = 0f,
                rowTopDp = rowTop,
                minimapTopDp = minimapTop,
                trackerXdp = max(12f, width - 300f),
                trackerTopDp = 0f, // the landscape tracker is anchored below the clock by the renderer
                trackerWidthDp = min(280f, width - 324f).coerceAtLeast(1f),
                abilityPipsTopDp = 12f,
                showMinimap = height >= minimapTop + 200f,
            )
        }

        /**
         * A conservative y-down exclusion around the rendered player, measured from the same world-camera
         * feet anchor and tile size used by drawCharacter. It includes the full silhouette and a small shadow
         * margin so a tutorial card never obscures the protagonist on a compact viewport.
         */
        fun playerExclusionRect(feetXdp: Float, feetYdp: Float, tileSizeDp: Float): HudRectDp {
            val tile = tileSizeDp.coerceAtLeast(1f)
            val halfWidth = tile * 1.35f
            val top = feetYdp - tile * 3.4f
            val bottom = feetYdp + tile * 0.45f
            return HudRectDp(
                x = feetXdp - halfWidth,
                y = top,
                width = halfWidth * 2f,
                height = bottom - top,
            )
        }

        /**
         * Finds a lower-left tutorial card that stays above the app footer, inside the viewport and clear of
         * every active action button. The callback returns wrapped text height for the supplied inner width.
         */
        fun tutorialCard(
            widthDp: Float,
            heightDp: Float,
            contentHeightDp: (innerWidthDp: Float) -> Float,
            actionRects: List<HudRectDp>,
            footerInsetDp: Float = 30f,
            excludedRects: List<HudRectDp> = emptyList(),
        ): HudRectDp? {
            val width = max(1f, widthDp)
            val height = max(1f, heightDp)
            val portrait = height > width
            val maxCardWidth = min(if (portrait) 180f else 360f, width - 24f)
            val minCardWidth = min(if (portrait) 104f else 160f, maxCardWidth)
            var cardWidth = maxCardWidth
            while (cardWidth >= minCardWidth) {
                val textHeight = contentHeightDp(max(1f, cardWidth - 32f))
                val cardHeight = textHeight + 24f
                val card = HudRectDp(
                    x = 12f,
                    y = height - max(footerInsetDp, 24f) - cardHeight,
                    width = cardWidth,
                    height = cardHeight,
                )
                val insideViewport = card.x >= 0f &&
                    card.y >= 8f &&
                    card.right <= width - 8f
                val aboveFooter = card.bottom <= height - max(footerInsetDp, 24f)
                val fits = insideViewport && aboveFooter
                val clearOfActions = actionRects.none { card.intersects(it, gap = 6f) }
                val clearOfHud = excludedRects.none { card.intersects(it, gap = 6f) }
                if (fits && clearOfActions && clearOfHud) return card
                cardWidth -= 8f
            }
            return null
        }
    }
}

/** Conservative camera-space culling for feet-anchored entities and their tall sprites. */
data class WorldRenderBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun contains(x: Float, y: Float): Boolean = x >= left && x <= right && y >= top && y <= bottom

    companion object {
        fun aroundCamera(
            cameraX: Float,
            cameraY: Float,
            viewWidth: Float,
            viewHeight: Float,
            horizontalMargin: Float = 2f,
            topMargin: Float = 6f,
            bottomMargin: Float = 4f,
        ): WorldRenderBounds = WorldRenderBounds(
            left = cameraX - horizontalMargin,
            top = cameraY - topMargin,
            right = cameraX + viewWidth + horizontalMargin,
            bottom = cameraY + viewHeight + bottomMargin,
        )
    }
}

/** Detail labels are progressively revealed as the world map is zoomed in. */
fun shouldLabelMapMarker(kind: String, zoomLevel: Int): Boolean = when (kind) {
    "town", "village" -> true
    "hamlet" -> zoomLevel >= 3
    else -> zoomLevel >= 4
}
