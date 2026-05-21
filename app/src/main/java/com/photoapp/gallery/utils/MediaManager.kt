package com.photoapp.gallery.utils

import android.content.ContentResolver
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.photoapp.gallery.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaManager(private val context: Context) {
    
    suspend fun loadMediaItems(filter: MediaType = MediaType.ALL): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        val contentResolver: ContentResolver = context.contentResolver
        
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE
        )
        
        val selection = when (filter) {
            MediaType.IMAGE -> "${MediaStore.Images.Media.MIME_TYPE} LIKE ?"
            MediaType.VIDEO -> "${MediaStore.Images.Media.MIME_TYPE} LIKE ?"
            MediaType.ALL -> null
        }
        
        val selectionArgs = when (filter) {
            MediaType.IMAGE -> arrayOf("image/%")
            MediaType.VIDEO -> arrayOf("video/%")
            MediaType.ALL -> null
        }
        
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        
        try {
            contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val path = cursor.getString(dataColumn)
                    val name = cursor.getString(nameColumn) ?: "Unknown"
                    val mimeType = cursor.getString(mimeColumn) ?: "image/jpeg"
                    val dateAdded = cursor.getLong(dateColumn)
                    val size = cursor.getLong(sizeColumn)
                    
                    if (path != null && File(path).exists()) {
                        items.add(MediaItem(id, path, name, mimeType, dateAdded, size))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        items
    }
    
    @RequiresApi(Build.VERSION_CODES.Q)
    fun getTrashIntentSender(mediaItem: MediaItem): IntentSender? {
        return try {
            val contentResolver = context.contentResolver
            
            val uris = listOf(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                    .appendPath(mediaItem.id.toString())
                    .build()
            )
            
            val trashRequest = MediaStore.createTrashRequest(contentResolver, uris, true)
            trashRequest.intentSender
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    fun deleteMediaFile(mediaItem: MediaItem): Boolean {
        return try {
            val file = File(mediaItem.path)
            if (file.exists()) {
                file.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    enum class MediaType {
        ALL, IMAGE, VIDEO
    }
}
