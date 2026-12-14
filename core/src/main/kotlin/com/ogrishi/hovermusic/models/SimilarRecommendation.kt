package com.ogrishi.hovermusic.models

import com.music.innertube.models.YTItem
import com.ogrishi.hovermusic.db.entities.LocalItem

data class SimilarRecommendation(
  val title: LocalItem,
  val items: List<YTItem>,
)
