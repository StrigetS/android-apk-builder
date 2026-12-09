package com.droidbubble.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.droidbubble.app.service.IslandOverlayService

/** Transparent entry point for droidtools://droidbar/{toggle|open|close}. */
class DroidbarLinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = when (intent?.data?.lastPathSegment?.lowercase()) {
            "open" -> IslandOverlayService.ACTION_DROIDBAR_OPEN
            "close" -> IslandOverlayService.ACTION_DROIDBAR_CLOSE
            else -> IslandOverlayService.ACTION_DROIDBAR_TOGGLE
        }
        val serviceIntent = Intent(this, IslandOverlayService::class.java).apply { this.action = action }
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) startForegroundService(serviceIntent)
            else startService(serviceIntent)
        } finally { finish() }
    }
}
