package com.example.swipeclean

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore

class MediaRepository(private val context: Context) {

    fun loadAllMedia(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        items.addAll(loadImages())
        items.addAll(loadVideos())
        return items.sortedByDescending { it.dateAdded }
    }

    private fun loadImages(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED
        )
        context.contentResolver.query(
            collection, projection, null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol   = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                items.add(MediaItem(id, uri,
                    cursor.getString(nameCol), cursor.getString(mimeCol),
                    cursor.getLong(sizeCol), cursor.getLong(dateCol)))
            }
        }
        return items
    }

    private fun loadVideos(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        context.contentResolver.query(
            collection, projection, null, null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol   = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                items.add(MediaItem(id, uri,
                    cursor.getString(nameCol), cursor.getString(mimeCol),
                    cursor.getLong(sizeCol), cursor.getLong(dateCol)))
            }
        }
        return items
    }

    /**
     * Android 11+ — permanent delete via system dialog.
     * ใช้ createDeleteRequest (ลบถาวร) แทน createTrashRequest (แค่ย้ายถังขยะ)
     */
    fun createDeleteRequest(items: List<MediaItem>): android.app.PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        if (items.isEmpty()) return null
        return MediaStore.createDeleteRequest(
            context.contentResolver,
            items.map { it.uri }
        )
    }

    /** Android ≤ 10 — direct permanent delete */
    fun deleteDirectly(items: List<MediaItem>) {
        items.forEach { item ->
            try { context.contentResolver.delete(item.uri, null, null) }
            catch (e: Exception) { e.printStackTrace() }
        }
    }
}
