package com.example.androidsubbotin2

import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

/** Stored in the application's private no-backup directory; never in source or logs. */
class AuthTokenStore(file: File) {
    private val file = AtomicFile(file)

    fun read(): String? = try {
        file.openRead().bufferedReader(Charsets.UTF_8).use { it.readText().trim() }.takeIf { it.isNotEmpty() }
    } catch (error: FileNotFoundException) {
        if (file.baseFile.exists()) throw error
        null
    }

    suspend fun save(token: String) = withContext(Dispatchers.IO) {
        val stream = file.startWrite()
        try {
            stream.write(token.trim().toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}
