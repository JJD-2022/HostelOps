package com.example.hostelops.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "" // "student", "staff", "admin"
)