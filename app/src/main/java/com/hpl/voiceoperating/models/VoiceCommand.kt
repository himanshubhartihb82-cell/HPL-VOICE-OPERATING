package com.hpl.voiceoperating.models

/** What a user-made voice command does. */
enum class ActionType(val label: String) {
    OPEN_APP("App खोलें"),
    OPEN_GALLERY("Gallery खोलें"),
    TEXT_COMMAND("कोई भी command चलाएँ"),
    RUN_MODE("Mode चालू करें")
}
