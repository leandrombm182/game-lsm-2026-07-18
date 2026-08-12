package io.github.ages

/** Estado global das configuracoes do jogo (brilho e volume). */
object GameConfig {
    /** Brilho de 0 a 100. */
    var brightness: Int = 100
        set(value) {
            field = value.coerceIn(0, 100)
        }

    /** Volume de 0 a 100. */
    var volume: Int = 100
        set(value) {
            field = value.coerceIn(0, 100)
        }
}
