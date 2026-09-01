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
