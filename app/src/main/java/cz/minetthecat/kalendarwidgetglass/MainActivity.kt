package cz.minetthecat.kalendarwidgetglass

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView

/** Obrazovka pro oprávnění ke kalendáři a nastavení vzhledu widgetu. */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var button: Button
    private lateinit var appearanceOptions: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        button = findViewById(R.id.grant_button)
        appearanceOptions = findViewById(R.id.appearance_options)
        button.setOnClickListener { askForPermission() }
        appearanceOptions.check(radioId(WidgetAppearance.current(this)))
        appearanceOptions.setOnCheckedChangeListener { _, checkedId ->
            val style = WidgetAppearance.Style.values().firstOrNull { radioId(it) == checkedId }
                ?: return@setOnCheckedChangeListener
            WidgetAppearance.save(this, style)
            CalendarWidgetProvider.refreshAll(this)
        }

        if (savedInstanceState == null && !hasPermission()) askForPermission()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    private fun hasPermission() =
        checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    private fun askForPermission() {
        requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), REQUEST_CALENDAR)
    }

    private fun radioId(style: WidgetAppearance.Style) = when (style) {
        WidgetAppearance.Style.LIGHT -> R.id.appearance_light
        WidgetAppearance.Style.DARK -> R.id.appearance_dark
        WidgetAppearance.Style.GLASS -> R.id.appearance_glass
    }

    private fun render() {
        if (hasPermission()) {
            status.setText(R.string.main_status_ok)
            button.visibility = View.GONE
            CalendarWidgetProvider.refreshAll(this)
        } else {
            status.setText(R.string.main_status_missing)
            button.visibility = View.VISIBLE
        }
    }

    private companion object {
        const val REQUEST_CALENDAR = 100
    }
}
