package com.hpl.voiceoperating.ai

import com.hpl.voiceoperating.database.AppDatabase
import com.hpl.voiceoperating.database.CommandEntity
import com.hpl.voiceoperating.models.ActionType
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.utils.TextUtils

data class Plan(val actions: List<TaskAction>, val requiresOwner: Boolean)

/** Turns an utterance into a plan: custom commands first, then the local parser, then optional AI. */
class IntentProcessor(private val db: AppDatabase, private val ai: AIService) {

    suspend fun process(text: String, allowAi: Boolean = true): Plan {
        val modes = db.modes().all().map { it.name }
        val sensitive = CommandParser.isPrivate(text)
        matchCustom(text)?.let { return Plan(actionsFor(it, modes), it.requireOwner || sensitive) }

        var actions = CommandParser.parseAll(text, modes)
        if (allowAi && actions.singleOrNull() is TaskAction.Unknown && ai.usable()) {
            val better = ai.interpret(text).map { CommandParser.parse(it, modes) }
            if (better.isNotEmpty() && better.none { it is TaskAction.Unknown }) actions = better
        }
        return Plan(actions, sensitive)
    }

    private suspend fun matchCustom(text: String): CommandEntity? {
        val said = TextUtils.normalize(text)
        val latin = TextUtils.toLatin(said)
        return db.commands().enabled().firstOrNull {
            val trigger = TextUtils.normalize(it.trigger)
            trigger.isNotEmpty() && (said == trigger || latin == TextUtils.toLatin(trigger))
        }
    }

    private fun actionsFor(c: CommandEntity, modes: List<String>): List<TaskAction> =
        when (ActionType.values().firstOrNull { it.name == c.actionType }) {
            ActionType.OPEN_APP -> listOf(TaskAction.OpenPackage(c.actionValue))
            ActionType.OPEN_GALLERY -> listOf(TaskAction.Gallery(false))
            ActionType.RUN_MODE -> listOf(TaskAction.Mode(c.actionValue))
            ActionType.TEXT_COMMAND -> CommandParser.parseAll(c.actionValue, modes)
            null -> listOf(TaskAction.Unknown(c.trigger))
        }
}
