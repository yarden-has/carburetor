package com.carburetor.app.core.storage

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MealPhotoStorageTest {
  @Test
  fun deletePhotoFile_removesExistingFile() {
    val tempFile = File.createTempFile("meal_test", ".jpg")
    assertTrue(tempFile.exists())
    val deleted = MealPhotoStorage.deleteFileByPath(tempFile.absolutePath)
    assertTrue(deleted)
    assertFalse(tempFile.exists())
  }

  @Test
  fun deletePhotoFile_nullOrBlank_returnsFalseWithoutError() {
    assertFalse(MealPhotoStorage.deleteFileByPath(null))
    assertFalse(MealPhotoStorage.deleteFileByPath(""))
  }
}
