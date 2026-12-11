package com.valmaim.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Locates and launches the game. The China build is `com.tencent.tmgp.codev`;
 * the global package is kept as a fallback so the same APK works on both.
 */
object GameTarget {

    val PACKAGES = listOf(
        "com.tencent.tmgp.codev",
        "com.riotgames.valorant"
    )

    fun installedPackage(context: Context): String? =
        PACKAGES.firstOrNull { isInstalled(context, it) }

    fun isInstalled(context: Context, pkg: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    fun label(context: Context): String? {
        val pkg = installedPackage(context) ?: return null
        return runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("Valorant Mobile")
    }

    fun launch(context: Context): Boolean {
        val pkg = installedPackage(context) ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun storePage(context: Context): Boolean {
        val pkg = installedPackage(context) ?: PACKAGES.first()
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(market)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.taptap.cn/"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }
}
