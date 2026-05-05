package com.example.hostelops.admin

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.model.Announcement
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AnnouncementAdapter(private val announcements: List<Announcement>) :
    RecyclerView.Adapter<AnnouncementAdapter.AnnouncementViewHolder>() {

    class AnnouncementViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvAnnouncementTitle)
        val tvMessage: TextView = view.findViewById(R.id.tvAnnouncementMessage)
        val tvAdminName: TextView = view.findViewById(R.id.tvAdminName)
        val tvTime: TextView = view.findViewById(R.id.tvAnnouncementTime)
        
        val cardAttachment: MaterialCardView = view.findViewById(R.id.cardAttachment)
        val tvAttachmentName: TextView = view.findViewById(R.id.tvAttachmentName)
        val ivAttachmentIcon: ImageView = view.findViewById(R.id.ivAttachmentIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnnouncementViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_announcement, parent, false)
        return AnnouncementViewHolder(view)
    }

    override fun onBindViewHolder(holder: AnnouncementViewHolder, position: Int) {
        val announcement = announcements[position]
        holder.tvTitle.text = announcement.title
        holder.tvMessage.text = announcement.message
        
        // Use adminName as a fallback while fetching the latest name
        holder.tvAdminName.text = "By ${announcement.adminName}"
        
        // Fetch the latest name if adminId is available
        if (announcement.adminId.isNotEmpty()) {
            FirebaseFirestore.getInstance().collection("users")
                .document(announcement.adminId)
                .get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val latestName = document.getString("name")
                        if (!latestName.isNullOrEmpty()) {
                            holder.tvAdminName.text = "By $latestName"
                        }
                    }
                }
        }
        
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        holder.tvTime.text = sdf.format(Date(announcement.timestamp))

        if (announcement.fileUrl.isNotEmpty()) {
            holder.cardAttachment.visibility = View.VISIBLE
            holder.tvAttachmentName.text = announcement.fileName
            
            val iconRes = when (announcement.fileType) {
                "image" -> android.R.drawable.ic_menu_gallery
                "pdf" -> android.R.drawable.ic_menu_save
                else -> android.R.drawable.ic_menu_edit
            }
            holder.ivAttachmentIcon.setImageResource(iconRes)
            
            holder.cardAttachment.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(announcement.fileUrl))
                holder.itemView.context.startActivity(intent)
            }
        } else {
            holder.cardAttachment.visibility = View.GONE
        }

        // Edit functionality for Admin
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUserId == announcement.adminId) {
            holder.itemView.setOnLongClickListener {
                val intent = Intent(holder.itemView.context, PostAnnouncementActivity::class.java)
                intent.putExtra("ANNOUNCEMENT_ID", announcement.id)
                holder.itemView.context.startActivity(intent)
                true
            }
        }
    }

    override fun getItemCount() = announcements.size
}
