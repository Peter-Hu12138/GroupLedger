package cc.jingtianhu.groupledger.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.ReceiptOcrResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OcrRepository @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext private val context: Context
) {
    
    suspend fun parseReceipt(imageUri: Uri): ReceiptOcrResponse {
        // Convert URI to compressed file
        val file = uriToCompressedFile(imageUri)
        
        // Create multipart body part
        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("image", file.name, requestFile)
        
        // Call API
        val response = apiService.parseReceipt(body)
        
        // Clean up temp file
        file.delete()
        
        return response
    }
    
    private fun uriToCompressedFile(uri: Uri): File {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open URI: $uri")
        
        // Decode bitmap
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream.close()
        
        // Handle orientation
        val rotatedBitmap = correctOrientation(uri, originalBitmap)
        
        // Compress bitmap
        val compressedBitmap = compressBitmap(rotatedBitmap)
        
        // Save to file
        val tempFile = File.createTempFile("receipt_compressed", ".jpg", context.cacheDir)
        FileOutputStream(tempFile).use { output ->
            compressedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, output)
        }
        
        // Clean up
        if (rotatedBitmap != originalBitmap) {
            rotatedBitmap.recycle()
        }
        originalBitmap.recycle()
        compressedBitmap.recycle()
        
        return tempFile
    }
    
    private fun correctOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
            val exif = ExifInterface(inputStream)
            inputStream.close()
            
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return bitmap
            }
            
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            return bitmap
        }
    }
    
    private fun compressBitmap(bitmap: Bitmap): Bitmap {
        val maxDimension = 1920 // Max width or height
        val width = bitmap.width
        val height = bitmap.height
        
        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }
        
        val scale = minOf(
            maxDimension.toFloat() / width,
            maxDimension.toFloat() / height
        )
        
        val newWidth = (width * scale).toInt()
        val newHeight = (height * scale).toInt()
        
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
