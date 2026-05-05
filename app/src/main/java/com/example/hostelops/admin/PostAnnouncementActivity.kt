package com.example.hostelops.admin

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.webkit.MimeTypeMap
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.model.Announcement
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID

class PostAnnouncementActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    
    private var adminName: String = "Admin"
    private var selectedFileUri: Uri? = null
    private var selectedFileName: String = ""
    private var selectedFileType: String = ""
    private var existingAnnouncementId: String? = null
    private var existingFileUrl: String = ""
    
    private val PICK_FILE_REQUEST = 2

    private lateinit var tvFileName: TextView
    private lateinit var tvFileSize: TextView
    private lateinit var ivFileIcon: ImageView
    private lateinit var btnClearFile: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var btnPost: Button
    private lateinit var etTitle: EditText
    private lateinit var etMessage: EditText
    private lateinit var toolbar: MaterialToolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_announcement)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        etTitle = findViewById(R.id.etTitle)
        etMessage = findViewById(R.id.etMessage)
        btnPost = findViewById(R.id.btnPost)
        progressBar = findViewById(R.id.progressBar)
        toolbar = findViewById(R.id.toolbar)
        
        val btnPickFile = findViewById<View>(R.id.btnPickFile)
        tvFileName = findViewById(R.id.tvFileName)
        tvFileSize = findViewById(R.id.tvFileSize)
        ivFileIcon = findViewById(R.id.ivFileIcon)
        btnClearFile = findViewById(R.id.btnClearFile)

        toolbar.setNavigationOnClickListener { finish() }

        // Check if we are editing an existing announcement
        existingAnnouncementId = intent.getStringExtra("ANNOUNCEMENT_ID")
        if (existingAnnouncementId != null) {
            loadAnnouncementData(existingAnnouncementId!!)
            toolbar.title = "Edit Announcement"
            btnPost.text = "Update Announcement"
        }

        // Fetch admin name
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { doc ->
                    adminName = doc.getString("name") ?: "Admin"
                }
        }

        btnPickFile.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            intent.putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
            startActivityForResult(Intent.createChooser(intent, "Select File"), PICK_FILE_REQUEST)
        }

        btnClearFile.setOnClickListener {
            resetFileSelection()
        }

        btnPost.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val message = etMessage.text.toString().trim()

            if (title.isEmpty() || message.isEmpty()) {
                Toast.makeText(this, "Please fill title and message", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            progressBar.visibility = View.VISIBLE
            btnPost.isEnabled = false

            if (selectedFileUri != null) {
                uploadFileAndPost(title, message)
            } else {
                saveAnnouncement(title, message, existingFileUrl, selectedFileName, selectedFileType)
            }
        }
    }

    private fun loadAnnouncementData(id: String) {
        db.collection("announcements").document(id).get()
            .addOnSuccessListener { doc ->
                val announcement = doc.toObject(Announcement::class.java)
                if (announcement != null) {
                    etTitle.setText(announcement.title)
                    etMessage.setText(announcement.message)
                    if (announcement.fileUrl.isNotEmpty()) {
                        existingFileUrl = announcement.fileUrl
                        selectedFileName = announcement.fileName
                        selectedFileType = announcement.fileType
                        tvFileName.text = announcement.fileName
                        tvFileSize.text = "Existing File"
                        btnClearFile.visibility = View.VISIBLE
                        
                        val iconRes = when (announcement.fileType) {
                            "image" -> android.R.drawable.ic_menu_gallery
                            "pdf" -> android.R.drawable.ic_menu_save
                            else -> android.R.drawable.ic_menu_edit
                        }
                        ivFileIcon.setImageResource(iconRes)
                    }
                }
            }
    }

    private fun resetFileSelection() {
        selectedFileUri = null
        selectedFileName = ""
        selectedFileType = ""
        existingFileUrl = ""
        tvFileName.text = "Attach File (PDF, DOCX, Image)"
        tvFileSize.text = "No file selected"
        ivFileIcon.setImageResource(android.R.drawable.ic_menu_add)
        btnClearFile.visibility = View.GONE
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_FILE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            selectedFileUri = data.data
            selectedFileUri?.let { uri ->
                val cursor = contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        selectedFileName = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        val sizeIndex = it.getColumnIndexOrThrow(OpenableColumns.SIZE)
                        val size = it.getLong(sizeIndex)
                        
                        tvFileName.text = selectedFileName
                        tvFileSize.text = String.format("%.2f KB", size / 1024.0)
                        btnClearFile.visibility = View.VISIBLE
                        
                        // Set icon based on type
                        val mimeType = contentResolver.getType(uri)
                        selectedFileType = when {
                            mimeType?.startsWith("image") == true -> {
                                ivFileIcon.setImageResource(android.R.drawable.ic_menu_gallery)
                                "image"
                            }
                            mimeType == "application/pdf" -> {
                                ivFileIcon.setImageResource(android.R.drawable.ic_menu_save)
                                "pdf"
                            }
                            else -> {
                                ivFileIcon.setImageResource(android.R.drawable.ic_menu_edit)
                                "docx"
                            }
                        }
                    }
                }
            }
        }
    }

    private fun uploadFileAndPost(title: String, message: String) {
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(contentResolver.getType(selectedFileUri!!))
        val fileName = "announcements/${UUID.randomUUID()}.$extension"
        val ref = storage.reference.child(fileName)

        ref.putFile(selectedFileUri!!)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    saveAnnouncement(title, message, uri.toString(), selectedFileName, selectedFileType)
                }
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                btnPost.isEnabled = true
                Toast.makeText(this, "File Upload Failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveAnnouncement(title: String, message: String, fileUrl: String, fileName: String, fileType: String) {
        val announcementId = existingAnnouncementId ?: UUID.randomUUID().toString()
        val userId = auth.currentUser?.uid ?: ""
        
        val announcement = Announcement(
            id = announcementId,
            title = title,
            message = message,
            adminId = userId,
            adminName = adminName,
            timestamp = System.currentTimeMillis(),
            fileUrl = fileUrl,
            fileName = fileName,
            fileType = fileType
        )

        db.collection("announcements").document(announcementId)
            .set(announcement)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                val msg = if (existingAnnouncementId != null) "Updated" else "Posted"
                Toast.makeText(this, "Announcement $msg Successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                btnPost.isEnabled = true
                Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
