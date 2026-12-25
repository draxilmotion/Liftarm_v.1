package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.draxilmotion.liftarm.data.LegoColor
import com.draxilmotion.liftarm.ui.RebrickableViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

data class ColorSystemItem(
    val rbId: Int,
    val name: String,
    val rgb: String,
    val blId: Int,
    val legoId: Int,
    val category: String,
    val blName: String = "",
    val legoName: String = ""
)

private const val COLORS_CACHE = "colors_cache.json"
private const val COLORS_MAX_AGE = 7L * 24 * 60 * 60 * 1000

private fun colorCategory(name: String): String = when {
    name.contains("Modulex", true) -> "Modulex"
    name.contains("Glow", true) || name.contains("Rubber", true) -> "Special"
    name.contains("Glitter", true) -> "Glitter"
    name.contains("Speckle", true) -> "Speckle"
    name.contains("Chrome", true) -> "Chrome"
    name.contains("Pearl", true) -> "Pearl"
    name.contains("Satin", true) -> "Satin"
    name.contains("Metallic", true) -> "Metallic"
    name.contains("Milky", true) -> "Milky"
    name.startsWith("Trans", true) -> "Transparent"
    else -> "Solid"
}

private fun LegoColor.toItem(): ColorSystemItem? {
    if (id < 0 || id == 9999) return null
    val bl = externalIds?.brickLink
    val lego = externalIds?.lego
    return ColorSystemItem(
        rbId = id,
        name = name,
        rgb = rgb,
        blId = bl?.extIds?.firstOrNull() ?: -1,
        legoId = lego?.extIds?.firstOrNull() ?: -1,
        category = colorCategory(name),
        blName = bl?.extDescrs?.firstOrNull()?.firstOrNull().orEmpty(),
        legoName = lego?.extDescrs?.firstOrNull()?.firstOrNull().orEmpty()
    )
}

private fun readColorCache(context: Context): Pair<List<LegoColor>, Long>? = try {
    val file = File(context.filesDir, COLORS_CACHE)
    if (!file.exists()) null
    else Gson().fromJson<List<LegoColor>>(file.readText(), object : TypeToken<List<LegoColor>>() {}.type)?.let { it to file.lastModified() }
} catch (e: Exception) { null }

private fun writeColorCache(context: Context, colors: List<LegoColor>) {
    try { File(context.filesDir, COLORS_CACHE).writeText(Gson().toJson(colors)) } catch (e: Exception) { }
}

