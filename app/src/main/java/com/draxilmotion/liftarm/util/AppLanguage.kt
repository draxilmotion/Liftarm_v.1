package com.draxilmotion.liftarm.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

object AppLanguage {
    private const val PREFS = "app_language"
    private const val KEY = "tag"
    private const val KEY_DEFAULT_SET = "default_set"
    private const val DEFAULT = "en"

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            if (defaultPending(context)) DEFAULT else context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        } else context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty().ifEmpty { DEFAULT }

    private fun defaultPending(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DEFAULT_SET, false) &&
            context.getSystemService(LocaleManager::class.java).applicationLocales.isEmpty

    fun ensureDefault(context: Context) {
        if (Build.VERSION.SDK_INT >= 33) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DEFAULT_SET, false)) return
        if (prefs.getString(KEY, "").isNullOrEmpty()) prefs.edit().putString(KEY, DEFAULT).commit()
        prefs.edit().putBoolean(KEY_DEFAULT_SET, true).commit()
    }

    fun commitDefault(context: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DEFAULT_SET, false)) return
        val manager = context.getSystemService(LocaleManager::class.java)
        if (manager.applicationLocales.isEmpty) manager.applicationLocales = LocaleList.forLanguageTags(DEFAULT)
        prefs.edit().putBoolean(KEY_DEFAULT_SET, true).apply()
    }

    fun setAndRestart(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).commit()
        }
        AppBackup.restart(activity)
    }

    fun reset(context: Context) {
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
    }

    fun wrap(base: Context): Context {
        val tag = when {
            Build.VERSION.SDK_INT < 33 -> base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty().ifEmpty { DEFAULT }
            defaultPending(base) -> DEFAULT
            else -> return base
        }
        val locales = LocaleList.forLanguageTags(tag)
        java.util.Locale.setDefault(locales[0])
        val config = Configuration(base.resources.configuration)
        config.setLocales(locales)
        return base.createConfigurationContext(config)
    }
}
