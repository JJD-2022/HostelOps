package com.example.hostelops.auth.role

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.auth.student.StudentLoginActivity
import com.example.hostelops.auth.staff.StaffLoginActivity
import com.example.hostelops.auth.admin.AdminLoginActivity
import com.example.hostelops.student.StudentHomeActivity
import com.example.hostelops.staff.StaffHomeActivity
import com.example.hostelops.admin.AdminDashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RoleSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            checkUserRoleAndRedirect()
        }

        setContentView(R.layout.activity_role_selection)
        setupClickListeners()
    }

    private fun checkUserRoleAndRedirect() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val targetIntent: Intent? = when (document.getString("role")) {
                        "student" -> Intent(this@RoleSelectionActivity, StudentHomeActivity::class.java)
                        "staff" -> Intent(this@RoleSelectionActivity, StaffHomeActivity::class.java)
                        "admin" -> Intent(this@RoleSelectionActivity, AdminDashboardActivity::class.java)
                        else -> null
                    }
                    if (targetIntent != null) {
                        targetIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(targetIntent)
                        finish()
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Redirect failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupClickListeners() {
        findViewById<Button>(R.id.btnStudent).setOnClickListener {
            val intent = Intent(this@RoleSelectionActivity, StudentLoginActivity::class.java)
            startActivity(intent)
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        findViewById<Button>(R.id.btnStaff).setOnClickListener {
            val intent = Intent(this@RoleSelectionActivity, StaffLoginActivity::class.java)
            startActivity(intent)
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        findViewById<Button>(R.id.btnAdmin).setOnClickListener {
            val intent = Intent(this@RoleSelectionActivity, AdminLoginActivity::class.java)
            startActivity(intent)
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}
