package com.haseeb.unplug.app

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.haseeb.unplug.auth.FirebaseAuthRepository
import com.haseeb.unplug.auth.AuthRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    val authRepository: AuthRepository = FirebaseAuthRepository(appContext, firebaseAuth, firestore)
}
