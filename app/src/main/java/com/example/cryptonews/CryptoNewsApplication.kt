package com.example.cryptonews

import android.app.Application
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CryptoNewsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
                val fileName = "crash_${timestamp}.log"
                val file = File(filesDir, fileName)

                val sw = StringWriter()
                val pw = PrintWriter(sw)
                throwable.printStackTrace(pw)
                pw.flush()

                val content = StringBuilder()
                content.append("Timestamp: ").append(timestamp).append("\n")
                content.append("Thread: ").append(thread.name).append("\n\n")
                content.append(sw.toString())

                FileOutputStream(file).use { fos ->
                    fos.write(content.toString().toByteArray())
                    fos.flush()
                }

                Log.e("CryptoNewsApp", "Unhandled exception written to: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e("CryptoNewsApp", "Failed to write crash file: ${e.message}")
            } finally {
                // delegate to default handler (will kill the process)
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}

