package com.hpl.voiceoperating

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.hpl.voiceoperating.ai.ActionExecutor
import com.hpl.voiceoperating.apps.AppLauncherManager
import com.hpl.voiceoperating.apps.InstalledAppsManager
import com.hpl.voiceoperating.data.Settings
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.utils.AppUtils
import com.hpl.voiceoperating.voice.SpeechTranslator
import com.hpl.voiceoperating.voice.VoiceSessionManager

/** One place that creates every component. */
class AppGraph(app: Application) {
    val settings = Settings(app)
    val permissions = PermissionManager(app)
    val apps = InstalledAppsManager(app)
    private val launcher = AppLauncherManager(app, apps)
    private val executor = ActionExecutor(app, settings, permissions, launcher)
    val translator = SpeechTranslator()
    val session by lazy { VoiceSessionManager(app, settings, permissions, executor, translator) }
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
    }
}
