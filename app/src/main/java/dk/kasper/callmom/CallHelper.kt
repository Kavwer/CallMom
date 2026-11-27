package dk.kasper.callmom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.telecom.TelecomManager
import android.widget.Toast

/** Shared code for calling Mom – used by the main screen, the widget and the "Call Mom now" icon. */
object CallHelper {
    private var lastCallAt = 0L

    enum class Result { CALLING, ALREADY_IN_CALL, IGNORED, NEEDS_SETUP }

    fun callFavorite(context: Context): Result {
        // Extra taps within 3 seconds are ignored (a tremor can cause several taps in a row)
        val now = SystemClock.elapsedRealtime()
        if (now - lastCallAt < 3000) return Result.IGNORED

        if (CallManager.hasActiveCall()) return Result.ALREADY_IN_CALL

        val prefs = Prefs(context)
        if (!prefs.isConfigured ||
            context.checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
        ) return Result.NEEDS_SETUP

        lastCallAt = now
        val extras = Bundle().apply {
            // Asks the phone to start the call on speaker (works even when not the default app)
            putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, prefs.alwaysSpeaker)
        }
        return try {
            context.getSystemService(TelecomManager::class.java)
                .placeCall(Uri.fromParts("tel", prefs.number, null), extras)
            Result.CALLING
        } catch (e: SecurityException) {
            lastCallAt = 0
            Toast.makeText(context, R.string.no_call_permission, Toast.LENGTH_LONG).show()
            Result.NEEDS_SETUP
        }
    }

    fun openCallScreen(context: Context) {
        context.startActivity(
            Intent(context, CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
