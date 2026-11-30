package com.logix.optiflow.i18n

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Idioma de la app: inglés (en-US) por defecto y español latinoamericano (es-419) si el usuario lo elige.
 * Los textos viven en res/values (inglés) y res/values-b+es+419 (español).
 */
object AppText {
    const val ENGLISH = "en-US"
    const val SPANISH = "es-419"
    private const val PREFS = "app_language"
    private const val KEY = "language_tag"

    private lateinit var resources: Resources

    var languageTag: String = ENGLISH
        private set

    val locale: Locale get() = Locale.forLanguageTag(languageTag)

    fun init(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, ENGLISH)
        languageTag = if (saved == SPANISH) SPANISH else ENGLISH
        resources = wrap(context).resources
    }

    /** Contexto con el idioma elegido, para la actividad (fechas del sistema, selectores, etc.). */
    fun wrap(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun string(@StringRes id: Int, vararg args: Any?): String =
        if (args.isEmpty()) resources.getString(id) else resources.getString(id, *args)

    /**
     * Guarda el idioma y reinicia la app para que todas las pantallas lo tomen. La sesión sigue
     * abierta porque el token está guardado.
     */
    fun change(context: Context, tag: String) {
        if (tag == languageTag) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).commit()
        val restart = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(restart)
        exitProcess(0)
    }
}

/** Texto traducido según el idioma elegido. */
fun tr(@StringRes id: Int, vararg args: Any?): String = AppText.string(id, *args)
