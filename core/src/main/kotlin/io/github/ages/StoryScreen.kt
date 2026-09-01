package io.github.ages

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.utils.Align
import ktx.app.KtxScreen
import ktx.log.logger

private val logger = logger<StoryScreen>()

internal fun nextButtonLabel(currentSlideIndex: Int, lastSlideIndex: Int): String =
    if (currentSlideIndex >= lastSlideIndex) "Iniciar o Jogo" else "Avançar"

/**
 * Tela de narrativa do jogo que apresenta o roteiro de "A Ordem dos Dez" utilizando
 * imagens de mock procedimentais (desenhadas dinamicamente com ShapeRenderer)
 * que podem ser facilmente substituidas por arquivos de imagem reais futuramente.
 */
class StoryScreen(private val game: Main) : KtxScreen {

    private val camera = OrthographicCamera()
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()
    private val font = BitmapFont().apply { data.setScale(1.5f) }
    private val titleFont = BitmapFont().apply { data.setScale(2.2f) }
    private val layout = GlyphLayout()

    private var screenWidth = 0f
    private var screenHeight = 0f

    // Retangulos de Layout
    private val imageRect = Rectangle()
    private val textBoxRect = Rectangle()
    private val backToMenuButton = Rectangle()
    private val prevButton = Rectangle()
    private val nextButton = Rectangle()

    // Indice do slide atual
    private var currentSlideIndex = 0

    // Texturas para imagens reais, se existirem
    private val realTextures = mutableMapOf<Int, Texture>()

    data class Slide(
        val title: String,
        val text: String,
        val imagePath: String,
        val mockDraw: (shapes: ShapeRenderer, imageRect: Rectangle) -> Unit
    )

