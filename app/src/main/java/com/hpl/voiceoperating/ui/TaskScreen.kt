package com.hpl.voiceoperating.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.hpl.voiceoperating.models.StepStatus
import java.text.DateFormat
import java.util.Date

@Composable
fun TaskScreen(vm: MainViewModel) {
    val steps by vm.graph.planner.steps.collectAsState()
    val history by vm.history.collectAsState(initial = emptyList())
    Page(vm, "Task Execution") {
        Heading("आख़िरी task")
        if (steps.isEmpty()) Note("अभी कोई task नहीं चला।")
        steps.forEachIndexed { i, s ->
            Panel {
                Text("${i + 1}. ${s.title}")
                Text(
                    s.status.name,
                    color = when (s.status) {
                        StepStatus.DONE -> Good
                        StepStatus.FAILED -> Bad
                        else -> Muted
                    }
                )
                if (s.message.isNotBlank()) Note(s.message)
            }
        }
        Heading("Command history")
        TextButton(onClick = { vm.clearHistory() }) { Text("History साफ़ करें") }
        history.forEach { h ->
            Panel {
                Text((if (h.success) "✓ " else "✗ ") + h.command)
                Note(h.result)
                Note(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(h.time)))
            }
        }
    }
}
