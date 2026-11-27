package dk.kasper.callmom

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Setup (for you – not for Dad): name, number, auto-answer and default app. */
class SettingsActivity : Activity() {

    private lateinit var etName: EditText
    private lateinit var etNumber: EditText
    private lateinit var etDelay: EditText
    private lateinit var etExtra: EditText
    private lateinit var swAutoAnswer: Switch
    private lateinit var swSpeaker: Switch
    private lateinit var tvRoleStatus: TextView
    private lateinit var btnRole: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        etName = findViewById(R.id.etName)
        etNumber = findViewById(R.id.etNumber)
        etDelay = findViewById(R.id.etDelay)
        etExtra = findViewById(R.id.etExtra)
        swAutoAnswer = findViewById(R.id.swAutoAnswer)
        swSpeaker = findViewById(R.id.swSpeaker)
        tvRoleStatus = findViewById(R.id.tvRoleStatus)
        btnRole = findViewById(R.id.btnRole)

        val prefs = Prefs(this)
        etName.setText(prefs.name)
        etNumber.setText(prefs.number)
        etDelay.setText(prefs.autoAnswerDelaySec.toString())
        etExtra.setText(prefs.extraNumbers)
        swAutoAnswer.isChecked = prefs.autoAnswer
        swSpeaker.isChecked = prefs.alwaysSpeaker

        btnRole.setOnClickListener { requestDialerRole() }
        findViewById<Button>(R.id.btnSave).setOnClickListener { save() }
    }

    override fun onResume() {
        super.onResume()
        updateRoleStatus()
    }

    private fun save() {
        val number = etNumber.text.toString().trim()
        if (number.isEmpty()) {
            etNumber.error = getString(R.string.enter_number)
            return
        }
        val prefs = Prefs(this)
        prefs.name = etName.text.toString().trim().ifEmpty { getString(R.string.default_name) }
        prefs.number = number
        prefs.extraNumbers = etExtra.text.toString().trim()
        prefs.autoAnswerDelaySec = etDelay.text.toString().toIntOrNull() ?: Prefs.DEFAULT_DELAY_SEC
        prefs.autoAnswer = swAutoAnswer.isChecked
        prefs.alwaysSpeaker = swSpeaker.isChecked
        CallWidget.refreshAll(this) // so the widget shows the new name

        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQ_CALL)
        } else {
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CALL) {
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun roleManager() = getSystemService(RoleManager::class.java)

    private fun isDefaultDialer() = roleManager().isRoleHeld(RoleManager.ROLE_DIALER)

    private fun requestDialerRole() {
        val rm = roleManager()
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), REQ_ROLE)
        } else {
            openDefaultAppsSettings()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_ROLE && !isDefaultDialer()) {
            // Android won't show the dialog again once it's been declined – so open the settings directly
            openDefaultAppsSettings()
        }
        updateRoleStatus()
    }

    private fun openDefaultAppsSettings() {
        Toast.makeText(this, R.string.pick_default_toast, Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }

    private fun updateRoleStatus() {
        if (isDefaultDialer()) {
            tvRoleStatus.setText(R.string.role_ok)
            btnRole.setText(R.string.change_default)
        } else {
            tvRoleStatus.setText(R.string.role_missing)
            btnRole.setText(R.string.make_default)
        }
    }

    companion object {
        private const val REQ_CALL = 1
        private const val REQ_ROLE = 2
    }
}
