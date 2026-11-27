package dk.kasper.callmom

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView

/** The main screen: one big button that calls Mom. */
class MainActivity : Activity() {

    private lateinit var btnCall: Button
    private lateinit var tvWarning: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnCall = findViewById(R.id.btnCall)
        tvWarning = findViewById(R.id.tvWarning)

        btnCall.setOnClickListener { callFavorite() }

        // Settings require pressing and holding the text (so Dad doesn't open them by accident)
        findViewById<TextView>(R.id.btnSettings).setOnLongClickListener {
            openSettings(); true
        }
        tvWarning.setOnClickListener { openSettings() }
    }

    override fun onResume() {
        super.onResume()

        // If a call is in progress, show the call screen instead
        if (CallManager.hasActiveCall()) {
            CallHelper.openCallScreen(this)
            return
        }

        val prefs = Prefs(this)
        btnCall.text = if (prefs.isConfigured) {
            getString(R.string.call_button, prefs.name)
        } else {
            getString(R.string.setup_button)
        }
        tvWarning.visibility = if (isDefaultDialer()) View.GONE else View.VISIBLE
    }

    private fun callFavorite() {
        when (CallHelper.callFavorite(this)) {
            CallHelper.Result.CALLING, CallHelper.Result.IGNORED -> Unit
            CallHelper.Result.ALREADY_IN_CALL -> CallHelper.openCallScreen(this)
            CallHelper.Result.NEEDS_SETUP -> {
                if (!Prefs(this).isConfigured) {
                    openSettings()
                } else if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQ_CALL)
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CALL && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            callFavorite()
        }
    }

    private fun isDefaultDialer(): Boolean =
        getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    companion object {
        private const val REQ_CALL = 1
    }
}
