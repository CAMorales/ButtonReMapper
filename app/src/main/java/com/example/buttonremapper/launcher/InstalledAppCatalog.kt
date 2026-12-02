package com.example.buttonremapper.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import com.example.buttonremapper.model.InstalledAppInfo

class InstalledAppCatalog(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    fun loadLaunchableApps(): List<InstalledAppInfo> {
        val ownPackage = context.packageName

        val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val standardIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val leanbackInfos = queryActivities(leanbackIntent)
        val standardInfos = queryActivities(standardIntent)

        val appsByPackage = LinkedHashMap<String, InstalledAppInfo>()

        for (info in leanbackInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage) continue
            val label = safeLoadLabel(info, pkg)
            appsByPackage[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                isLeanbackApp = true
            )
        }

        for (info in standardInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage || appsByPackage.containsKey(pkg)) continue
            val label = safeLoadLabel(info, pkg)
            appsByPackage[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                isLeanbackApp = false
            )
        }

        return appsByPackage.values.sortedWith(
            compareBy<InstalledAppInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
                .thenBy { it.packageName }
        )
    }

    fun isLaunchable(packageName: String): Boolean {
        if (packageName.isBlank() || packageName == context.packageName) return false
        return resolveLaunchIntent(packageName) != null
    }

    fun resolveLaunchIntent(packageName: String): Intent? {
        if (packageName.isBlank() || packageName == context.packageName) return null
        val leanback = packageManager.getLeanbackLaunchIntentForPackage(packageName)
        if (leanback != null && leanback.resolveActivity(packageManager) != null) {
            return leanback
        }
        val standard = packageManager.getLaunchIntentForPackage(packageName)
        if (standard != null && standard.resolveActivity(packageManager) != null) {
            return standard
        }
        return null
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun queryActivities(intent: Intent): List<ResolveInfo> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun safeLoadLabel(info: ResolveInfo, fallbackPackage: String): String {
        return try {
            info.loadLabel(packageManager).toString().trim().ifBlank { fallbackPackage }
        } catch (_: Exception) {
            fallbackPackage
        }
    }
}
