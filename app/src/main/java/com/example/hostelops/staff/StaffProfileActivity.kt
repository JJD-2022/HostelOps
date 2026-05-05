package com.example.hostelops.staff

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.auth.profile.EditProfileActivity
import com.example.hostelops.auth.role.RoleSelectionActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StaffProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_staff_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        refreshData()

        findViewById<MaterialButton>(R.id.btnEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            val intent = Intent(this, RoleSelectionActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
    }

    private fun refreshData() {
        val user = auth.currentUser
        user?.let {
            findViewById<TextView>(R.id.tvProfileEmail).text = it.email
            db.collection("users").document(it.uid).get()
                .addOnSuccessListener { document ->
                    if (document != null) {
                        val name = document.getString("name") ?: "N/A"
                        findViewById<TextView>(R.id.tvProfileName).text = name
                        findViewById<TextView>(R.id.tvProfileStaffId).text = document.getString("staffId") ?: "N/A"
                        findViewById<TextView>(R.id.tvProfilePhone).text = document.getString("phone") ?: "Not Provided"
                        
                        // Update profile letter
                        val letter = if (name.isNotEmpty() && name != "N/A") name[0].uppercaseChar().toString() else "S"
                        findViewById<TextView>(R.id.tvProfileLetter)?.text = letter
                    }
                }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshData()
    }
}
