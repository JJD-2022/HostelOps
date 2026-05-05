package com.example.hostelops.staff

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

class UpdateComplaintActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var imageUri: Uri? = null
    private val PICK_IMAGE_REQUEST = 2
    private var complaintId: String? = null

    private lateinit var ivPreview: ImageView
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_update_complaint)

        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        complaintId = intent.getStringExtra("complaintId")
        val tvTitle = findViewById<TextView>(R.id.tvComplaintTitle)
        val tvDesc = findViewById<TextView>(R.id.tvComplaintDesc)
        val etRemarks = findViewById<EditText>(R.id.etRemarks)
        val btnPickImage = findViewById<View>(R.id.btnPickResolutionImage)
        val btnResolve = findViewById<Button>(R.id.btnResolve)
        ivPreview = findViewById(R.id.ivResolutionPreview)
        progressBar = findViewById(R.id.progressBar)

        if (complaintId != null) {
            db.collection("complaints").document(complaintId!!).get()
                .addOnSuccessListener { doc ->
                    val complaint = doc.toObject(Complaint::class.java)
                    tvTitle.text = complaint?.title
                    tvDesc.text = complaint?.description
                }
        }

        btnPickImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        btnResolve.setOnClickListener {
            val remarks = etRemarks.text.toString().trim()
            if (remarks.isEmpty() || imageUri == null) {
                Toast.makeText(this, "Remarks and Photo Proof are mandatory", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            uploadResolutionImage(remarks)
        }
    }

    private fun uploadResolutionImage(remarks: String) {
        progressBar.visibility = View.VISIBLE
        val fileName = "resolutions/${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)

        ref.putFile(imageUri!!)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    updateComplaintToResolved(remarks, uri.toString())
                }
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Upload Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateComplaintToResolved(remarks: String, imageUrl: String) {
        val updates = hashMapOf<String, Any>(
            "status" to "RESOLVED",
            "resolutionImageUrl" to imageUrl,
            "resolutionTimestamp" to System.currentTimeMillis(),
            "staffRemarks" to remarks,
            "staffId" to (FirebaseAuth.getInstance().currentUser?.uid ?: "")
        )

        db.collection("complaints").document(complaintId!!)
            .update(updates)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Complaint Resolved Successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Update Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.data
            ivPreview.setImageURI(imageUri)
        }
    }
}
