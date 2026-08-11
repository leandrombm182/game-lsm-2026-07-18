package io.github.ages.lwjgl3

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import io.github.ages.Main

/** Launches the desktop (LWJGL3) application.  */

fun main() {
    Lwjgl3Application(Main(), Lwjgl3ApplicationConfiguration().apply{

        setTitle("Ages")
        useVsync(true)
        setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1)
        setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode())
        setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png")
    })

}

