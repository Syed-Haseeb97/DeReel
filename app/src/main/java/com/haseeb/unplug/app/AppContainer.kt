package com.haseeb.unplug.app

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.haseeb.unplug.AppTimeTracker
import com.haseeb.unplug.activity.ActivityRepository
import com.haseeb.unplug.activity.FirestoreActivityRepository
import com.haseeb.unplug.auth.AuthRepository
import com.haseeb.unplug.auth.FirebaseAuthRepository
import com.haseeb.unplug.feed.FeedRepository
import com.haseeb.unplug.feed.FirestoreFeedRepository
import com.haseeb.unplug.feed.FirestoreLikeRepository
import com.haseeb.unplug.feed.LikeRepository
import com.haseeb.unplug.focus.FocusRepository
import com.haseeb.unplug.focus.LocalFocusRepository
import com.haseeb.unplug.post.CloudinaryImageUploader
import com.haseeb.unplug.post.FirestorePostRepository
import com.haseeb.unplug.post.ImageUploader
import com.haseeb.unplug.post.PostRepository
import com.haseeb.unplug.profile.FirestoreFollowRepository
import com.haseeb.unplug.profile.FirestoreModerationRepository
import com.haseeb.unplug.profile.FollowRepository
import com.haseeb.unplug.profile.ModerationRepository
import com.haseeb.unplug.search.FirestoreUserRepository
import com.haseeb.unplug.search.UserRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    val authRepository: AuthRepository = FirebaseAuthRepository(appContext, firebaseAuth, firestore)

    val feedRepository: FeedRepository by lazy { FirestoreFeedRepository() }
    val likeRepository: LikeRepository by lazy { FirestoreLikeRepository() }
    val postRepository: PostRepository by lazy { FirestorePostRepository() }
    val imageUploader: ImageUploader by lazy { CloudinaryImageUploader() }
    val userRepository: UserRepository by lazy { FirestoreUserRepository() }
    val followRepository: FollowRepository by lazy { FirestoreFollowRepository() }
    val moderationRepository: ModerationRepository by lazy { FirestoreModerationRepository() }
    val activityRepository: ActivityRepository by lazy { FirestoreActivityRepository() }
    val appTimeTracker: AppTimeTracker by lazy {
        AppTimeTracker(appContext.getSharedPreferences(AppTimeTracker.PREFERENCES, Context.MODE_PRIVATE))
    }
    val focusRepository: FocusRepository by lazy {
        LocalFocusRepository(appTimeTracker, appContext)
    }
}
