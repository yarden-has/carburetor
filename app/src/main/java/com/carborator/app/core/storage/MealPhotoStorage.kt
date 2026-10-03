package com.carborator.app.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

class MealPhotoStorage(private val context: Context) {

  fun createPhotoUri(): Pair<Uri, File> {
    val dir = File(context.filesDir, "meal_photos").apply {
      if (!exists()) mkdirs()
    }
    val file = File(dir, "meal_${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Pair(uri, file)
  }

  fun deletePhoto(photoUri: String?): Boolean {
    if (photoUri.isNullOrBlank()) return false
    return deleteFileByPath(photoUri) || deleteFileFromUriString(context, photoUri)
  }

  companion object {
    fun deleteFileByPath(path: String?): Boolean {
      if (path.isNullOrBlank()) return false
      val file = File(path)
      return if (file.exists()) file.delete() else false
    }

    fun deleteFileFromUriString(context: Context, uriString: String): Boolean {
      return try {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
          uri.path?.let { File(it).delete() } ?: false
        } else {
          val lastSegment = uri.lastPathSegment ?: return false
          val file = File(File(context.filesDir, "meal_photos"), lastSegment)
          if (file.exists()) file.delete() else false
        }
      } catch (_: Exception) {
        false
      }
    }
  }
}
