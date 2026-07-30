package com.mekarsari.kasir.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.mekarsari.kasir.printer.BitmapHelper
import java.io.File
import java.io.FileOutputStream

object ReceiptSharingHelper {
    fun shareReceiptImage(context: Context, txId: Int, receiptText: String, logoBitmap: Bitmap?) {
        val bitmap = BitmapHelper.renderReceiptToBitmap(context, receiptText, logoBitmap)
        try {
            val cachePath = File(context.cacheDir, "shared_images")
            cachePath.mkdirs()
            val file = File(cachePath, "receipt_TX$txId.jpg")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            stream.close()

            val uri = FileProvider.getUriForFile(
                context,
                "com.mekarsari.kasir.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Struk"))
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membagikan struk: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
