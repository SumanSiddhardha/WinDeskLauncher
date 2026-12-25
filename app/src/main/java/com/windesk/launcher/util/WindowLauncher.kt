package com.windesk.launcher.util

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Build
import android.widget.Toast
import com.windesk.launcher.data.AppEntry
import com.windesk.launcher.data.LaunchMode

object WindowLauncher {
    // Hidden framework constant WindowConfiguration.WINDOWING_MODE_FREEFORM = 5
    private const val WINDOWING_MODE_FREEFORM = 5

    fun launch(context: Context, entry: AppEntry, mode: LaunchMode, staggerPx: Int = 0) {
        val options = buildOptions(context, mode, staggerPx)
        val launcherApps = context.getSystemService(LauncherApps::class.java)

        val launchedViaLauncherApps = try {
            if (launcherApps != null && mode != LaunchMode.SPLIT) {
                launcherApps.startMainActivity(entry.componentName, entry.user, options.launchBounds, options.toBundle())
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        if (launchedViaLauncherApps) return

        // Fallback via Intent (handles SPLIT adjacent flag and devices blocking LauncherApps bundle flags)
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = entry.componentName
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                if (mode == LaunchMode.SPLIT) {
                    addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
            }
            context.startActivity(intent, options.toBundle())
        } catch (e: Exception) {
            // Final standard fallback with zero extra options
            try {
                val plain = context.packageManager.getLaunchIntentForPackage(entry.packageName)
                if (plain != null) {
                    plain.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(plain)
                } else {
                    Toast.makeText(context, "Unable to launch ${entry.label}", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Launch failed: ${entry.label}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildOptions(context: Context, mode: LaunchMode, staggerPx: Int): ActivityOptions {
        val options = ActivityOptions.makeBasic()
        if (mode == LaunchMode.FREEFORM) {
            val bounds = computeFreeformBounds(context, staggerPx)
            options.setLaunchBounds(bounds)
            tryApplyFreeformWindowingMode(options)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                try {
                    val m = options.javaClass.getMethod("setPendingIntentBackgroundActivityStartMode", Int::class.javaPrimitiveType)
                    m.invoke(options, 1) // MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                } catch (_: Exception) {
                }
            }
        }
        return options
    }

    private fun computeFreeformBounds(context: Context, staggerPx: Int): Rect {
        val dm = context.resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels
        val winW = (screenW * 0.62f).toInt().coerceAtLeast(600).coerceAtMost(screenW - 80)
        val winH = (screenH * 0.72f).toInt().coerceAtLeast(480).coerceAtMost(screenH - 160)
        val left = ((screenW - winW) / 2 + staggerPx).coerceIn(24, (screenW - winW - 24).coerceAtLeast(24))
        val top = ((screenH - winH) / 2 - 36 + staggerPx / 2).coerceIn(48, (screenH - winH - 120).coerceAtLeast(48))
        return Rect(left, top, left + winW, top + winH)
    }

    private fun tryApplyFreeformWindowingMode(options: ActivityOptions) {
        try {
            val method = options.javaClass.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            method.invoke(options, WINDOWING_MODE_FREEFORM)
        } catch (_: Exception) {
            // Silently rely on launchBounds + system freeform/desktop windowing policy
        }
    }
}
