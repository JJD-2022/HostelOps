package com.example.hostelops.student

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.example.hostelops.R
import com.example.hostelops.auth.role.RoleSelectionActivity
import com.example.hostelops.settings.SettingsActivity
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StudentHomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var tvWelcome: TextView
    private lateinit var navHeaderName: TextView
    private lateinit var navHeaderEmail: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_home)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        drawerLayout = findViewById(R.id.drawerLayout)
        val navView = findViewById<NavigationView>(R.id.navView)
        val btnMenu = findViewById<ShapeableImageView>(R.id.btnMenu)
        tvWelcome = findViewById(R.id.tvWelcome)
        val flProfile = findViewById<View>(R.id.flProfile)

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
                    startActivity(Intent(this, StudentProfileActivity::class.java))
                }
                R.id.nav_complaints -> {
                    startActivity(Intent(this, ViewComplaintsActivity::class.java))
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
            startActivity(Intent(this, StudentProfileActivity::class.java))
        }

        findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardComplaint).setOnClickListener {
            startActivity(Intent(this, CreateComplaintActivity::class.java))
        }

        findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardViewComplaints).setOnClickListener {
            startActivity(Intent(this, ViewComplaintsActivity::class.java))
        }

        findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardAnnouncements).setOnClickListener {
            startActivity(Intent(this, AnnouncementsActivity::class.java))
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
                        val name = snapshot.getString("name") ?: "Student"
                        tvWelcome.text = "Welcome, $name 👋"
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
}
