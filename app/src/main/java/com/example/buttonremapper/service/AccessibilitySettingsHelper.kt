package com.example.buttonremapper.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.buttonremapper.data.RemapperRuntime

data class ServiceStatus(
    val isEnabledInSystem: Boolean,
    val isServiceConnected: Boolean
) {
    val isOperational: Boolean get() = isEnabledInSystem && isServiceConnected
}

object AccessibilitySettingsHelper {

    fun checkServiceStatus(context: Context): ServiceStatus {
        val expectedComponent = ComponentName(context, RemoteKeyAccessibilityService::class.java)
        val enabledByManager = isEnabledViaAccessibilityManager(context, expectedComponent)
        val enabledBySecureSetting = isEnabledViaSecureSetting(context, expectedComponent)
        val isEnabled = enabledByManager || enabledBySecureSetting
        val isConnected = RemapperRuntime.isServiceConnected.value
        return ServiceStatus(
            isEnabledInSystem = isEnabled,
            isServiceConnected = isConnected
        )
    }

    fun openAccessibilitySettings(context: Context): Boolean {
        val accessibilityIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(accessibilityIntent)
            true
        } catch (_: ActivityNotFoundException) {
            openFallbackSettings(context)
        } catch (_: SecurityException) {
            openFallbackSettings(context)
        }
    }

    private fun openFallbackSettings(context: Context): Boolean {
        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(fallbackIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun isEnabledViaAccessibilityManager(
        context: Context,
        expectedComponent: ComponentName
    ): Boolean {
        return try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            enabledServices.any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
                ComponentName(serviceInfo.packageName, serviceInfo.name) == expectedComponent
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isEnabledViaSecureSetting(
        context: Context,
        expectedComponent: ComponentName
    ): Boolean {
        return try {
            val enabledValue = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val flattenedFull = expectedComponent.flattenToString()
            val flattenedShort = expectedComponent.flattenToShortString()
            enabledValue.split(':').any { entry ->
                entry.equals(flattenedFull, ignoreCase = true) ||
                    entry.equals(flattenedShort, ignoreCase = true)
            }
        } catch (_: Exception) {
            false
        }
    }
}
