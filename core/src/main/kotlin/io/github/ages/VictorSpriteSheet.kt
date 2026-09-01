package io.github.ages

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import kotlin.math.abs

enum class Movement {
    STAND, WALK, CROUCH, JUMP,
    FIRE_SPELL, WATER_SPELL, WIND_SPELL, EARTH_SPELL,
    SWORD_VERTICAL, SWORD_HORIZONTAL, DEFEND, DASH, TAKE_DAMAGE
}

data class FractionalCell(
    val movement: Movement,
    val xFrac: Float,
    val yFrac: Float,
    val wFrac: Float,
    val hFrac: Float
)

/**
 * Slices assets/sprite_sheet/persons/victor.jpg (a hand-laid-out reference sheet,
 * not a uniform grid) into per-movement animation frames. Each of the 13 groups on
 * the sheet occupies a roughly-known fractional region (CELLS below); within each
 * region, individual character poses are auto-detected as connected non-background
 * pixel blobs via BlobDetector, sorted in reading order to become F1, F2, F3...
 *
 * CELLS boundaries are best-effort estimates from visually inspecting the sheet.
 * If slicing looks misaligned when running PhaseOneScreen, tune these fractions.
 */
object VictorSpriteSheet {

    private const val SHEET_PATH = "sprite_sheet/persons/victor.jpg"
    private const val MIN_BLOB_AREA = 4000 // pixels; filters out printed text labels
    private const val COLOR_TOLERANCE = 24
    private const val LUMINANCE_THRESHOLD = 150

    val CELLS: List<FractionalCell> = listOf(
        FractionalCell(Movement.STAND, 0.00f, 0.000f, 0.25f, 0.285f),
        FractionalCell(Movement.WALK, 0.25f, 0.000f, 0.25f, 0.285f),
        FractionalCell(Movement.CROUCH, 0.50f, 0.000f, 0.25f, 0.285f),
        FractionalCell(Movement.JUMP, 0.75f, 0.000f, 0.25f, 0.285f),
        FractionalCell(Movement.FIRE_SPELL, 0.00f, 0.285f, 0.25f, 0.260f),
        FractionalCell(Movement.WATER_SPELL, 0.25f, 0.285f, 0.25f, 0.260f),
        FractionalCell(Movement.WIND_SPELL, 0.50f, 0.285f, 0.25f, 0.260f),
        FractionalCell(Movement.EARTH_SPELL, 0.75f, 0.285f, 0.25f, 0.260f),
        FractionalCell(Movement.SWORD_VERTICAL, 0.00f, 0.545f, 0.25f, 0.250f),
        FractionalCell(Movement.SWORD_HORIZONTAL, 0.25f, 0.545f, 0.25f, 0.250f),
        FractionalCell(Movement.DEFEND, 0.50f, 0.545f, 0.25f, 0.250f),
        FractionalCell(Movement.DASH, 0.75f, 0.545f, 0.25f, 0.250f),
        FractionalCell(Movement.TAKE_DAMAGE, 0.00f, 0.795f, 1.00f, 0.205f)
    )

    internal fun isBackgroundColor(
        r: Int, g: Int, b: Int,
        referenceR: Int, referenceG: Int, referenceB: Int,
        tolerance: Int
    ): Boolean {
        return abs(r - referenceR) <= tolerance &&
            abs(g - referenceG) <= tolerance &&
            abs(b - referenceB) <= tolerance
    }

    internal fun isForegroundByLuminance(r: Int, g: Int, b: Int, threshold: Int): Boolean {
        val luminance = (299 * r + 587 * g + 114 * b) / 1000
        return luminance < threshold
    }

    internal fun cellToPixelRect(cell: FractionalCell, sheetWidth: Int, sheetHeight: Int): PixelRect {
        val minX = (cell.xFrac * sheetWidth).toInt()
        val minY = (cell.yFrac * sheetHeight).toInt()
        val w = (cell.wFrac * sheetWidth).toInt()
        val h = (cell.hFrac * sheetHeight).toInt()
        return PixelRect(minX, minY, minX + w - 1, minY + h - 1)
    }

    fun load(): Map<Movement, List<TextureRegion>> {
        val file = Gdx.files.internal(SHEET_PATH)
        val texture = Texture(file).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }
        val pixmap = Pixmap(file)

        val result = mutableMapOf<Movement, List<TextureRegion>>()

        for (cell in CELLS) {
            val cellRect = cellToPixelRect(cell, pixmap.width, pixmap.height)
            val foreground = BooleanArray(cellRect.width * cellRect.height)
            for (y in 0 until cellRect.height) {
                for (x in 0 until cellRect.width) {
                    val pixel = pixmap.getPixel(cellRect.minX + x, cellRect.minY + y)
                    val r = (pixel ushr 24) and 0xff
                    val g = (pixel ushr 16) and 0xff
                    val b = (pixel ushr 8) and 0xff
                    foreground[y * cellRect.width + x] = isForegroundByLuminance(r, g, b, LUMINANCE_THRESHOLD)
                }
            }

            val blobs = BlobDetector.findBlobs(
                width = cellRect.width,
                height = cellRect.height,
                minBlobArea = MIN_BLOB_AREA
            ) { x, y -> foreground[y * cellRect.width + x] }

            val frames = blobs.map { blob ->
                TextureRegion(
                    texture,
                    cellRect.minX + blob.minX,
                    cellRect.minY + blob.minY,
                    blob.width,
                    blob.height
                )
            }

            result[cell.movement] = frames.ifEmpty {
                listOf(TextureRegion(texture, cellRect.minX, cellRect.minY, cellRect.width, cellRect.height))
            }
        }

        pixmap.dispose()
        return result
    }
}
