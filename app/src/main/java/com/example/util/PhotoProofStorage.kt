package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PhotoProofStorage {

    private fun proofsDir(context: Context): File {
        return File(context.filesDir, "proofs").apply {
            if (!exists()) mkdirs()
        }
    }

    fun createCameraCaptureUri(context: Context, taskId: Long): Pair<Uri, String> {
        val file = File(proofsDir(context), "proof_${taskId}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return uri to file.absolutePath
    }

    suspend fun copyPickedImageToInternal(context: Context, taskId: Long, sourceUri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                val destFile = File(proofsDir(context), "proof_${taskId}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
            } catch (_: Exception) {
                null
            }
        }
    }

    fun deleteProofFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }
}
