package dk.kasper.callmom

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

/** The in-call screen: big name, big "Answer", speaker and "Hang up". */
class CallActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tvName: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnAnswer: Button
    private lateinit var btnSpeaker: Button
    private lateinit var btnHangUp: Button

    private val listener: () -> Unit = { handler.post { update() } }
    private val ticker = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 1000)
        }
    }
    private val finishRunnable = Runnable { finish() }
    private var closing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_call)

        tvName = findViewById(R.id.tvName)
        tvStatus = findViewById(R.id.tvStatus)
        btnAnswer = findViewById(R.id.btnAnswer)
        btnSpeaker = findViewById(R.id.btnSpeaker)
        btnHangUp = findViewById(R.id.btnHangUp)

        btnAnswer.setOnClickListener { CallManager.currentCall?.let { CallManager.answer(it) } }

        btnSpeaker.setOnClickListener {
            CallManager.setSpeaker(!CallManager.isSpeakerOn())
            handler.postDelayed({ update() }, 300)
        }

        // Hanging up requires holding a finger on the button for a moment
        btnHangUp.onHold(HANG_UP_HOLD_MS, getString(R.string.hang_up), getString(R.string.keep_holding)) {
            CallManager.currentCall?.let { CallManager.hangUp(it) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        cancelClosing()
        update()
    }

    override fun onStart() {
        super.onStart()
        CallManager.addListener(listener)
        handler.post(ticker)
    }

    override fun onStop() {
        CallManager.removeListener(listener)
        handler.removeCallbacks(ticker)
        super.onStop()
    }

    private fun update() {
        val call = CallManager.currentCall
        val state = call?.let { CallManager.stateOf(it) } ?: Call.STATE_DISCONNECTED

        if (call == null || state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING) {
            showEnded()
            return
        }
        cancelClosing()

        val prefs = Prefs(this)
        val number = CallManager.numberOf(call)
        val savedName = prefs.nameFor(number)
        val autoAnswers = prefs.autoAnswer && prefs.shouldAutoAnswer(number)
        val contactName = if (Build.VERSION.SDK_INT >= 30) call.details.contactDisplayName else null

        tvName.text = when {
            savedName != null -> savedName
            !contactName.isNullOrBlank() -> contactName
            !call.details.callerDisplayName.isNullOrBlank() -> call.details.callerDisplayName
            number.isNullOrBlank() -> getString(R.string.unknown_number)
            else -> number
        }

        val ringingIn = state == Call.STATE_RINGING
        tvStatus.text = when (state) {
            Call.STATE_RINGING ->
                getString(if (autoAnswers) R.string.status_ringing_auto else R.string.status_ringing)
            Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_NEW -> getString(R.string.status_dialing)
            Call.STATE_ACTIVE -> getString(R.string.status_connected, duration(call))
            Call.STATE_HOLDING -> getString(R.string.status_on_hold)
            else -> ""
        }

        btnAnswer.visibility = if (ringingIn) View.VISIBLE else View.GONE
        btnSpeaker.visibility = if (ringingIn) View.GONE else View.VISIBLE
        btnHangUp.visibility = View.VISIBLE
        btnSpeaker.text = getString(if (CallManager.isSpeakerOn()) R.string.speaker_on else R.string.speaker_off)
    }

    private fun duration(call: Call): String {
        val start = call.details.connectTimeMillis
        if (start <= 0) return ""
        val sec = ((System.currentTimeMillis() - start) / 1000).coerceAtLeast(0)
        return "%d:%02d".format(sec / 60, sec % 60)
    }

    private fun showEnded() {
        tvStatus.text = getString(R.string.status_ended)
        btnAnswer.visibility = View.GONE
        btnSpeaker.visibility = View.GONE
        btnHangUp.visibility = View.INVISIBLE
        if (!closing) {
            closing = true
            handler.postDelayed(finishRunnable, 1500)
        }
    }

    private fun cancelClosing() {
        if (closing) {
            closing = false
            handler.removeCallbacks(finishRunnable)
        }
    }

    // The green hardware button on the Doro also answers the call
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_CALL) {
            val call = CallManager.currentCall
            if (call != null && CallManager.stateOf(call) == Call.STATE_RINGING) {
                CallManager.answer(call)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        /** How long to hold a finger on "Hang up". Set to 0 for a normal tap. */
        const val HANG_UP_HOLD_MS = 800L
    }
}
