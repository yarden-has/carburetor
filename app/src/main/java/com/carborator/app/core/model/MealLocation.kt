package com.carburetor.app.core.model

import java.time.Instant

data class MealLocation(
  val id: String,
  val name: String,
  val visitCount: Int = 1,
  val lastVisited: Instant = Instant.now(),
)
