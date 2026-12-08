package com.soundbox.utils

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.soundbox.data.local.PaymentEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExportHelper {
    private const val AUTHORITY = "com.soundbox.app.fileprovider"

    fun export(payments: List<PaymentEntity>, context: Context): Uri {
        val dir = context.getExternalCacheDir()
        val file = File(dir, "soundbox_history_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv")
        file.parentFile.mkdirs()

        file.bufferedWriter().use { out ->
            out.write("Date,Time,Amount (INR),UPI App,Sender,Raw Notification Text,Simulated\n")
            val df = SimpleDateFormat("yyyy-MM-dd,HH:mm:ss", Locale.getDefault())
            for (p in payments) {
                val (datePart, timePart) = df.format(Date(p.timestamp)).split(",").toList()
                out.write("${escapeCsv(datePart)},${escapeCsv(timePart)},${p.amount},${escapeCsv(p.appName)},${escapeCsv(p.senderName)},${escapeCsv(p.rawNotificationText)},${p.isSimulated}\n")
            }
        }

        val uri = FileProvider.getUriForFile(context, AUTHORITY, file)
        return uri
    }

    fun exportIntent(uri: Uri, context: Context): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_SUBJECT, "Soundbox Payment History")
        }
    }

    private fun escapeCsv(value: String?): String {
        if (value == null) return ""
        val s = value.replace("\"", "\"\"")
        return if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            "\"$s\""
        } else s
    }
}
