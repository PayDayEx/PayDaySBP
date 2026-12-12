package xyz.paydaywebapp.sbp

import android.content.Context
import androidx.core.content.edit

class Preferences(context: Context) {

    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var askBeforePaying: Boolean
        get() = prefs.getBoolean(KEY_ASK, false)
        set(value) {
            prefs.edit { putBoolean(KEY_ASK, value) }
        }

    var bankLinks: Boolean
        get() = prefs.getBoolean(KEY_BANK_LINKS, false)
        set(value) {
            prefs.edit { putBoolean(KEY_BANK_LINKS, value) }
        }

    var banks: Set<String>
        get() = prefs.getStringSet(KEY_BANKS, null).orEmpty().toSet()
        set(value) {
            prefs.edit { putStringSet(KEY_BANKS, value.toSet()) }
        }

    private companion object {
        const val FILE = "settings"
        const val KEY_ASK = "ask_before_paying"
        const val KEY_BANK_LINKS = "bank_links"
        const val KEY_BANKS = "bank_links_selected"
    }
}
