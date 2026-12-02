package com.example.locthongbao.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

object InstalledAppsProvider {

    suspend fun getNotifiableApps(
        context: Context,
        knownPackagesFromDb: Set<String> = emptySet()
    ): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val myPackage = context.packageName
        val appMap = linkedMapOf<String, InstalledAppInfo>()

        // 1. Lấy tất cả ứng dụng có icon mở được từ màn hình chính
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == myPackage || appMap.containsKey(pkg)) continue

            val label = info.loadLabel(pm)
                ?.toString()
                ?.trim()
                .takeUnless { it.isNullOrEmpty() }
                ?: pkg

            appMap[pkg] = InstalledAppInfo(
                packageName = pkg,
                appName = label
            )
        }

        // 2. Bổ sung thêm các package từng có thông báo trong DB nhưng không có icon Launcher
        for (pkg in knownPackagesFromDb) {
            if (pkg == myPackage || appMap.containsKey(pkg)) continue
            runCatching {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
                val label = pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { pkg }
                appMap[pkg] = InstalledAppInfo(
                    packageName = pkg,
                    appName = label
                )
            }
        }

        appMap.values.sortedBy { it.appName.lowercase() }
    }
}