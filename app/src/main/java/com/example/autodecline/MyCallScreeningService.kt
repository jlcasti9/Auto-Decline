package com.example.autodecline

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import androidx.preference.PreferenceManager

/**
 * Blocks every incoming call that is **not** in the user's contacts.
 * Contacts ⇒ allowed.  Unknown numbers ⇒ rejected silently (no ring, no log, no notif).
 */
@RequiresApi(Build.VERSION_CODES.Q)
class MyCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val incoming = callDetails.handle.schemeSpecificPart

        // 1️⃣ Let contacts ring through
        if (isInContacts(incoming)) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        // 2️⃣ Block everything else, honoring the two toggles
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        val response = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipCallLog(prefs.getBoolean("pref_hide_log", false))
            .setSkipNotification(prefs.getBoolean("pref_hide_notif", false))
            .build()

        respondToCall(callDetails, response)
    }

    /** true if the number belongs to any saved contact */
    private fun isInContacts(phoneNumber: String?): Boolean {
        if (phoneNumber.isNullOrBlank()) return false

        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )

        contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
            ?.use { return it.moveToFirst() }

        return false
    }
}
