package com.mekarsari.kasir.printer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

object BitmapHelper {
    fun loadBitmapFromUri(context: Context, uriString: String): Bitmap? {
        if (uriString.isEmpty()) {
            return getDefaultPrintLogo(context)
        }
        return try {
            val uri = Uri.parse(uriString)
            val decoded = if (Build.VERSION.SDK_INT < 28) {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            } else {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source)
            }
            decoded.copy(Bitmap.Config.ARGB_8888, true)
        } catch (e: Exception) {
            getDefaultPrintLogo(context)
        }
    }

    fun getDefaultPrintLogo(context: Context): Bitmap {
        return try {
            val bitmap = android.graphics.BitmapFactory.decodeResource(
                context.resources,
                com.mekarsari.kasir.R.drawable.logo_print
            )
            bitmap?.copy(Bitmap.Config.ARGB_8888, true) ?: getPlaceholderLogo()
        } catch (e: Exception) {
            getPlaceholderLogo()
        }
    }

    fun getPlaceholderLogo(): Bitmap {
        val size = 120
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Background putih
        canvas.drawColor(Color.WHITE)
        
        // Paint untuk border luar
        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        canvas.drawRect(4f, 4f, size.toFloat() - 4f, size.toFloat() - 4f, borderPaint)
        
        // Border dalam
        val innerBorderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawRect(8f, 8f, size.toFloat() - 8f, size.toFloat() - 8f, innerBorderPaint)
        
        // Text Paint
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        
        val textY = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText("RM.", size / 2f, textY - 14f, textPaint)
        
        val textPaintSmall = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("MEKAR SARI", size / 2f, textY + 14f, textPaintSmall)
        
        return bitmap
    }

    fun renderReceiptToBitmap(
        context: Context,
        receiptText: String,
        logoBitmap: Bitmap?
    ): Bitmap {
        val width = 450
        val padding = 20f
        val lineSpacing = 26f
        val fontSize = 16f
        
        val lines = receiptText.split("\n")
        
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = fontSize
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = fontSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }
        val dottedPaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }

        // Calculate height
        var totalHeight = 80f
        lines.forEach { line ->
            if (line.isEmpty()) {
                totalHeight += 12f
            } else if (line.contains("[LOGO]")) {
                totalHeight += 140f
            } else if (line.contains("<qrcode") && line.contains("</qrcode>")) {
                totalHeight += 150f
            } else if (line.contains("================================")) {
                totalHeight += 20f
            } else if (line.contains("--------------------------------")) {
                totalHeight += 20f
            } else {
                totalHeight += lineSpacing
            }
        }
        totalHeight += 40f
        
        val bitmap = Bitmap.createBitmap(width, totalHeight.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        
        var y = 60f
        
        lines.forEach { line ->
            if (line.isEmpty()) {
                y += 12f
                return@forEach
            }
            
            if (line.contains("[LOGO]")) {
                logoBitmap?.let { logo ->
                    val logoWidth = 100
                    val logoHeight = (logo.height.toFloat() / logo.width.toFloat() * logoWidth).toInt()
                    val destRect = android.graphics.Rect(
                        (width - logoWidth) / 2,
                        y.toInt() - 10,
                        (width + logoWidth) / 2,
                        (y.toInt() - 10 + logoHeight)
                    )
                    canvas.drawBitmap(logo, null, destRect, null)
                    y += logoHeight + 30f
                } ?: run {
                    y += 10f
                }
                return@forEach
            }
            
            if (line.contains("<qrcode") && line.contains("</qrcode>")) {
                val qrSize = 120f
                val left = (width - qrSize) / 2
                val top = y
                val right = left + qrSize
                val bottom = top + qrSize
                
                val qrBorderPaint = Paint().apply {
                    color = Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                canvas.drawRect(left, top, right, bottom, qrBorderPaint)
                
                val qrTextPaint = Paint().apply {
                    color = Color.DKGRAY
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("QR CODE", width / 2f, top + 65f, qrTextPaint)
                y += qrSize + 30f
                return@forEach
            }
            
            if (line.contains("================================")) {
                canvas.drawLine(padding, y - 8f, width - padding, y - 8f, linePaint)
                y += 20f
                return@forEach
            }
            if (line.contains("--------------------------------")) {
                canvas.drawLine(padding, y - 8f, width - padding, y - 8f, dottedPaint)
                y += 20f
                return@forEach
            }
            
            val isCentered = line.startsWith("[C]")
            val cleanLine = line.removePrefix("[C]").removePrefix("[L]").trim()
            
            var isBold = false
            var textToDraw = cleanLine
            if (cleanLine.startsWith("<b>") && cleanLine.endsWith("</b>")) {
                isBold = true
                textToDraw = cleanLine.removePrefix("<b>").removeSuffix("</b>")
            }
            
            val paint = if (isBold) boldPaint else textPaint
            
            if (line.startsWith("[L]") && line.contains("[R]")) {
                val parts = line.removePrefix("[L]").split("[R]")
                var leftPart = parts.getOrNull(0) ?: ""
                var rightPart = parts.getOrNull(1) ?: ""
                
                var isLeftBold = false
                if (leftPart.startsWith("<b>") && leftPart.endsWith("</b>")) {
                    isLeftBold = true
                    leftPart = leftPart.removePrefix("<b>").removeSuffix("</b>")
                }
                var isRightBold = false
                if (rightPart.startsWith("<b>") && rightPart.endsWith("</b>")) {
                    isRightBold = true
                    rightPart = rightPart.removePrefix("<b>").removeSuffix("</b>")
                }
                
                val leftPaint = if (isLeftBold) boldPaint else textPaint
                canvas.drawText(leftPart, padding, y, leftPaint)
                
                val rightPaint = if (isRightBold) boldPaint else textPaint
                rightPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(rightPart, width - padding, y, rightPaint)
                rightPaint.textAlign = Paint.Align.LEFT
                
            } else {
                if (isCentered) {
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText(textToDraw, width / 2f, y, paint)
                    paint.textAlign = Paint.Align.LEFT
                } else {
                    canvas.drawText(textToDraw, padding, y, paint)
                }
            }
            y += lineSpacing
        }
        
        return bitmap
    }
}
