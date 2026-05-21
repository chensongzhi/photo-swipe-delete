package com.photoapp.gallery.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class MediaItem(
    val id: Long,
    val path: String,
    val displayName: String,
    val mimeType: String,
    val dateAdded: Long,
    val size: Long,
    val duration: Long = 0,
    var isDeleted: Boolean = false,
    var deletedTime: Long = 0
) : Parcelable {
    val isVideo: Boolean
        get() = mimeType.startsWith("video/")
    
    val isImage: Boolean
        get() = mimeType.startsWith("image/")
}
