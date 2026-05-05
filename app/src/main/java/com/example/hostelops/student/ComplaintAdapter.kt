package com.example.hostelops.student

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.hostelops.R
import java.text.SimpleDateFormat
import java.util.*

data class Complaint(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentRollNo: String = "",
    val studentEmail: String = "",
    val studentPhone: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = "Pending",
    val timestamp: Long = 0L,
    val imageUrl: String = ""
)

class ComplaintAdapter(private val complaints: List<Complaint>) :
    RecyclerView.Adapter<ComplaintAdapter.ComplaintViewHolder>() {

    class ComplaintViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvTimestamp: TextView = view.findViewById(R.id.tvTimestamp)
        val ivComplaintImage: ImageView = view.findViewById(R.id.ivComplaintImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ComplaintViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_complaint, parent, false)
        return ComplaintViewHolder(view)
    }

    override fun onBindViewHolder(holder: ComplaintViewHolder, position: Int) {
        val complaint = complaints[position]
        
        holder.tvTitle.text = "${complaint.title} (${complaint.studentName})"
        holder.tvStatus.text = complaint.status
        holder.tvDescription.text = "Roll: ${complaint.studentRollNo}\n${complaint.description}"
        
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        holder.tvTimestamp.text = sdf.format(Date(complaint.timestamp))

        // Fix: Properly loading images using Coil and handling Uri vs URL
        if (complaint.imageUrl.isNotEmpty()) {
            holder.ivComplaintImage.visibility = View.VISIBLE
            holder.ivComplaintImage.load(complaint.imageUrl) {
                crossfade(true)
                placeholder(R.drawable.placeholder)
                error(R.drawable.placeholder)
            }
        } else {
            holder.ivComplaintImage.visibility = View.GONE
        }

        when (complaint.status) {
            "Pending" -> holder.tvStatus.setBackgroundResource(R.drawable.status_pending_bg)
            "In Progress" -> holder.tvStatus.setBackgroundResource(R.drawable.status_progress_bg)
            "Resolved" -> holder.tvStatus.setBackgroundResource(R.drawable.status_resolved_bg)
        }
    }

    override fun getItemCount() = complaints.size
}
