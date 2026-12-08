package com.hpl.voiceoperating.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.apps.AppInfo
import com.hpl.voiceoperating.models.AssistantState
import com.hpl.voiceoperating.services.VoiceForegroundService

/** Common page frame. Set [scroll] to false when the content has its own list. */
@Composable
fun Page(vm: MainViewModel, title: String, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Black).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (vm.canGoBack) {
                IconButton(onClick = { vm.back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }
            Text(title, Modifier.padding(start = 8.dp), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        val base = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)
        Column(
            if (scroll) base.verticalScroll(rememberScrollState()) else base,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun Panel(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val modifier = if (onClick != null) Modifier.fillMaxWidth().clickable(onClick = onClick) else Modifier.fillMaxWidth()
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Navy, contentColor = Color.White)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
fun Heading(text: String) {
    Text(text, color = Blue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Note(text: String) {
    Text(text, color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
fun SwitchRow(title: String, checked: Boolean, note: String = "", onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title)
            if (note.isNotEmpty()) Note(note)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

fun openIntent(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "यह screen इस फोन पर नहीं खुल सकी", Toast.LENGTH_SHORT).show()
    }
}

/** Asks for the microphone if needed, then starts the foreground service. */
@Composable
fun rememberAssistantStarter(vm: MainViewModel): (Boolean) -> Unit {
    val context = LocalContext.current
    var activate by remember { mutableStateOf(false) }
    fun launchService() {
        if (!vm.settings.assistantEnabled) {
            Toast.makeText(context, "Settings में Assistant चालू करें", Toast.LENGTH_SHORT).show()
        } else {
            VoiceForegroundService.start(context, activate)
        }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (vm.graph.permissions.mic()) launchService()
        else Toast.makeText(context, "Microphone permission जरूरी है", Toast.LENGTH_LONG).show()
    }
    return { now ->
        activate = now
        if (vm.graph.permissions.mic()) {
            launchService()
        } else {
            val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
            request.launch(wanted.toTypedArray())
        }
    }
}

/** Microphone with sound waves (listening / speaking) or a spinning arc (processing). */
@Composable
fun VoiceOrb(state: AssistantState, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "orb")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    Box(Modifier.size(220.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val base = size.minDimension * 0.24f
            val stroke = Stroke(width = 3.dp.toPx())
            when (state) {
                AssistantState.LISTENING, AssistantState.SPEAKING -> for (i in 0..2) {
                    val p = (phase + i / 3f) % 1f
                    val color = if (state == AssistantState.LISTENING) Blue else Purple
                    drawCircle(color.copy(alpha = 1f - p), radius = base + p * size.minDimension * 0.25f, style = stroke)
                }
                AssistantState.PROCESSING -> drawArc(Purple, startAngle = phase * 360f, sweepAngle = 100f, useCenter = false, style = Stroke(width = 6.dp.toPx()))
                AssistantState.STANDBY -> drawCircle(Blue.copy(alpha = 0.35f), radius = base * 1.25f, style = stroke)
                AssistantState.OFFLINE -> drawCircle(Muted.copy(alpha = 0.25f), radius = base * 1.25f, style = stroke)
            }
        }
        Box(
            Modifier.size(110.dp).background(Brush.linearGradient(listOf(Blue, Purple)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Mic, contentDescription = "Activate", tint = Color.White, modifier = Modifier.size(52.dp))
        }
    }
}

@Composable
fun AppPicker(vm: MainViewModel, onDismiss: () -> Unit, onPick: (AppInfo?) -> Unit) {
    val apps = remember { vm.graph.apps.list() }
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("App चुनें") },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, label = { Text("खोजें") }, singleLine = true)
                LazyColumn(Modifier.size(width = 300.dp, height = 360.dp)) {
                    items(apps.filter { it.label.contains(query, true) }) { app ->
                        Text(app.label, Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text("कोई नहीं") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द") } }
    )
}
