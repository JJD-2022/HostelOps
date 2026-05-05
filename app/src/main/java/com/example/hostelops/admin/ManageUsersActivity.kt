package com.example.hostelops.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.google.android.material.imageview.ShapeableImageView
import com.google.firebase.firestore.FirebaseFirestore

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = ""
)

class UserAdapter(private val users: MutableList<User>, private val onDelete: (User) -> Unit) :
    RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvUserName)
        val tvEmail: TextView = view.findViewById(R.id.tvUserEmail)
        val tvRole: TextView = view.findViewById(R.id.tvUserRole)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteUser)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]
        holder.tvName.text = user.name
        holder.tvEmail.text = user.email
        holder.tvRole.text = "Role: ${user.role.capitalize()}"
        holder.btnDelete.setOnClickListener { onDelete(user) }
    }

    override fun getItemCount() = users.size
}

class ManageUsersActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: UserAdapter
    private val userList = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_users)

        db = FirebaseFirestore.getInstance()

        val rvUsers = findViewById<RecyclerView>(R.id.rvUsers)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener { finish() }

        rvUsers.layoutManager = LinearLayoutManager(this)
        adapter = UserAdapter(userList) { user ->
            showDeleteDialog(user)
        }
        rvUsers.adapter = adapter

        fetchUsers(progressBar)
    }

    private fun fetchUsers(progressBar: ProgressBar) {
        db.collection("users").addSnapshotListener { value, error ->
            progressBar.visibility = View.GONE
            if (error != null) return@addSnapshotListener

            userList.clear()
            value?.documents?.forEach { doc ->
                val user = doc.toObject(User::class.java)
                if (user != null) userList.add(user)
            }
            adapter.notifyDataSetChanged()
        }
    }

    private fun showDeleteDialog(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Delete User")
            .setMessage("Are you sure you want to delete ${user.name}?")
            .setPositiveButton("Delete") { _, _ ->
                db.collection("users").document(user.uid).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "User deleted", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
