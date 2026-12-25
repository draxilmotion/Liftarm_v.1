package com.draxilmotion.liftarm.ui.tools

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject

data class MechCategory(val id: String, val titles: Map<String, String>)

data class MechText(val texts: Map<String, String>) {
    fun isBlank(): Boolean = texts.values.all { it.isBlank() }
    fun pick(lang: String): String = texts[lang] ?: texts["en"].orEmpty()
}

data class Mechanism(
    val id: String,
    val categoryId: String,
    val titles: Map<String, String>,
    val hasModel: Boolean,
    val what: MechText,
    val how: MechText,
    val whereUsed: MechText
)

data class MechanismsIndex(val categories: List<MechCategory>, val mechanisms: List<Mechanism>)

data class PartRow(val name: String, val colorName: String, val ldrawColorId: Int, val qty: Int, val ldrawId: String)

const val MECHANISM_NOTE_PREFIX = "liftarm://mechanism/"

fun mechanismNote(id: String): String = MECHANISM_NOTE_PREFIX + id

private val MECH_LANGUAGES = listOf("en", "ru", "fr", "de", "es", "nl", "pt", "ja", "zh")

private fun languagesOf(o: JSONObject?): Map<String, String> =
    if (o == null) emptyMap() else MECH_LANGUAGES.mapNotNull { lang -> o.optString(lang, "").takeIf { it.isNotBlank() }?.let { lang to it } }.toMap()

@androidx.compose.runtime.Composable
fun mechanismLanguage(): String = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language

fun Mechanism.title(lang: String): String = titles[lang] ?: titles["en"] ?: id

fun MechCategory.title(lang: String): String = titles[lang] ?: titles["en"] ?: id

fun mechanismIdOf(note: String): String? = note.trim().takeIf { it.startsWith(MECHANISM_NOTE_PREFIX) }?.removePrefix(MECHANISM_NOTE_PREFIX)?.takeIf { it.isNotBlank() && !it.contains(' ') && !it.contains('\n') }

object MechanismRepository {
    private const val TAG = "MechanismRepository"

    @Volatile private var cachedIndex: MechanismsIndex? = null

    fun index(context: Context): MechanismsIndex? = cachedIndex ?: loadIndex(context)?.also { cachedIndex = it }

    fun loadIndex(context: Context): MechanismsIndex? {
        return try {
            val text = context.assets.open("mechanisms/mechanisms.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(text)
            val categoryArray = root.getJSONArray("categories")
            val categories = ArrayList<MechCategory>()
            for (i in 0 until categoryArray.length()) {
                val o = categoryArray.getJSONObject(i)
                categories.add(MechCategory(o.getString("id"), languagesOf(o)))
            }
            val mechanismArray = root.getJSONArray("mechanisms")
            val mechanisms = ArrayList<Mechanism>()
            for (i in 0 until mechanismArray.length()) {
                val o = mechanismArray.getJSONObject(i)
                mechanisms.add(
                    Mechanism(
                        id = o.getString("id"),
                        categoryId = o.getString("category"),
                        titles = languagesOf(o),
                        hasModel = o.optBoolean("model", false),
                        what = textOf(o.optJSONObject("what")),
                        how = textOf(o.optJSONObject("how")),
                        whereUsed = textOf(o.optJSONObject("where"))
                    )
                )
            }
            MechanismsIndex(categories, mechanisms)
        } catch (e: Exception) {
            Log.e(TAG, "Could not read mechanisms.json", e)
            null
        }
    }

    private fun textOf(o: JSONObject?): MechText = MechText(languagesOf(o))

    fun loadModel(context: Context, id: String): GlbModel? {
        return try {
            val bytes = context.assets.open("mechanisms/models/$id.glb").use { it.readBytes() }
            GlbParser.parse(bytes)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open the model $id", e)
            null
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Not enough memory for the model $id", e)
            null
        }
    }

    fun loadParts(context: Context, id: String): List<PartRow> {
        return try {
            val text = context.assets.open("mechanisms/parts/$id.csv").bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseParts(text)
        } catch (e: Exception) {
            Log.e(TAG, "Could not open the parts list $id", e)
            emptyList()
        }
    }

    fun loadPartImage(context: Context, part: PartRow): ImageBitmap? {
        val base = part.ldrawId.lowercase().removeSuffix(".dat") + "_" + part.ldrawColorId
        for (extension in listOf("webp", "png")) {
            try {
                val bitmap = context.assets.open("mechanisms/parts/images/$base.$extension").use { BitmapFactory.decodeStream(it) }
                if (bitmap != null) return bitmap.asImageBitmap()
            } catch (e: Exception) {
            }
        }
        return null
    }

    fun parseParts(text: String): List<PartRow> {
        val lines = text.replace("\r", "").split("\n")
        if (lines.isEmpty()) return emptyList()
        val header = splitCsvLine(lines[0]).map { it.trim().lowercase() }
        val nameIdx = header.indexOf("partname")
        val colorIdIdx = header.indexOf("ldrawcolorid")
        val colorNameIdx = header.indexOf("colorname")
        val qtyIdx = header.indexOf("qty")
        val ldrawIdx = header.indexOf("ldrawid")
        if (nameIdx < 0 || qtyIdx < 0) return emptyList()
        val rows = ArrayList<PartRow>()
        for (line in lines.drop(1)) {
            if (line.isBlank()) continue
            val cells = splitCsvLine(line)
            val name = cells.getOrNull(nameIdx)?.trim()?.replace(Regex("\\s+"), " ") ?: continue
            if (name.isEmpty()) continue
            val qty = cells.getOrNull(qtyIdx)?.trim()?.toIntOrNull() ?: continue
            val colorId = if (colorIdIdx >= 0) cells.getOrNull(colorIdIdx)?.trim()?.toIntOrNull() ?: -1 else -1
            val colorName = if (colorNameIdx >= 0) cells.getOrNull(colorNameIdx)?.trim() ?: "" else ""
            val ldrawId = if (ldrawIdx >= 0) cells.getOrNull(ldrawIdx)?.trim() ?: "" else ""
            rows.add(PartRow(name, colorName, colorId, qty, ldrawId))
        }
        return rows
    }

    private fun splitCsvLine(line: String): List<String> {
        val cells = ArrayList<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(c)
                }
            } else if (c == '"') {
                inQuotes = true
            } else if (c == ',') {
                cells.add(current.toString())
                current.setLength(0)
            } else {
                current.append(c)
            }
            i++
        }
        cells.add(current.toString())
        return cells
    }

    fun ldrawColor(id: Int): Color = when (id) {
        0 -> Color(0xFF05131D)
        1 -> Color(0xFF0055BF)
        2 -> Color(0xFF237841)
        4 -> Color(0xFFC91A09)
        10 -> Color(0xFF4B9F4A)
        14 -> Color(0xFFF2CD37)
        15 -> Color(0xFFFFFFFF)
        19 -> Color(0xFFE4CD9E)
        25 -> Color(0xFFFE8A18)
        70 -> Color(0xFF582A12)
        71 -> Color(0xFFA0A5A9)
        72 -> Color(0xFF6C6E68)
        272 -> Color(0xFF0A3463)
        288 -> Color(0xFF184632)
        320 -> Color(0xFF720E0F)
        321 -> Color(0xFF078BC9)
        322 -> Color(0xFF36AEBF)
        else -> Color(0xFF9E9E9E)
    }
}
