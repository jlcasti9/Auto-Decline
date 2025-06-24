package com.example.autodecline

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

/**
 * Simple dial‑pad Activity. When this app is set as the **default dialer** it can place
 * calls and—through the CallScreening & CallRedirection services registered in the manifest—
 * block any number not found in the user’s contacts.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var input: EditText

    // Modern runtime‑permission launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* you may inspect the map if you need */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        input = findViewById(R.id.phoneNumberInput)

        // Dial‑pad buttons 0‑9 * #
        val keyIds = intArrayOf(
            R.id.key0, R.id.key1, R.id.key2, R.id.key3, R.id.key4,
            R.id.key5, R.id.key6, R.id.key7, R.id.key8, R.id.key9,
            R.id.keyStar, R.id.keyHash
        )
        keyIds.forEach { id ->
            findViewById<Button>(id).setOnClickListener { v ->
                input.append((v as Button).text)
            }
        }

        // Backspace (tap = delete last, long‑press = clear all)
        findViewById<Button>(R.id.deleteButton).apply {
            setOnClickListener { if (input.text.isNotEmpty()) input.text.delete(input.text.length - 1, input.text.length) }
            setOnLongClickListener { input.text.clear(); true }
        }

        // Place the call when user taps the green handset
        findViewById<Button>(R.id.callButton).setOnClickListener { placeCall() }

        requestNeededPermissions()
        promptUserToSetDefaultDialer()
    }

    private fun requestNeededPermissions() {
        val required = arrayOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS
        ).filter { ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (required.isNotEmpty()) permissionLauncher.launch(required.toTypedArray())
    }

    private fun promptUserToSetDefaultDialer() {
        val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        if (telecom.defaultDialerPackage != packageName) {
            startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
            })
        }
    }

    private fun placeCall() {
        val number = input.text.toString()
        if (number.isBlank()) {
            Toast.makeText(this, "Enter a number", Toast.LENGTH_SHORT).show()
            return
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestNeededPermissions()
            return
        }
        startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")))
    }
}
