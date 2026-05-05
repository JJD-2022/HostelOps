package com.example.hostelops.model

data class Complaint(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentRollNo: String = "",
    val studentEmail: String = "",
    val studentPhone: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val block: String = "",
    val floor: String = "",
    val status: String = "NOT_SEEN", // NOT_SEEN, IN_PROGRESS, RESOLVED
    val timestamp: Long = 0L,
    val imageUrl: String = "",
    val resolutionImageUrl: String = "",
    val resolutionTimestamp: Long = 0L,
    val staffRemarks: String = "",
    val staffId: String = ""
)
