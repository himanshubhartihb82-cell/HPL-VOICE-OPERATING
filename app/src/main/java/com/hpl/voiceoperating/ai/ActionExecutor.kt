package com.hpl.voiceoperating.ai

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import com.hpl.voiceoperating.apps.AppLauncherManager
import com.hpl.voiceoperating.apps.LaunchResult
import com.hpl.voiceoperating.camera.CameraActivity
import com.hpl.voiceoperating.database.AppDatabase
import com.hpl.voiceoperating.database.SettingsStore
import com.hpl.voiceoperating.models.CameraKind
import com.hpl.voiceoperating.models.InfoKind
import com.hpl.voiceoperating.models.NavKind
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.services.AccessibilityController
import com.hpl.voiceoperating.utils.AppUtils
import com.hpl.voiceoperating.utils.Contact
import com.hpl.voiceoperating.utils.DeviceUtils
import com.hpl.voiceoperating.utils.TextUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StepResult(val ok: Boolean, val message: String)

/** How an action talks back to the user while it runs. */
interface Interaction {
    suspend fun confirm(title: String, preview: String): Boolean
    suspend fun ask(question: String): String?
    suspend fun deviceAuth(title: String): Boolean
    suspend fun report(message: String)
}

class ActionExecutor(
    private val context: Context,
    private val settings: SettingsStore,
    private val permissions: PermissionManager,
    private val launcher: AppLauncherManager,
    private val db: AppDatabase
) {
    /** Set by a mode that asks the assistant to stop listening afterwards. */
    var endSessionRequested = false

    fun say(hi: String, en: String) = if (settings.language == "en") en else hi

    private fun ok(hi: String, en: String) = StepResult(true, say(hi, en))
    private fun fail(hi: String, en: String) = StepResult(false, say(hi, en))

    private fun noPermission(what: String) = fail(
        "इस फीचर के लिए जरूरी Permission ($what) उपलब्ध नहीं है। कृपया ऐप की Permission screen में जाकर enable करें।",
        "The $what permission is missing. Please enable it in the Permissions screen."
    )

    private fun blocked() = fail(
        "Android ने background से screen खोलने से रोका। Permissions में 'Display over other apps' चालू करें।",
        "Android blocked the background launch. Enable 'Display over other apps' in Permissions."
    )

    private fun launch(intent: Intent, hi: String, en: String) =
        if (AppUtils.start(context, intent)) ok(hi, en) else blocked()

    suspend fun execute(action: TaskAction, io: Interaction): StepResult {
        val allowedWhenLocked = action is TaskAction.Info || action is TaskAction.Flashlight ||
            action is TaskAction.Volume || action is TaskAction.Dnd || action is TaskAction.Help
        if (!allowedWhenLocked && DeviceUtils.isLocked(context)) {
            return fail("फोन लॉक है। पहले फोन अनलॉक करें।", "The phone is locked. Please unlock it first.")
        }
        return when (action) {
            is TaskAction.Stop -> ok("Assistant बंद किया जा रहा है।", "Stopping the assistant.")
            is TaskAction.Help -> ok(
                "आप बोल सकते हैं: WhatsApp खोलो, आवाज़ कम करो, torch चालू करो, battery बताओ, या Papa को call करो।",
                "Try: open WhatsApp, volume down, torch on, battery percentage, or call Papa."
            )
            is TaskAction.OpenApp -> opened(launcher.open(action.name))
            is TaskAction.OpenPackage -> opened(launcher.openPackage(action.packageName) to "App")
            is TaskAction.Volume -> {
                val level = DeviceUtils.volume(context, action.kind, action.percent)
                ok("आवाज़ $level प्रतिशत कर दी गई है।", "Volume is now $level percent.")
            }
            is TaskAction.Brightness -> {
                if (!permissions.writeSettings()) return noPermission("Modify system settings")
                val level = DeviceUtils.brightness(context, action.kind, action.percent)
                ok("Brightness $level प्रतिशत कर दी गई है।", "Brightness is now $level percent.")
            }
            is TaskAction.Flashlight ->
                if (!DeviceUtils.torch(context, action.on)) fail("Flashlight उपलब्ध नहीं है।", "Flashlight is not available.")
                else if (action.on) ok("Flashlight चालू कर दी है।", "Flashlight on.")
                else ok("Flashlight बंद कर दी है।", "Flashlight off.")
            is TaskAction.Dnd -> {
                if (!permissions.dnd()) return noPermission("Do Not Disturb access")
                DeviceUtils.dnd(context, action.on)
                if (action.on) ok("Do Not Disturb चालू है।", "Do Not Disturb is on.")
                else ok("Do Not Disturb बंद है।", "Do Not Disturb is off.")
            }
            is TaskAction.Info -> info(action.kind)
            is TaskAction.Navigate -> accessibility { service ->
                service.performGlobalAction(
                    when (action.kind) {
                        NavKind.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
                        NavKind.HOME -> AccessibilityService.GLOBAL_ACTION_HOME
                        NavKind.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
                        NavKind.NOTIFICATIONS -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                    }
                )
            }
            is TaskAction.Scroll -> accessibility { it.scroll(action.dir) }
            is TaskAction.TypeText -> accessibility { it.typeText(action.text) }
            is TaskAction.Click -> click(action.label, io)
            is TaskAction.ReadScreen -> {
                val service = AccessibilityController.instance ?: return noPermission("Accessibility")
                val text = service.readScreen()
                if (text.isBlank()) fail("Screen पर पढ़ने लायक कुछ नहीं मिला।", "Nothing readable on screen.")
                else StepResult(true, text)
            }
            is TaskAction.Camera -> camera(action.kind)
            is TaskAction.Gallery ->
                if (action.videos) launch(
                    Intent(Intent.ACTION_VIEW).setDataAndType(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "video/*"),
                    "Videos खोल रहा हूँ।", "Opening videos."
                ) else opened(launcher.open("gallery").let { it.first to "Gallery" })
            is TaskAction.Call -> call(action.contact, io)
            is TaskAction.Message -> message(action, io)
            is TaskAction.YouTubeSearch -> {
                val uri = Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(action.query))
                launch(Intent(Intent.ACTION_VIEW, uri), "YouTube पर ${action.query} खोज रहा हूँ।", "Searching YouTube for ${action.query}.")
            }
            is TaskAction.WebSearch -> {
                val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(action.query))
                launch(Intent(Intent.ACTION_VIEW, uri), "${action.query} खोज रहा हूँ।", "Searching for ${action.query}.")
            }
            is TaskAction.Mode -> mode(action.name)
            is TaskAction.SecuritySettings ->
                launch(Intent(Settings.ACTION_SECURITY_SETTINGS), "Security settings खोल रहा हूँ।", "Opening security settings.")
            is TaskAction.Unknown -> fail(
                "माफ कीजिए, मैं आपकी बात समझ नहीं पाया। कृपया दोबारा बोलिए।",
                "Sorry, I did not understand. Please say that again."
            )
        }
    }

    private fun opened(result: Pair<LaunchResult, String>): StepResult = when (result.first) {
        LaunchResult.OK -> ok("${result.second} खोल रहा हूँ।", "Opening ${result.second}.")
        LaunchResult.NOT_INSTALLED -> fail("यह Application आपके फोन में उपलब्ध नहीं है।", "That app is not installed.")
        LaunchResult.BLOCKED -> blocked()
    }

    private fun info(kind: InfoKind): StepResult {
        val locale = if (settings.language == "en") Locale.ENGLISH else Locale("hi", "IN")
        fun now(pattern: String) = SimpleDateFormat(pattern, locale).format(Date())
        return when (kind) {
            InfoKind.TIME -> ok("अभी ${now("h:mm")} बजे हैं।", "It is ${now("h:mm a")}.")
            InfoKind.DATE -> ok("आज ${now("d MMMM yyyy")} है।", "Today is ${now("d MMMM yyyy")}.")
            InfoKind.DAY -> ok("आज ${now("EEEE")} है।", "Today is ${now("EEEE")}.")
            InfoKind.BATTERY, InfoKind.CHARGING -> {
                val (level, charging) = DeviceUtils.battery(context)
                val hi = if (charging) "फोन चार्ज हो रहा है" else "फोन चार्ज नहीं हो रहा"
                val en = if (charging) "charging" else "not charging"
                ok("बैटरी $level प्रतिशत है और $hi।", "Battery is $level percent, $en.")
            }
        }
    }

    private fun accessibility(block: (AccessibilityController) -> Boolean): StepResult {
        val service = AccessibilityController.instance ?: return noPermission("Accessibility")
        return if (block(service)) ok("हो गया।", "Done.")
        else fail("यह काम इस screen पर नहीं हो सका।", "That is not possible on this screen.")
    }

    private suspend fun click(label: String, io: Interaction): StepResult {
        val low = TextUtils.normalize(label)
        val money = listOf("pay", "भुगतान", "पे", "transfer", "buy", "खरीद", "password", "पासवर्ड")
        val risky = listOf("send", "भेज", "delete", "डिलीट", "हटा", "remove", "confirm", "order")
        if (money.any { " $low ".contains(" ${TextUtils.unify(it)} ") || low.contains("password") }) {
            if (!io.deviceAuth("Sensitive action: $label")) return fail("Verification सफल नहीं हुई।", "Verification failed.")
        } else if (risky.any { low.contains(TextUtils.unify(it)) }) {
            if (!io.confirm(say("क्या मैं यह button दबाऊँ?", "Should I tap this?"), label)) return fail("रद्द कर दिया।", "Cancelled.")
        }
        return accessibility { it.click(label) }
    }

    private fun camera(kind: CameraKind): StepResult {
        if (kind == CameraKind.OPEN) return opened(launcher.open("camera"))
        if (kind == CameraKind.VIDEO_STOP) {
            return if (CameraActivity.stopRecording()) ok("Recording बंद करके save कर दी है।", "Recording stopped and saved.")
            else fail("कोई recording चालू नहीं है।", "No recording is running.")
        }
        if (!permissions.has(Manifest.permission.CAMERA)) return noPermission("Camera")
        val intent = Intent(context, CameraActivity::class.java)
            .putExtra(CameraActivity.EXTRA_VIDEO, kind == CameraKind.VIDEO_START)
        return if (kind == CameraKind.VIDEO_START) launch(intent, "Video recording शुरू कर रहा हूँ।", "Starting video recording.")
        else launch(intent, "Photo ले रहा हूँ।", "Taking a photo.")
    }

    private suspend fun pickContact(name: String, io: Interaction): Contact? {
        val matches = AppUtils.findContacts(context, name)
        if (matches.size <= 1) return matches.firstOrNull()
        // Several equally good matches: let the user choose one by one.
        for (c in matches.take(3)) {
            if (io.confirm(say("क्या आप इन्हें चुनना चाहते हैं?", "Do you mean this contact?"), "${c.name} ${c.number}")) return c
        }
        return null
    }

    private suspend fun call(name: String, io: Interaction): StepResult {
        if (!permissions.has(Manifest.permission.READ_CONTACTS)) return noPermission("Contacts")
        val contact = pickContact(name, io) ?: return fail("$name नाम का contact नहीं मिला।", "No contact chosen for $name.")
        if (!io.confirm(say("क्या ${contact.name} को call करूँ?", "Call ${contact.name}?"), contact.number)) {
            return fail("Call रद्द कर दी।", "Call cancelled.")
        }
        val direct = permissions.has(Manifest.permission.CALL_PHONE)
        val intent = Intent(if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.fromParts("tel", contact.number, null))
        return if (direct) launch(intent, "${contact.name} को call लगा रहा हूँ।", "Calling ${contact.name}.")
        else launch(intent, "Dialer खोल दिया है, Call button दबाएँ।", "Dialer opened, press call.")
    }

    private suspend fun message(m: TaskAction.Message, io: Interaction): StepResult {
        if (!permissions.has(Manifest.permission.READ_CONTACTS)) return noPermission("Contacts")
        val contact = pickContact(m.contact, io) ?: return fail("${m.contact} नाम का contact नहीं मिला।", "No contact chosen for ${m.contact}.")
        val text = m.text.ifBlank { io.ask(say("क्या message भेजना है?", "What is the message?")).orEmpty() }
        if (text.isBlank()) return fail("Message खाली है।", "The message is empty.")
        if (!io.confirm(say("${contact.name} के लिए यह message तैयार करूँ?", "Prepare this message for ${contact.name}?"), text)) {
            return fail("Message रद्द कर दिया।", "Message cancelled.")
        }
        val intent = if (m.whatsApp) {
            var digits = contact.number.filter { it.isDigit() }
            if (!contact.number.trim().startsWith("+")) {
                digits = digits.trimStart('0')
                if (digits.length == 10) digits = "91$digits"
            }
            val uri = Uri.parse("https://wa.me/$digits?text=" + Uri.encode(text))
            val view = Intent(Intent.ACTION_VIEW, uri)
            val pkg = listOf("com.whatsapp", "com.whatsapp.w4b")
                .firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }
                ?: return fail("WhatsApp आपके फोन में उपलब्ध नहीं है।", "WhatsApp is not installed.")
            view.setPackage(pkg)
        } else {
            Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", contact.number, null)).putExtra("sms_body", text)
        }
        return launch(intent, "Message तैयार है। भेजने के लिए Send दबाएँ।", "The message is ready. Press send.")
    }

    private suspend fun mode(name: String): StepResult {
        val mode = db.modes().all().firstOrNull { it.name.equals(name, true) }
            ?: return fail("$name mode नहीं मिला।", "Mode $name not found.")
        val problems = mutableListOf<String>()
        if (mode.brightness >= 0) {
            if (permissions.writeSettings()) DeviceUtils.brightness(context, com.hpl.voiceoperating.models.LevelKind.SET, mode.brightness)
            else problems.add("brightness")
        }
        if (mode.volume >= 0) DeviceUtils.volume(context, com.hpl.voiceoperating.models.LevelKind.SET, mode.volume)
        if (mode.dnd >= 0) {
            if (permissions.dnd()) DeviceUtils.dnd(context, mode.dnd == 1) else problems.add("Do Not Disturb")
        }
        for (pkg in listOf(mode.appPackage, mode.secondAppPackage)) {
            if (pkg.isNotBlank() && launcher.openPackage(pkg) != LaunchResult.OK) problems.add(pkg)
        }
        if (mode.openDisplaySettings && !AppUtils.start(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))) {
            problems.add("display settings")
        }
        if (mode.stopListening) endSessionRequested = true
        return if (problems.isEmpty()) ok("${mode.name} mode चालू है।", "${mode.name} mode is on.")
        else fail("${mode.name} mode आधा लागू हुआ। ये नहीं हो पाए: ${problems.joinToString()}",
            "${mode.name} mode partly applied. Failed: ${problems.joinToString()}")
    }
}
