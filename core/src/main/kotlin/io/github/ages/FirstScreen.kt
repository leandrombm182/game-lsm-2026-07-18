package io.github.ages

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Rectangle
import ktx.app.KtxScreen
import ktx.log.logger

private val logger = logger<FirstScreen>()

/** First screen of the application. Displayed after the application is created.  */
class FirstScreen(private val game: Main) : KtxScreen {

    private val camera = OrthographicCamera()
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()
    private val font = BitmapFont().apply { data.setScale(2f) }
    private val layout = GlyphLayout()

    private val configButton = Rectangle()
    private val exitButton = Rectangle()

    private var screenWidth = 0f
    private var screenHeight = 0f

    override fun show() {
        logger.info { "First screen" }
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    override fun render(delta: Float) {
        handleInput()

        camera.update()

        Gdx.gl.glClearColor(0.12f, 0.12f, 0.14f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.15f, 0.45f, 0.8f, 1f)
        shapes.rect(configButton.x, configButton.y, configButton.width, configButton.height)
        shapes.color = Color(0.8f, 0.25f, 0.25f, 1f)
        shapes.rect(exitButton.x, exitButton.y, exitButton.width, exitButton.height)
        shapes.end()

        batch.projectionMatrix = camera.combined
        batch.begin()
        drawButtonLabel("Configuracoes", configButton)
        drawButtonLabel("Sair", exitButton)
        batch.end()
    }

    private fun drawButtonLabel(text: String, rect: Rectangle) {
        font.data.setScale(2f)
        layout.setText(font, text)
        font.draw(
            batch,
            layout,
            rect.x + (rect.width - layout.width) / 2f,
            rect.y + (rect.height + layout.height) / 2f
        )
    }

    private fun handleInput() {
        if (!Gdx.input.justTouched()) return
        val x = Gdx.input.x.toFloat()
        val y = screenHeight - Gdx.input.y.toFloat()
        when {
            configButton.contains(x, y) -> game.setScreen<ConfigScreen>()
            exitButton.contains(x, y) -> Gdx.app.exit()
        }
    }

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        screenWidth = width.toFloat()
        screenHeight = height.toFloat()
        camera.setToOrtho(false, screenWidth, screenHeight)
        val btnW = 260f
        val btnH = 70f
        configButton.set((screenWidth - btnW) / 2f, (screenHeight - btnH) / 2f + 50f, btnW, btnH)
        exitButton.set((screenWidth - btnW) / 2f, (screenHeight - btnH) / 2f - 50f, btnW, btnH)
    }

    override fun pause() {
    }

    override fun resume() {
    }

    override fun hide() {
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
    }
}
