package com.tunifix.app.data.model

import com.google.firebase.Timestamp

data class Comment(
    val id: String = "",
    val text: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val isPrivate: Boolean = false
)