    private val slides = listOf(
        // ==================== PARTE 1: LORE ====================
        Slide(
            title = "1. O REINO E OS DEZ IRMÃOS",
            text = "O Reino de Ellyria e protegido por uma irmandade sagrada: os Dez Irmãos. Apenas os dez primeiros nascidos de uma linhagem real podem carregar o poder. Uma regra absoluta e inquestionável: so a ordem de nascimento importa, sem espaço para o mérito.",
            imagePath = "story/slide_1.jpg",
            mockDraw = { shapes, rect ->
                // Fundo azul noite escuro com estrelas e castelo com 10 orbes dourados
                shapes.color = Color(0.04f, 0.04f, 0.12f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Estrelas
                shapes.color = Color.WHITE
                shapes.circle(rect.x + rect.width * 0.15f, rect.y + rect.height * 0.8f, 2f)
                shapes.circle(rect.x + rect.width * 0.85f, rect.y + rect.height * 0.75f, 2f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.9f, 2f)
                shapes.circle(rect.x + rect.width * 0.25f, rect.y + rect.height * 0.4f, 2f)
                shapes.circle(rect.x + rect.width * 0.75f, rect.y + rect.height * 0.3f, 2f)

                // Castelo simplificado
                shapes.color = Color(0.18f, 0.18f, 0.22f, 1f)
                shapes.rect(rect.x + rect.width * 0.35f, rect.y, rect.width * 0.3f, rect.height * 0.4f)
                shapes.rect(rect.x + rect.width * 0.3f, rect.y, rect.width * 0.08f, rect.height * 0.55f)
                shapes.rect(rect.x + rect.width * 0.62f, rect.y, rect.width * 0.08f, rect.height * 0.55f)
                shapes.triangle(
                    rect.x + rect.width * 0.3f, rect.y + rect.height * 0.55f,
                    rect.x + rect.width * 0.38f, rect.y + rect.height * 0.55f,
                    rect.x + rect.width * 0.34f, rect.y + rect.height * 0.7f
                )
                shapes.triangle(
                    rect.x + rect.width * 0.62f, rect.y + rect.height * 0.55f,
                    rect.x + rect.width * 0.7f, rect.y + rect.height * 0.55f,
                    rect.x + rect.width * 0.66f, rect.y + rect.height * 0.7f
                )

                // 10 Circulos de Poder Dourados orbitando
                shapes.color = Color(1f, 0.85f, 0.1f, 1f)
                for (i in 0 until 10) {
                    val angle = (i * (360f / 10f)) * (Math.PI / 180f)
                    val cx = rect.x + rect.width * 0.5f + (rect.width * 0.22f * Math.cos(angle)).toFloat()
                    val cy = rect.y + rect.height * 0.5f + (rect.height * 0.22f * Math.sin(angle)).toFloat()
                    shapes.circle(cx, cy, 6f)
                }
            }
        ),
        Slide(
            title = "2. A CORRUPÇÃO DO FEITICEIRO",
            text = "O conselheiro mais proximo do rei — seu melhor amigo e confidente — era, na verdade, um feiticeiro ganancioso e maligno em segredo. Anos servindo a coroa apenas alimentaram sua ganancia insaciável, ate consumi-lo por completo na escuridão.",
            imagePath = "story/slide_2.jpg",
            mockDraw = { shapes, rect ->
                // Silhouette sombria de feiticeiro com olhos vermelhos
                shapes.color = Color(0.12f, 0.05f, 0.05f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Corpo em capa
                shapes.color = Color(0.02f, 0.02f, 0.02f, 1f)
                shapes.rect(rect.x + rect.width * 0.38f, rect.y, rect.width * 0.24f, rect.height * 0.45f)
                shapes.triangle(
                    rect.x + rect.width * 0.35f, rect.y + rect.height * 0.45f,
                    rect.x + rect.width * 0.65f, rect.y + rect.height * 0.45f,
                    rect.x + rect.width * 0.5f, rect.y + rect.height * 0.78f
                )

                // Olhos vermelhos brilhantes
                shapes.color = Color.RED
                shapes.circle(rect.x + rect.width * 0.47f, rect.y + rect.height * 0.56f, 4f)
                shapes.circle(rect.x + rect.width * 0.53f, rect.y + rect.height * 0.56f, 4f)
            }
        ),
        Slide(
            title = "3. A MANIPULAÇÃO DA RAINHA",
            text = "Usando de sua confiança na corte, o feiticeiro manipulou a rainha para conceber um filho que não era do rei: o 3º filho. não houve amor ou traicao consciente — apenas magia mental. Depois, ele apagou a memoria da rainha sobre o ocorrido.",
            imagePath = "story/slide_3.jpg",
            mockDraw = { shapes, rect ->
                // Cenario mistico roxo e rainha dormindo
                shapes.color = Color(0.15f, 0.06f, 0.18f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Cama/Almofada
                shapes.color = Color(0.28f, 0.12f, 0.32f, 1f)
                shapes.rect(rect.x + rect.width * 0.25f, rect.y + rect.height * 0.12f, rect.width * 0.5f, rect.height * 0.28f)

                // Perfil da rainha adormecida (circulo e formas simples)
                shapes.color = Color(0.85f, 0.72f, 0.6f, 1f)
                shapes.circle(rect.x + rect.width * 0.4f, rect.y + rect.height * 0.38f, 22f)

                // Cabelo dourado
                shapes.color = Color(0.9f, 0.78f, 0.22f, 1f)
                shapes.rect(rect.x + rect.width * 0.32f, rect.y + rect.height * 0.32f, rect.width * 0.1f, rect.height * 0.14f)

                // Fumaça roxa de esquecimento orbitando a cabeca
                shapes.color = Color(0.55f, 0.18f, 0.75f, 0.6f)
                shapes.circle(rect.x + rect.width * 0.45f, rect.y + rect.height * 0.5f, 25f)
                shapes.circle(rect.x + rect.width * 0.55f, rect.y + rect.height * 0.58f, 38f)
                shapes.circle(rect.x + rect.width * 0.64f, rect.y + rect.height * 0.48f, 20f)
            }
        ),
        Slide(
            title = "4. O 3º FILHO — O BASTARDO QUE NÃO SABE",
            text = "Anos se passaram de seu nascimento... Agora com 16 anos e apesar de carregar o sangue do feiticeiro, o 3º filho nunca manifestou nenhum poder especial. Ele cresceu como um dos filhos 'comuns' da realeza. Alheio a corte, ele não faz parte dos Dez e não faz ideia de que e um bastardo.",
            imagePath = "story/slide_4.jpg",
            mockDraw = { shapes, rect ->
                // Um rapaz comum sob fundo verde/marrom simples, sem poder
                shapes.color = Color(0.18f, 0.22f, 0.15f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Chao simples
                shapes.color = Color(0.12f, 0.15f, 0.1f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height * 0.25f)

                // Garoto com capa simples
                shapes.color = Color(0.8f, 0.65f, 0.55f, 1f) // Cabeca
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.55f, 15f)
                shapes.color = Color(0.25f, 0.38f, 0.55f, 1f) // Tunica azul comum
                shapes.rect(rect.x + rect.width * 0.45f, rect.y + rect.height * 0.25f, rect.width * 0.1f, rect.height * 0.25f)

                // Segurando uma vassoura/graveto
                shapes.color = Color(0.48f, 0.3f, 0.12f, 1f)
                shapes.rect(rect.x + rect.width * 0.53f, rect.y + rect.height * 0.18f, 4f, rect.height * 0.5f)
            }
        ),
        Slide(
            title = "5. O 11º FILHO — DIGNO, MAS EXCLUÍDO",
            text = "Tempos depois nasce o 11º filho na linhagem real. Ao contrario do 3º, ele e verdadeiramente digno e herda o imenso poder magico do sangue. Porem, a lei da irmandade e impiedosa: so os dez primeiros contam. Por pura ordem de nascimento, ele e renegado.",
            imagePath = "story/slide_5.jpg",
            mockDraw = { shapes, rect ->
                // Cradle with immense golden magical fire
                shapes.color = Color(0.15f, 0.12f, 0.1f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Berço
                shapes.color = Color(0.38f, 0.22f, 0.12f, 1f)
                shapes.rect(rect.x + rect.width * 0.36f, rect.y + rect.height * 0.18f, rect.width * 0.28f, rect.height * 0.22f)

                // Aura de Poder (fogo magico dourado/vermelho)
                shapes.color = Color(1f, 0.45f, 0.08f, 0.75f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.58f, 32f)
                shapes.color = Color(1f, 0.82f, 0.18f, 0.85f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.58f, 18f)
                shapes.color = Color.WHITE
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.58f, 8f)
            }
        ),
        Slide(
            title = "6. O SEGREDO ESCONDIDO",
            text = "Temendo que o rei descubra a verdade, a rainha obriga seus servos a levarem o recem-nascido 11º filho para uma aldeia remota — e diz ao rei que o bebe morreu no parto. Ele cresce com camponeses, sem saber quem e.",
            imagePath = "story/slide_6.jpg",
            mockDraw = { shapes, rect ->
                // Noite chuvosa, cabana distante e chuva procedimental
                shapes.color = Color(0.02f, 0.04f, 0.1f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Cabana humilde
                shapes.color = Color(0.22f, 0.18f, 0.12f, 1f)
                shapes.rect(rect.x + rect.width * 0.65f, rect.y + rect.height * 0.2f, rect.width * 0.15f, rect.height * 0.15f)
                shapes.color = Color(0.85f, 0.55f, 0.15f, 1f) // Janela iluminada
                shapes.rect(rect.x + rect.width * 0.69f, rect.y + rect.height * 0.23f, 12f, 12f)

                // Gotas de Chuva (linhas brancas finas inclinadas)
                shapes.color = Color(0.45f, 0.55f, 0.75f, 0.5f)
                for (i in 0 until 20) {
                    val rx = rect.x + (i * 41) % rect.width
                    val ry = rect.y + (i * 29) % rect.height
                    shapes.rect(rx, ry, 2f, 16f)
                }
            }
        ),
        Slide(
            title = "7. UMA AMIZADE ALÉM DO DESTINO",
            text = "O 3º filho (o bastardo) e o 11º filho (o herdeiro digno) acabam crescendo na mesma aldeia e se tornam melhores amigos. Eles sao inseparaveis, sem sequer sonhar com o vinculo de sangue ou o destino que os une.",
            imagePath = "story/slide_7.jpg",
            mockDraw = { shapes, rect ->
                // Campos amarelos e ceu azul, dois garotos de maos dadas ou lado a lado
                shapes.color = Color(0.42f, 0.68f, 0.9f, 1f) // Ceu
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Campos de trigo
                shapes.color = Color(0.88f, 0.75f, 0.22f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height * 0.38f)

                // Amigo 1 (3º)
                shapes.color = Color(0.82f, 0.68f, 0.55f, 1f)
                shapes.circle(rect.x + rect.width * 0.43f, rect.y + rect.height * 0.54f, 11f)
                shapes.color = Color(0.18f, 0.48f, 0.22f, 1f)
                shapes.rect(rect.x + rect.width * 0.39f, rect.y + rect.height * 0.25f, rect.width * 0.08f, rect.height * 0.24f)

                // Amigo 2 (11º)
                shapes.color = Color(0.82f, 0.68f, 0.55f, 1f)
                shapes.circle(rect.x + rect.width * 0.57f, rect.y + rect.height * 0.54f, 11f)
                shapes.color = Color(0.58f, 0.18f, 0.18f, 1f)
                shapes.rect(rect.x + rect.width * 0.53f, rect.y + rect.height * 0.25f, rect.width * 0.08f, rect.height * 0.24f)
            }
        ),
        Slide(
            title = "8. O COLAPSO SILENCIOSO",
            text = "O equilibrio do reino depende dos Dez — mas a irmandade esta fundada sobre uma mentira. Ha um herdeiro poderoso e legitimo esquecido na pobreza. Essa rachadura estrutural ameaca implodir todo o reino mágico.",
            imagePath = "story/slide_8.jpg",
            mockDraw = { shapes, rect ->
                // Terreno rachado com neon roxo de magia colapsando
                shapes.color = Color(0.08f, 0.08f, 0.11f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Castelo ao longe
                shapes.color = Color(0.04f, 0.04f, 0.06f, 1f)
                shapes.rect(rect.x + rect.width * 0.42f, rect.y + rect.height * 0.38f, rect.width * 0.16f, rect.height * 0.25f)

                // Rachaduras magicas colapsando
                shapes.color = Color(0.65f, 0.12f, 0.85f, 1f)
                shapes.rect(rect.x + rect.width * 0.49f, rect.y, 8f, rect.height * 0.42f)
                shapes.rect(rect.x + rect.width * 0.22f, rect.y, 6f, rect.height * 0.28f)
                shapes.rect(rect.x + rect.width * 0.76f, rect.y, 5f, rect.height * 0.32f)
            }
        ),
        // ==================== PARTE 2: CENA DE ABERTURA ====================
        Slide(
            title = "9. CABANA EM PEDRAVERDE — AMANHECER",
            text = "A nevoa cobre os telhados de palha na Aldeia de Pedraverde. Em uma cabana nos limites da floresta, o jovem herdeiro acorda. 'Dizem que os grandes destinos nascem em castelos... O meu nasceu em silencio, escondido de mim mesmo.'",
            imagePath = "story/slide_9.jpg",
            mockDraw = { shapes, rect ->
                // Quarto simples de madeira com sol entrando pela janela
                shapes.color = Color(0.24f, 0.15f, 0.1f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Cama camponesa
                shapes.color = Color(0.15f, 0.1f, 0.05f, 1f)
                shapes.rect(rect.x + rect.width * 0.15f, rect.y + rect.height * 0.12f, rect.width * 0.38f, rect.height * 0.22f)
                shapes.color = Color(0.8f, 0.8f, 0.75f, 1f) // Travesseiro/coberta
                shapes.rect(rect.x + rect.width * 0.15f, rect.y + rect.height * 0.22f, rect.width * 0.1f, rect.height * 0.12f)

                // Janela
                shapes.color = Color(0.48f, 0.72f, 0.9f, 1f)
                shapes.rect(rect.x + rect.width * 0.68f, rect.y + rect.height * 0.48f, rect.width * 0.18f, rect.height * 0.32f)

                // Feixe de luz do sol rasteiro
                shapes.color = Color(1f, 0.95f, 0.45f, 0.35f)
                shapes.triangle(
                    rect.x + rect.width * 0.68f, rect.y + rect.height * 0.48f,
                    rect.x + rect.width * 0.15f, rect.y + rect.height * 0.12f,
                    rect.x + rect.width * 0.45f, rect.y + rect.height * 0.12f
                )
            }
        ),
        Slide(
            title = "10. O CHAMADO DO AMIGO",
            text = "Uma batida forte na porta quebra o silêncio do amanhecer. Uma voz conhecida grita lá fora:\n'Ei, dorminhoco! O mercado não vai se abastecer sozinho!' É seu melhor amigo, acenando com um sorriso fácil.",
            imagePath = "story/slide_10.jpg",
            mockDraw = { shapes, rect ->
                // Amigo sorridente na porta de madeira
                shapes.color = Color(0.3f, 0.5f, 0.2f, 1f) // Cenario verde fora
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Batente da porta
                shapes.color = Color(0.18f, 0.1f, 0.05f, 1f)
                shapes.rect(rect.x + rect.width * 0.35f, rect.y, rect.width * 0.3f, rect.height * 0.85f)
                shapes.color = Color(0.45f, 0.25f, 0.12f, 1f) // Porta aberta
                shapes.rect(rect.x + rect.width * 0.12f, rect.y, rect.width * 0.23f, rect.height * 0.85f)

                // Rosto do amigo acenando
                shapes.color = Color(0.85f, 0.7f, 0.58f, 1f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.52f, 18f)
                shapes.color = Color(0.2f, 0.4f, 0.75f, 1f) // Camisa azul
                shapes.rect(rect.x + rect.width * 0.44f, rect.y + rect.height * 0.15f, rect.width * 0.12f, rect.height * 0.32f)

                // Sorriso
                shapes.color = Color.BLACK
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.48f, 4f)
            }
        ),
        Slide(
            title = "11. A PRAÇA DA ALDEIA",
            text = "Vocês caminham pela movimentada praça de Pedraverde. Camponeses compram pão, conversam sobre as colheitas e o clima. Tudo parece calmo, amigável e perfeitamente normal. Até que as coisas mudam em um piscar de olhos...",
            imagePath = "story/slide_11.jpg",
            mockDraw = { shapes, rect ->
                // Praça ensolarada com barraquinhas e montanhas ao fundo
                shapes.color = Color(0.48f, 0.75f, 0.95f, 1f) // Sky
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Montanhas cinzas ao fundo
                shapes.color = Color(0.4f, 0.45f, 0.5f, 1f)
                shapes.triangle(
                    rect.x + rect.width * 0.15f, rect.y + rect.height * 0.3f,
                    rect.x + rect.width * 0.55f, rect.y + rect.height * 0.3f,
                    rect.x + rect.width * 0.35f, rect.y + rect.height * 0.7f
                )

                // Chao da praça
                shapes.color = Color(0.72f, 0.68f, 0.58f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height * 0.35f)

                // Barraquinhas de mercado
                shapes.color = Color(0.55f, 0.35f, 0.15f, 1f)
                shapes.rect(rect.x + rect.width * 0.62f, rect.y + rect.height * 0.3f, rect.width * 0.2f, rect.height * 0.18f)
                shapes.color = Color(0.85f, 0.25f, 0.25f, 1f) // Toldo vermelho
                shapes.triangle(
                    rect.x + rect.width * 0.6f, rect.y + rect.height * 0.48f,
                    rect.x + rect.width * 0.84f, rect.y + rect.height * 0.48f,
                    rect.x + rect.width * 0.72f, rect.y + rect.height * 0.65f
                )
            }
        ),
        Slide(
            title = "12. A PRIMEIRA RACHADURA",
            text = "O chão treme sob seus pés. Mas não é um terremoto comum... Pedras se desprendem e flutuam imóveis no ar por um instante eterno, o peso do vento fica asfixiante e todos os animais entram em pânico instantâneo.",
            imagePath = "story/slide_12.jpg",
            mockDraw = { shapes, rect ->
                // Terremoto magico roxo com pedras flutuando
                shapes.color = Color(0.28f, 0.15f, 0.15f, 1f) // Vermelho terra pânico
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Solo quebrado
                shapes.color = Color(0.14f, 0.12f, 0.11f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height * 0.35f)

                // Energia purpura irrompendo
                shapes.color = Color(0.75f, 0.15f, 0.95f, 1f)
                shapes.triangle(
                    rect.x + rect.width * 0.44f, rect.y,
                    rect.x + rect.width * 0.56f, rect.y,
                    rect.x + rect.width * 0.5f, rect.y + rect.height * 0.42f
                )

                // Rochas flutuando na praça
                shapes.color = Color(0.42f, 0.42f, 0.42f, 1f)
                shapes.rect(rect.x + rect.width * 0.18f, rect.y + rect.height * 0.52f, 32f, 22f)
                shapes.rect(rect.x + rect.width * 0.72f, rect.y + rect.height * 0.48f, 42f, 28f)
                shapes.rect(rect.x + rect.width * 0.48f, rect.y + rect.height * 0.68f, 24f, 24f)
            }
        ),
        Slide(
            title = "13. O SUSSURRO DA ANCIÃ",
            text = "Uma antiga senhora cai de joelhos na poeira, chorando e fitando o horizonte trêmulo:\n'Os Dez estão sofrendo... Os selos imperiais... Que os deuses nos protejam, os Dez estão sofrendo!'",
            imagePath = "story/slide_13.jpg",
            mockDraw = { shapes, rect ->
                // Velha senhora ajoelhada no chao escuro sob tempestade cinza
                shapes.color = Color(0.18f, 0.18f, 0.22f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Chao cinza
                shapes.color = Color(0.12f, 0.12f, 0.14f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height * 0.28f)

                // Anciã curvada
                shapes.color = Color(0.38f, 0.32f, 0.46f, 1f) // Roupas roxas
                shapes.rect(rect.x + rect.width * 0.44f, rect.y + rect.height * 0.15f, rect.width * 0.12f, rect.height * 0.22f)
                shapes.color = Color(0.85f, 0.85f, 0.85f, 1f) // Cabelo branco
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.4f, 10f)

                // Cajado no chao
                shapes.color = Color(0.35f, 0.2f, 0.1f, 1f)
                shapes.rect(rect.x + rect.width * 0.53f, rect.y + rect.height * 0.08f, 4f, rect.height * 0.38f)
            }
        ),
        Slide(
            title = "14. A DOR DA CONEXÃO",
            text = "No mesmo instante, uma dor aguda e ardente perfura sua mente. Uma onda indescritível de RECONHECIMENTO arrepia seu sangue, como se seu proprio corpo compreendesse a magia que seu cerebro ignora. Seu amigo segura seus braços trêmulos: 'Voce esta bem? Ficou palido de repente...'",
            imagePath = "story/slide_14.jpg",
            mockDraw = { shapes, rect ->
                // Efeito visual de vertigem roxo/dourado
                shapes.color = Color(0.04f, 0.04f, 0.08f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Aneis de poder concêntricos translúcidos representam a conexao de sangue
                for (i in 0 until 5) {
                    val r = 30f + i * 35f
                    shapes.color = if (i % 2 == 0) Color(0.68f, 0.12f, 0.88f, 0.35f) else Color(1f, 0.8f, 0.1f, 0.35f)
                    shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, r)
                }
                shapes.color = Color.WHITE
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, 12f)
            }
        ),
        Slide(
            title = "15. O SEGREDO DISTANTE",
            text = "Em algum trono distante, a coroa treme na cabeça de um monarca trêmulo. E no palácio real, sozinhah em seus aposentos, a Rainha leva a mão ao peito com pesar — assombrada pelo fantasma de um segredo trancado que ela jurou enterrar na poeira de Pedraverde.",
            imagePath = "story/slide_15.jpg",
            mockDraw = { shapes, rect ->
                // Split Screen: Coroa e olho chorando
                // Esquerda - Trono
                shapes.color = Color(0.04f, 0.08f, 0.18f, 1f)
                shapes.rect(rect.x, rect.y, rect.width * 0.5f, rect.height)

                shapes.color = Color(1f, 0.82f, 0.08f, 1f) // Coroa Real
                shapes.rect(rect.x + rect.width * 0.16f, rect.y + rect.height * 0.42f, rect.width * 0.18f, rect.height * 0.18f)
                shapes.triangle(
                    rect.x + rect.width * 0.16f, rect.y + rect.height * 0.6f,
                    rect.x + rect.width * 0.25f, rect.y + rect.height * 0.6f,
                    rect.x + rect.width * 0.21f, rect.y + rect.height * 0.74f
                )
                shapes.triangle(
                    rect.x + rect.width * 0.25f, rect.y + rect.height * 0.6f,
                    rect.x + rect.width * 0.34f, rect.y + rect.height * 0.6f,
                    rect.x + rect.width * 0.29f, rect.y + rect.height * 0.74f
                )

                // Direita - Lagrima e segredo
                shapes.color = Color(0.18f, 0.04f, 0.04f, 1f)
                shapes.rect(rect.x + rect.width * 0.5f, rect.y, rect.width * 0.5f, rect.height)

                shapes.color = Color.WHITE
                shapes.circle(rect.x + rect.width * 0.75f, rect.y + rect.height * 0.55f, 22f)
                shapes.color = Color(0.15f, 0.45f, 0.75f, 1f) // Olho azul
                shapes.circle(rect.x + rect.width * 0.75f, rect.y + rect.height * 0.55f, 11f)

                // Lágrima caindo
                shapes.color = Color(0.4f, 0.65f, 0.85f, 0.75f)
                shapes.triangle(
                    rect.x + rect.width * 0.75f, rect.y + rect.height * 0.46f,
                    rect.x + rect.width * 0.72f, rect.y + rect.height * 0.26f,
                    rect.x + rect.width * 0.78f, rect.y + rect.height * 0.26f
                )
            }
        ),
        Slide(
            title = "A ORDEM DOS DEZ — O PRÓLOGO",
            text = "O equilibrio de Ellyria ruiu. O segredo sagrado foi desenterrado. Uma grande jornada de sangue, traição e magia começou na humilde aldeia de Pedraverde...\n\n[OBRIGADO POR JOGAR O PRÓLOGO!]",
            imagePath = "story/slide_16.jpg",
            mockDraw = { shapes, rect ->
                // Tela de Logo do jogo monumental
                shapes.color = Color(0.06f, 0.02f, 0.12f, 1f)
                shapes.rect(rect.x, rect.y, rect.width, rect.height)

                // Feixes dourados/roxos cruzando em diagonal
                shapes.color = Color(1f, 0.85f, 0.1f, 0.15f)
                for (i in 0 until 6) {
                    val angle = (i * 60f) * (Math.PI / 180f)
                    val x2 = rect.x + rect.width * 0.5f + (rect.width * 0.9f * Math.cos(angle)).toFloat()
                    val y2 = rect.y + rect.height * 0.5f + (rect.height * 0.9f * Math.sin(angle)).toFloat()
                    shapes.rectLine(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, x2, y2, 8f)
                }

                // Simbolo central redondo místico
                shapes.color = Color(0.42f, 0.08f, 0.58f, 0.85f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, 55f)
                shapes.color = Color(1f, 0.82f, 0.12f, 0.9f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, 42f)
                shapes.color = Color(0.06f, 0.02f, 0.12f, 1f)
                shapes.circle(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f, 32f)
            }
        )
    )

    override fun show() {
        logger.info { "Starting Story Screen" }
        loadRealTextures()
        currentSlideIndex = 0
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    /**
     * Tenta carregar texturas reais do diretorio caso o usuario ja as tenha colocado la.
     * Caso contrario, o jogo usará as telas de mock procedimentais de forma transparente.
     */
    private fun loadRealTextures() {
        slides.forEachIndexed { index, slide ->
            val file = Gdx.files.internal(slide.imagePath)
            if (file.exists() && !realTextures.containsKey(index)) {
                try {
                    val texture = Texture(file).apply {
                        setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                    }
                    realTextures[index] = texture
                    logger.info { "Texture real carregada para o slide ${index + 1}: ${slide.imagePath}" }
                } catch (e: Exception) {
                    logger.error(e) { "Falha ao carregar textura real ${slide.imagePath}, usando mock." }
                }
            }
        }
    }

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        screenWidth = width.toFloat()
        screenHeight = height.toFloat()
        camera.setToOrtho(false, screenWidth, screenHeight)

        val centerX = screenWidth / 2f

        // Tamanho proporcional das caixas
        val imgW = (screenWidth * 0.85f).coerceAtMost(850f)
        val imgH = (screenHeight * 0.48f).coerceAtMost(360f)
        val imgY = screenHeight * 0.44f
        imageRect.set((screenWidth - imgW) / 2f, imgY, imgW, imgH)

        val textW = imgW
        val textH = (screenHeight * 0.22f).coerceAtMost(160f)
        val textY = imageRect.y - textH - 25f
        textBoxRect.set((screenWidth - textW) / 2f, textY, textW, textH)

        // Botoes na parte inferior
        val btnW = 190f
        val btnH = 50f
        val btnY = 20f

        backToMenuButton.set(textBoxRect.x, btnY, btnW, btnH)
        prevButton.set(centerX - btnW / 2f, btnY, btnW, btnH)
        nextButton.set(textBoxRect.x + textBoxRect.width - btnW, btnY, btnW, btnH)
    }

    override fun render(delta: Float) {
        handleInput()

        camera.update()

        // Fundo cinza-azul escuro geral
        Gdx.gl.glClearColor(0.06f, 0.06f, 0.08f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        val slide = slides[currentSlideIndex]

        // --- 1. DESENHO DAS FORMAS (MOCKS E CAIXAS) ---
        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Borda branca/cinza elegante para a Caixa de Imagem
        shapes.color = Color(0.25f, 0.28f, 0.35f, 1f)
        shapes.rect(imageRect.x - 4f, imageRect.y - 4f, imageRect.width + 8f, imageRect.height + 8f)

        // Desenhar a imagem mock procedimental
        // (Se houver textura real carregada, preenchemos o fundo com preto e depois o batch desenhará por cima)
        val hasRealTexture = realTextures.containsKey(currentSlideIndex)
        if (hasRealTexture) {
            shapes.color = Color.BLACK
            shapes.rect(imageRect.x, imageRect.y, imageRect.width, imageRect.height)
        } else {
            slide.mockDraw(shapes, imageRect)
        }

        // Borda e fundo da Caixa de Texto (Semi-transparente elegante)
        shapes.color = Color(0.2f, 0.24f, 0.32f, 1f)
        shapes.rect(textBoxRect.x - 3f, textBoxRect.y - 3f, textBoxRect.width + 6f, textBoxRect.height + 6f)
        shapes.color = Color(0.08f, 0.1f, 0.14f, 0.95f)
        shapes.rect(textBoxRect.x, textBoxRect.y, textBoxRect.width, textBoxRect.height)

        // Botao Menu (Sempre vermelho/laranja)
        shapes.color = Color(0.72f, 0.22f, 0.22f, 1f)
        shapes.rect(backToMenuButton.x, backToMenuButton.y, backToMenuButton.width, backToMenuButton.height)

        // Botao Voltar Slide (Só desenha se não estiver no primeiro slide)
        if (currentSlideIndex > 0) {
            shapes.color = Color(0.2f, 0.42f, 0.68f, 1f)
            shapes.rect(prevButton.x, prevButton.y, prevButton.width, prevButton.height)
        }

        // Botao Avançar Slide (Sempre azul-verde)
        shapes.color = Color(0.18f, 0.58f, 0.38f, 1f)
        shapes.rect(nextButton.x, nextButton.y, nextButton.width, nextButton.height)

        shapes.end()

        // --- 2. DESENHO DAS IMAGENS REAIS E TEXTOS ---
        batch.projectionMatrix = camera.combined
        batch.begin()

        // Se houver uma textura real, desenha ela ocupando a Caixa de Imagem
        if (hasRealTexture) {
            val texture = realTextures[currentSlideIndex]
            if (texture != null) {
                batch.draw(texture, imageRect.x, imageRect.y, imageRect.width, imageRect.height)
            }
        }

        // Título do Capitulo/Slide no topo
        titleFont.color = Color(0.95f, 0.85f, 0.25f, 1f)
        layout.setText(titleFont, slide.title)
        titleFont.draw(batch, layout, (screenWidth - layout.width) / 2f, screenHeight - 20f)

        // Texto do diálogo/lore dentro da caixa de texto (com quebra automatica)
        font.data.setScale(1.4f)
        font.color = Color.WHITE
        val textPaddingX = 25f
        val textPaddingY = 30f
        layout.setText(
            font,
            slide.text,
            Color.WHITE,
            textBoxRect.width - (textPaddingX * 2f),
            Align.left,
            true
        )
        // Centraliza verticalmente o texto na caixa
        val drawY = textBoxRect.y + textBoxRect.height - textPaddingY
        font.draw(batch, layout, textBoxRect.x + textPaddingX, drawY)

        // Labels dos botões
        font.data.setScale(1.3f)
        drawButtonLabel("Menu Inicial", backToMenuButton)

        if (currentSlideIndex > 0) {
            drawButtonLabel("Anterior", prevButton)
        }

        val nextLabel = nextButtonLabel(currentSlideIndex, slides.size - 1)
        drawButtonLabel(nextLabel, nextButton)

        batch.end()
    }

    private fun drawButtonLabel(text: String, rect: Rectangle) {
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
            backToMenuButton.contains(x, y) -> {
                game.setScreen<FirstScreen>()
            }
            prevButton.contains(x, y) && currentSlideIndex > 0 -> {
                currentSlideIndex--
            }
            nextButton.contains(x, y) -> {
                if (currentSlideIndex < slides.size - 1) {
                    currentSlideIndex++
                } else {
                    // Chegou ao fim do prologo: para a musica do menu e inicia o jogo
                    game.getScreen<FirstScreen>().stopMusic()
                    game.setScreen<PhaseOneScreen>()
                }
            }
        }
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
        titleFont.dispose()
        realTextures.values.forEach { it.dispose() }
        realTextures.clear()
    }
}
