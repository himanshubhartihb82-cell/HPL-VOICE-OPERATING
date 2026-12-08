package com.hpl.voiceoperating.models

enum class AssistantState { OFFLINE, STANDBY, LISTENING, PROCESSING, SPEAKING }

enum class StepStatus { PENDING, RUNNING, DONE, FAILED }

data class TaskStep(val title: String, val status: StepStatus = StepStatus.PENDING, val message: String = "")
