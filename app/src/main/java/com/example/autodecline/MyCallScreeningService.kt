package com.example.autodecline

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi

/**
 * Blocks every incoming call that is **not** in the user's contacts.
 * Contacts ⇒ allowed.  Unknown numbers ⇒ rejected silently (no ring, no log, no notif).
 */
@RequiresApi(Build.VERSION_CODES.Q)
class MyCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart ?: return

        val response = if (isInContacts(contentResolver, number)) {
            // Let the phone ring normally
            CallResponse.Builder().build()
        } else {
            // Block everything else
            CallResponse.Builder()
                .setRejectCall(true)
                .setDisallowCall(true)
                .setSkipCallLog(true)
                .setSkipNotification(true)
                .build()
        }

        respondToCall(callDetails, response)
    }

    private fun isInContacts(cr: ContentResolver, phoneNumber: String): Boolean {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        cr.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use {
            return it.moveToFirst()
        }
        return false
    }
}
