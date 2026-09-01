# Victor Character & Phase-One Mock Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** On the last slide of `StoryScreen`, change the advance button to "Iniciar o Jogo"; clicking it stops the menu music and opens a new `PhaseOneScreen` where the player controls Victor (sliced from `assets/sprite_sheet/persons/victor.jpg`) with Up=walk, Down=crouch, Shift=sword attack, on a flat mock ground.

**Architecture:** A pure, Gdx-free `BlobDetector` finds connected-pixel-region bounding boxes and sorts them in reading order. `VictorSpriteSheet` uses it (plus two pure helper functions) to slice `victor.jpg` into a `Map<Movement, List<TextureRegion>>` for all 13 movement groups on the sheet. `Player` is a small state machine (`IDLE`/`WALKING`/`CROUCHING`/`ATTACKING`) built from that map, driven by plain booleans (not directly by `Gdx.input`) so it's unit-testable. `PhaseOneScreen` polls `Gdx.input`, feeds `Player.update(...)`, and draws a flat placeholder environment plus the player's current animation frame. `StoryScreen`, `FirstScreen`, and `Main` get small wiring changes to reach the new screen and stop the music.

**Tech Stack:** Kotlin 2.4.0 / JVM 8, libGDX 1.14.2, ktx-app/ktx-log, JUnit 5 (Jupiter) for the new unit tests, Gradle 9.3.0 wrapper (`./gradlew`).

**Spec:** `docs/superpowers/specs/2026-09-01-victor-character-phase-one-design.md`

## Global Constraints

- Package for all new/modified Kotlin files: `io.github.ages`.
- Key mapping (confirmed with user): Up arrow = walk forward, Down arrow = crouch, Shift (either side) = sword attack.
- No facing-flip / horizontal-facing support in this phase — Victor always faces the sheet's default (right-facing) direction.
- The 9 movements not wired to input (jump, 4 elemental spells, defend, dash, take damage) must still be built into `Player`'s internal animation map, for future phases.
- Mock environment is a flat placeholder only (solid sky rect + solid ground rect + horizon line via `ShapeRenderer`) — no real level art, no collision/physics.
- `victor.jpg`'s cell fractional boundaries are best-effort estimates and may need visual recalibration during Task 7 — this is expected, not a bug.
- JUnit Jupiter version: `5.10.2`.

---

## Task 1: Blob Detection (`BlobDetector.kt`)

**Files:**
- Modify: `core/build.gradle` (add JUnit 5 test dependency + `useJUnitPlatform()`)
- Create: `core/src/main/kotlin/io/github/ages/BlobDetector.kt`
- Test: `core/src/test/kotlin/io/github/ages/BlobDetectorTest.kt`

**Interfaces:**
- Consumes: nothing (pure, no dependencies on other new files).
- Produces:
  - `data class PixelRect(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int)` with `val width: Int`, `val height: Int`, `val area: Int`.
  - `object BlobDetector { fun findBlobs(width: Int, height: Int, minBlobArea: Int, isForeground: (x: Int, y: Int) -> Boolean): List<PixelRect> }` — used by Task 2.
  - `internal fun BlobDetector.sortReadingOrder(rects: List<PixelRect>): List<PixelRect>` (used internally by `findBlobs`, exposed `internal` for direct testing).

- [ ] **Step 1: Add JUnit 5 to the core module**

Edit `core/build.gradle`. Add to the `dependencies { ... }` block (after the existing `api "io.github.libktx:ktx-log:$ktxVersion"` line):

```groovy
  testImplementation "org.junit.jupiter:junit-jupiter:5.10.2"
```

Then add this after the `jar { ... }` block at the end of the file:

```groovy
test {
  useJUnitPlatform()
}
```

- [ ] **Step 2: Write the failing tests**

Create `core/src/test/kotlin/io/github/ages/BlobDetectorTest.kt`:

