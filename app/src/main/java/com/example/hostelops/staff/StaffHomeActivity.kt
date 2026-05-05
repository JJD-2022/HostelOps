package com.example.hostelops.staff

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.auth.role.RoleSelectionActivity
import com.example.hostelops.settings.SettingsActivity
import com.example.hostelops.student.AnnouncementsActivity
import com.example.hostelops.model.Complaint
import com.example.hostelops.student.ComplaintAdapter
import com.example.hostelops.student.ViewComplaintsActivity
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

import androidx.core.widget.addTextChangedListener
import android.widget.*
import androidx.appcompat.app.AlertDialog

class StaffHomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ComplaintAdapter
    private val allComplaints = mutableListOf<Complaint>()
    private val filteredComplaints = mutableListOf<Complaint>()
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var tvTitle: TextView
    private lateinit var navHeaderName: TextView
    private lateinit var navHeaderEmail: TextView
    
    private var selectedBlock: String = ""
    private var selectedFloor: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_staff_home)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        drawerLayout = findViewById(R.id.drawerLayout)
        val navView = findViewById<NavigationView>(R.id.navView)
        val btnMenu = findViewById<ShapeableImageView>(R.id.btnMenu)
        val rvAllComplaints = findViewById<RecyclerView>(R.id.rvAllComplaints)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val filterBlock = findViewById<AutoCompleteTextView>(R.id.filterBlock)
        val filterFloor = findViewById<EditText>(R.id.filterFloor)
        val btnClearFilter = findViewById<ImageButton>(R.id.btnClearFilter)
        tvTitle = findViewById(R.id.tvTitle)
        val flProfile = findViewById<View>(R.id.flProfile)

        val headerView = navView.getHeaderView(0)
        navHeaderName = headerView.findViewById(R.id.nav_header_name)
        navHeaderEmail = headerView.findViewById<TextView>(R.id.nav_header_email)

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        setupUserDataListener()
        setupFilters(filterBlock, filterFloor, btnClearFilter)

        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_home -> drawerLayout.closeDrawer(GravityCompat.START)
                R.id.nav_announcements -> {
                    startActivity(Intent(this, AnnouncementsActivity::class.java))
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, StaffProfileActivity::class.java))
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
                R.id.nav_logout -> {
                    auth.signOut()
                    val intent = Intent(this, RoleSelectionActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        flProfile.setOnClickListener {
            startActivity(Intent(this, StaffProfileActivity::class.java))
        }

        rvAllComplaints.layoutManager = LinearLayoutManager(this)
        adapter = ComplaintAdapter(filteredComplaints) { complaint ->
            showStatusUpdateDialog(complaint)
        }
        rvAllComplaints.adapter = adapter

        fetchAllComplaints(progressBar)
    }

    private fun setupFilters(filterBlock: AutoCompleteTextView, filterFloor: EditText, btnClearFilter: ImageButton) {
        val blocks = arrayOf("A Block", "B Block", "C Block", "D Block")
        val blockAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, blocks)
        filterBlock.setAdapter(blockAdapter)

        filterBlock.setOnItemClickListener { _, _, position, _ ->
            selectedBlock = blocks[position]
            applyFilters()
        }

        filterFloor.addTextChangedListener {
            selectedFloor = it.toString().trim()
            applyFilters()
        }

        btnClearFilter.setOnClickListener {
            filterBlock.setText("")
            filterFloor.setText("")
            selectedBlock = ""
            selectedFloor = ""
            applyFilters()
        }
    }

    private fun applyFilters() {
        filteredComplaints.clear()
        allComplaints.forEach { complaint ->
            val matchesBlock = selectedBlock.isEmpty() || complaint.block == selectedBlock
            val matchesFloor = selectedFloor.isEmpty() || complaint.floor == selectedFloor
            if (matchesBlock && matchesFloor) {
                filteredComplaints.add(complaint)
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun showStatusUpdateDialog(complaint: Complaint) {
        val options = arrayOf("NOT SEEN", "IN PROGRESS", "RESOLVED")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Update Status")
        builder.setItems(options) { _, which ->
            val newStatus = when (which) {
                0 -> "NOT_SEEN"
                1 -> "IN_PROGRESS"
                2 -> "RESOLVED"
                else -> "NOT_SEEN"
            }
            
            if (newStatus == "RESOLVED") {
                val intent = Intent(this@StaffHomeActivity, UpdateComplaintActivity::class.java)
                intent.putExtra("complaintId", complaint.id)
                startActivity(intent)
            } else {
                updateComplaintStatus(complaint.id, newStatus)
            }
        }
        builder.show()
    }

    private fun updateComplaintStatus(complaintId: String, newStatus: String) {
        db.collection("complaints").document(complaintId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, "Status Updated to $newStatus", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupUserDataListener() {
        val user = auth.currentUser
        user?.let {
            navHeaderEmail.text = it.email
            db.collection("users").document(it.uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    if (snapshot != null && snapshot.exists()) {
                        val name = snapshot.getString("name") ?: "Staff"
                        tvTitle.text = "Hello, $name 👋"
                        navHeaderName.text = name
                        
                        updateProfileUI(name)
                    }
                }
        }
    }

    private fun updateProfileUI(name: String) {
        val letter = if (name.isNotEmpty()) name[0].uppercaseChar().toString() else "S"
        
        // Update home profile
        findViewById<TextView>(R.id.tvProfileLetter)?.text = letter
        
        // Update nav header profile
        val navView = findViewById<NavigationView>(R.id.navView)
        val headerView = navView.getHeaderView(0)
        headerView.findViewById<TextView>(R.id.tvProfileLetter)?.text = letter
    }

    private fun fetchAllComplaints(progressBar: ProgressBar) {

        db.collection("complaints")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                progressBar.visibility = View.GONE
                if (error != null) {
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                allComplaints.clear()
                value?.documents?.forEach { doc ->
                    val complaint = doc.toObject(Complaint::class.java)
                    if (complaint != null) {
                        allComplaints.add(complaint)
                    }
                }
                applyFilters()
            }
    }

}
