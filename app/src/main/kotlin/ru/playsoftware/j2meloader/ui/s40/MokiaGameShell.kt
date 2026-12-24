package ru.playsoftware.j2meloader.ui.s40

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import ru.playsoftware.j2meloader.data.storage.CrtMode
import ru.playsoftware.j2meloader.data.storage.ShellColor
import ru.playsoftware.j2meloader.ui.theme.J2MELoaderTheme
import ru.playsoftware.j2meloader.util.Constants

/**
 * Puts the running MIDlet (the view tree of MicroActivity) into the LCD of the Mokia handheld
 * and reports presses of the Mokia keypad as MIDP key codes.
 */
object MokiaGameShell {

    fun interface KeyListener {
        fun onKey(midpKeyCode: Int, pressed: Boolean)
    }

    @JvmStatic
    fun wrap(activity: ComponentActivity, gameView: View, listener: KeyListener): View {
        // The emulator runs in its own process: the library mirrors these settings before launch
        val sp = PreferenceManager.getDefaultSharedPreferences(activity)
        val shellColor = ShellColor.fromId(sp.getString(Constants.PREF_SHELL_COLOR, null))
        val crtMode = CrtMode.fromId(sp.getString(Constants.PREF_CRT_MODE, null))
        val haptic = sp.getBoolean(Constants.PREF_VIBRATION, true)

        val keyHost = S40KeyHost()
        // The whole LCD belongs to the game; its own soft bar shows the command labels
        keyHost.updateChrome(ScreenChrome(title = "", showStatusBar = false, showSoftkeyBar = false))
        keyHost.pushHandler(this) { key, pressed ->
            listener.onKey(key.midpCode, pressed)
            true
        }

        return ComposeView(activity).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                J2MELoaderTheme(themeMode = "dark") {
                    CompositionLocalProvider(LocalS40KeyHost provides keyHost) {
                        MokiaHandheldScaffold(
                            shellColor = shellColor,
                            crtMode = crtMode,
                            hapticEnabled = haptic,
                            keyHost = keyHost
                        ) {
                            AndroidView(factory = { gameView }, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}
