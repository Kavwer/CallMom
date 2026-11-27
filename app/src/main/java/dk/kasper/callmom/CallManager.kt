package dk.kasper.callmom

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile

/** Shared place that keeps track of ongoing calls so the screens can show them. */
object CallManager {
    var service: CallService? = null

    private val calls = mutableListOf<Call>()
    private val listeners = mutableSetOf<() -> Unit>()

    /** The call the screen should show. A ringing call takes priority. */
    val currentCall: Call?
        get() = calls.lastOrNull { stateOf(it) == Call.STATE_RINGING } ?: calls.lastOrNull()

    fun hasActiveCall(): Boolean = calls.any { stateOf(it) != Call.STATE_DISCONNECTED }

    fun add(call: Call) { calls.add(call); notifyChanged() }
    fun remove(call: Call) { calls.remove(call); notifyChanged() }

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }
    fun notifyChanged() { listeners.toList().forEach { it() } }

    @Suppress("DEPRECATION")
    fun stateOf(call: Call): Int =
        if (Build.VERSION.SDK_INT >= 31) call.details.state else call.state

    fun numberOf(call: Call): String? = call.details.handle?.schemeSpecificPart

    fun isIncoming(call: Call): Boolean =
        call.details.callDirection == Call.Details.DIRECTION_INCOMING

    fun answer(call: Call) {
        if (stateOf(call) == Call.STATE_RINGING) call.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun hangUp(call: Call) {
        if (stateOf(call) == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }

    @Suppress("DEPRECATION")
    fun isSpeakerOn(): Boolean =
        service?.callAudioState?.route == CallAudioState.ROUTE_SPEAKER

    @Suppress("DEPRECATION")
    fun setSpeaker(on: Boolean) {
        service?.setAudioRoute(
            if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        )
    }
}
