package com.example.buttonremapper.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.buttonremapper.data.RemapperRuntime
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.LaunchError

class AppLauncher(private val context: Context) {

    private val catalog = InstalledAppCatalog(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun launch(mapping: ButtonMapping): Boolean {
        val targetPkg = mapping.targetPackageName.trim()
        val displayLabel = mapping.cachedAppLabel.ifBlank { targetPkg }

        if (targetPkg == context.packageName) {
            reportFailure(
                mapping = mapping,
                displayLabel = displayLabel,
                message = "ButtonReMapper cannot launch itself from a remapped button."
            )
            return false
        }

        val launchIntent = catalog.resolveLaunchIntent(targetPkg)
        if (launchIntent == null) {
            reportFailure(
                mapping = mapping,
                displayLabel = displayLabel,
                message = "$displayLabel ($targetPkg) is not installed or has no launchable activity."
            )
            return false
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(launchIntent)
            RemapperRuntime.clearLaunchError()
            true
        } catch (e: ActivityNotFoundException) {
            reportFailure(
                mapping = mapping,
                displayLabel = displayLabel,
                message = "Activity not found for $displayLabel ($targetPkg): ${e.localizedMessage ?: "unavailable"}."
            )
            false
        } catch (e: SecurityException) {
            reportFailure(
                mapping = mapping,
                displayLabel = displayLabel,
                message = "Permission denied launching $displayLabel ($targetPkg): ${e.localizedMessage ?: "restricted"}."
            )
            false
        } catch (e: Exception) {
            reportFailure(
                mapping = mapping,
                displayLabel = displayLabel,
                message = "Unable to launch $displayLabel ($targetPkg): ${e.localizedMessage ?: "unknown error"}."
            )
            false
        }
    }

    private fun reportFailure(
        mapping: ButtonMapping,
        displayLabel: String,
        message: String
    ) {
        RemapperRuntime.recordLaunchError(
            LaunchError(
                timestampMs = System.currentTimeMillis(),
                keyCode = mapping.keyCode,
                keyCodeName = mapping.keyCodeName,
                targetPackageName = mapping.targetPackageName,
                appLabel = displayLabel,
                message = message
            )
        )
        showToast("ButtonReMapper: $message")
    }

    private fun showToast(text: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        } else {
            mainHandler.post {
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
