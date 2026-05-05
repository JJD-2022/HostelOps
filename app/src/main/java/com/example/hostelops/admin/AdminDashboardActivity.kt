package com.example.hostelops.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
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
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ComplaintAdapter
    private val complaintsList = mutableListOf<Complaint>()
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var tvTitle: TextView
    private lateinit var navHeaderName: TextView
    private lateinit var navHeaderEmail: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        drawerLayout = findViewById(R.id.drawerLayout)
        val navView = findViewById<NavigationView>(R.id.navView)
        val btnMenu = findViewById<ShapeableImageView>(R.id.btnMenu)
        val rvRecentComplaints = findViewById<RecyclerView>(R.id.rvRecentComplaints)
        val flProfile = findViewById<View>(R.id.flProfile)
        val cardManageUsers = findViewById<MaterialCardView>(R.id.cardManageUsers)
        val cardAnnouncements = findViewById<MaterialCardView>(R.id.cardAnnouncements)
        tvTitle = findViewById(R.id.tvTitle)

        val headerView = navView.getHeaderView(0)
        navHeaderName = headerView.findViewById(R.id.nav_header_name)
        navHeaderEmail = headerView.findViewById<TextView>(R.id.nav_header_email)

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        setupUserDataListener()

        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_home -> drawerLayout.closeDrawer(GravityCompat.START)
                R.id.nav_announcements -> {
                    startActivity(Intent(this, AnnouncementsActivity::class.java))
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, AdminProfileActivity::class.java))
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
            startActivity(Intent(this, AdminProfileActivity::class.java))
        }

        cardManageUsers.setOnClickListener {
            startActivity(Intent(this, ManageUsersActivity::class.java))
        }

        cardAnnouncements.setOnClickListener {
            startActivity(Intent(this, PostAnnouncementActivity::class.java))
        }

        rvRecentComplaints.layoutManager = LinearLayoutManager(this)
        adapter = ComplaintAdapter(complaintsList)
        rvRecentComplaints.adapter = adapter

        fetchRecentComplaints()
        fetchAnalytics()
    }

    private fun fetchAnalytics() {
        val tvTotal = findViewById<TextView>(R.id.tvTotalComplaints)
        val tvResolved = findViewById<TextView>(R.id.tvResolvedComplaints)

        db.collection("complaints").addSnapshotListener { value, error ->
            if (error != null) return@addSnapshotListener
            
            val total = value?.size() ?: 0
            var resolved = 0
            
            value?.documents?.forEach { doc ->
                if (doc.getString("status") == "RESOLVED") {
                    resolved++
                }
            }
            
            tvTotal.text = total.toString()
            tvResolved.text = resolved.toString()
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
                        val name = snapshot.getString("name") ?: "Admin"
                        tvTitle.text = "Hello, $name 👋"
                        navHeaderName.text = name
                        
                        // Update profile letter
                        updateProfileUI(name)
                    }
                }
        }
    }

    private fun updateProfileUI(name: String) {
        val letter = if (name.isNotEmpty()) name[0].uppercaseChar().toString() else "A"
        
        // Update dashboard profile
        findViewById<TextView>(R.id.tvProfileLetter)?.text = letter
        
        // Update nav header profile
        val navView = findViewById<NavigationView>(R.id.navView)
        val headerView = navView.getHeaderView(0)
        // Note: nav_header.xml also needs updating to include the letter layout
    }

    private fun fetchRecentComplaints() {
        db.collection("complaints")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener

                complaintsList.clear()
                value?.documents?.forEach { doc ->
                    val complaint = doc.toObject(Complaint::class.java)
                    if (complaint != null) {
                        complaintsList.add(complaint)
                    }
                }
                adapter.notifyDataSetChanged()
            }
    }
}
