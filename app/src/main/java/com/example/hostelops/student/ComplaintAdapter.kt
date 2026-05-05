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
import com.example.hostelops.model.Complaint
import java.util.*



class ComplaintAdapter(
    private val complaints: List<Complaint>,
    private val onItemClick: ((Complaint) -> Unit)? = null
) :
    RecyclerView.Adapter<ComplaintAdapter.ComplaintViewHolder>() {

    class ComplaintViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvTimestamp: TextView = view.findViewById(R.id.tvTimestamp)
        val ivComplaintImage: ImageView = view.findViewById(R.id.ivComplaintImage)
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val llResolution: View = view.findViewById(R.id.llResolution)
        val tvResolutionRemarks: TextView = view.findViewById(R.id.tvResolutionRemarks)
        val ivResolutionImage: ImageView = view.findViewById(R.id.ivResolutionImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ComplaintViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_complaint, parent, false)
        return ComplaintViewHolder(view)
    }

    override fun onBindViewHolder(holder: ComplaintViewHolder, position: Int) {
        val complaint = complaints[position]
        
        holder.itemView.setOnClickListener { onItemClick?.invoke(complaint) }
        
        holder.tvTitle.text = complaint.title
        holder.tvStatus.text = complaint.status
        holder.tvDescription.text = "Student: ${complaint.studentName}\n${complaint.description}"
        holder.tvCategory.text = complaint.category
        holder.tvLocation.text = "Block ${complaint.block}, Floor ${complaint.floor}"
        
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        holder.tvTimestamp.text = sdf.format(Date(complaint.timestamp))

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
            "NOT_SEEN" -> {
                holder.tvStatus.text = "NOT SEEN"
                holder.tvStatus.setBackgroundResource(R.drawable.status_pending_bg)
            }
            "IN_PROGRESS" -> {
                holder.tvStatus.text = "IN PROGRESS"
                holder.tvStatus.setBackgroundResource(R.drawable.status_progress_bg)
            }
            "RESOLVED" -> {
                holder.tvStatus.text = "RESOLVED"
                holder.tvStatus.setBackgroundResource(R.drawable.status_resolved_bg)
                
                if (complaint.resolutionImageUrl.isNotEmpty()) {
                    holder.llResolution.visibility = View.VISIBLE
                    holder.tvResolutionRemarks.text = complaint.staffRemarks
                    holder.ivResolutionImage.load(complaint.resolutionImageUrl) {
                        crossfade(true)
                        placeholder(R.drawable.placeholder)
                    }
                } else {
                    holder.llResolution.visibility = View.GONE
                }
            }
            else -> {
                holder.llResolution.visibility = View.GONE
            }
        }
    }


    override fun getItemCount() = complaints.size
}
