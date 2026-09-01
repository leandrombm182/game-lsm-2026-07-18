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
        if (player == null) {
            val frames = VictorSpriteSheet.load()
            player = Player(frames, startX = 80f, startY = groundY)
        }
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
        currentPlayer.position.x = currentPlayer.position.x.coerceIn(0f, (screenWidth - frameWidth).coerceAtLeast(0f))
        batch.draw(frame, currentPlayer.position.x, currentPlayer.position.y, frameWidth, frameHeight)
        batch.end()
    }

    private fun handleInput(delta: Float) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.setScreen<FirstScreen>()
            return
        }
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
