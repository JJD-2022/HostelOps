package com.example.hostelops.student

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.admin.AnnouncementAdapter
import com.example.hostelops.model.Announcement
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AnnouncementsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: AnnouncementAdapter
    private val announcementList = mutableListOf<Announcement>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_announcements)

        db = FirebaseFirestore.getInstance()

        val rvAnnouncements = findViewById<RecyclerView>(R.id.rvAnnouncements)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val llEmpty = findViewById<LinearLayout>(R.id.llEmpty)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener { finish() }

        rvAnnouncements.layoutManager = LinearLayoutManager(this)
        adapter = AnnouncementAdapter(announcementList)
        rvAnnouncements.adapter = adapter

        fetchAnnouncements(progressBar, llEmpty)
    }

    private fun fetchAnnouncements(progressBar: ProgressBar, llEmpty: LinearLayout) {
        progressBar.visibility = View.VISIBLE
        
        db.collection("announcements")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                progressBar.visibility = View.GONE
                if (error != null) {
                    // This error often contains a link to create the required index
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
                    android.util.Log.e("AnnouncementsActivity", "Firestore Error: ${error.message}")
                    return@addSnapshotListener
                }

                announcementList.clear()
                value?.documents?.forEach { doc ->
                    val announcement = doc.toObject(Announcement::class.java)
                    if (announcement != null) {
                        announcementList.add(announcement)
                    }
                }

                if (announcementList.isEmpty()) {
                    llEmpty.visibility = View.VISIBLE
                } else {
                    llEmpty.visibility = View.GONE
                }
                adapter.notifyDataSetChanged()
            }
    }
}
