package com.example.htmlviewer

import com.example.htmlviewer.domain.RemovableVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemovableVolumeTest {
    @Test
    fun openableVolumesAreMountedRemovableDrives() {
        assertTrue(RemovableVolume.isOpenable(removable = true, primary = false, state = "mounted"))
        assertTrue(RemovableVolume.isOpenable(removable = true, primary = false, state = "mounted_ro"))
        assertFalse(RemovableVolume.isOpenable(removable = true, primary = true, state = "mounted"))
        assertFalse(RemovableVolume.isOpenable(removable = false, primary = false, state = "mounted"))
        assertFalse(RemovableVolume.isOpenable(removable = true, primary = false, state = "ejecting"))
    }

    @Test
    fun disconnectedStatesAreTheOnesThatStopReading() {
        assertTrue(RemovableVolume.isDisconnected("unmounted"))
        assertTrue(RemovableVolume.isDisconnected("ejecting"))
        assertTrue(RemovableVolume.isDisconnected("removed"))
        assertTrue(RemovableVolume.isDisconnected("bad_removal"))
        assertTrue(RemovableVolume.isDisconnected("unmountable"))
        assertFalse(RemovableVolume.isDisconnected("mounted"))
        assertFalse(RemovableVolume.isDisconnected("checking"))
    }

    @Test
    fun volumeIdsMatchATreeAndItsRoot() {
        val tree = "content://com.android.externalstorage.documents/tree/ABCD-1234%3Aindex.html"
        val root = "content://com.android.externalstorage.documents/root/ABCD-1234"
        val phone = "content://com.android.externalstorage.documents/tree/primary%3ADocuments"
        assertEquals("ABCD-1234", RemovableVolume.volumeId(tree))
        assertTrue(RemovableVolume.sameVolume(tree, root))
        assertFalse(RemovableVolume.sameVolume(tree, phone))
        assertTrue(RemovableVolume.looksRemovable(tree))
        assertFalse(RemovableVolume.looksRemovable(phone))
        assertNull(RemovableVolume.volumeId("not a uri"))
    }

    @Test
    fun duplicateLabelsStayDistinct() {
        assertEquals(
            listOf("USB", "USB (2)", "USBメモリ"),
            RemovableVolume.uniqueLabels(listOf("USB", "USB", "")),
        )
    }
}
