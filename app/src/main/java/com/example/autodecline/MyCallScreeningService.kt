package com.example.autodecline

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi

/**
 * Screens every incoming call. Logic:
 * 1. If number is in contacts → allow.
 * 2. Else if number is in *local spam list* (TODO hook remote API) → reject & log.
 * 3. Otherwise (unknown) → silence + skip notifications.
 */
@RequiresApi(Build.VERSION_CODES.Q) // CallScreeningService is API 29+
class MyCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart ?: return

        val response = when {
            isInContacts(contentResolver, number) ->
                // Let the system handle the call normally
                CallResponse.Builder().build()

            isInSpamList(number) ->
                // Hard reject known spam
                CallResponse.Builder()
                    .setRejectCall(true)
                    .setDisallowCall(true)
                    .setSkipCallLog(false) // leave a trace so users see attempted spam
                    .setSkipNotification(true)
                    .build()

            else ->
                // Unknown, not in contacts → just silence & hide
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setSilenceCall(true)
                    .setSkipCallLog(true)
                    .setSkipNotification(true)
                    .build()
        }

        respondToCall(callDetails, response)
    }

    /**
     * Quick lookup using PhoneLookup content provider.
     */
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

    /**
     * TODO Replace with real spam‑detection (local DB, remote API, ML, etc.)
     */
    private fun isInSpamList(phoneNumber: String): Boolean {
        // Placeholder: simple hard‑coded set
        val localSpam = setOf(
            "+18005551234",
            "+12345678900"
        )
        return localSpam.contains(phoneNumber)
    }
}
