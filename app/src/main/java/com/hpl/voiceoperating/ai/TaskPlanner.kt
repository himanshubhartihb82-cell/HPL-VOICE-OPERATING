package com.hpl.voiceoperating.ai

import com.hpl.voiceoperating.models.StepStatus
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.models.TaskStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Runs the actions of a plan one by one and exposes the status of every step. */
class TaskPlanner(private val executor: ActionExecutor) {
    private val _steps = MutableStateFlow<List<TaskStep>>(emptyList())
    val steps: StateFlow<List<TaskStep>> = _steps

    suspend fun run(actions: List<TaskAction>, io: Interaction): List<StepResult> {
        _steps.value = actions.map { TaskStep(describe(it)) }
        val results = mutableListOf<StepResult>()
        actions.forEachIndexed { index, action ->
            update(index, StepStatus.RUNNING, "")
            val result = try {
                executor.execute(action, io)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                StepResult(false, executor.say("यह काम पूरा नहीं हो सका: ${e.message}", "That failed: ${e.message}"))
            }
            update(index, if (result.ok) StepStatus.DONE else StepStatus.FAILED, result.message)
            results.add(result)
            io.report(result.message)
            // Give a freshly opened app time to appear before the next step.
            if (index < actions.lastIndex) delay(1200)
        }
        return results
    }

    private fun update(index: Int, status: StepStatus, message: String) {
        _steps.value = _steps.value.mapIndexed { i, s -> if (i == index) s.copy(status = status, message = message) else s }
    }

    private fun describe(a: TaskAction): String {
        val text = a.toString()
        return if ('(' in text) text.replace("(", ": ").removeSuffix(")") else a.javaClass.simpleName
    }
}
