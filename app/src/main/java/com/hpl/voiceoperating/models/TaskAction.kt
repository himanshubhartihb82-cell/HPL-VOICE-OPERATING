package com.hpl.voiceoperating.models

enum class NavKind { BACK, HOME, RECENTS, NOTIFICATIONS }
enum class ScrollDir { UP, DOWN, LEFT, RIGHT }
enum class LevelKind { UP, DOWN, MAX, MIN, SET, MUTE }
enum class CameraKind { OPEN, PHOTO, VIDEO_START, VIDEO_STOP }
enum class InfoKind { TIME, DATE, DAY, BATTERY, CHARGING }
enum class MediaKind { PLAY, PAUSE, NEXT, PREVIOUS }

/** One thing the assistant can do. Produced by CommandParser, run by ActionExecutor. */
sealed class TaskAction {
    object Stop : TaskAction()
    object Help : TaskAction()
    object ReadScreen : TaskAction()
    object Unlock : TaskAction()
    object LockPhone : TaskAction()
    object Screenshot : TaskAction()
    object QuickSettings : TaskAction()
    data class Media(val kind: MediaKind) : TaskAction()
    data class Alarm(val hour: Int, val minute: Int) : TaskAction()
    data class Timer(val seconds: Int) : TaskAction()
    data class Connectivity(val bluetooth: Boolean) : TaskAction()
    data class OpenApp(val name: String) : TaskAction()
    data class OpenPackage(val packageName: String) : TaskAction()
    data class Navigate(val kind: NavKind) : TaskAction()
    data class Scroll(val dir: ScrollDir) : TaskAction()
    data class Volume(val kind: LevelKind, val percent: Int = -1) : TaskAction()
    data class Brightness(val kind: LevelKind, val percent: Int = -1) : TaskAction()
    data class Flashlight(val on: Boolean) : TaskAction()
    data class Dnd(val on: Boolean) : TaskAction()
    data class Info(val kind: InfoKind) : TaskAction()
    data class Camera(val kind: CameraKind) : TaskAction()
    data class Gallery(val videos: Boolean) : TaskAction()
    data class Call(val contact: String) : TaskAction()
    data class Message(val contact: String, val text: String, val whatsApp: Boolean) : TaskAction()
    data class YouTubeSearch(val query: String) : TaskAction()
    data class WebSearch(val query: String) : TaskAction()
    data class Click(val label: String) : TaskAction()
    data class TypeText(val text: String) : TaskAction()
    data class Unknown(val text: String) : TaskAction()
}
