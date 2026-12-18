package com.campusconnect.iiitg.model

import com.google.firebase.Timestamp

data class Notice(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val date: String = "",
    val timestamp: Timestamp = Timestamp.now()
)

data class Contact(
    val id: String = "", // Added this to track which document to delete
    val name: String = "",
    val role: String = "",
    val phone: String = "",
    val email: String = ""
)
