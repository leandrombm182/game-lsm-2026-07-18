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