val ColorDatabase = listOf(
    ColorSystemItem(rbId = 0, name = "Black", rgb = "05131D", blId = 11, legoId = 26, category = "Solid"),
    ColorSystemItem(rbId = 1, name = "Blue", rgb = "0055BF", blId = 7, legoId = 23, category = "Solid"),
    ColorSystemItem(rbId = 2, name = "Green", rgb = "257A3E", blId = 6, legoId = 28, category = "Solid"),
    ColorSystemItem(rbId = 3, name = "Dark Turquoise", rgb = "00838F", blId = 39, legoId = 107, category = "Solid"),
    ColorSystemItem(rbId = 4, name = "Red", rgb = "C91A09", blId = 5, legoId = 21, category = "Solid"),
    ColorSystemItem(rbId = 5, name = "Dark Pink", rgb = "C870A0", blId = 47, legoId = 221, category = "Solid"),
    ColorSystemItem(rbId = 6, name = "Brown", rgb = "583927", blId = 8, legoId = 25, category = "Solid"),
    ColorSystemItem(rbId = 7, name = "Light Gray", rgb = "9BA19D", blId = 9, legoId = 2, category = "Solid"),
    ColorSystemItem(rbId = 8, name = "Dark Gray", rgb = "6D6E5C", blId = 10, legoId = 27, category = "Solid"),
    ColorSystemItem(rbId = 9, name = "Light Blue", rgb = "B4D2E3", blId = 62, legoId = 45, category = "Solid"),
    ColorSystemItem(rbId = 10, name = "Bright Green", rgb = "4B9F4A", blId = 36, legoId = 37, category = "Solid"),
    ColorSystemItem(rbId = 11, name = "Light Turquoise", rgb = "55A5AF", blId = 40, legoId = 116, category = "Solid"),
    ColorSystemItem(rbId = 12, name = "Salmon", rgb = "F2705E", blId = 25, legoId = 101, category = "Solid"),
    ColorSystemItem(rbId = 13, name = "Pink", rgb = "FC97AC", blId = 23, legoId = 9, category = "Solid"),
    ColorSystemItem(rbId = 14, name = "Yellow", rgb = "F2CD37", blId = 3, legoId = 24, category = "Solid"),
    ColorSystemItem(rbId = 15, name = "White", rgb = "FFFFFF", blId = 1, legoId = 1, category = "Solid"),
    ColorSystemItem(rbId = 17, name = "Light Green", rgb = "C2DAB8", blId = 38, legoId = 6, category = "Solid"),
    ColorSystemItem(rbId = 18, name = "Light Yellow", rgb = "FBE696", blId = 33, legoId = 3, category = "Solid"),
    ColorSystemItem(rbId = 19, name = "Tan", rgb = "E4CD9E", blId = 2, legoId = 5, category = "Solid"),
    ColorSystemItem(rbId = 20, name = "Light Violet", rgb = "C9CAE2", blId = 44, legoId = 39, category = "Solid"),
    ColorSystemItem(rbId = 21, name = "Glow In Dark Opaque", rgb = "E0FFB0", blId = 46, legoId = 50, category = "Special"),
    ColorSystemItem(rbId = 22, name = "Purple", rgb = "81007B", blId = 24, legoId = 104, category = "Solid"),
    ColorSystemItem(rbId = 23, name = "Dark Blue-Violet", rgb = "2032B0", blId = 109, legoId = 196, category = "Solid"),
    ColorSystemItem(rbId = 25, name = "Orange", rgb = "FE8A18", blId = 4, legoId = 106, category = "Solid"),
    ColorSystemItem(rbId = 26, name = "Magenta", rgb = "923978", blId = 71, legoId = 124, category = "Solid"),
    ColorSystemItem(rbId = 27, name = "Lime", rgb = "BBE90B", blId = 34, legoId = 119, category = "Solid"),
    ColorSystemItem(rbId = 28, name = "Dark Tan", rgb = "958A73", blId = 69, legoId = 138, category = "Solid"),
    ColorSystemItem(rbId = 29, name = "Bright Pink", rgb = "E4ADC8", blId = 104, legoId = 222, category = "Solid"),
    ColorSystemItem(rbId = 30, name = "Medium Lavender", rgb = "AC78BA", blId = 157, legoId = 324, category = "Solid"),
    ColorSystemItem(rbId = 31, name = "Lavender", rgb = "E1D5ED", blId = 154, legoId = 325, category = "Solid"),
    ColorSystemItem(rbId = 33, name = "Trans-Dark Blue", rgb = "0020A0", blId = 14, legoId = 43, category = "Transparent"),
    ColorSystemItem(rbId = 34, name = "Trans-Green", rgb = "237841", blId = 20, legoId = 48, category = "Transparent"),
    ColorSystemItem(rbId = 35, name = "Trans-Bright Green", rgb = "56E646", blId = 108, legoId = 311, category = "Transparent"),
    ColorSystemItem(rbId = 36, name = "Trans-Red", rgb = "C91A09", blId = 17, legoId = 41, category = "Transparent"),
    ColorSystemItem(rbId = 40, name = "Trans-Black", rgb = "635F52", blId = 13, legoId = 111, category = "Transparent"),
    ColorSystemItem(rbId = 41, name = "Trans-Light Blue", rgb = "AEE9EF", blId = 15, legoId = 42, category = "Transparent"),
    ColorSystemItem(rbId = 42, name = "Trans-Neon Green", rgb = "C0FF00", blId = 16, legoId = 49, category = "Transparent"),
    ColorSystemItem(rbId = 43, name = "Trans-Aqua", rgb = "C1DFF0", blId = 113, legoId = 229, category = "Transparent"),
    ColorSystemItem(rbId = 45, name = "Trans-Dark Pink", rgb = "DF6695", blId = 50, legoId = 113, category = "Transparent"),
    ColorSystemItem(rbId = 46, name = "Trans-Yellow", rgb = "F5CD2F", blId = 19, legoId = 44, category = "Transparent"),
    ColorSystemItem(rbId = 47, name = "Trans-Clear", rgb = "FCFCFC", blId = 12, legoId = 40, category = "Transparent"),
    ColorSystemItem(rbId = 52, name = "Trans-Purple", rgb = "A5A5CB", blId = 51, legoId = 126, category = "Transparent"),
    ColorSystemItem(rbId = 54, name = "Trans-Neon Yellow", rgb = "DAB000", blId = 121, legoId = 157, category = "Transparent"),
    ColorSystemItem(rbId = 57, name = "Trans-Neon Orange", rgb = "FF800D", blId = 18, legoId = 47, category = "Transparent"),
    ColorSystemItem(rbId = 60, name = "Chrome Antique Brass", rgb = "645A4C", blId = 57, legoId = -1, category = "Chrome"),
    ColorSystemItem(rbId = 61, name = "Chrome Blue", rgb = "6C96BF", blId = 52, legoId = -1, category = "Chrome"),
    ColorSystemItem(rbId = 62, name = "Chrome Green", rgb = "3CB371", blId = 64, legoId = -1, category = "Chrome"),
    ColorSystemItem(rbId = 63, name = "Chrome Pink", rgb = "AA4D8E", blId = 82, legoId = -1, category = "Chrome"),
    ColorSystemItem(rbId = 64, name = "Chrome Black", rgb = "1B2A34", blId = 122, legoId = -1, category = "Chrome"),
    ColorSystemItem(rbId = 68, name = "Very Light Orange", rgb = "F3CF9B", blId = 96, legoId = 36, category = "Solid"),
    ColorSystemItem(rbId = 69, name = "Light Purple", rgb = "CD6298", blId = 93, legoId = 198, category = "Solid"),
    ColorSystemItem(rbId = 70, name = "Reddish Brown", rgb = "582A12", blId = 88, legoId = 192, category = "Solid"),
    ColorSystemItem(rbId = 71, name = "Light Bluish Gray", rgb = "A0A5A9", blId = 86, legoId = 194, category = "Solid"),
    ColorSystemItem(rbId = 72, name = "Dark Bluish Gray", rgb = "6C6E68", blId = 85, legoId = 199, category = "Solid"),
    ColorSystemItem(rbId = 73, name = "Medium Blue", rgb = "5C9DD1", blId = 42, legoId = 102, category = "Solid"),
    ColorSystemItem(rbId = 74, name = "Medium Green", rgb = "73DCA1", blId = 37, legoId = 29, category = "Solid"),
    ColorSystemItem(rbId = 75, name = "Speckle Black-Copper", rgb = "AB6038", blId = 116, legoId = 306, category = "Speckle"),
    ColorSystemItem(rbId = 76, name = "Speckle DBGray-Silver", rgb = "898788", blId = 117, legoId = 304, category = "Speckle"),
    ColorSystemItem(rbId = 77, name = "Light Pink", rgb = "FECCCF", blId = 56, legoId = 223, category = "Solid"),
    ColorSystemItem(rbId = 78, name = "Light Nougat", rgb = "F6D7B3", blId = 90, legoId = 283, category = "Solid"),
    ColorSystemItem(rbId = 79, name = "Milky White", rgb = "FFFFFF", blId = 60, legoId = 20, category = "Milky"),
    ColorSystemItem(rbId = 80, name = "Metallic Silver", rgb = "A5A9B4", blId = 67, legoId = 336, category = "Metallic"),
    ColorSystemItem(rbId = 81, name = "Metallic Green", rgb = "899B5F", blId = 70, legoId = -1, category = "Metallic"),
    ColorSystemItem(rbId = 82, name = "Metallic Gold", rgb = "DBAC34", blId = 65, legoId = 335, category = "Metallic"),
    ColorSystemItem(rbId = 84, name = "Medium Nougat", rgb = "CC702A", blId = 150, legoId = 312, category = "Solid"),
    ColorSystemItem(rbId = 85, name = "Dark Purple", rgb = "3F3691", blId = 89, legoId = 268, category = "Solid"),
    ColorSystemItem(rbId = 86, name = "Light Brown", rgb = "7C503A", blId = 91, legoId = 217, category = "Solid"),
    ColorSystemItem(rbId = 89, name = "Blue-Violet", rgb = "4C61DB", blId = 97, legoId = 195, category = "Solid"),
    ColorSystemItem(rbId = 92, name = "Nougat", rgb = "D09168", blId = 28, legoId = 18, category = "Solid"),
    ColorSystemItem(rbId = 100, name = "Light Salmon", rgb = "FEBABD", blId = 26, legoId = 100, category = "Solid"),
    ColorSystemItem(rbId = 110, name = "Violet", rgb = "4354A3", blId = 43, legoId = 110, category = "Solid"),
    ColorSystemItem(rbId = 112, name = "Medium Violet", rgb = "6874CA", blId = 73, legoId = 112, category = "Solid"),
    ColorSystemItem(rbId = 114, name = "Glitter Trans-Dark Pink", rgb = "923978", blId = 100, legoId = -1, category = "Glitter"),
    ColorSystemItem(rbId = 115, name = "Medium Lime", rgb = "C7D23C", blId = 76, legoId = 115, category = "Solid"),
    ColorSystemItem(rbId = 117, name = "Glitter Trans-Clear", rgb = "FFFFFF", blId = 101, legoId = 117, category = "Glitter"),
    ColorSystemItem(rbId = 118, name = "Aqua", rgb = "B3D7D1", blId = 41, legoId = 118, category = "Solid"),
    ColorSystemItem(rbId = 120, name = "Light Lime", rgb = "D9E4A7", blId = 35, legoId = 120, category = "Solid"),
    ColorSystemItem(rbId = 125, name = "Light Orange", rgb = "F9BA61", blId = 32, legoId = 121, category = "Solid"),
    ColorSystemItem(rbId = 129, name = "Glitter Trans-Purple", rgb = "8C00FF", blId = 102, legoId = -1, category = "Glitter"),
    ColorSystemItem(rbId = 132, name = "Speckle Black-Silver", rgb = "898788", blId = 111, legoId = 304, category = "Speckle"),
    ColorSystemItem(rbId = 133, name = "Speckle Black-Gold", rgb = "DBAC34", blId = 151, legoId = -1, category = "Speckle"),
    ColorSystemItem(rbId = 134, name = "Copper", rgb = "964A27", blId = 84, legoId = 139, category = "Solid"),
    ColorSystemItem(rbId = 135, name = "Pearl Light Gray", rgb = "9CA3A8", blId = 66, legoId = 296, category = "Pearl"),
    ColorSystemItem(rbId = 137, name = "Pearl Sand Blue", rgb = "5677BA", blId = 78, legoId = 145, category = "Pearl"),
    ColorSystemItem(rbId = 142, name = "Pearl Light Gold", rgb = "DCBE61", blId = 61, legoId = 127, category = "Pearl"),
    ColorSystemItem(rbId = 143, name = "Trans-Medium Blue", rgb = "559AB7", blId = 74, legoId = 143, category = "Transparent"),
    ColorSystemItem(rbId = 148, name = "Pearl Dark Gray", rgb = "575857", blId = 77, legoId = 148, category = "Pearl"),
    ColorSystemItem(rbId = 150, name = "Pearl Very Light Gray", rgb = "BBBDBC", blId = 119, legoId = 150, category = "Pearl"),
    ColorSystemItem(rbId = 151, name = "Very Light Bluish Gray", rgb = "E6E3E0", blId = 99, legoId = 208, category = "Solid"),
    ColorSystemItem(rbId = 158, name = "Yellowish Green", rgb = "DFEEA5", blId = 158, legoId = 326, category = "Solid"),
    ColorSystemItem(rbId = 178, name = "Flat Dark Gold", rgb = "B4883E", blId = 81, legoId = 147, category = "Solid"),
    ColorSystemItem(rbId = 179, name = "Flat Silver", rgb = "898788", blId = 95, legoId = 315, category = "Solid"),
    ColorSystemItem(rbId = 182, name = "Trans-Orange", rgb = "F08F1C", blId = 98, legoId = 182, category = "Transparent"),
    ColorSystemItem(rbId = 183, name = "Pearl White", rgb = "F2F3F2", blId = 83, legoId = 183, category = "Pearl"),
    ColorSystemItem(rbId = 191, name = "Bright Light Orange", rgb = "F8BB3D", blId = 110, legoId = 191, category = "Solid"),
    ColorSystemItem(rbId = 212, name = "Bright Light Blue", rgb = "86C1E1", blId = 105, legoId = 212, category = "Solid"),
    ColorSystemItem(rbId = 216, name = "Rust", rgb = "B31004", blId = 27, legoId = -1, category = "Solid"),
    ColorSystemItem(rbId = 226, name = "Bright Light Yellow", rgb = "FFF03A", blId = 103, legoId = 226, category = "Solid"),
    ColorSystemItem(rbId = 230, name = "Trans-Pink", rgb = "FC97AC", blId = 107, legoId = 230, category = "Transparent"),
    ColorSystemItem(rbId = 232, name = "Sky Blue", rgb = "56BED6", blId = 87, legoId = 232, category = "Solid"),
    ColorSystemItem(rbId = 236, name = "Trans-Light Purple", rgb = "96709F", blId = 114, legoId = 284, category = "Transparent"),
    ColorSystemItem(rbId = 272, name = "Dark Blue", rgb = "0D325B", blId = 63, legoId = 140, category = "Solid"),
    ColorSystemItem(rbId = 288, name = "Dark Green", rgb = "184632", blId = 80, legoId = 141, category = "Solid"),
    ColorSystemItem(rbId = 294, name = "Glow In Dark Trans", rgb = "BDC6AD", blId = 118, legoId = 294, category = "Special"),
    ColorSystemItem(rbId = 297, name = "Pearl Gold", rgb = "CC9C2B", blId = 115, legoId = 297, category = "Pearl"),
    ColorSystemItem(rbId = 308, name = "Dark Brown", rgb = "352100", blId = 120, legoId = 308, category = "Solid"),
    ColorSystemItem(rbId = 313, name = "Maersk Blue", rgb = "54A9C8", blId = 72, legoId = 11, category = "Solid"),
    ColorSystemItem(rbId = 320, name = "Dark Red", rgb = "720E0F", blId = 59, legoId = 154, category = "Solid"),
    ColorSystemItem(rbId = 321, name = "Dark Azure", rgb = "1498D7", blId = 153, legoId = 321, category = "Solid"),
    ColorSystemItem(rbId = 322, name = "Medium Azure", rgb = "3EC2DD", blId = 156, legoId = 322, category = "Solid"),
    ColorSystemItem(rbId = 323, name = "Light Aqua", rgb = "BDDCD8", blId = 152, legoId = 323, category = "Solid"),
    ColorSystemItem(rbId = 326, name = "Olive Green", rgb = "9B9A5A", blId = 155, legoId = 330, category = "Solid"),
    ColorSystemItem(rbId = 334, name = "Chrome Gold", rgb = "BBA53D", blId = 21, legoId = 310, category = "Chrome"),
    ColorSystemItem(rbId = 335, name = "Sand Red", rgb = "D67572", blId = 58, legoId = 153, category = "Solid"),
    ColorSystemItem(rbId = 351, name = "Medium Dark Pink", rgb = "F785B1", blId = 94, legoId = 22, category = "Solid"),
    ColorSystemItem(rbId = 366, name = "Earth Orange", rgb = "FA9C1C", blId = 29, legoId = 12, category = "Solid"),
    ColorSystemItem(rbId = 373, name = "Sand Purple", rgb = "845E84", blId = 54, legoId = 136, category = "Solid"),
    ColorSystemItem(rbId = 378, name = "Sand Green", rgb = "A0BCAC", blId = 48, legoId = 151, category = "Solid"),
    ColorSystemItem(rbId = 379, name = "Sand Blue", rgb = "597184", blId = 55, legoId = 135, category = "Solid"),
    ColorSystemItem(rbId = 383, name = "Chrome Silver", rgb = "E0E0E0", blId = 22, legoId = 309, category = "Chrome"),
    ColorSystemItem(rbId = 450, name = "Fabuland Brown", rgb = "B67B50", blId = 106, legoId = 4, category = "Solid"),
    ColorSystemItem(rbId = 462, name = "Medium Orange", rgb = "FFA70B", blId = 31, legoId = 105, category = "Solid"),
    ColorSystemItem(rbId = 484, name = "Dark Orange", rgb = "A95500", blId = 68, legoId = 38, category = "Solid"),
    ColorSystemItem(rbId = 503, name = "Very Light Gray", rgb = "E6E3DA", blId = 49, legoId = 103, category = "Solid"),
    ColorSystemItem(rbId = 1000, name = "Glow In Dark White", rgb = "F2F3F2", blId = 159, legoId = 329, category = "Special"),
    ColorSystemItem(rbId = 1001, name = "Lilac", rgb = "7862CE", blId = 245, legoId = 219, category = "Solid"),
    ColorSystemItem(rbId = 1002, name = "Glitter Trans-Neon Green", rgb = "C0F500", blId = 163, legoId = -1, category = "Glitter"),
    ColorSystemItem(rbId = 1003, name = "Glitter Trans-Light Blue", rgb = "68BCC5", blId = 162, legoId = -1, category = "Glitter"),
    ColorSystemItem(rbId = 1004, name = "Trans-Light Orange", rgb = "F0A423", blId = 164, legoId = 231, category = "Transparent"),
    ColorSystemItem(rbId = 1007, name = "Clikits Lavender", rgb = "EEADF7", blId = 227, legoId = 218, category = "Solid"),
    ColorSystemItem(rbId = 1012, name = "Fabuland Orange", rgb = "D6923D", blId = 160, legoId = 19, category = "Solid"),
    ColorSystemItem(rbId = 1013, name = "Modulex White", rgb = "F4F4F4", blId = 123, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1015, name = "Modulex Light Gray", rgb = "9C9C9C", blId = 125, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1018, name = "Modulex Black", rgb = "111111", blId = 128, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1021, name = "Modulex Brown", rgb = "5C4033", blId = 132, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1023, name = "Modulex Red", rgb = "B40000", blId = 129, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1024, name = "Modulex Pink Red", rgb = "E881B8", blId = 130, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1025, name = "Modulex Orange", rgb = "F47B20", blId = 135, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1026, name = "Modulex Light Orange", rgb = "F7AD63", blId = 136, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1027, name = "Modulex Light Yellow", rgb = "FFE371", blId = 137, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1032, name = "Modulex Aqua Green", rgb = "00C4B4", blId = 142, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1033, name = "Modulex Teal Blue", rgb = "0057A6", blId = 146, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1037, name = "Modulex Violet", rgb = "9A4CB6", blId = 147, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1039, name = "Modulex Clear", rgb = "FCFCFC", blId = 149, legoId = -1, category = "Modulex"),
    ColorSystemItem(rbId = 1050, name = "Coral", rgb = "FF698F", blId = 220, legoId = 353, category = "Solid"),
    ColorSystemItem(rbId = 1052, name = "Glitter Trans-Orange", rgb = "F08F1C", blId = 222, legoId = -1, category = "Glitter"),
    ColorSystemItem(rbId = 1053, name = "Satin Trans-Light Blue", rgb = "AEEFEC", blId = 223, legoId = 362, category = "Satin"),
    ColorSystemItem(rbId = 1054, name = "Satin Trans-Dark Pink", rgb = "DF6695", blId = 224, legoId = 364, category = "Satin"),
    ColorSystemItem(rbId = 1055, name = "Satin Trans-Clear", rgb = "FCFCFC", blId = 228, legoId = 360, category = "Satin"),
    ColorSystemItem(rbId = 1056, name = "Satin Trans-Black", rgb = "635F52", blId = 229, legoId = 363, category = "Satin"),
    ColorSystemItem(rbId = 1057, name = "Trans-Light Bright Green", rgb = "B5D96C", blId = 226, legoId = 227, category = "Transparent"),
    ColorSystemItem(rbId = 1058, name = "Trans-Light Green", rgb = "7DB538", blId = 221, legoId = 285, category = "Transparent"),
    ColorSystemItem(rbId = 1059, name = "Satin Trans-Purple", rgb = "A5A5CB", blId = 230, legoId = 365, category = "Satin"),
    ColorSystemItem(rbId = 1060, name = "Satin Trans-Bright Green", rgb = "237841", blId = 233, legoId = 367, category = "Satin"),
    ColorSystemItem(rbId = 1061, name = "Satin Trans-Dark Blue", rgb = "0020A0", blId = 232, legoId = 366, category = "Satin"),
    ColorSystemItem(rbId = 1062, name = "Neon Yellow", rgb = "EDFF21", blId = 236, legoId = 368, category = "Solid"),
    ColorSystemItem(rbId = 1063, name = "Reddish Copper", rgb = "AA541E", blId = 249, legoId = 346, category = "Solid"),
    ColorSystemItem(rbId = 1065, name = "Reddish Gold", rgb = "AC8247", blId = 235, legoId = 189, category = "Solid"),
    ColorSystemItem(rbId = 1066, name = "Dark Yellow", rgb = "E5B635", blId = 161, legoId = 180, category = "Solid"),
    ColorSystemItem(rbId = 1067, name = "Dark Nougat", rgb = "A95500", blId = 225, legoId = 128, category = "Solid"),
    ColorSystemItem(rbId = 1069, name = "Pearl Red", rgb = "D60026", blId = 252, legoId = 184, category = "Pearl"),
    ColorSystemItem(rbId = 1070, name = "Pearl Blue", rgb = "0059A3", blId = 254, legoId = 185, category = "Pearl"),
    ColorSystemItem(rbId = 1071, name = "Pearl Green", rgb = "008E3C", blId = 253, legoId = 186, category = "Pearl"),
    ColorSystemItem(rbId = 1072, name = "Pearl Brown", rgb = "57392C", blId = 255, legoId = 187, category = "Pearl"),
    ColorSystemItem(rbId = 1073, name = "Pearl Black", rgb = "1A2831", blId = 244, legoId = 149, category = "Pearl"),
    ColorSystemItem(rbId = 1077, name = "Fabuland Lime", rgb = "78FC78", blId = 248, legoId = 14, category = "Solid"),
    ColorSystemItem(rbId = 1084, name = "Bionicle Gold", rgb = "B3873D", blId = 238, legoId = -1, category = "Solid"),
    ColorSystemItem(rbId = 1085, name = "Bionicle Silver", rgb = "737271", blId = 239, legoId = -1, category = "Solid"),
    ColorSystemItem(rbId = 1088, name = "Medium Brown", rgb = "755945", blId = 240, legoId = 370, category = "Solid"),
    ColorSystemItem(rbId = 1089, name = "Medium Tan", rgb = "CCA372", blId = 241, legoId = 371, category = "Solid"),
    ColorSystemItem(rbId = 1092, name = "Metallic Copper", rgb = "764D3B", blId = 250, legoId = -1, category = "Metallic"),
    ColorSystemItem(rbId = 1094, name = "Trans-Medium Purple", rgb = "956F9E", blId = 234, legoId = 236, category = "Transparent"),
    ColorSystemItem(rbId = 1095, name = "Trans-Black (2023)", rgb = "5E5E5C", blId = 251, legoId = 375, category = "Transparent"),
    ColorSystemItem(rbId = 1136, name = "Reddish Orange", rgb = "FF5500", blId = 167, legoId = 402, category = "Solid"),
    ColorSystemItem(rbId = 1137, name = "Sienna", rgb = "915C3C", blId = 169, legoId = 422, category = "Solid"),
    ColorSystemItem(rbId = 1138, name = "Umber", rgb = "543F33", blId = 168, legoId = 423, category = "Solid"),
    ColorSystemItem(rbId = 1139, name = "Satin Trans-Yellow", rgb = "F5CD2F", blId = 170, legoId = 376, category = "Satin")
)

