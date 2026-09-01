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
