package com.example.autodecline

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

/**
 * Settings screen for our Caller‑ID & Spam blocker.
 * ‑ Requests the CALL_SCREENING role on Android 10 (API 29)+
 * ‑ Requests READ_CONTACTS so our CallScreeningService can look up numbers
 */
class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var roleButton: Button

    private val requestRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { updateStatus() }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { updateStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        roleButton = findViewById(R.id.roleButton)

        roleButton.setOnClickListener { requestCallScreeningRoleIfPossible() }
        findViewById<Button>(R.id.permissionButton).setOnClickListener {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }

        updateStatus()
    }

    private fun requestCallScreeningRoleIfPossible() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return // feature not available
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        ) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            requestRoleLauncher.launch(intent)
        }
    }

    private fun updateStatus() {
        val hasRole = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        } else {
            false
        }

        val hasContacts = ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        statusText.text = buildString {
            appendLine("Caller‑ID role: ${if (hasRole) "ENABLED" else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) "UNAVAILABLE (<10)" else "DISABLED"}")
            appendLine("Contacts permission: ${if (hasContacts) "GRANTED" else "DENIED"}")
        }

        roleButton.isEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasRole
    }
}
