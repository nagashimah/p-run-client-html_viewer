package com.example.htmlviewer.domain

import java.net.URLDecoder

/**
 * Removable volumes the system has mounted, such as a USB drive.
 * States use the platform names: mounted, mounted_ro, unmounted, ejecting, removed, bad_removal, unmountable.
 */
object RemovableVolume {
    const val MOUNTED = "mounted"
    const val MOUNTED_READ_ONLY = "mounted_ro"

    fun isOpenable(removable: Boolean, primary: Boolean, state: String): Boolean {
        if (!removable || primary) return false
        return state == MOUNTED || state == MOUNTED_READ_ONLY
    }

    fun isDisconnected(state: String): Boolean {
        return state == "unmounted" ||
            state == "ejecting" ||
            state == "removed" ||
            state == "bad_removal" ||
            state == "unmountable"
    }

    fun volumeId(uri: String): String? {
        val slash = uri.lastIndexOf('/')
        if (slash < 0 || slash == uri.lastIndex) return null
        val segment = uri.substring(slash + 1).substringBefore('?').substringBefore('#')
        if (segment.isEmpty()) return null
        val decoded = try {
            URLDecoder.decode(segment.replace("+", "%2B"), "UTF-8")
        } catch (_: IllegalArgumentException) {
            return null
        }
        val id = decoded.substringBefore(':')
        if (id.isEmpty() || id.any { it == '/' || it == '\\' || it == '\u0000' }) return null
        return id
    }

    fun sameVolume(left: String, right: String): Boolean {
        val leftId = volumeId(left) ?: return false
        val rightId = volumeId(right) ?: return false
        return leftId == rightId
    }

    fun looksRemovable(uri: String): Boolean {
        val id = volumeId(uri) ?: return false
        return id != "primary" && id != "home"
    }

    fun uniqueLabels(labels: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return labels.map { raw ->
            val label = raw.ifBlank { "USBメモリ" }
            val count = (seen[label] ?: 0) + 1
            seen[label] = count
            if (count == 1) label else "$label ($count)"
        }
    }
}
