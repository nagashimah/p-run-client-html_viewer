package com.example.htmlviewer.data

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.DocumentsContract
import androidx.annotation.RequiresApi
import com.example.htmlviewer.domain.RemovableVolume
import java.io.Closeable

data class UsbVolume(val label: String, val rootUri: String)

object UsbVolumes {
    fun mounted(context: Context): List<UsbVolume> {
        val manager = context.getSystemService(StorageManager::class.java) ?: return emptyList()
        val found = manager.storageVolumes.mapNotNull { volume ->
            val state = volume.state ?: return@mapNotNull null
            if (!RemovableVolume.isOpenable(volume.isRemovable, volume.isPrimary, state)) return@mapNotNull null
            val root = rootUri(volume)?.toString() ?: return@mapNotNull null
            volume.getDescription(context).orEmpty() to root
        }
        val labels = RemovableVolume.uniqueLabels(found.map { it.first })
        return found.mapIndexed { index, pair -> UsbVolume(labels[index], pair.second) }
    }

    fun watch(application: Application, onChanged: (rootUri: String, state: String) -> Unit): Closeable {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return Closeable { }
        return VolumeWatchApi30(application, onChanged)
    }

    private fun rootUri(volume: StorageVolume): Uri? {
        return try {
            volume.createOpenDocumentTreeIntent().rootUri()
        } catch (_: RuntimeException) {
            null
        }
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private class VolumeWatchApi30(
    application: Application,
    onChanged: (rootUri: String, state: String) -> Unit,
) : Closeable {
    private val manager = application.getSystemService(StorageManager::class.java)
    private val callback = object : StorageManager.StorageVolumeCallback() {
        override fun onStateChanged(volume: StorageVolume) {
            val state = volume.state ?: return
            val root = try {
                volume.createOpenDocumentTreeIntent().rootUri()?.toString()
            } catch (_: RuntimeException) {
                null
            } ?: syntheticRoot(volume) ?: return
            onChanged(root, state)
        }
    }

    init {
        manager.registerStorageVolumeCallback(application.mainExecutor, callback)
    }

    override fun close() {
        manager.unregisterStorageVolumeCallback(callback)
    }

    @SuppressLint("NewApi")
    private fun syntheticRoot(volume: StorageVolume): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val uuid = volume.uuid?.takeIf { it.isNotBlank() } ?: return null
        return "content://usb/$uuid"
    }
}

private fun Intent.rootUri(): Uri? {
    val key = DocumentsContract.EXTRA_INITIAL_URI
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(key, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(key)
    }
}
