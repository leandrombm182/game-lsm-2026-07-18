package io.github.ages

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VictorSpriteSheetTest {

    @Test
    fun `pixel within tolerance of reference color is background`() {
        val result = VictorSpriteSheet.isBackgroundColor(
            r = 232, g = 220, b = 190,
            referenceR = 240, referenceG = 225, referenceB = 195,
            tolerance = 24
        )
        assertTrue(result)
    }

    @Test
    fun `pixel far from reference color is not background`() {
        val result = VictorSpriteSheet.isBackgroundColor(
            r = 20, g = 60, b = 120,
            referenceR = 240, referenceG = 225, referenceB = 195,
            tolerance = 24
        )
        assertFalse(result)
    }

    @Test
    fun `converts a fractional cell into a pixel rect`() {
        val cell = FractionalCell(Movement.WALK, xFrac = 0.25f, yFrac = 0.0f, wFrac = 0.25f, hFrac = 0.5f)
        val rect = VictorSpriteSheet.cellToPixelRect(cell, sheetWidth = 1000, sheetHeight = 2000)
        assertEquals(PixelRect(250, 0, 499, 999), rect)
    }

    @Test
    fun `dark pixel below threshold is foreground`() {
        val result = VictorSpriteSheet.isForegroundByLuminance(r = 20, g = 20, b = 20, threshold = 150)
        assertTrue(result)
    }

    @Test
    fun `light pixel above threshold is not foreground`() {
        val result = VictorSpriteSheet.isForegroundByLuminance(r = 240, g = 224, b = 192, threshold = 150)
        assertFalse(result)
    }
}
