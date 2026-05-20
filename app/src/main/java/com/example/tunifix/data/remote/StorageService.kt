package com.tunifix.app.data.remote

import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage

object StorageService {
    val storage: FirebaseStorage = Firebase.storage
}