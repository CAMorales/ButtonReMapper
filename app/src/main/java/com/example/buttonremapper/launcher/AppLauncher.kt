/*
 * MIT License
 *
 * Copyright (c) 2026 ButtonReMapper Contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */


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
