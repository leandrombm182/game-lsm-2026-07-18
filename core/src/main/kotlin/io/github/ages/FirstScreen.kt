package io.github.ages

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Rectangle
import ktx.app.KtxScreen
import ktx.log.logger
import com.badlogic.gdx.audio.Music

private val logger = logger<FirstScreen>()

/** First screen of the application. Displayed after the application is created.  */
class FirstScreen(private val game: Main) : KtxScreen {
    private var music: Music? = null
    private val camera = OrthographicCamera()
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()
    private val font = BitmapFont().apply { data.setScale(2f) }
    private val layout = GlyphLayout()

    private val startButton = Rectangle()
    private val configButton = Rectangle()
    private val exitButton = Rectangle()

    private var screenWidth = 0f
    private var screenHeight = 0f

    // Camadas do cenario (fatiadas de Main.png em tempo de execucao)
    private var background: Texture? = null
    private var skyRegion: TextureRegion? = null
    private var mountainsRegion: TextureRegion? = null
    private var villageRegion: TextureRegion? = null

    // Deslocamento horizontal das nuvens (esquerda -> direita)
    private var cloudScroll = 0f
    private val cloudSpeed = 40f

    override fun show() {
        logger.info { "First screen" }
        try {
            val victorFile = Gdx.files.internal("sprite_sheet/persons/victor.jpg")
            if (victorFile.exists()) {
                val t = Texture(victorFile)
                logger.info { "Victor texture dimensions: ${t.width} x ${t.height}" }
                t.dispose()
            } else {
                logger.info { "Victor texture not found at: ${victorFile.path()}" }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error reading victor.jpg size" }
        }

        try {
            music = Gdx.audio.newMusic(Gdx.files.internal("songs/main_song.mp3")).apply {
                isLooping = true
                volume = GameConfig.volume / 100f
            }
            music?.play()
        } catch (e: Exception) {
            Gdx.app.log("Main", "Error loading main menu music", e)
        }

        loadScenery()
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    /**
     * Carrega Main.png e separa as tres faixas de conteudo (ceu, montanhas e casas),
     * que estao isoladas por regioes transparentes na imagem original.
     */
    private fun loadScenery() {
        if (background != null) return
        val file = Gdx.files.internal("Main.png")
        val texture = Texture(file).apply {
            setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        }
        background = texture

        val pixmap = Pixmap(file)
        val bands = detectBands(pixmap)
        pixmap.dispose()

        logger.info { "Cenario: ${bands.size} faixas detectadas -> " +
            bands.joinToString { "(${it.minX},${it.minY} ${it.width}x${it.height})" } }

        // Faixas ordenadas de cima para baixo: ceu, montanhas, casas.
        skyRegion = bands.getOrNull(0)?.toRegion(texture)
        mountainsRegion = bands.getOrNull(1)?.toRegion(texture)
        villageRegion = bands.getOrNull(bands.size - 1)?.toRegion(texture)
    }

    private class Band(var minX: Int, var minY: Int, var maxX: Int, var maxY: Int) {
        val width get() = maxX - minX + 1
        val height get() = maxY - minY + 1
        fun toRegion(texture: Texture) = TextureRegion(texture, minX, minY, width, height)
    }

    /**
     * Um pixel e considerado "vao" (nao faz parte do cenario) quando e transparente
     * ou preto - as faixas de Main.png sao separadas por regioes pretas opacas.
     */
    private fun isBackground(pixel: Int): Boolean {
        val a = pixel and 0xff
        if (a <= 16) return true
        val r = (pixel ushr 24) and 0xff
        val g = (pixel ushr 16) and 0xff
        val b = (pixel ushr 8) and 0xff
        return r <= 16 && g <= 16 && b <= 16
    }

    /**
     * Separa Main.png nas faixas do cenario. Primeiro isola blocos de conteudo (separados
     * por vaos transparentes/pretos) e, em seguida, quebra um bloco quando existe um "vale"
     * de baixa cobertura no meio dele - o caso das montanhas e das casas, que so ficam
     * ligadas pela arvore alta que atravessa o vao entre as duas.
     */
    private fun detectBands(pixmap: Pixmap): List<Band> {
        val w = pixmap.width
        val h = pixmap.height
        val step = 8 // amostragem horizontal

        // Cobertura de conteudo por linha, em porcentagem (0..100).
        val coverage = IntArray(h)
        for (y in 0 until h) {
            var c = 0
            var x = 0
            while (x < w) {
                if (!isBackground(pixmap.getPixel(x, y))) c++
                x += step
            }
            coverage[y] = c * step * 100 / w
        }

        val gapTolerance = (h * 0.01f).toInt().coerceAtLeast(2)
        val bands = mutableListOf<Band>()
        var y = 0
        while (y < h) {
            if (coverage[y] == 0) { y++; continue }
            val startY = y
            var endY = y
            var gap = 0
            var z = y
            while (z < h) {
                if (coverage[z] > 0) { endY = z; gap = 0 } else {
                    gap++
                    if (gap > gapTolerance) break
                }
                z++
            }
            // Divide o bloco em vales de baixa cobertura entre segmentos densos.
            for ((s, e) in splitAtValleys(coverage, startY, endY)) {
                addBand(pixmap, s, e)?.let { bands.add(it) }
            }
            y = z
        }
        return bands
    }

    /**
     * Dentro de [startY, endY], localiza vales de baixa cobertura que separam segmentos
     * densos e devolve os intervalos de linhas resultantes. Sem vales, devolve o bloco inteiro.
     */
    private fun splitAtValleys(coverage: IntArray, startY: Int, endY: Int): List<Pair<Int, Int>> {
        val dense = 55   // limite para considerar uma linha "densa"
        val valley = 40  // cobertura maxima aceita no fundo de um vale
        val cuts = mutableListOf<Int>()
        var prevDenseEnd = -1
        var y = startY
        while (y <= endY) {
            if (coverage[y] >= dense) {
                if (prevDenseEnd >= 0 && y - prevDenseEnd > 1) {
                    // Ha um vale entre o segmento denso anterior e este; corta no minimo.
                    var minY = prevDenseEnd + 1
                    for (v in prevDenseEnd + 1 until y) if (coverage[v] < coverage[minY]) minY = v
                    if (coverage[minY] <= valley) cuts.add(minY)
                }
                prevDenseEnd = y
            }
            y++
        }
        if (cuts.isEmpty()) return listOf(startY to endY)

        val ranges = mutableListOf<Pair<Int, Int>>()
        var from = startY
        for (cut in cuts) {
            ranges.add(from to cut - 1)
            from = cut
        }
        ranges.add(from to endY)
        return ranges
    }

    /** Cria uma faixa recortando as margens de vao (esquerda/direita) do intervalo de linhas. */
    private fun addBand(pixmap: Pixmap, startY: Int, endY: Int): Band? {
        val w = pixmap.width
        var minX = w
        var maxX = -1
        for (ry in startY..endY) {
            var rx = 0
            while (rx < w) {
                if (!isBackground(pixmap.getPixel(rx, ry))) {
                    if (rx < minX) minX = rx
                    if (rx > maxX) maxX = rx
                }
                rx++
            }
        }
        return if (maxX >= minX) Band(minX, startY, maxX, endY) else null
    }

    override fun render(delta: Float) {
        handleInput()

        camera.update()
        cloudScroll += cloudSpeed * delta

        Gdx.gl.glClearColor(0.12f, 0.12f, 0.14f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = camera.combined
        batch.begin()
        drawScenery()
        batch.end()

        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.18f, 0.58f, 0.38f, 1f) // Verde esmeralda para Iniciar
        shapes.rect(startButton.x, startButton.y, startButton.width, startButton.height)
        shapes.color = Color(0.15f, 0.45f, 0.8f, 1f)
        shapes.rect(configButton.x, configButton.y, configButton.width, configButton.height)
        shapes.color = Color(0.8f, 0.25f, 0.25f, 1f)
        shapes.rect(exitButton.x, exitButton.y, exitButton.width, exitButton.height)
        shapes.end()

        batch.projectionMatrix = camera.combined
        batch.begin()
        drawButtonLabel("Iniciar Jogo", startButton)
        drawButtonLabel("Configuracoes", configButton)
        drawButtonLabel("Sair", exitButton)
        batch.end()
    }

    /**
     * Desenha o cenario em camadas: ceu ao fundo (rolando da esquerda para a direita e
     * repetido para nao deixar espacos vazios), montanhas na frente do ceu e casas na frente
     * das montanhas.
     */
    private fun drawScenery() {
        val sky = skyRegion
        val mountains = mountainsRegion
        val village = villageRegion

        // Ceu: preenche toda a tela e rola da esquerda para a direita, repetido para nao
        // deixar espacos vazios.
        if (sky != null) {
            val tileW = screenHeight * sky.regionWidth / sky.regionHeight
            if (tileW > 0f) {
                val offset = cloudScroll % tileW
                var x = offset - tileW
                while (x < screenWidth) {
                    batch.draw(sky, x, 0f, tileW, screenHeight)
                    x += tileW
                }
            }
        }

        // Altura das casas (largura total, ancoradas na base da tela).
        val villageHeight = if (village != null)
            screenWidth * village.regionHeight / village.regionWidth else 0f

        // Montanhas: largura total, na linha do horizonte das casas. A base fica atras
        // dos telhados/arvores e o topo aparece acima das casas, com o ceu ao fundo.
        if (mountains != null) {
            val mh = screenWidth * mountains.regionHeight / mountains.regionWidth
            val horizon = if (villageHeight > 0f) villageHeight else screenHeight * 0.4f
            val mountainsBottom = horizon - mh * 0.6f
            batch.draw(mountains, 0f, mountainsBottom, screenWidth, mh)
        }

        // Casas por cima das montanhas.
        if (village != null) {
            batch.draw(village, 0f, 0f, screenWidth, villageHeight)
        }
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
            startButton.contains(x, y) -> game.setScreen<StoryScreen>()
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
        val centerY = screenHeight / 2f

        startButton.set((screenWidth - btnW) / 2f, centerY + 80f, btnW, btnH)
        configButton.set((screenWidth - btnW) / 2f, centerY - 10f, btnW, btnH)
        exitButton.set((screenWidth - btnW) / 2f, centerY - 100f, btnW, btnH)
    }

    override fun pause() {
    }

    override fun resume() {
    }

    override fun hide() {
    }

    /** Para a musica do menu; usado quando a StoryScreen inicia o jogo. */
    fun stopMusic() {
        music?.stop()
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
        background?.dispose()
        music?.dispose()
    }
}