```kotlin
package io.github.ages

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BlobDetectorTest {

    @Test
    fun `finds a single connected blob and returns its bounding box`() {
        // 5x5 grid, foreground square from (1,1) to (3,3)
        val blobs = BlobDetector.findBlobs(width = 5, height = 5, minBlobArea = 1) { x, y ->
            x in 1..3 && y in 1..3
        }
        assertEquals(1, blobs.size)
        assertEquals(PixelRect(1, 1, 3, 3), blobs[0])
    }

    @Test
    fun `finds two separate blobs`() {
        // Two 2x2 squares, far apart: (0,0)-(1,1) and (3,3)-(4,4)
        val blobs = BlobDetector.findBlobs(width = 5, height = 5, minBlobArea = 1) { x, y ->
            (x in 0..1 && y in 0..1) || (x in 3..4 && y in 3..4)
        }
        assertEquals(2, blobs.size)
        assertEquals(PixelRect(0, 0, 1, 1), blobs[0])
        assertEquals(PixelRect(3, 3, 4, 4), blobs[1])
    }

    @Test
    fun `filters out blobs smaller than minBlobArea`() {
        // A 1x1 "label" blob at (0,0) and a 4x4 "character" blob at (2,2)-(5,5)
        val blobs = BlobDetector.findBlobs(width = 8, height = 8, minBlobArea = 10) { x, y ->
            (x == 0 && y == 0) || (x in 2..5 && y in 2..5)
        }
        assertEquals(1, blobs.size)
        assertEquals(PixelRect(2, 2, 5, 5), blobs[0])
    }

    @Test
    fun `sorts blobs in reading order across two rows`() {
        // Row 2 (bottom, higher minY) inserted first to prove sorting, not insertion order, wins.
        // Row 2: two blobs at y=10..14
        // Row 1: two blobs at y=0..4
        val blobs = BlobDetector.findBlobs(width = 20, height = 20, minBlobArea = 1) { x, y ->
            (x in 8..9 && y in 10..14) ||  // row 2, right
                (x in 0..1 && y in 10..14) ||  // row 2, left
                (x in 8..9 && y in 0..4) ||    // row 1, right
                (x in 0..1 && y in 0..4)       // row 1, left
        }
        assertEquals(4, blobs.size)
        assertEquals(PixelRect(0, 0, 1, 4), blobs[0])    // row 1, left
        assertEquals(PixelRect(8, 0, 9, 4), blobs[1])    // row 1, right
        assertEquals(PixelRect(0, 10, 1, 14), blobs[2])  // row 2, left
        assertEquals(PixelRect(8, 10, 9, 14), blobs[3])  // row 2, right
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `./gradlew :core:test --tests "io.github.ages.BlobDetectorTest"`
Expected: FAIL — compilation error, `BlobDetector` / `PixelRect` unresolved.

- [ ] **Step 4: Implement `BlobDetector.kt`**

Create `core/src/main/kotlin/io/github/ages/BlobDetector.kt`:

```kotlin
package io.github.ages

data class PixelRect(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int) {
    val width: Int get() = maxX - minX + 1
    val height: Int get() = maxY - minY + 1
    val area: Int get() = width * height
}

/**
 * Finds connected regions of "foreground" pixels in a width x height grid using
 * 8-connectivity flood fill, and returns their bounding boxes sorted in reading
 * order (top-to-bottom, left-to-right within a row).
 */
object BlobDetector {

