package com.hpl.voiceoperating.utils

import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.services.AccessibilityController

data class Contact(val name: String, val number: String)

object AppUtils {
    /** Number of our activities currently on screen. */
    var visibleActivities = 0

    /**
     * Starts an activity. Android silently blocks background launches unless the app may
     * draw over other apps or has its accessibility service enabled, so report that honestly.
     */
    fun start(context: Context, intent: Intent): Boolean {
        val service = AccessibilityController.instance
        if (visibleActivities == 0 && service == null && !PermissionManager(context).overlay()) return false
        return try {
            (service ?: context).startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Best matching contacts for a spoken name. Requires READ_CONTACTS. */
    fun findContacts(context: Context, spoken: String): List<Contact> {
        if (spoken.count { it.isDigit() } >= 5 && spoken.all { it.isDigit() || it in "+ -" }) {
            return listOf(Contact(spoken, spoken.filter { it.isDigit() || it == '+' }))
        }
        val all = mutableListOf<Contact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ), null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val number = c.getString(1) ?: continue
                all.add(Contact(name, number))
            }
        }
        val scored = all.map { it to TextUtils.matchScore(spoken, it.name) }.filter { it.second >= 60 }
        val top = scored.maxOfOrNull { it.second } ?: return emptyList()
        return scored.filter { it.second == top }.map { it.first }
            .distinctBy { it.name + it.number.filter(Char::isDigit).takeLast(10) }
    }
}
