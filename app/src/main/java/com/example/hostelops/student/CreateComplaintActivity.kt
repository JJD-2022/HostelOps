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
import com.example.hostelops.model.Complaint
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
    
    private lateinit var etTitle: EditText
    private lateinit var etComplaint: EditText
    private lateinit var etFloor: EditText
    private lateinit var spinnerCategory: AutoCompleteTextView
    private lateinit var spinnerBlock: AutoCompleteTextView
    private lateinit var btnSubmit: Button

    private var studentRollNo: String = ""
    private var studentPhone: String = ""
    private var studentName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_complaint)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        etTitle = findViewById(R.id.etTitle)
        etComplaint = findViewById(R.id.etComplaint)
        etFloor = findViewById(R.id.etFloor)
        spinnerCategory = findViewById(R.id.spinnerCategory)
        spinnerBlock = findViewById(R.id.spinnerBlock)
        val btnPickImage = findViewById<View>(R.id.btnPickImage)
        btnSubmit = findViewById(R.id.btnSubmit)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        progressBar = findViewById(R.id.progressBar)

        ivPreview = findViewById(R.id.ivPreview)
        llUploadPrompt = findViewById(R.id.llUploadPrompt)

        setupSpinners()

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
            validateAndSubmit()
        }
    }

    private fun setupSpinners() {
        val categories = arrayOf("Electrical", "Plumbing", "Carpentry", "Cleaning", "Others")
        val blocks = arrayOf("A Block", "B Block", "C Block", "D Block")

        val catAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        spinnerCategory.setAdapter(catAdapter)

        val blockAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, blocks)
        spinnerBlock.setAdapter(blockAdapter)
    }

    private fun validateAndSubmit() {
        val title = etTitle.text.toString().trim()
        val description = etComplaint.text.toString().trim()
        val category = spinnerCategory.text.toString().trim()
        val block = spinnerBlock.text.toString().trim()
        val floor = etFloor.text.toString().trim()

        if (title.isEmpty() || description.isEmpty() || category.isEmpty() || block.isEmpty() || floor.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (imageUri == null) {
            Toast.makeText(this, "Please attach a photo evidence", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        checkForDuplicates(title, description) { isDuplicate ->
            if (isDuplicate) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this, "Duplicate complaint detected within the last hour", Toast.LENGTH_LONG).show()
            } else {
                uploadImageAndSubmit(title, description, category, block, floor)
            }
        }
    }

    private fun checkForDuplicates(title: String, description: String, callback: (Boolean) -> Unit) {
        val userId = auth.currentUser?.uid ?: return callback(false)
        val oneHourAgo = System.currentTimeMillis() - (3600 * 1000)

        db.collection("complaints")
            .whereEqualTo("studentId", userId)
            .whereGreaterThan("timestamp", oneHourAgo)
            .get()
            .addOnSuccessListener { documents ->
                for (doc in documents) {
                    val existingTitle = doc.getString("title") ?: ""
                    val existingDesc = doc.getString("description") ?: ""
                    if (existingTitle.equals(title, true) || existingDesc.equals(description, true)) {
                        callback(true)
                        return@addOnSuccessListener
                    }
                }
                callback(false)
            }
            .addOnFailureListener {
                callback(false)
            }
    }

    private fun uploadImageAndSubmit(title: String, description: String, category: String, block: String, floor: String) {
        val fileName = "complaints/${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)

        ref.putFile(imageUri!!)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    submitComplaint(title, description, category, block, floor, uri.toString())
                }
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this, "Image Upload Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun submitComplaint(title: String, description: String, category: String, block: String, floor: String, imageUrl: String) {
        val complaintId = UUID.randomUUID().toString()
        val complaint = Complaint(
            id = complaintId,
            studentId = auth.currentUser?.uid ?: "",
            studentName = studentName,
            studentRollNo = studentRollNo,
            studentEmail = auth.currentUser?.email ?: "",
            studentPhone = studentPhone,
            title = title,
            description = description,
            category = category,
            block = block,
            floor = floor,
            status = "NOT_SEEN",
            timestamp = System.currentTimeMillis(),
            imageUrl = imageUrl
        )

        db.collection("complaints").document(complaintId)
            .set(complaint)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Complaint Submitted Successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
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
