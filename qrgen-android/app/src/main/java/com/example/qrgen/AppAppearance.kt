package com.example.qrgen

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

internal object AppAppearance {
    fun isClassic(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(launcher(context, classic = true)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    fun update(context: Context, classic: Boolean) {
        val manager = context.packageManager
        val active = launcher(context, classic)
        val inactive = launcher(context, !classic)
        val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = PackageManager.DONT_KILL_APP

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.setComponentEnabledSettings(
                listOf(
                    PackageManager.ComponentEnabledSetting(active, enabled, flags),
                    PackageManager.ComponentEnabledSetting(inactive, disabled, flags),
                ),
            )
        } else {
            // Keep a launcher entry available throughout the change.
            val previousState = manager.getComponentEnabledSetting(active)
            manager.setComponentEnabledSetting(active, enabled, flags)
            try {
                manager.setComponentEnabledSetting(inactive, disabled, flags)
            } catch (error: RuntimeException) {
                manager.setComponentEnabledSetting(active, previousState, flags)
                throw error
            }
        }
    }

    private fun launcher(context: Context, classic: Boolean): ComponentName {
        val name = if (classic) "ClassicLauncher" else "MainActivity"
        return ComponentName(context, "${context.packageName}.$name")
    }
}
