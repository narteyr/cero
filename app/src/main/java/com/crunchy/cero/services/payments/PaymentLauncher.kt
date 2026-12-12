package com.crunchy.cero.services.payments

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

enum class LaunchResult { OpenedApp, OpenedBrowser, Failed }

object PaymentLauncher {

    fun open(context: Context, link: PaymentLink): LaunchResult {
        val inApp = Intent(Intent.ACTION_VIEW, link.appUri.toUri())
            .setPackage(link.appPackage)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(context, inApp)) return LaunchResult.OpenedApp
        val inBrowser = Intent(Intent.ACTION_VIEW, link.webUrl.toUri())
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (tryStart(context, inBrowser)) LaunchResult.OpenedBrowser else LaunchResult.Failed
    }

    private fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