    fun findBlobs(width: Int, height: Int, minBlobArea: Int, isForeground: (x: Int, y: Int) -> Boolean): List<PixelRect> {
        val visited = BooleanArray(width * height)
        val blobs = mutableListOf<PixelRect>()

        for (startY in 0 until height) {
            for (startX in 0 until width) {
                val startIndex = startY * width + startX
                if (visited[startIndex] || !isForeground(startX, startY)) continue

                var minX = startX
                var maxX = startX
                var minY = startY
                var maxY = startY

                val stack = ArrayDeque<Int>()
                stack.addLast(startIndex)
                visited[startIndex] = true

                while (stack.isNotEmpty()) {
                    val index = stack.removeLast()
                    val x = index % width
                    val y = index / width

                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y

                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nx = x + dx
                            val ny = y + dy
                            if (nx !in 0 until width || ny !in 0 until height) continue
                            val nIndex = ny * width + nx
                            if (visited[nIndex] || !isForeground(nx, ny)) continue
                            visited[nIndex] = true
                            stack.addLast(nIndex)
                        }
                    }
                }

                val rect = PixelRect(minX, minY, maxX, maxY)
                if (rect.area >= minBlobArea) blobs.add(rect)
            }
        }

        return sortReadingOrder(blobs)
    }

    internal fun sortReadingOrder(rects: List<PixelRect>): List<PixelRect> {
        val byTop = rects.sortedBy { it.minY }
        val rows = mutableListOf<MutableList<PixelRect>>()

        for (rect in byTop) {
            val lastRow = rows.lastOrNull()
            val fitsLastRow = lastRow != null && lastRow.any { existing ->
                rect.minY <= existing.maxY && rect.maxY >= existing.minY
            }
            if (fitsLastRow) {
                lastRow!!.add(rect)
            } else {
                rows.add(mutableListOf(rect))
            }
        }

        return rows.flatMap { row -> row.sortedBy { it.minX } }
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew :core:test --tests "io.github.ages.BlobDetectorTest"`
Expected: PASS (4 tests)

- [ ] **Step 6: Commit**

```bash
git add core/build.gradle core/src/main/kotlin/io/github/ages/BlobDetector.kt core/src/test/kotlin/io/github/ages/BlobDetectorTest.kt
git commit -m "Add BlobDetector for connected-region sprite-frame detection"
```

---

## Task 2: Sprite Sheet Slicing (`VictorSpriteSheet.kt`)

**Files:**
- Create: `core/src/main/kotlin/io/github/ages/VictorSpriteSheet.kt`
- Test: `core/src/test/kotlin/io/github/ages/VictorSpriteSheetTest.kt`

**Interfaces:**
- Consumes: `PixelRect`, `BlobDetector.findBlobs` (Task 1).
- Produces:
  - `enum class Movement { STAND, WALK, CROUCH, JUMP, FIRE_SPELL, WATER_SPELL, WIND_SPELL, EARTH_SPELL, SWORD_VERTICAL, SWORD_HORIZONTAL, DEFEND, DASH, TAKE_DAMAGE }` — used by Task 3 and Task 4.
  - `object VictorSpriteSheet { fun load(): Map<Movement, List<TextureRegion>> }` — used by Task 4 (`PhaseOneScreen`). Requires a live Gdx app context; not called from tests.
  - `internal fun VictorSpriteSheet.isBackgroundColor(r: Int, g: Int, b: Int, referenceR: Int, referenceG: Int, referenceB: Int, tolerance: Int): Boolean`
  - `internal fun VictorSpriteSheet.cellToPixelRect(cell: FractionalCell, sheetWidth: Int, sheetHeight: Int): PixelRect`
  - `data class FractionalCell(val movement: Movement, val xFrac: Float, val yFrac: Float, val wFrac: Float, val hFrac: Float)`

- [ ] **Step 1: Write the failing tests**

Create `core/src/test/kotlin/io/github/ages/VictorSpriteSheetTest.kt`:

```kotlin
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
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :core:test --tests "io.github.ages.VictorSpriteSheetTest"`
Expected: FAIL — compilation error, `VictorSpriteSheet` / `FractionalCell` unresolved.

- [ ] **Step 3: Implement `VictorSpriteSheet.kt`**

Create `core/src/main/kotlin/io/github/ages/VictorSpriteSheet.kt`:

```kotlin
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
    private const val MIN_BLOB_AREA = 400 // pixels; filters out printed text labels
    private const val COLOR_TOLERANCE = 24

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

        val referencePixel = pixmap.getPixel(0, 0)
        val referenceR = (referencePixel ushr 24) and 0xff
        val referenceG = (referencePixel ushr 16) and 0xff
        val referenceB = (referencePixel ushr 8) and 0xff

        val result = mutableMapOf<Movement, List<TextureRegion>>()

        for (cell in CELLS) {
            val cellRect = cellToPixelRect(cell, pixmap.width, pixmap.height)
            val blobs = BlobDetector.findBlobs(
                width = cellRect.width,
                height = cellRect.height,
                minBlobArea = MIN_BLOB_AREA
            ) { x, y ->
                val pixel = pixmap.getPixel(cellRect.minX + x, cellRect.minY + y)
                val r = (pixel ushr 24) and 0xff
                val g = (pixel ushr 16) and 0xff
                val b = (pixel ushr 8) and 0xff
                !isBackgroundColor(r, g, b, referenceR, referenceG, referenceB, COLOR_TOLERANCE)
            }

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
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :core:test --tests "io.github.ages.VictorSpriteSheetTest"`
Expected: PASS (3 tests)

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/io/github/ages/VictorSpriteSheet.kt core/src/test/kotlin/io/github/ages/VictorSpriteSheetTest.kt
git commit -m "Add VictorSpriteSheet to slice victor.jpg into per-movement frames"
```

---

## Task 3: Player State Machine (`Player.kt`)

**Files:**
- Create: `core/src/main/kotlin/io/github/ages/Player.kt`
- Test: `core/src/test/kotlin/io/github/ages/PlayerTest.kt`

**Interfaces:**
- Consumes: `Movement` enum (Task 2). Takes `Map<Movement, List<TextureRegion>>` (shape produced by `VictorSpriteSheet.load()`) in its constructor.
- Produces:
  - `enum class PlayerState { IDLE, WALKING, CROUCHING, ATTACKING }`
  - `class Player(frames: Map<Movement, List<TextureRegion>>, startX: Float, startY: Float)` with:
    - `val position: com.badlogic.gdx.math.Vector2`
    - `val state: PlayerState` (read-only externally)
    - `fun update(delta: Float, upHeld: Boolean, downHeld: Boolean, shiftPressed: Boolean)`
    - `fun currentFrame(): TextureRegion`
  - Used by Task 4 (`PhaseOneScreen`).

- [ ] **Step 1: Write the failing tests**

Create `core/src/test/kotlin/io/github/ages/PlayerTest.kt`:

```kotlin
package io.github.ages

import com.badlogic.gdx.graphics.g2d.TextureRegion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private fun fakeFrames(): Map<Movement, List<TextureRegion>> =
    Movement.values().associateWith { listOf(TextureRegion(), TextureRegion()) }

class PlayerTest {

    @Test
    fun `starts idle at the given position`() {
        val player = Player(fakeFrames(), startX = 10f, startY = 20f)
        assertEquals(PlayerState.IDLE, player.state)
        assertEquals(10f, player.position.x)
        assertEquals(20f, player.position.y)
    }

    @Test
    fun `holding up walks forward`() {
        val player = Player(fakeFrames(), startX = 0f, startY = 0f)
        player.update(delta = 0.5f, upHeld = true, downHeld = false, shiftPressed = false)
        assertEquals(PlayerState.WALKING, player.state)
        assertEquals(Player.WALK_SPEED * 0.5f, player.position.x)
    }

    @Test
    fun `holding down crouches without moving`() {
        val player = Player(fakeFrames(), startX = 5f, startY = 0f)
        player.update(delta = 0.5f, upHeld = false, downHeld = true, shiftPressed = false)
        assertEquals(PlayerState.CROUCHING, player.state)
        assertEquals(5f, player.position.x)
    }

    @Test
    fun `no input held is idle`() {
        val player = Player(fakeFrames(), startX = 0f, startY = 0f)
        player.update(delta = 0.5f, upHeld = false, downHeld = false, shiftPressed = false)
        assertEquals(PlayerState.IDLE, player.state)
    }

    @Test
    fun `shift triggers attack and it auto-returns to idle after the combo finishes`() {
        val player = Player(fakeFrames(), startX = 0f, startY = 0f)
        player.update(delta = 0f, upHeld = false, downHeld = false, shiftPressed = true)
        assertEquals(PlayerState.ATTACKING, player.state)

        // Attack combo is 2 frames * FRAME_DURATION; well past that with delta = 1f.
        player.update(delta = 1f, upHeld = false, downHeld = false, shiftPressed = false)
        assertEquals(PlayerState.IDLE, player.state)
    }

    @Test
    fun `attack cannot be interrupted by movement input`() {
        val player = Player(fakeFrames(), startX = 0f, startY = 0f)
        player.update(delta = 0f, upHeld = false, downHeld = false, shiftPressed = true)
        assertEquals(PlayerState.ATTACKING, player.state)

        player.update(delta = 0.01f, upHeld = true, downHeld = false, shiftPressed = false)
        assertEquals(PlayerState.ATTACKING, player.state)
        assertTrue(player.position.x == 0f, "position must not advance while attacking")
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :core:test --tests "io.github.ages.PlayerTest"`
Expected: FAIL — compilation error, `Player` / `PlayerState` unresolved.

- [ ] **Step 3: Implement `Player.kt`**

Create `core/src/main/kotlin/io/github/ages/Player.kt`:

```kotlin
package io.github.ages

import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array as GdxArray

enum class PlayerState { IDLE, WALKING, CROUCHING, ATTACKING }

/**
 * Victor's animation + movement state machine. Only IDLE/WALKING/CROUCHING/ATTACKING
 * are driven by input right now; the remaining movements from the sheet (jump, the
 * 4 elemental spells, defend, dash, take damage) are still built into [animations]
 * for future phases to use.
 */
class Player(frames: Map<Movement, List<TextureRegion>>, startX: Float, startY: Float) {

    companion object {
        const val FRAME_DURATION = 0.12f
        const val WALK_SPEED = 120f // pixels per second
    }

    private val animations: Map<Movement, Animation<TextureRegion>> = Movement.values().associateWith { movement ->
        Animation(FRAME_DURATION, toGdxArray(frames.getValue(movement)), Animation.PlayMode.LOOP)
    }

    private val attackAnimation = Animation(
        FRAME_DURATION,
        toGdxArray(frames.getValue(Movement.SWORD_VERTICAL) + frames.getValue(Movement.SWORD_HORIZONTAL)),
        Animation.PlayMode.NORMAL
    )

    val position = Vector2(startX, startY)

    var state = PlayerState.IDLE
        private set

    private var stateTime = 0f

    fun update(delta: Float, upHeld: Boolean, downHeld: Boolean, shiftPressed: Boolean) {
        if (state == PlayerState.ATTACKING) {
            stateTime += delta
            if (attackAnimation.isAnimationFinished(stateTime)) {
                state = PlayerState.IDLE
                stateTime = 0f
            }
            return
        }

        val nextState = when {
            shiftPressed -> PlayerState.ATTACKING
            upHeld -> PlayerState.WALKING
            downHeld -> PlayerState.CROUCHING
            else -> PlayerState.IDLE
        }

        stateTime = if (nextState != state) 0f else stateTime + delta
        state = nextState

        if (state == PlayerState.WALKING) {
            position.x += WALK_SPEED * delta
        }
    }

    fun currentFrame(): TextureRegion = when (state) {
        PlayerState.IDLE -> animations.getValue(Movement.STAND).getKeyFrame(stateTime)
        PlayerState.WALKING -> animations.getValue(Movement.WALK).getKeyFrame(stateTime)
        PlayerState.CROUCHING -> animations.getValue(Movement.CROUCH).getKeyFrame(stateTime)
        PlayerState.ATTACKING -> attackAnimation.getKeyFrame(stateTime)
    }
}

private fun toGdxArray(regions: List<TextureRegion>): GdxArray<TextureRegion> {
    val array = GdxArray<TextureRegion>()
    regions.forEach { array.add(it) }
    return array
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :core:test --tests "io.github.ages.PlayerTest"`
Expected: PASS (6 tests)

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/io/github/ages/Player.kt core/src/test/kotlin/io/github/ages/PlayerTest.kt
git commit -m "Add Player animation/movement state machine"
```

---

## Task 4: Mock Gameplay Screen (`PhaseOneScreen.kt`)

**Files:**
- Create: `core/src/main/kotlin/io/github/ages/PhaseOneScreen.kt`

**Interfaces:**
- Consumes: `VictorSpriteSheet.load()`, `Player` (Tasks 2–3), `Main` (existing).
- Produces: `class PhaseOneScreen(private val game: Main) : KtxScreen` — registered in Task 5 (`Main.kt`), navigated to from Task 6 (`StoryScreen.kt`).

No unit tests — this is a rendering/input-polling screen (consistent with `FirstScreen`/`StoryScreen`/`ConfigScreen`, none of which have tests either); verified manually in Task 7.

- [ ] **Step 1: Implement `PhaseOneScreen.kt`**

Create `core/src/main/kotlin/io/github/ages/PhaseOneScreen.kt`:

```kotlin
package io.github.ages

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import ktx.app.KtxScreen
import ktx.log.logger

private val logger = logger<PhaseOneScreen>()

/**
 * Mock environment for the first phase: a flat placeholder ground used only to test
 * Victor's movement mechanics (walk/crouch/attack), not real level art.
 */
class PhaseOneScreen(private val game: Main) : KtxScreen {

    private val camera = OrthographicCamera()
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()

    private var screenWidth = 0f
    private var screenHeight = 0f
    private var groundY = 0f

    private var player: Player? = null

    override fun show() {
        logger.info { "Starting Phase One (mock) Screen" }
        resize(Gdx.graphics.width, Gdx.graphics.height)
        val frames = VictorSpriteSheet.load()
        player = Player(frames, startX = 80f, startY = groundY)
    }

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        screenWidth = width.toFloat()
        screenHeight = height.toFloat()
        camera.setToOrtho(false, screenWidth, screenHeight)
        groundY = screenHeight * 0.15f
        player?.position?.y = groundY
    }

    override fun render(delta: Float) {
        handleInput(delta)
        camera.update()

        Gdx.gl.glClearColor(0.5f, 0.75f, 0.95f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.35f, 0.55f, 0.3f, 1f)
        shapes.rect(0f, 0f, screenWidth, groundY)
        shapes.color = Color(0.2f, 0.35f, 0.18f, 1f)
        shapes.rect(0f, groundY - 4f, screenWidth, 4f)
        shapes.end()

        val currentPlayer = player ?: return
        batch.projectionMatrix = camera.combined
        batch.begin()
        val frame = currentPlayer.currentFrame()
        val frameHeight = 140f
        val frameWidth = if (frame.regionHeight > 0) frameHeight * frame.regionWidth / frame.regionHeight else frameHeight
        batch.draw(frame, currentPlayer.position.x, currentPlayer.position.y, frameWidth, frameHeight)
        batch.end()
    }

    private fun handleInput(delta: Float) {
        val upHeld = Gdx.input.isKeyPressed(Input.Keys.UP)
        val downHeld = Gdx.input.isKeyPressed(Input.Keys.DOWN)
        val shiftPressed = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) ||
            Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)
        player?.update(delta, upHeld, downHeld, shiftPressed)
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
    }
}
```

- [ ] **Step 2: Verify it compiles**

Run: `./gradlew :core:compileKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add core/src/main/kotlin/io/github/ages/PhaseOneScreen.kt
git commit -m "Add PhaseOneScreen mock environment for testing Victor's movement"
```

---

## Task 5: Fix `FirstScreen`, Add `stopMusic()`, Register `PhaseOneScreen`

**Files:**
- Modify: `core/src/main/kotlin/io/github/ages/FirstScreen.kt:62` (typo fix), add `stopMusic()` method
- Modify: `core/src/main/kotlin/io/github/ages/Main.kt`

**Interfaces:**
- Consumes: `PhaseOneScreen` (Task 4).
- Produces: `fun FirstScreen.stopMusic()` (public method), consumed by Task 6's `StoryScreen` click handler.

- [ ] **Step 1: Fix the `try hh{` typo**

In `core/src/main/kotlin/io/github/ages/FirstScreen.kt`, line 62 currently reads:

```kotlin
        try hh{
```

Replace it with:

```kotlin
        try {
```

- [ ] **Step 2: Add `stopMusic()`**

In `core/src/main/kotlin/io/github/ages/FirstScreen.kt`, add this method right before `override fun dispose() {` (currently line 340):

```kotlin
    /** Para a musica do menu; usado quando a StoryScreen inicia o jogo. */
    fun stopMusic() {
        music?.stop()
    }

```

- [ ] **Step 3: Register `PhaseOneScreen` in `Main.kt`**

Replace the contents of `core/src/main/kotlin/io/github/ages/Main.kt`:

```kotlin
package io.github.ages

import ktx.app.KtxGame
import ktx.app.KtxScreen

class Main : KtxGame<KtxScreen>() {
    override fun create() {
        addScreen(FirstScreen(this))
        addScreen(ConfigScreen(this))
        addScreen(StoryScreen(this))
        addScreen(PhaseOneScreen(this))
        setScreen<FirstScreen>()
    }
}
```

- [ ] **Step 4: Verify the project builds**

Run: `./gradlew :core:compileKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/io/github/ages/FirstScreen.kt core/src/main/kotlin/io/github/ages/Main.kt
git commit -m "Fix FirstScreen syntax error, add stopMusic(), register PhaseOneScreen"
```

---

## Task 6: Wire `StoryScreen` to Launch Phase One

**Files:**
- Modify: `core/src/main/kotlin/io/github/ages/StoryScreen.kt:647-648` (button label), `:675-682` (click handler)
- Test: `core/src/test/kotlin/io/github/ages/StoryScreenTest.kt`

**Interfaces:**
- Consumes: `PhaseOneScreen` (Task 4), `FirstScreen.stopMusic()` (Task 5).
- Produces: `internal fun nextButtonLabel(currentSlideIndex: Int, lastSlideIndex: Int): String` (top-level function in `StoryScreen.kt`).

- [ ] **Step 1: Write the failing test**

Create `core/src/test/kotlin/io/github/ages/StoryScreenTest.kt`:

```kotlin
package io.github.ages

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StoryScreenTest {

    @Test
    fun `shows Avancar before the last slide`() {
        assertEquals("Avançar", nextButtonLabel(currentSlideIndex = 0, lastSlideIndex = 15))
    }

    @Test
    fun `shows Iniciar o Jogo on the last slide`() {
        assertEquals("Iniciar o Jogo", nextButtonLabel(currentSlideIndex = 15, lastSlideIndex = 15))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests "io.github.ages.StoryScreenTest"`
Expected: FAIL — compilation error, `nextButtonLabel` unresolved.

- [ ] **Step 3: Add `nextButtonLabel` and use it in `render()`**

In `core/src/main/kotlin/io/github/ages/StoryScreen.kt`, add this top-level function right after the `private val logger = logger<StoryScreen>()` line (line 17):

```kotlin

internal fun nextButtonLabel(currentSlideIndex: Int, lastSlideIndex: Int): String =
    if (currentSlideIndex >= lastSlideIndex) "Iniciar o Jogo" else "Avançar"
```

Then replace this line (currently line 647):

```kotlin
        val nextLabel = if (currentSlideIndex == slides.size - 1) "Concluir" else "Avançar"
```

with:

```kotlin
        val nextLabel = nextButtonLabel(currentSlideIndex, slides.size - 1)
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests "io.github.ages.StoryScreenTest"`
Expected: PASS (2 tests)

- [ ] **Step 5: Update the click handler to stop music and open `PhaseOneScreen`**

In `core/src/main/kotlin/io/github/ages/StoryScreen.kt`, replace the `nextButton` branch inside `handleInput()` (currently lines 675-682):

```kotlin
            nextButton.contains(x, y) -> {
                if (currentSlideIndex < slides.size - 1) {
                    currentSlideIndex++
                } else {
                    // Chegou ao fim do prologo: retorna para a tela inicial
                    game.setScreen<FirstScreen>()
                }
            }
```

with:

```kotlin
            nextButton.contains(x, y) -> {
                if (currentSlideIndex < slides.size - 1) {
                    currentSlideIndex++
                } else {
                    // Chegou ao fim do prologo: para a musica do menu e inicia o jogo
                    game.getScreen<FirstScreen>().stopMusic()
                    game.setScreen<PhaseOneScreen>()
                }
            }
```

- [ ] **Step 6: Run the full test suite and verify the project builds**

Run: `./gradlew :core:test`
Expected: BUILD SUCCESSFUL, all tests (BlobDetector, VictorSpriteSheet, Player, StoryScreen) pass.

Run: `./gradlew :core:compileKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add core/src/main/kotlin/io/github/ages/StoryScreen.kt core/src/test/kotlin/io/github/ages/StoryScreenTest.kt
git commit -m "StoryScreen: last slide launches PhaseOneScreen and stops menu music"
```

---

## Task 7: Manual End-to-End Verification

**Files:** none (verification only)

**Interfaces:** none — this task exercises the fully wired app built in Tasks 1-6.

- [ ] **Step 1: Launch the desktop app**

Use the `run` skill (or `./gradlew :lwjgl3:run` directly) to start the game.

- [ ] **Step 2: Walk the story flow to the last slide**

From the main menu, click "Iniciar Jogo" to enter `StoryScreen`, then click "Avançar" repeatedly until reaching the last slide (slide 16, "A ORDEM DOS DEZ — O PRÓLOGO"). Confirm the advance button now reads "Iniciar o Jogo" instead of "Concluir", and that the label fits inside the button without visibly overflowing.

- [ ] **Step 3: Confirm the transition into `PhaseOneScreen`**

Click "Iniciar o Jogo". Confirm the background menu music stops and the mock ground (sky-blue background, green ground band) appears with Victor visible standing on it.

- [ ] **Step 4: Verify slicing and calibrate if needed**

Visually compare what's rendered for Victor's idle pose against group 1 ("Stand (Active)") on `assets/sprite_sheet/persons/victor.jpg`. If the frame looks cropped, includes neighboring-group artifacts, or is empty/blank:
- Adjust the relevant `FractionalCell` entries in `VictorSpriteSheet.CELLS` (`core/src/main/kotlin/io/github/ages/VictorSpriteSheet.kt`).
- Re-run `./gradlew :core:compileKotlin` and relaunch to check again.
- Repeat until the idle pose, walk cycle, crouch pose, and sword-attack poses all visually match their groups on the sheet.

- [ ] **Step 5: Verify input**

With `PhaseOneScreen` focused:
- Hold the Up arrow key — confirm Victor plays a walking animation and moves right across the ground.
- Release Up, hold the Down arrow key — confirm Victor shows the crouching pose and does not move.
- Release Down, press Shift — confirm Victor plays the sword-attack animation (vertical swing into horizontal swing) and automatically returns to idle afterward.

- [ ] **Step 6: Report results**

If any check in Steps 2-5 fails, note exactly what was observed (which key, what happened vs. expected) — do not mark this task complete until all checks pass or the discrepancy has been discussed with the user.
