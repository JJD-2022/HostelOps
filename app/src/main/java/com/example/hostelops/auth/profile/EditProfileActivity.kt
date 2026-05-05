package com.example.hostelops.auth.profile

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var role: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etName = findViewById<EditText>(R.id.etName)
        val etExtraField = findViewById<EditText>(R.id.etExtraField)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val tilExtraField = findViewById<TextInputLayout>(R.id.tilExtraField)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener { finish() }

        val user = auth.currentUser
        if (user != null) {
            db.collection("users").document(user.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        role = doc.getString("role") ?: ""
                        etName.setText(doc.getString("name"))
                        etPhone.setText(doc.getString("phone"))
                        
                        when (role) {
                            "student" -> {
                                tilExtraField.visibility = android.view.View.VISIBLE
                                tilExtraField.hint = "Roll Number"
                                etExtraField.setText(doc.getString("rollNo"))
                            }
                            "staff", "admin" -> {
                                tilExtraField.visibility = android.view.View.VISIBLE
                                tilExtraField.hint = "Staff ID"
                                etExtraField.setText(doc.getString("staffId"))
                            }
                            else -> tilExtraField.visibility = android.view.View.GONE
                        }
                    }
                }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val extra = etExtraField.text.toString().trim()
            val phone = etPhone.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updates = hashMapOf<String, Any>(
                "name" to name,
                "phone" to phone
            )
            if (role == "student") updates["rollNo"] = extra
            if (role == "staff" || role == "admin") updates["staffId"] = extra

            val userId = auth.currentUser!!.uid
            db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener {
                    if (role == "admin") {
                        updateAdminNameInAnnouncements(name)
                    } else if (role == "student") {
                        updateStudentNameInComplaints(name)
                    }
                    Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show()
                    finish()
                }
        }
    }

    private fun updateAdminNameInAnnouncements(newName: String) {
        db.collection("announcements")
            .whereEqualTo("adminId", auth.currentUser?.uid)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val batch = db.batch()
                for (doc in querySnapshot.documents) {
                    batch.update(doc.reference, "adminName", newName)
                }
                batch.commit()
            }
    }

    private fun updateStudentNameInComplaints(newName: String) {
        db.collection("complaints")
            .whereEqualTo("studentId", auth.currentUser?.uid)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val batch = db.batch()
                for (doc in querySnapshot.documents) {
                    batch.update(doc.reference, "studentName", newName)
                }
                batch.commit()
            }
    }
}
