package dk.kasper.callmom

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Invisible screen that calls Mom straight away.
 * Used by the widget and by the extra "Call Mom now" icon on the home screen.
 */
class DirectCallActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (CallHelper.callFavorite(this)) {
            CallHelper.Result.CALLING, CallHelper.Result.IGNORED -> Unit
            CallHelper.Result.ALREADY_IN_CALL -> CallHelper.openCallScreen(this)
            // Not set up yet / missing permission → open the main screen
            CallHelper.Result.NEEDS_SETUP ->
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finish()
    }
}