@Composable
fun ColorsToolScreen(viewModel: RebrickableViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var online by remember { mutableStateOf<List<ColorSystemItem>?>(null) }
    LaunchedEffect(Unit) {
        val cached = withContext(Dispatchers.IO) { readColorCache(context) }
        if (cached != null) online = cached.first.mapNotNull { it.toItem() }
        if (cached == null || System.currentTimeMillis() - cached.second > COLORS_MAX_AGE) {
            val fresh = viewModel.loadColorTable()
            if (!fresh.isNullOrEmpty()) {
                withContext(Dispatchers.IO) { writeColorCache(context, fresh) }
                online = fresh.mapNotNull { it.toItem() }
            }
        }
    }
    val database = online ?: ColorDatabase
    var query by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(SortMode.SHADE_ASC) }
    var showSort by remember { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf("All") }
    val categories = listOf("All", "Solid", "Transparent", "Chrome", "Pearl", "Satin", "Metallic", "Milky", "Glitter", "Speckle", "Modulex", "Special")

    val shown = remember(query, sortMode, category, database) {
        val q = query.trim()
        database.filter {
            (category == "All" || it.category == category) &&
                (q.isEmpty() ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.blName.contains(q, ignoreCase = true) ||
                    it.legoName.contains(q, ignoreCase = true) ||
                    it.rbId.toString() == q || it.blId.toString() == q || it.legoId.toString() == q)
        }.let { list ->
            when (sortMode) {
                SortMode.ID_ASC -> list.sortedBy { it.rbId }
                SortMode.ID_DESC -> list.sortedByDescending { it.rbId }
                SortMode.NAME_ASC -> list.sortedBy { it.name }
                SortMode.NAME_DESC -> list.sortedByDescending { it.name }
                SortMode.SHADE_ASC -> list.sortedWith(compareBy({ getHSV(it.rgb)[0] }, { getHSV(it.rgb)[2] }))
                SortMode.SHADE_DESC -> list.sortedWith(compareByDescending<ColorSystemItem> { getHSV(it.rgb)[0] }.thenByDescending { getHSV(it.rgb)[2] })
            }
        }
    }

    ToolPage(stringResource(R.string.tools_colors), onBack, actions = {
        Box {
            RoundIconButton(LiftIcons.Sort, stringResource(R.string.colors_sort), onClick = { showSort = true })
            DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }, shape = RoundedCornerShape(20.dp), containerColor = LiftTheme.colors.card) {
                listOf(
                    SortMode.SHADE_ASC to R.string.colors_sort_shade_asc,
                    SortMode.SHADE_DESC to R.string.colors_sort_shade_desc,
                    SortMode.ID_ASC to R.string.colors_sort_id_asc,
                    SortMode.ID_DESC to R.string.colors_sort_id_desc,
                    SortMode.NAME_ASC to R.string.colors_sort_name_asc,
                    SortMode.NAME_DESC to R.string.colors_sort_name_desc
                ).forEach { (mode, label) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label), style = LiftTheme.type.body, color = LiftTheme.colors.text) },
                        trailingIcon = { if (mode == sortMode) Icon(LiftIcons.Check, null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp)) },
                        onClick = { sortMode = mode; showSort = false }
                    )
                }
            }
        }
    }) {
        LiftSearchField(query, { query = it }, stringResource(R.string.colors_search_hint), Modifier.padding(horizontal = 20.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat -> LiftChip(cat, category == cat, { category = cat }) }
        }
        if (online == null) {
            Text(stringResource(R.string.colors_offline), style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current)
        ) {
            items(shown) { color ->
                ColorRow(color)
                Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(LiftTheme.colors.rim))
            }
        }
    }
}

