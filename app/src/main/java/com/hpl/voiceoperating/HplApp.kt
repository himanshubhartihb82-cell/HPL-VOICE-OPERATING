package com.hpl.voiceoperating

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.hpl.voiceoperating.ai.AIService
import com.hpl.voiceoperating.ai.ActionExecutor
import com.hpl.voiceoperating.ai.IntentProcessor
import com.hpl.voiceoperating.ai.TaskPlanner
import com.hpl.voiceoperating.apps.AppLauncherManager
import com.hpl.voiceoperating.apps.InstalledAppsManager
import com.hpl.voiceoperating.database.AppDatabase
import com.hpl.voiceoperating.database.SettingsStore
import com.hpl.voiceoperating.security.AuthenticationManager
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.security.SecureStorage
import com.hpl.voiceoperating.utils.AppUtils
import com.hpl.voiceoperating.voice.SpeakerVerificationManager
import com.hpl.voiceoperating.voice.VoiceEnrollmentManager
import com.hpl.voiceoperating.voice.VoiceSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** One place that creates every component (simple manual dependency injection). */
class AppGraph(app: Application) {
    val settings = SettingsStore(app)
    val storage = SecureStorage(app)
    val permissions = PermissionManager(app)
    val auth = AuthenticationManager(app)
    val db = AppDatabase.create(app)
    val apps = InstalledAppsManager(app)
    private val launcher = AppLauncherManager(app, apps)
    val ai = AIService(settings, storage)
    val speaker = SpeakerVerificationManager(app)
    val enrollment = VoiceEnrollmentManager(storage)
    private val executor = ActionExecutor(app, settings, permissions, launcher, db)
    private val processor = IntentProcessor(db, ai)
    val planner = TaskPlanner(executor)
    val launcherManager = launcher
    val session by lazy {
        VoiceSessionManager(app, settings, permissions, db, processor, planner, executor, auth, speaker, enrollment)
    }
}

class HplApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { AppUtils.visibleActivities++ }
            override fun onActivityStopped(activity: Activity) { AppUtils.visibleActivities-- }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
        if (!graph.settings.onboarded) {
            CoroutineScope(Dispatchers.IO).launch {
                if (graph.db.modes().all().isEmpty()) AppDatabase.defaultModes.forEach { graph.db.modes().save(it) }
            }
        }
    }
}
