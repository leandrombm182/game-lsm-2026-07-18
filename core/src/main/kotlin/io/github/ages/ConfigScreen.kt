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

/** Tela de configuracoes: fundo azul, titulo e botoes de brilho/volume. */
class ConfigScreen(private val game: Main) : KtxScreen {

    private val camera = OrthographicCamera()
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()
    private val font = BitmapFont().apply { data.setScale(2f) }
    private val layout = GlyphLayout()

    private val background = Color(0.09f, 0.32f, 0.65f, 1f)

    // Botoes: brilho, volume e voltar.
    private val brightnessMinus = Rectangle()
    private val brightnessPlus = Rectangle()
    private val volumeMinus = Rectangle()
    private val volumePlus = Rectangle()
    private val backButton = Rectangle()

    private var screenWidth = 0f
    private var screenHeight = 0f

    override fun show() {
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        screenWidth = width.toFloat()
        screenHeight = height.toFloat()
        camera.setToOrtho(false, screenWidth, screenHeight)
        layoutButtons()
    }

    private fun layoutButtons() {
        val btnW = 70f
        val btnH = 60f
        val centerX = screenWidth / 2f

        // Linha do brilho.
        val brightnessY = screenHeight * 0.60f
        brightnessMinus.set(centerX - 160f, brightnessY, btnW, btnH)
        brightnessPlus.set(centerX + 90f, brightnessY, btnW, btnH)

        // Linha do volume.
        val volumeY = screenHeight * 0.40f
        volumeMinus.set(centerX - 160f, volumeY, btnW, btnH)
        volumePlus.set(centerX + 90f, volumeY, btnW, btnH)

        // Botao voltar.
        backButton.set(centerX - 90f, screenHeight * 0.15f, 180f, btnH)
    }

    override fun render(delta: Float) {
        handleInput()

        camera.update()

        // Fundo azul.
        Gdx.gl.glClearColor(background.r, background.g, background.b, background.a)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        // Desenha os retangulos dos botoes.
        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.15f, 0.45f, 0.8f, 1f)
        drawButton(brightnessMinus)
        drawButton(brightnessPlus)
        drawButton(volumeMinus)
        drawButton(volumePlus)
        shapes.color = Color(0.8f, 0.25f, 0.25f, 1f)
        drawButton(backButton)
        shapes.end()

        // Textos.
        batch.projectionMatrix = camera.combined
        batch.begin()
        drawCentered("CONFIGURACOES", screenWidth / 2f, screenHeight * 0.85f, 2.6f)

        drawCentered("Brilho: ${GameConfig.brightness}", screenWidth / 2f, screenHeight * 0.72f, 2f)
        drawButtonLabel("-", brightnessMinus)
        drawButtonLabel("+", brightnessPlus)

        drawCentered("Volume: ${GameConfig.volume}", screenWidth / 2f, screenHeight * 0.52f, 2f)
        drawButtonLabel("-", volumeMinus)
        drawButtonLabel("+", volumePlus)

        drawButtonLabel("Voltar", backButton)
        batch.end()
    }

    private fun drawButton(rect: Rectangle) {
        shapes.rect(rect.x, rect.y, rect.width, rect.height)
    }

    private fun drawCentered(text: String, x: Float, y: Float, scale: Float) {
        font.data.setScale(scale)
        layout.setText(font, text)
        font.draw(batch, layout, x - layout.width / 2f, y + layout.height / 2f)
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
        // Coordenada Y invertida (touch tem origem no topo).
        val y = screenHeight - Gdx.input.y.toFloat()

        when {
            brightnessMinus.contains(x, y) -> GameConfig.brightness -= 10
            brightnessPlus.contains(x, y) -> GameConfig.brightness += 10
            volumeMinus.contains(x, y) -> GameConfig.volume -= 10
            volumePlus.contains(x, y) -> GameConfig.volume += 10
            backButton.contains(x, y) -> game.setScreen<FirstScreen>()
        }
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
    }
}
