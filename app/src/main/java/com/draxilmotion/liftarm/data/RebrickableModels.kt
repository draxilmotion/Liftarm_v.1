package com.draxilmotion.liftarm.data

import com.google.gson.annotations.SerializedName

data class PagedResponse<T>(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<T>,
)

data class LegoSet(
    @SerializedName("set_num") val setNum: String,
    val name: String,
    val year: Int,
    @SerializedName("theme_id") val themeId: Int,
    @SerializedName("num_parts") val numParts: Int,
    @SerializedName("set_img_url") val setImgUrl: String?,
)

data class Part(
    @SerializedName("part_num") val partNum: String,
    val name: String,
    @SerializedName("part_img_url") val partImgUrl: String?,
    @SerializedName("part_cat_id") val categoryId: Int? = null,
    @SerializedName("external_ids") val externalIds: Map<String, List<String>>? = null,
)

data class SetImage(
    @SerializedName("image_url") val imageUrl: String,
)

data class Theme(
    val id: Int,
    @SerializedName("parent_id") val parentId: Int?,
    val name: String,
)

data class ColorStat(val colorName: String, val total: Int)

data class ThemeStat(val themeName: String, val setCount: Int, val partCount: Int)
