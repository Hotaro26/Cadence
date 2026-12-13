package com.music.spotui.data.preferences

/*
 * Appearance choices on top of the look: the wallpaper's colours (Material You) for the Classic
 * look, and the font of both looks. Compose state, so every screen redraws when one changes.
 */

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val PREF = "settings_prefs"

private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)

/**
 * "Dynamic colors (Material You)": the Classic look's accent taken from the wallpaper (Android 12
 * and later), in place of the accent chosen in the settings. Off by default. The Immersive look
 * keeps its own colours, taken from the playing cover.
 */
object DynamicColorPref {
    private const val KEY = "dynamic_color"

    /** The phone has wallpaper colours to give (Android 12 and later). */
    val available: Boolean get() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set

    /** On, and the phone can give the colours. */
    val active: Boolean get() = on && available

    fun set(c: Context, value: Boolean) {
        on = value
        cached = null
        prefs(c).edit().putBoolean(KEY, value).apply()
    }

    // The wallpaper's accent, read once per configuration (see [refresh]): it is asked at every draw.
    @Volatile private var cached: Color? = null

    /** The configuration changed (a new wallpaper recreates the activity): the accent is read again. */
    fun refresh() { cached = null }

    /**
     * The wallpaper's accent for the Classic look, or null (off, Immersive, before Android 12). The
     * same tone Material's dynamic dark scheme gives its primary colour (system_accent1_200).
     */
    fun accent(): Color? {
        if (!on || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return null
        cached?.let { return it }
        return runCatching { Color(com.music.spotui.di.Graph.app.getColor(android.R.color.system_accent1_200)) }
            .getOrNull()?.also { cached = it }
    }
}

/** Switch launcher icon, app name, and splash/welcome logo between Revera and Spotify branding. */
object SpotifyBrandingPref {
    private const val KEY = "spotify_branding"
    private fun prefs(c: Context) = c.getSharedPreferences("myspoti_prefs", Context.MODE_PRIVATE)

    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, true))
        private set

    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
        com.music.spotui.data.api.SupportReminder.applyBrandingIcon(c)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && c is android.app.Activity) {
            runCatching {
                c.splashScreen.setSplashScreenTheme(
                    if (value) app.myspoti.engine.R.style.Theme_SpotifySplash else app.myspoti.engine.R.style.Theme_Revera
                )
            }
        }
    }
}

/** Show Friends Activity button in the home header (on by default). */
object ShowFriendsPref {
    private const val KEY = "show_friends_activity"
    private fun prefs(c: Context) = c.getSharedPreferences("myspoti_prefs", Context.MODE_PRIVATE)
    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set
    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/** Show What's New bell button in the home header (on by default). */
object ShowWhatsNewPref {
    private const val KEY = "show_whats_new"
    private fun prefs(c: Context) = c.getSharedPreferences("myspoti_prefs", Context.MODE_PRIVATE)
    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set
    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/** Shared helper for boolean preferences stored in myspoti_prefs. */
open class TogglePref(private val key: String, default: Boolean) {
    private fun prefs(c: Context) = c.getSharedPreferences("myspoti_prefs", Context.MODE_PRIVATE)
    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(key, default))
        private set
    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(key, value).apply()
    }
}

/** Auto-arrange and rotate Home shelves so the homepage stays fresh. */
object AutoArrangeHomePref : TogglePref("auto_arrange_home", false)

/** Hide pre-save, countdown, and future-dated upcoming releases on Home and What's New. */
object HideUpcomingReleasesPref : TogglePref("hide_upcoming_releases", false)

/** Show Spotify's greeting header ("Good morning", etc.) on Classic Home. */
object HomeGreetingPref : TogglePref("home_greeting", false)

/** Show the 2-column shortcut grid at the top of Home. */
object ShowHomeShortcutsPref : TogglePref("show_home_shortcuts", true)

/** Pin Liked Songs as the first tile in the Home shortcut grid. */
object PinLikedShortcutPref : TogglePref("pin_liked_shortcut", true)

/** Expand playlists and cards from where you tap when opening and closing. */
object CardOpenAnimationPref : TogglePref("card_open_animation", true)

/** Use a solid background behind the home top bar (avatar and filter pills) instead of fading. */
object SolidTopBarPref {
    private const val KEY = "solid_top_bar"
    private fun prefs(c: Context) = c.getSharedPreferences("myspoti_prefs", Context.MODE_PRIVATE)
    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set
    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/**
 * "App font": Myspoti's own fonts (Manrope in the Classic look, Inter in the Immersive one, the
 * default) or the phone's system font. No font is bundled for it: the system one is the phone's.
 */
object AppFontPref {
    private const val KEY = "system_font"

    /** True: the phone's system font everywhere in the app. */
    var system by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, false))
        private set

    fun set(c: Context, value: Boolean) {
        system = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}

/**
 * "Download lyrics with songs": a downloaded song's lyrics are looked up and kept with it, so the
 * lyrics show without a connection. On by default.
 */
object LyricsOfflinePref {
    private const val KEY = "download_lyrics"

    var on by mutableStateOf(prefs(com.music.spotui.di.Graph.app).getBoolean(KEY, true))
        private set

    fun set(c: Context, value: Boolean) {
        on = value
        prefs(c).edit().putBoolean(KEY, value).apply()
    }
}
