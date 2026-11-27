package dk.kasper.callmom

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.Button

/**
 * Button that only reacts after a finger is held on it for [holdMs] milliseconds.
 * Protects against a tremor hanging up by accident.
 * Set holdMs to 0 for a normal tap.
 */
@SuppressLint("ClickableViewAccessibility")
fun Button.onHold(holdMs: Long, normalText: String, holdingText: String, action: () -> Unit) {
    text = normalText
    if (holdMs <= 0) {
        setOnClickListener { action() }
        return
    }
    val handler = Handler(Looper.getMainLooper())
    val fire = Runnable {
        isPressed = false
        text = normalText
        action()
    }
    setOnTouchListener { _, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressed = true
                text = holdingText
                handler.postDelayed(fire, holdMs)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(fire)
                isPressed = false
                text = normalText
            }
        }
        true
    }
}
