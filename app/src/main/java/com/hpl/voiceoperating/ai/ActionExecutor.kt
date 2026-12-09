package com.hpl.voiceoperating.ai

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings as SystemSettings
import com.hpl.voiceoperating.apps.AppLauncherManager
import com.hpl.voiceoperating.apps.LaunchResult
import com.hpl.voiceoperating.camera.CameraActivity
import com.hpl.voiceoperating.data.Settings
import com.hpl.voiceoperating.i18n.Strings
import com.hpl.voiceoperating.models.CameraKind
import com.hpl.voiceoperating.models.InfoKind
import com.hpl.voiceoperating.models.NavKind
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.security.UnlockActivity
import com.hpl.voiceoperating.services.AccessibilityController
import com.hpl.voiceoperating.utils.AppUtils
import com.hpl.voiceoperating.utils.Contact
import com.hpl.voiceoperating.utils.DeviceUtils
import com.hpl.voiceoperating.utils.TextUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StepResult(val ok: Boolean, val message: String)

/** How an action talks back to the user while it runs. */
interface Interaction {
    suspend fun confirm(question: String, preview: String): Boolean
    suspend fun ask(question: String): String?
    suspend fun say(message: String)
}

class ActionExecutor(
    private val context: Context,
    private val settings: Settings,
    private val permissions: PermissionManager,
    private val launcher: AppLauncherManager
) {
    fun text(key: String, arg: String = "") = Strings.get(settings.appLanguage, key, arg)

    private fun ok(key: String, arg: String = "") = StepResult(true, text(key, arg))
    private fun fail(key: String, arg: String = "") = StepResult(false, text(key, arg))
    private fun noPermission(key: String) = fail("need_permission", text(key))

    private fun launch(intent: Intent, success: StepResult): StepResult =
        if (AppUtils.start(context, intent)) success else noPermission("p_overlay")

    private fun worksWhileLocked(a: TaskAction): Boolean =
        a is TaskAction.Info || a is TaskAction.Flashlight || a is TaskAction.Volume || a is TaskAction.Dnd ||
            a is TaskAction.Media || a is TaskAction.Brightness || a is TaskAction.Help || a is TaskAction.LockPhone ||
            a is TaskAction.Unknown || (a is TaskAction.Call && settings.lockedCalls)

    suspend fun execute(action: TaskAction, io: Interaction): StepResult {
        if (!worksWhileLocked(action) && DeviceUtils.isLocked(context)) {
            io.say(text("unlock_now"))
            if (!UnlockActivity.unlock(context)) return fail("still_locked")
            delay(700)
        }
        return when (action) {
            is TaskAction.Stop -> ok("stopping")
            is TaskAction.Help -> ok("help")
            is TaskAction.Unlock -> ok("unlocked")
            is TaskAction.LockPhone ->
                if (Build.VERSION.SDK_INT >= 28) global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) else fail("failed")
            is TaskAction.Screenshot ->
                if (Build.VERSION.SDK_INT >= 28) global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) else fail("failed")
            is TaskAction.QuickSettings -> global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            is TaskAction.Media -> {
                DeviceUtils.media(context, action.kind)
                ok("done")
            }
            is TaskAction.Alarm -> launch(
                Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, action.hour)
                    .putExtra(AlarmClock.EXTRA_MINUTES, action.minute)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
                ok("done")
            )
            is TaskAction.Timer -> launch(
                Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, action.seconds.coerceIn(1, 86400))
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
                ok("done")
            )
            is TaskAction.Connectivity -> launch(
                Intent(
                    if (action.bluetooth) SystemSettings.ACTION_BLUETOOTH_SETTINGS
                    else if (Build.VERSION.SDK_INT >= 29) SystemSettings.Panel.ACTION_INTERNET_CONNECTIVITY
                    else SystemSettings.ACTION_WIFI_SETTINGS
                ),
                ok("done")
            )
            is TaskAction.OpenApp -> opened(launcher.open(action.name))
            is TaskAction.OpenPackage -> opened(launcher.openPackage(action.packageName) to "App")
            is TaskAction.Volume -> ok("volume", DeviceUtils.volume(context, action.kind, action.percent).toString())
            is TaskAction.Brightness ->
                if (!permissions.writeSettings()) noPermission("p_settings")
                else ok("brightness", DeviceUtils.brightness(context, action.kind, action.percent).toString())
            is TaskAction.Flashlight -> if (DeviceUtils.torch(context, action.on)) ok("done") else fail("failed")
            is TaskAction.Dnd ->
                if (!permissions.dnd()) noPermission("p_dnd")
                else {
                    DeviceUtils.dnd(context, action.on)
                    ok("done")
                }
            is TaskAction.Info -> info(action.kind)
            is TaskAction.Navigate -> global(
                when (action.kind) {
                    NavKind.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
                    NavKind.HOME -> AccessibilityService.GLOBAL_ACTION_HOME
                    NavKind.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
                    NavKind.NOTIFICATIONS -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                }
            )
            is TaskAction.Scroll -> accessibility { it.scroll(action.dir) }
            is TaskAction.TypeText -> accessibility { it.typeText(action.text) }
            is TaskAction.Click -> click(action.label, io)
            is TaskAction.ReadScreen -> {
                val content = AccessibilityController.instance?.readScreen()
                if (content == null) noPermission("p_access")
                else if (content.isBlank()) fail("failed")
                else StepResult(true, content)
            }
            is TaskAction.Camera -> camera(action.kind)
            is TaskAction.Gallery ->
                if (action.videos) launch(
                    Intent(Intent.ACTION_VIEW).setDataAndType(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "video/*"),
                    ok("done")
                ) else opened(launcher.open("gallery"))
            is TaskAction.Call -> call(action.contact, io)
            is TaskAction.Message -> message(action, io)
            is TaskAction.YouTubeSearch -> view("https://www.youtube.com/results?search_query=" + Uri.encode(action.query))
            is TaskAction.WebSearch -> view("https://www.google.com/search?q=" + Uri.encode(action.query))
            is TaskAction.Unknown -> unknown(action.text, io)
        }
    }

    /** Last resort: the words may be just an app name, or a button on the current screen. */
    private suspend fun unknown(spoken: String, io: Interaction): StepResult {
        if (!DeviceUtils.isLocked(context)) {
            val app = launcher.find(spoken)
            if (app != null && TextUtils.matchScore(spoken, app.label) >= 70) return opened(launcher.openPackage(app.packageName) to app.label)
            val service = AccessibilityController.instance
            if (service != null && service.hasLabel(spoken)) return click(spoken, io)
        }
        return fail("not_understood")
    }

    private fun view(url: String) = launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)), ok("done"))

    private fun opened(result: Pair<LaunchResult, String>): StepResult = when (result.first) {
        LaunchResult.OK -> ok("opening", result.second)
        LaunchResult.NOT_INSTALLED -> fail("not_installed")
        LaunchResult.BLOCKED -> noPermission("p_overlay")
    }

    private fun info(kind: InfoKind): StepResult {
        val locale = Locale.forLanguageTag(Strings.localeTag(settings.appLanguage))
        fun now(pattern: String) = SimpleDateFormat(pattern, locale).format(Date())
        return when (kind) {
            InfoKind.TIME -> ok("time", now("h:mm a"))
            InfoKind.DATE -> ok("date", now("d MMMM yyyy"))
            InfoKind.DAY -> ok("date", now("EEEE"))
            InfoKind.BATTERY, InfoKind.CHARGING -> {
                val (level, charging) = DeviceUtils.battery(context)
                StepResult(true, text("battery", level.toString()) + " " + text(if (charging) "charging" else "not_charging"))
            }
        }
    }

    private fun accessibility(block: (AccessibilityController) -> Boolean): StepResult {
        val service = AccessibilityController.instance ?: return noPermission("p_access")
        return if (block(service)) ok("done") else fail("failed")
    }

    private fun global(code: Int) = accessibility { it.performGlobalAction(code) }

    private suspend fun click(label: String, io: Interaction): StepResult {
        val low = TextUtils.normalize(label)
        val risky = listOf("send", "भेज", "delete", "डिलीट", "हटा", "remove", "confirm", "order", "pay", "भुगतान", "transfer", "buy", "खरीद")
        if (risky.any { low.contains(TextUtils.unify(it)) } && !io.confirm(text("confirm_tap"), label)) return fail("cancel")
        return accessibility { it.click(label) }
    }

    private fun camera(kind: CameraKind): StepResult {
        if (kind == CameraKind.OPEN) return opened(launcher.open("camera"))
        if (kind == CameraKind.VIDEO_STOP) return if (CameraActivity.stopRecording()) ok("done") else fail("failed")
        if (!permissions.has(Manifest.permission.CAMERA)) return noPermission("p_camera")
        val intent = Intent(context, CameraActivity::class.java)
            .putExtra(CameraActivity.EXTRA_VIDEO, kind == CameraKind.VIDEO_START)
        return launch(intent, ok("done"))
    }

    private suspend fun pickContact(name: String, io: Interaction): Contact? {
        val matches = AppUtils.findContacts(context, name)
        if (matches.size <= 1) return matches.firstOrNull()
        for (c in matches.take(3)) {
            if (io.confirm(c.name, c.number)) return c
        }
        return null
    }

    private suspend fun call(name: String, io: Interaction): StepResult {
        if (!permissions.has(Manifest.permission.READ_CONTACTS)) return noPermission("p_contacts")
        val contact = pickContact(name, io) ?: return fail("no_contact", name)
        if (!io.confirm(text("confirm_call", contact.name), contact.number)) return fail("cancel")
        val direct = permissions.has(Manifest.permission.CALL_PHONE)
        val intent = Intent(if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.fromParts("tel", contact.number, null))
        return launch(intent, ok("calling", contact.name))
    }

    private suspend fun message(m: TaskAction.Message, io: Interaction): StepResult {
        if (!permissions.has(Manifest.permission.READ_CONTACTS)) return noPermission("p_contacts")
        val contact = pickContact(m.contact, io) ?: return fail("no_contact", m.contact)
        val body = m.text.ifBlank { io.ask(text("ask_message")).orEmpty() }
        if (body.isBlank()) return fail("cancel")
        if (!io.confirm(text("confirm_message", contact.name), body)) return fail("cancel")
        val intent = if (m.whatsApp) {
            var digits = contact.number.filter { it.isDigit() }
            if (!contact.number.trim().startsWith("+")) {
                digits = digits.trimStart('0')
                if (digits.length == 10) digits = "91$digits"
            }
            val whatsApp = listOf("com.whatsapp", "com.whatsapp.w4b")
                .firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }
                ?: return fail("not_installed")
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=" + Uri.encode(body))).setPackage(whatsApp)
        } else {
            Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", contact.number, null)).putExtra("sms_body", body)
        }
        return launch(intent, ok("message_ready"))
    }
}