@Composable
private fun ColorRow(color: ColorSystemItem) {
    val c = LiftTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        val fill = try { Color(android.graphics.Color.parseColor("#${color.rgb}")) } catch (_: Exception) { Color.Gray }
        Box(Modifier.size(44.dp).clip(CircleShape).background(fill).border(1.dp, c.text.copy(alpha = 0.15f), CircleShape))
        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(color.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
            if (color.blName.isNotEmpty() && color.blName != color.name) Text(stringResource(R.string.colors_bl_name, color.blName), style = LiftTheme.type.caption, color = c.muted)
            if (color.legoName.isNotEmpty() && color.legoName != color.name) Text(stringResource(R.string.colors_lego_name, color.legoName), style = LiftTheme.type.caption, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IdTag("RB", color.rbId)
                IdTag("BL", color.blId)
                IdTag("LEGO", color.legoId)
            }
        }
    }
}

@Composable
private fun IdTag(label: String, id: Int) {
    val c = LiftTheme.colors
    Row(
        Modifier.clip(LiftShapes.pill).background(c.card2).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = LiftTheme.type.caption, color = c.muted)
        if (id != -1) Text(id.toString(), style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = LiftTheme.accentInk)
        else Icon(LiftIcons.X, contentDescription = stringResource(R.string.colors_missing), tint = c.error, modifier = Modifier.size(12.dp))
    }
}

private fun getHSV(hex: String): FloatArray {
    val hsv = FloatArray(3)
    try {
        android.graphics.Color.colorToHSV(android.graphics.Color.parseColor("#$hex"), hsv)
    } catch (_: Exception) { }
    return hsv
}

private enum class SortMode {
    ID_ASC, ID_DESC, NAME_ASC, NAME_DESC, SHADE_ASC, SHADE_DESC
}
