package com.hpl.voiceoperating.ui

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun AIChatScreen(vm: MainViewModel) {
    val context = LocalContext.current
    var typed by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { vm.send(it) }
    }
    LaunchedEffect(vm.chat.size) {
        if (vm.chat.isNotEmpty()) list.animateScrollToItem(vm.chat.size - 1)
    }

    Page(vm, "AI Assistant Chat", scroll = false) {
        Note("Phone commands फोन पर ही चलते हैं। बाकी सवाल, पिछले कुछ messages के साथ, आपके चुने AI server को भेजे जाते हैं।")
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.chat) { m ->
                Panel {
                    Note(if (m.fromUser) "आप" else "HPL")
                    Text(m.text)
                }
            }
        }
        if (vm.chatBusy.value) Note("सोच रहा हूँ…")
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(typed, { typed = it }, label = { Text("सवाल लिखें") }, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (vm.settings.language == "en") "en-IN" else "hi-IN")
                try {
                    voice.launch(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Speech recognition उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
                }
            }) { Icon(Icons.Filled.Mic, contentDescription = "Voice", tint = Blue) }
            IconButton(onClick = { vm.send(typed); typed = "" }) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Blue)
            }
        }
    }
}
