package com.example.htmlviewer.domain

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.net.URLEncoder

/** A subresource request from the WebView. */
sealed class ResourceDecision {
    data class Local(val path: String) : ResourceDecision()

    /** data:, blob:, and about: are handled by WebView itself. */
    data object PassThrough : ResourceDecision()

    data object Block : ResourceDecision()
}

/** A top-level navigation, such as a link tap. */
sealed class NavigationTarget {
    data class LocalPage(val path: String) : NavigationTarget()

    /** Fragment jumps and about:blank stay inside WebView. */
    data object InWebView : NavigationTarget()

    data object Blocked : NavigationTarget()
}

/**
 * Paths inside the virtual site https://appassets.androidplatform.net/.
 * That host is not contacted on the network: WebView asks the app for every response.
 */
object LocalPaths {
    const val HOST = "appassets.androidplatform.net"
    const val ORIGIN = "https://$HOST"

    private val HTML_EXTENSIONS = setOf("html", "htm", "xhtml")

    fun isSafeFileName(name: String): Boolean {
        if (name.isEmpty() || name.length > 240) return false
        if (name == "." || name == "..") return false
        return name.none { it == '/' || it == '\\' || it == '\u0000' }
    }

    fun isHtmlFileName(name: String): Boolean {
        val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return extension in HTML_EXTENSIONS
    }

    fun looksLikeHtml(name: String, head: String): Boolean {
        if (isHtmlFileName(name)) return true
        val sample = head.trim().trimStart('\uFEFF').lowercase().take(500)
        return sample.startsWith("<!doctype html") || "<html" in sample
    }

    fun child(parent: String, name: String): String? {
        if (!isSafeFileName(name)) return null
        val base = normalize(parent) ?: return null
        val prefix = if (base == "/") "" else base
        return normalize("$prefix/$name")
    }

    fun normalize(path: String): String? {
        if (path.indexOf('\u0000') >= 0) return null
        val unified = if (path.startsWith("/")) path.replace('\\', '/') else "/" + path.replace('\\', '/')
        val parts = ArrayDeque<String>()
        for (segment in unified.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isEmpty()) return null else parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        return if (parts.isEmpty()) "/" else "/" + parts.joinToString("/")
    }

    fun pageUrl(path: String): String {
        val normalized = normalize(path) ?: throw IllegalArgumentException("path")
        val encoded = normalized.split("/").joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        return ORIGIN + encoded
    }

    fun documentDirectory(documentPath: String): String {
        val normalized = normalize(documentPath) ?: return "/"
        val slash = normalized.lastIndexOf('/')
        if (slash <= 0) return "/"
        return normalized.substring(0, slash + 1)
    }

    fun resolveExisting(paths: Set<String>, requested: String): String? {
        val normalized = normalize(requested) ?: return null
        if (normalized in paths) return normalized
        val index = normalize("$normalized/index.html") ?: return null
        return index.takeIf { it in paths }
    }

    fun htmlPages(paths: Collection<String>): List<String> {
        return paths
            .filter { isHtmlFileName(it.substringAfterLast('/')) }
            .sortedWith(compareBy<String> { indexRank(it) }.thenBy { it.lowercase() })
    }

    fun decideResource(rawUrl: String): ResourceDecision {
        val uri = parseUri(rawUrl) ?: return ResourceDecision.Block
        when (uri.scheme?.lowercase()) {
            "data", "blob", "about" -> return ResourceDecision.PassThrough
            "https" -> Unit
            else -> return ResourceDecision.Block
        }
        if (!uri.userInfo.isNullOrEmpty()) return ResourceDecision.Block
        val host = uri.host ?: return ResourceDecision.Block
        if (!host.equals(HOST, ignoreCase = true)) return ResourceDecision.Block
        if (uri.port != -1 && uri.port != 443) return ResourceDecision.Block
        val rawPath = uri.rawPath
        val path = if (rawPath.isNullOrEmpty()) "/" else decodePath(rawPath) ?: return ResourceDecision.Block
        val normalized = normalize(path) ?: return ResourceDecision.Block
        return ResourceDecision.Local(normalized)
    }

    fun decideNavigation(rawUrl: String, documentPath: String): NavigationTarget {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return NavigationTarget.Blocked
        if (trimmed.startsWith("#")) return NavigationTarget.InWebView
        if (!hasScheme(trimmed)) {
            val withoutFragment = trimmed.substringBefore('#')
            if (withoutFragment.isEmpty()) return NavigationTarget.InWebView
            val pathPart = withoutFragment.substringBefore('?')
            if (pathPart.isEmpty()) return NavigationTarget.InWebView
            val combined = if (pathPart.startsWith("/") || pathPart.startsWith("\\")) {
                pathPart
            } else {
                documentDirectory(documentPath) + pathPart
            }
            val decoded = decodePath(combined) ?: return NavigationTarget.Blocked
            val normalized = normalize(decoded) ?: return NavigationTarget.Blocked
            return NavigationTarget.LocalPage(normalized)
        }
        val withoutFragment = trimmed.substringBefore('#')
        return when (val decision = decideResource(withoutFragment)) {
            is ResourceDecision.Local -> NavigationTarget.LocalPage(decision.path)
            ResourceDecision.PassThrough -> {
                if (withoutFragment.equals("about:blank", ignoreCase = true)) {
                    NavigationTarget.InWebView
                } else {
                    NavigationTarget.Blocked
                }
            }
            ResourceDecision.Block -> NavigationTarget.Blocked
        }
    }

    fun mimeType(path: String): String {
        val fileName = path.substringAfterLast('/')
        val extension = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return when (extension) {
            "html", "htm", "xhtml" -> "text/html"
            "css" -> "text/css"
            "js", "mjs" -> "text/javascript"
            "json" -> "application/json"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "ico" -> "image/x-icon"
            "bmp" -> "image/bmp"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "xml" -> "application/xml"
            "txt" -> "text/plain"
            "pdf" -> "application/pdf"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "ogg", "oga" -> "audio/ogg"
            "ogv" -> "video/ogg"
            "wasm" -> "application/wasm"
            else -> "application/octet-stream"
        }
    }

    private fun indexRank(path: String): Int = when {
        path == "/index.html" -> 0
        path.endsWith("/index.html") -> 1
        else -> 2
    }

    private fun hasScheme(value: String): Boolean {
        if (value.startsWith("//")) return true
        val scheme = value.substringBefore(':', missingDelimiterValue = "")
        if (scheme.isEmpty() || scheme.length > 20 || !value.contains(':')) return false
        if (!scheme[0].isLetter()) return false
        return scheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }
    }

    private fun parseUri(rawUrl: String): URI? {
        return try {
            URI(rawUrl.trim())
        } catch (_: URISyntaxException) {
            null
        }
    }

    private fun decodePath(raw: String): String? {
        if (raw.indexOf('\u0000') >= 0) return null
        if ('%' !in raw) return raw
        return try {
            URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
