package com.example.htmlviewer

import com.example.htmlviewer.domain.LocalPaths
import com.example.htmlviewer.domain.NavigationTarget
import com.example.htmlviewer.domain.ResourceDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPathsTest {
    @Test
    fun relativeAssetsStayInsideTheDocumentFolder() {
        val document = "/guide/index.html"
        assertEquals(
            NavigationTarget.LocalPage("/guide/css/style.css"),
            LocalPaths.decideNavigation("css/style.css", document),
        )
        assertEquals(
            NavigationTarget.LocalPage("/guide/img/a.png"),
            LocalPaths.decideNavigation("./img/a.png", document),
        )
        assertEquals(
            NavigationTarget.LocalPage("/img/a.png"),
            LocalPaths.decideNavigation("../img/a.png", document),
        )
        assertEquals(
            NavigationTarget.LocalPage("/guide/css/style.css"),
            LocalPaths.decideNavigation("css\\style.css", document),
        )
    }

    @Test
    fun parentTraversalStopsAtTheRoot() {
        assertEquals(
            NavigationTarget.Blocked,
            LocalPaths.decideNavigation("../../secret.html", "/guide/index.html"),
        )
        assertEquals(
            NavigationTarget.Blocked,
            LocalPaths.decideNavigation("../secret.html", "/index.html"),
        )
        assertEquals(
            ResourceDecision.Block,
            LocalPaths.decideResource("${LocalPaths.ORIGIN}/%2e%2e/%2e%2e/etc/passwd"),
        )
    }

    @Test
    fun remoteAndOtherSchemesAreBlocked() {
        val document = "/index.html"
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("https://example.com/a", document))
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("http://example.com/a", document))
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("//cdn.example/a.js", document))
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("javascript:alert(1)", document))
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("file:///sdcard/secret.html", document))
        assertEquals(NavigationTarget.Blocked, LocalPaths.decideNavigation("data:text/html,hi", document))
        assertEquals(ResourceDecision.PassThrough, LocalPaths.decideResource("data:image/png;base64,aaaa"))
        assertEquals(ResourceDecision.PassThrough, LocalPaths.decideResource("about:blank"))
        assertEquals(NavigationTarget.InWebView, LocalPaths.decideNavigation("#section", document))
        assertEquals(NavigationTarget.InWebView, LocalPaths.decideNavigation("about:blank", document))
    }

    @Test
    fun virtualOriginRoundTripsNames() {
        val path = "/notes/my file+名.html"
        val url = LocalPaths.pageUrl(path)
        assertEquals(ResourceDecision.Local(path), LocalPaths.decideResource(url))
        assertEquals(
            ResourceDecision.Local("/notes/my file+名.html"),
            LocalPaths.decideResource("$url?v=1"),
        )
        assertEquals(
            ResourceDecision.Local("/a.html"),
            LocalPaths.decideResource("https://APPASSETS.androidplatform.net:443/a.html"),
        )
    }

    @Test
    fun lookalikeHostsAndCredentialsAreBlocked() {
        assertEquals(
            ResourceDecision.Block,
            LocalPaths.decideResource("https://appassets.androidplatform.net.evil.com/a.html"),
        )
        assertEquals(
            ResourceDecision.Block,
            LocalPaths.decideResource("https://user@appassets.androidplatform.net/a.html"),
        )
        assertEquals(
            ResourceDecision.Block,
            LocalPaths.decideResource("https://appassets.androidplatform.net:8443/a.html"),
        )
    }

    @Test
    fun directoryRequestUsesIndexHtml() {
        val files = setOf("/docs/index.html", "/docs/a.html", "/readme")
        assertEquals("/docs/index.html", LocalPaths.resolveExisting(files, "/docs/"))
        assertEquals("/docs/a.html", LocalPaths.resolveExisting(files, "/docs/a.html"))
        assertEquals(
            ResourceDecision.Local("/docs/a.html"),
            LocalPaths.decideResource("${LocalPaths.ORIGIN}/docs/a.html?x=1"),
        )
        assertNull(LocalPaths.resolveExisting(files, "/missing.html"))
    }

    @Test
    fun htmlPagesPutTheRootIndexFirst() {
        val pages = LocalPaths.htmlPages(
            listOf("/b.html", "/a/index.html", "/index.html", "/pic.png", "/a/c.xhtml"),
        )
        assertEquals(listOf("/index.html", "/a/index.html", "/a/c.xhtml", "/b.html"), pages)
    }

    @Test
    fun fileNamesRejectSeparators() {
        assertFalse(LocalPaths.isSafeFileName(".."))
        assertFalse(LocalPaths.isSafeFileName("a/b.html"))
        assertNull(LocalPaths.child("/docs", "../secret"))
        assertEquals("/docs/a.html", LocalPaths.child("/docs", "a.html"))
    }

    @Test
    fun htmlDetectionUsesTheNameOrADoctype() {
        assertTrue(LocalPaths.looksLikeHtml("Page.HTML", ""))
        assertTrue(LocalPaths.looksLikeHtml("notes", "<!DOCTYPE html><html>"))
        assertFalse(LocalPaths.looksLikeHtml("picture.png", "\u0089PNG"))
        assertEquals("text/css", LocalPaths.mimeType("/css/site.css"))
        assertEquals("text/html", LocalPaths.mimeType("/a/b.xhtml"))
        assertEquals("application/octet-stream", LocalPaths.mimeType("/docs/readme"))
    }
}
