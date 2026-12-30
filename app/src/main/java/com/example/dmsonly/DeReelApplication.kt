package com.example.dmsonly

import android.app.Application
import com.posthog.PostHog
import com.posthog.PostHogConfig
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig

class DeReelApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val config = PostHogAndroidConfig(
            projectToken = BuildConfig.POSTHOG_PROJECT_TOKEN,
            host = BuildConfig.POSTHOG_HOST.ifEmpty { PostHogConfig.DEFAULT_HOST },
        ).apply {
            debug = BuildConfig.DEBUG
            errorTrackingConfig.autoCapture = true
            logs.serviceName = "dereel-android"
            logs.environment = if (BuildConfig.DEBUG) "development" else "production"
        }

        PostHogAndroid.setup(this, config)
        PostHog.logger.info("app process started")
    }
}
