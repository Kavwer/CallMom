package dk.kasper.callmom

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle

/**
 * Android sends every call here once the app is the default phone app.
 * This is where the automatic parts happen: speaker on, and auto-answer when Mom calls.
 */
class CallService : InCallService() {

    private val handler = Handler(Looper.getMainLooper())
    private val pendingAnswers = mutableMapOf<Call, Runnable>()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            applySpeakerFor(state)
            CallManager.notifyChanged()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            CallManager.notifyChanged()
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.service = this
        call.registerCallback(callback)
        CallManager.add(call)

        // A dual-SIM phone may ask which SIM to use – pick the first one automatically
        if (CallManager.stateOf(call) == Call.STATE_SELECT_PHONE_ACCOUNT) {
            @Suppress("DEPRECATION")
            val accounts = call.details.intentExtras
                ?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
            accounts?.firstOrNull()?.let { call.phoneAccountSelected(it, false) }
        }

        val prefs = Prefs(this)
        // Is Mom (or one of the extra approved numbers) calling?
        val approvedRinging = CallManager.isIncoming(call) &&
            CallManager.stateOf(call) == Call.STATE_RINGING &&
            prefs.shouldAutoAnswer(CallManager.numberOf(call))

        if (approvedRinging && prefs.autoAnswer) {
            val answerLater = Runnable {
                pendingAnswers.remove(call)
                CallManager.answer(call) // only does something if it's still ringing
            }
            pendingAnswers[call] = answerLater
            handler.postDelayed(answerLater, prefs.autoAnswerDelaySec * 1000L)
        }

        applySpeakerFor(CallManager.stateOf(call))
        showCallScreen()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callback)
        pendingAnswers.remove(call)?.let { handler.removeCallbacks(it) }
        CallManager.remove(call)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        CallManager.notifyChanged()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (CallManager.service === this) CallManager.service = null
        super.onDestroy()
    }

    /**
     * Turns the speaker on when dialing and when the call connects.
     * It's set again shortly after connecting, because the phone sometimes
     * switches back to the earpiece by itself when the call is answered.
     * If the user turns the speaker off mid-call, it stays off.
     */
    private fun applySpeakerFor(state: Int) {
        if (!Prefs(this).alwaysSpeaker) return
        when (state) {
            Call.STATE_DIALING, Call.STATE_CONNECTING -> speakerOn()
            Call.STATE_ACTIVE -> {
                speakerOn()
                handler.postDelayed({ speakerOn() }, 800)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun speakerOn() {
        setAudioRoute(CallAudioState.ROUTE_SPEAKER)
        CallManager.notifyChanged()
    }

    private fun showCallScreen() {
        startActivity(
            Intent(this, CallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }
}
