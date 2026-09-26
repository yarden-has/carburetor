package com.carburetor.app.core.database.model

import androidx.room.ColumnInfo

data class LocationAggregate(
  @ColumnInfo(name = "location_name")
  val locationName: String,

  @ColumnInfo(name = "visit_count")
  val visitCount: Int,

  @ColumnInfo(name = "last_visited_epoch_millis")
  val lastVisitedEpochMillis: Long,
)
