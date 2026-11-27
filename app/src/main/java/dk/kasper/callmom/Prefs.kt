package dk.kasper.callmom

import android.content.Context

/** Saved settings: who to call, and how calls are handled. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("indstillinger", Context.MODE_PRIVATE)
    private val defaultName = context.getString(R.string.default_name)

    /** Name shown on the big button (Mom). */
    var name: String
        get() = sp.getString("name", defaultName) ?: defaultName
        set(v) = sp.edit().putString("name", v).apply()

    /** Mom's number – the one the button calls, and always answered automatically. */
    var number: String
        get() = sp.getString("number", "") ?: ""
        set(v) = sp.edit().putString("number", v).apply()

    /**
     * Other numbers that are also answered automatically. One per line, optionally with a name first:
     *   John 12345678
     *   Sister: +45 87 65 43 21
     */
    var extraNumbers: String
        get() = sp.getString("extraNumbers", "") ?: ""
        set(v) = sp.edit().putString("extraNumbers", v).apply()

    /** Automatically answer when one of the approved numbers calls. */
    var autoAnswer: Boolean
        get() = sp.getBoolean("autoAnswer", true)
        set(v) = sp.edit().putBoolean("autoAnswer", v).apply()

    /** How many seconds to wait before answering automatically. */
    var autoAnswerDelaySec: Int
        get() = sp.getInt("autoAnswerDelaySec", DEFAULT_DELAY_SEC)
        set(v) = sp.edit().putInt("autoAnswerDelaySec", v.coerceIn(0, 60)).apply()

    /** Always turn on the speaker during calls. */
    var alwaysSpeaker: Boolean
        get() = sp.getBoolean("alwaysSpeaker", true)
        set(v) = sp.edit().putBoolean("alwaysSpeaker", v).apply()

    val isConfigured: Boolean get() = number.isNotBlank()

    data class Contact(val name: String, val number: String)

    /** Parses [extraNumbers] into a list of name + number. Lines without digits are skipped. */
    fun extraContacts(): List<Contact> = extraNumbers.lines().mapNotNull { line ->
        val text = line.trim()
        val start = text.indexOfFirst { it.isDigit() || it == '+' }
        if (start < 0) return@mapNotNull null
        val contactName = text.substring(0, start).trim().trimEnd(':', '-', ',').trim()
        Contact(contactName, text.substring(start).trim())
    }

    /** Is [other] Mom's number? */
    fun isFavoriteNumber(other: String?): Boolean = sameNumber(number, other)

    /** Should calls from [other] be answered automatically? (Mom + the extra numbers) */
    fun shouldAutoAnswer(other: String?): Boolean =
        isFavoriteNumber(other) || extraContacts().any { sameNumber(it.number, other) }

    /** The name to show for [other], if it's one of the saved numbers. */
    fun nameFor(other: String?): String? {
        if (isFavoriteNumber(other)) return name
        return extraContacts().firstOrNull { sameNumber(it.number, other) }?.name?.ifEmpty { null }
    }

    companion object {
        /** Default: answer automatically after 8 seconds. */
        const val DEFAULT_DELAY_SEC = 8

        /**
         * Compares the last 8 digits (Danish numbers are 8 digits), so
         * "+45 12 34 56 78", "004512345678" and "12345678" count as the same number.
         */
        fun sameNumber(x: String?, y: String?): Boolean {
            val a = (x ?: return false).filter { it.isDigit() }
            val b = (y ?: return false).filter { it.isDigit() }
            if (a.isEmpty() || b.isEmpty()) return false
            return if (a.length >= 8 && b.length >= 8) a.takeLast(8) == b.takeLast(8) else a == b
        }
    }
}
