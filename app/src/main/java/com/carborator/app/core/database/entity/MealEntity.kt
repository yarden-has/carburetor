package com.carburetor.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "meals",
  indices = [
    Index(value = ["timestamp_epoch_millis"]),
    Index(value = ["normalized_location_name"]),
    Index(value = ["normalized_name"]),
  ]
)
data class MealEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,

  @ColumnInfo(name = "location_name")
  val locationName: String,

  @ColumnInfo(name = "name")
  val name: String,

  @ColumnInfo(name = "carbs_grams")
  val carbsGrams: Int,

  @ColumnInfo(name = "notes")
  val notes: String = "",

  @ColumnInfo(name = "timestamp_epoch_millis")
  val timestampEpochMillis: Long,

  @ColumnInfo(name = "normalized_location_name")
  val normalizedLocationName: String = "",

  @ColumnInfo(name = "normalized_name")
  val normalizedName: String = "",

  @ColumnInfo(name = "normalized_notes")
  val normalizedNotes: String = "",

  @ColumnInfo(name = "now_percentage")
  val nowPercentage: Int? = null,

  @ColumnInfo(name = "extended_percentage")
  val extendedPercentage: Int? = null,

  @ColumnInfo(name = "duration_minutes")
  val durationMinutes: Int? = null,

  @ColumnInfo(name = "photo_uri")
  val photoUri: String? = null,
)

