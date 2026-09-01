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
