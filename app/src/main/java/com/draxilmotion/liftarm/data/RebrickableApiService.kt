package com.draxilmotion.liftarm.data

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface RebrickableApiService {
    @GET("api/v3/lego/sets/")
    suspend fun searchSets(
        @Header("Authorization") apiKey: String,
        @Query("search") query: String?,
        @Query("ordering") ordering: String? = null,
        @Query("min_year") minYear: Int? = null,
        @Query("max_year") maxYear: Int? = null,
        @Query("theme_id") themeId: Int? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 100,
    ): PagedResponse<LegoSet>

    @GET("api/v3/lego/sets/{set_num}/")
    suspend fun getSet(
        @Header("Authorization") apiKey: String,
        @Path("set_num") setNum: String,
    ): LegoSet

    @GET("api/v3/lego/sets/{set_num}/parts/")
    suspend fun getSetParts(
        @Header("Authorization") apiKey: String,
        @Path("set_num") setNum: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 1000,

        @Query("inc_minifig_parts") incMinifigParts: Int = 0,
    ): retrofit2.Response<PagedResponse<PartUsage>>

    @GET("api/v3/lego/sets/{set_num}/images/")
    suspend fun getSetImages(
        @Header("Authorization") apiKey: String,
        @Path("set_num") setNum: String,
    ): PagedResponse<SetImage>

    @GET("api/v3/lego/themes/")
    suspend fun getThemes(
        @Header("Authorization") apiKey: String,
        @Query("page_size") pageSize: Int = 1000,
    ): PagedResponse<Theme>

    @GET("api/v3/lego/themes/{theme_id}/")
    suspend fun getTheme(
        @Header("Authorization") apiKey: String,
        @Path("theme_id") themeId: Int,
    ): Theme

    @GET("api/v3/lego/part_categories/")
    suspend fun getPartCategories(
        @Header("Authorization") apiKey: String,
        @Query("page_size") pageSize: Int = 1000,
    ): PagedResponse<Theme>

    @GET("api/v3/lego/parts/")
    suspend fun searchParts(
        @Header("Authorization") apiKey: String,
        @Query("search") query: String?,
        @Query("part_cat_id") partCatId: Int? = null,
        @Query("ordering") ordering: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 100,
    ): PagedResponse<PartUsageSearch>
    @GET("api/v3/lego/colors/?page_size=1000")
    suspend fun getColors(@Header("Authorization") apiKey: String): PagedResponse<LegoColor>

    @GET("api/v3/lego/parts/{part_num}/colors/")
    suspend fun getPartColors(
        @Header("Authorization") apiKey: String,
        @Path("part_num") partNum: String,
        @Query("page_size") pageSize: Int = 1000,
    ): PagedResponse<PartColor>

    @GET("api/v3/lego/parts/{part_num}/colors/{color_id}/")
    suspend fun getPartColorDetail(
        @Header("Authorization") apiKey: String,
        @Path("part_num") partNum: String,
        @Path("color_id") colorId: Int
    ): PartColorDetail

    @GET("api/v3/lego/parts/")
    suspend fun getPartsByNums(
        @Header("Authorization") apiKey: String,
        @Query("part_nums") partNums: String,
        @Query("inc_part_details") incDetails: Int = 0,
        @Query("page_size") pageSize: Int = 1000
    ): PagedResponse<Part>

    @GET("api/v3/lego/parts/")
    suspend fun findPartsByExternalId(
        @Header("Authorization") apiKey: String,
        @Query("bricklink_id") brickLinkId: String? = null,
        @Query("ldraw_id") ldrawId: String? = null
    ): PagedResponse<Part>

    @GET("api/v3/lego/elements/{element_id}/")
    suspend fun getElement(
        @Header("Authorization") apiKey: String,
        @Path("element_id") elementId: String
    ): LegoElement
}

data class LegoElement(
    val part: Part,
    val color: ColorInfo,
    @SerializedName("element_img_url") val elementImgUrl: String? = null
)

data class PartColorDetail(
    @com.google.gson.annotations.SerializedName("part_img_url") val partImgUrl: String?,
    @com.google.gson.annotations.SerializedName("color_name") val colorName: String? = null,
    val elements: List<String>? = null
)

data class PartColor(
    @SerializedName("color_id") val colorId: Int,
    @SerializedName("color_name") val colorName: String,
    @SerializedName("part_img_url") val partImgUrl: String?
)

data class ExternalIdMapping(
    @SerializedName("ext_ids") val extIds: List<Int>?,
    @SerializedName("ext_descrs") val extDescrs: List<List<String>>? = null
)

data class ExternalIds(
    @SerializedName("LDraw") val ldraw: ExternalIdMapping?,
    @SerializedName("BrickLink") val brickLink: ExternalIdMapping?,
    @SerializedName("LEGO") val lego: ExternalIdMapping?
)

data class LegoColor(
    val id: Int,
    val name: String,
    val rgb: String,
    @SerializedName("is_trans") val isTransparent: Boolean,
    @SerializedName("external_ids") val externalIds: ExternalIds? = null
)

data class PartUsageSearch(
    @SerializedName("part_num") val partNum: String,
    val name: String,
    @SerializedName("part_img_url") val partImgUrl: String?,
    @SerializedName("part_cat_id") val themeId: Int?,
    @SerializedName("year_from") val yearFrom: Int?,
    @SerializedName("year_to") val yearTo: Int?,
)

data class PartUsage(
    @SerializedName("part") val part: Part,
    val color: ColorInfo,
    val quantity: Int,
    @SerializedName("is_spare") val isSpare: Boolean = false,
    @SerializedName("element_id") val elementId: String? = null,
    @SerializedName("is_color_error") val isColorError: Boolean = false
)

data class ColorInfo(
    val id: Int = 0,
    val name: String,
    val rgb: String
)
