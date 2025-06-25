package com.example.autodecline

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.preference.PreferenceManager
import com.google.android.material.switchmaterial.SwitchMaterial

/**
 * Settings screen for our “Contacts-only” caller-ID blocker.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var roleButton: Button
    private lateinit var permissionButton: Button
    private lateinit var hideLogSwitch: SwitchMaterial
    private lateinit var hideNotifSwitch: SwitchMaterial

    private val requestRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { updateStatus() }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { updateStatus() }

    private val prefs by lazy {
        PreferenceManager.getDefaultSharedPreferences(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText      = findViewById(R.id.statusText)
        roleButton      = findViewById(R.id.roleButton)
        permissionButton= findViewById(R.id.permissionButton)
        hideLogSwitch   = findViewById(R.id.hideLogSwitch)
        hideNotifSwitch = findViewById(R.id.hideNotifSwitch)

        roleButton.setOnClickListener { requestCallScreeningRoleIfPossible() }
        permissionButton.setOnClickListener {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }

        // restore saved toggle states
        hideLogSwitch.isChecked   = prefs.getBoolean("pref_hide_log", false)
        hideNotifSwitch.isChecked = prefs.getBoolean("pref_hide_notif", false)

        hideLogSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("pref_hide_log", checked).apply()
        }
        hideNotifSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("pref_hide_notif", checked).apply()
        }

        updateStatus()
    }

    /** Ask the user to grant the CALL_SCREENING role (Android 10+). */
    private fun requestCallScreeningRoleIfPossible() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        ) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            requestRoleLauncher.launch(intent)
        }
    }

    /** Refresh status text and enable/disable buttons. */
    private fun updateStatus() {
        val hasRole = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)
                .isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        } else false

        val hasContactsPerm = ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        //-- status text
        statusText.text = buildString {
            appendLine("Caller-ID role: ${
                if (hasRole) "ENABLED"
                else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) "UNAVAILABLE (<10)"
                else "DISABLED"
            }")
            appendLine("Contacts permission: ${if (hasContactsPerm) "GRANTED" else "DENIED"}")
        }

        //-- enable/disable buttons
        roleButton.isEnabled       = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasRole
        permissionButton.isEnabled = !hasContactsPerm

        //-- NEW: enable switches only when *both* are satisfied
        val togglesEnabled = hasRole && hasContactsPerm
        hideLogSwitch.isEnabled   = togglesEnabled
        hideNotifSwitch.isEnabled = togglesEnabled
    }

}
