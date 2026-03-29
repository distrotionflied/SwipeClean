package com.example.swipeclean

import android.net.Uri
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val size: Long,
    val dateAdded: Long
) : Parcelable {
    val isVideo: Boolean get() = mimeType.startsWith("video")
}
