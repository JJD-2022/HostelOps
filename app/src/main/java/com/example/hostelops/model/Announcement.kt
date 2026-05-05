package com.example.hostelops.model

data class Announcement(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val adminId: String = "",
    val adminName: String = "", // Kept for backward compatibility or as a fallback
    val timestamp: Long = 0L,
    val fileUrl: String = "",
    val fileName: String = "",
    val fileType: String = "" // e.g., "image", "pdf", "docx"
)
