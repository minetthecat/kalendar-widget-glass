package cz.minetthecat.kalendarwidgetglass

import android.content.Context

object WidgetAppearance {

    enum class Style(
        val preferenceKey: String,
        val background: Int,
        val accent: Int,
        val primaryText: Int,
        val secondaryText: Int,
    ) {
        LIGHT(
            "light",
            R.drawable.widget_background_light,
            R.color.widget_light_accent,
            R.color.widget_light_text_primary,
            R.color.widget_light_text_secondary,
        ),
        DARK(
            "dark",
            R.drawable.widget_background,
            R.color.widget_accent,
            R.color.widget_text_primary,
            R.color.widget_text_secondary,
        ),
        GLASS(
            "glass",
            R.drawable.widget_background_glass,
            R.color.widget_glass_accent,
            R.color.widget_glass_text_primary,
            R.color.widget_glass_text_secondary,
        ),
    }

    fun current(context: Context): Style {
        val preference = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, Style.GLASS.preferenceKey)
        return Style.values().firstOrNull { it.preferenceKey == preference } ?: Style.GLASS
    }

    fun save(context: Context, style: Style) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STYLE, style.preferenceKey)
            .apply()
    }

    private const val PREFERENCES = "widget_preferences"
    private const val KEY_STYLE = "widget_style"
}
