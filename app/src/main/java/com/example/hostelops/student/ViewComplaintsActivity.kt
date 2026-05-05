package com.example.hostelops.student

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.model.Complaint
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ViewComplaintsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ComplaintAdapter
    private val complaintsList = mutableListOf<Complaint>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_complaints)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val rvComplaints = findViewById<RecyclerView>(R.id.rvComplaints)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val llEmpty = findViewById<LinearLayout>(R.id.llEmpty)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener { finish() }

        rvComplaints.layoutManager = LinearLayoutManager(this)
        adapter = ComplaintAdapter(complaintsList)
        rvComplaints.adapter = adapter

        fetchComplaints(progressBar, llEmpty)
    }

    private fun fetchComplaints(progressBar: ProgressBar, llEmpty: LinearLayout) {
        val userId = auth.currentUser?.uid ?: return
        progressBar.visibility = View.VISIBLE

        db.collection("complaints")
            .whereEqualTo("studentId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                progressBar.visibility = View.GONE
                if (error != null) {
                    // Log the error message which contains the link to create the index
                    Log.e("ViewComplaintsActivity", "Firestore Error: ${error.message}")
                    return@addSnapshotListener
                }

                complaintsList.clear()
                value?.documents?.forEach { doc ->
                    val complaint = doc.toObject(Complaint::class.java)
                    if (complaint != null) {
                        complaintsList.add(complaint)
                    }
                }

                if (complaintsList.isEmpty()) {
                    llEmpty.visibility = View.VISIBLE
                } else {
                    llEmpty.visibility = View.GONE
                }
                adapter.notifyDataSetChanged()
            }
    }
}
