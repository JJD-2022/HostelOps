package com.example.hostelops.student

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class CreateComplaintActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var imageUri: Uri? = null
    private val PICK_IMAGE_REQUEST = 1

    private lateinit var ivPreview: ImageView
    private lateinit var llUploadPrompt: LinearLayout
    private lateinit var progressBar: ProgressBar
    
    private var studentRollNo: String = ""
    private var studentPhone: String = ""
    private var studentName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_complaint)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etComplaint = findViewById<EditText>(R.id.etComplaint)
        val btnPickImage = findViewById<View>(R.id.btnPickImage)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        progressBar = findViewById(R.id.progressBar)

        ivPreview = findViewById(R.id.ivPreview)
        llUploadPrompt = findViewById(R.id.llUploadPrompt)

        toolbar.setNavigationOnClickListener { finish() }
        
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        studentName = doc.getString("name") ?: ""
                        studentRollNo = doc.getString("rollNo") ?: ""
                        studentPhone = doc.getString("phone") ?: ""
                    }
                }
        }

        btnPickImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        btnSubmit.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val description = etComplaint.text.toString().trim()

            if (title.isEmpty() || description.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            progressBar.visibility = View.VISIBLE
            btnSubmit.isEnabled = false

            if (imageUri != null) {
                uploadImageAndSubmit(title, description)
            } else {
                submitComplaint(title, description, "")
            }
        }
    }

    private fun uploadImageAndSubmit(title: String, description: String) {
        val fileName = "complaints/${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)

        ref.putFile(imageUri!!)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    submitComplaint(title, description, uri.toString())
                }
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                findViewById<Button>(R.id.btnSubmit).isEnabled = true
                Toast.makeText(this, "Image Upload Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun submitComplaint(title: String, description: String, imageUrl: String) {
        val complaintId = UUID.randomUUID().toString()
        val complaintData = hashMapOf(
            "id" to complaintId,
            "studentId" to auth.currentUser?.uid,
            "studentName" to studentName,
            "studentRollNo" to studentRollNo,
            "studentEmail" to (auth.currentUser?.email ?: ""),
            "studentPhone" to studentPhone,
            "title" to title,
            "description" to description,
            "status" to "Pending",
            "timestamp" to System.currentTimeMillis(),
            "imageUrl" to imageUrl
        )

        db.collection("complaints").document(complaintId)
            .set(complaintData)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Complaint Submitted Successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                findViewById<Button>(R.id.btnSubmit).isEnabled = true
                Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.data
            ivPreview.setImageURI(imageUri)
            ivPreview.visibility = View.VISIBLE
            llUploadPrompt.visibility = View.GONE
        }
    }
}
