package com.draxilmotion.liftarm.util

import android.util.Xml
import org.json.JSONArray
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

enum class IdSystem { REBRICKABLE, BRICKLINK, LDRAW, LEGO_ELEMENT }

sealed class ImportedItem {
    data class Set(val setNum: String, val quantity: Int = 1) : ImportedItem()
    data class Part(
        val partNum: String,
        val colorId: String,
        val quantity: Int,
        val system: IdSystem
    ) : ImportedItem()
}

data class ParsedCollection(val format: String, val items: List<ImportedItem>)

object CollectionParser {
    private const val STUDIO_PASSWORD = "soho0909"
    private const val MAX_COUNT = 1_000_000L
    private const val MAX_UNZIPPED = 64 * 1024 * 1024

    fun parse(bytes: ByteArray): ParsedCollection? {
        if (bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() && bytes[2].toInt() == 3 && bytes[3].toInt() == 4) {
            return parseStudio(bytes)
        }
        var text = String(bytes, Charsets.UTF_8)
        if (text.startsWith("\uFEFF")) text = text.substring(1)
        return parseText(text)
    }

    fun parseText(raw: String): ParsedCollection? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        return when {
            text.startsWith("[") -> parsePabJson(text)
            text.contains("<BrickStoreXML", ignoreCase = true) -> parseXml(text, "BrickStore", bsx = true)
            text.contains("<INVENTORY", ignoreCase = true) -> parseXml(text, "BrickLink", bsx = false)
            text.contains(",") || text.contains(";") -> parseCsv(text)
            else -> null
        }?.takeIf { it.items.isNotEmpty() }
    }

    private fun splitCsvLine(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                ch == sep && !quoted -> { out.add(sb.toString().trim()); sb.clear() }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString().trim())
        return out
    }

    private fun parseCsv(text: String): ParsedCollection? {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return null
        val sep = if (lines[0].count { it == ';' } > lines[0].count { it == ',' }) ';' else ','
        val header = splitCsvLine(lines[0], sep).map { it.lowercase().replace(" ", "").replace("_", "") }
        fun col(vararg names: String) = header.indexOfFirst { it in names }
        val rows = lines.drop(1).map { splitCsvLine(it, sep) }
        val qtyIdx = col("quantity", "qty", "minqty")
        fun qty(row: List<String>) = row.getOrNull(qtyIdx)?.toIntOrNull()?.coerceAtLeast(1) ?: 1

        val setIdx = col("setnumber", "setnum", "set")
        if (setIdx >= 0) {
            return ParsedCollection("Rebrickable", rows.mapNotNull { r ->
                r.getOrNull(setIdx)?.takeIf { it.isNotBlank() }?.let { ImportedItem.Set(normalizeSetNum(it), qty(r)) }
            })
        }
        val elementIdx = col("elementid", "element")
        if (elementIdx >= 0) {
            return ParsedCollection("LEGO Pick a Brick", rows.mapNotNull { r ->
                r.getOrNull(elementIdx)?.takeIf { it.isNotBlank() }?.let { ImportedItem.Part(it, "", qty(r), IdSystem.LEGO_ELEMENT) }
            })
        }
        val typeIdx = col("type", "itemtype")
        val itemIdx = col("itemid", "part", "partnum", "partnumber")
        val colorIdx = col("colorid", "color", "colour")
        if (itemIdx < 0) return null
        val format = if (typeIdx >= 0) "Liftarm" else "Rebrickable"
        return ParsedCollection(format, rows.mapNotNull { r ->
            val id = r.getOrNull(itemIdx)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            when (r.getOrNull(typeIdx)?.uppercase()) {
                "S" -> ImportedItem.Set(normalizeSetNum(id), qty(r))
                "M" -> null
                else -> ImportedItem.Part(id, r.getOrNull(colorIdx).orEmpty().ifBlank { "0" }, qty(r), IdSystem.REBRICKABLE)
            }
        })
    }

    private fun parsePabJson(text: String): ParsedCollection? = try {
        val arr = JSONArray(text)
        val items = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val element = o.optString("elementId").ifBlank { o.optString("element_id") }.ifBlank { o.optString("itemNumber") }
            if (element.isBlank()) null
            else ImportedItem.Part(element, "", o.optInt("quantity", 1).coerceAtLeast(1), IdSystem.LEGO_ELEMENT)
        }
        ParsedCollection("LEGO Pick a Brick", items)
    } catch (e: Exception) {
        null
    }

    private fun parseXml(text: String, format: String, bsx: Boolean): ParsedCollection? = try {
        val parser = Xml.newPullParser()
        parser.setInput(text.reader())
        val items = mutableListOf<ImportedItem>()
        var id: String? = null
        var color = "0"
        var qty = 1
        var type = "P"
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val name = parser.name?.uppercase()
            if (event == XmlPullParser.START_TAG) {
                when (name) {
                    "ITEM" -> { id = null; color = "0"; qty = 1; type = "P" }
                    "ITEMID" -> id = parser.nextText().trim()
                    "COLOR", "COLORID" -> color = parser.nextText().trim().ifBlank { "0" }
                    "QTY", "MINQTY" -> qty = parser.nextText().trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
                    "ITEMTYPE", "ITEMTYPEID" -> type = parser.nextText().trim().uppercase()
                }
            } else if (event == XmlPullParser.END_TAG && name == "ITEM") {
                val itemId = id
                if (!itemId.isNullOrBlank()) when (type) {
                    "S" -> items.add(ImportedItem.Set(normalizeSetNum(itemId), qty))
                    "P" -> items.add(ImportedItem.Part(itemId, color, qty, IdSystem.BRICKLINK))
                }
            }
            event = parser.next()
        }
        ParsedCollection(if (bsx) "BrickStore" else format, items)
    } catch (e: Exception) {
        null
    }

    private fun normalizeSetNum(raw: String): String = if (raw.contains("-")) raw else "$raw-1"

    private fun parseStudio(bytes: ByteArray): ParsedCollection? {
        val files = try { readZip(bytes) } catch (e: Exception) { return null } catch (e: OutOfMemoryError) { return null }
        val ldr = files["model.ldr"] ?: files.entries.firstOrNull { it.key.endsWith(".ldr") }?.value ?: return null
        val counts = countLdrawParts(String(ldr, Charsets.UTF_8).removePrefix("\uFEFF"))
        if (counts.isEmpty()) return null
        return ParsedCollection("BrickLink Studio", counts.map { (key, n) ->
            ImportedItem.Part(key.first, key.second, n, IdSystem.LDRAW)
        })
    }

    private fun countLdrawParts(text: String): Map<Pair<String, String>, Int> {
        val models = linkedMapOf<String, MutableList<String>>()
        var current: MutableList<String>? = null
        text.lineSequence().forEach { line ->
            val t = line.trim()
            if (t.startsWith("0 FILE ", ignoreCase = true)) {
                current = mutableListOf<String>().also { models[t.substring(7).trim().lowercase()] = it }
            } else if (t.startsWith("1 ")) {
                (current ?: mutableListOf<String>().also { current = it; models["main"] = it }).add(t)
            }
        }
        val memo = mutableMapOf<Pair<String, String>, Map<Pair<String, String>, Long>>()
        fun countsOf(model: String, parentColor: String, depth: Int): Map<Pair<String, String>, Long> {
            if (depth > 20) return emptyMap()
            memo[model to parentColor]?.let { return it }
            val acc = mutableMapOf<Pair<String, String>, Long>()
            models[model]?.forEach { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 15) return@forEach
                val color = parts[1].let { if (it == "16") parentColor else it }
                val file = parts.drop(14).joinToString(" ").lowercase()
                if (models.containsKey(file)) {
                    countsOf(file, color, depth + 1).forEach { (k, n) -> acc[k] = ((acc[k] ?: 0L) + n).coerceAtMost(MAX_COUNT) }
                } else if (file.endsWith(".dat")) {
                    val key = file.removeSuffix(".dat").substringAfterLast('\\').substringAfterLast('/') to color
                    acc[key] = ((acc[key] ?: 0L) + 1).coerceAtMost(MAX_COUNT)
                }
            }
            memo[model to parentColor] = acc
            return acc
        }
        val result = mutableMapOf<Pair<String, String>, Int>()
        models.keys.firstOrNull()?.let { root -> countsOf(root, "0", 0).forEach { (k, n) -> result[k] = n.toInt() } }
        return result
    }

    private fun readZip(bytes: ByteArray): Map<String, ByteArray> {
        fun u16(o: Int) = (bytes[o].toInt() and 0xFF) or ((bytes[o + 1].toInt() and 0xFF) shl 8)
        fun u32(o: Int) = u16(o).toLong() or (u16(o + 2).toLong() shl 16)
        var eocd = bytes.size - 22
        while (eocd >= 0 && u32(eocd) != 0x06054b50L) eocd--
        require(eocd >= 0)
        val count = u16(eocd + 10)
        var p = u32(eocd + 16).toInt()
        val out = mutableMapOf<String, ByteArray>()
        repeat(count) {
            require(u32(p) == 0x02014b50L)
            val flags = u16(p + 8)
            val method = u16(p + 10)
            val compSize = u32(p + 20).toInt()
            val nameLen = u16(p + 28)
            val extraLen = u16(p + 30)
            val commentLen = u16(p + 32)
            val local = u32(p + 42).toInt()
            val name = String(bytes, p + 46, nameLen, Charsets.UTF_8)
            p += 46 + nameLen + extraLen + commentLen
            if (!name.endsWith(".ldr")) return@repeat
            val dataStart = local + 30 + u16(local + 26) + u16(local + 28)
            require(compSize >= 0 && dataStart >= 0 && dataStart + compSize <= bytes.size)
            var data = bytes.copyOfRange(dataStart, dataStart + compSize)
            if (flags and 1 != 0) data = zipCryptoDecrypt(data)
            out[name.lowercase()] = when (method) {
                0 -> data
                8 -> inflate(data)
                else -> return@repeat
            }
        }
        return out
    }

    private val crcTable = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
        c
    }

    private fun zipCryptoDecrypt(data: ByteArray): ByteArray {
        var k0 = 305419896
        var k1 = 591751049
        var k2 = 878082192
        fun crc32(c: Int, b: Int) = crcTable[(c xor b) and 0xFF] xor (c ushr 8)
        fun update(b: Int) {
            k0 = crc32(k0, b)
            k1 = (k1 + (k0 and 0xFF)) * 134775813 + 1
            k2 = crc32(k2, k1 ushr 24)
        }
        STUDIO_PASSWORD.forEach { update(it.code) }
        val out = ByteArray(data.size)
        for (i in data.indices) {
            val t = (k2 or 2) and 0xFFFF
            val plain = (data[i].toInt() and 0xFF) xor (((t * (t xor 1)) ushr 8) and 0xFF)
            update(plain)
            out[i] = plain.toByte()
        }
        return out.copyOfRange(12, out.size)
    }

    private fun inflate(data: ByteArray): ByteArray {
        val inflater = Inflater(true)
        inflater.setInput(data + byteArrayOf(0))
        val out = ByteArrayOutputStream(minOf(data.size * 4, 1024 * 1024).coerceAtLeast(1024))
        val buf = ByteArray(64 * 1024)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
            if (out.size() > MAX_UNZIPPED) {
                inflater.end()
                throw IllegalArgumentException("Model too large")
            }
        }
        inflater.end()
        return out.toByteArray()
    }

    fun brickLinkXml(items: List<ImportedItem>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<INVENTORY>\n")
        items.forEach { item ->
            append("  <ITEM>\n")
            when (item) {
                is ImportedItem.Set -> append("    <ITEMTYPE>S</ITEMTYPE>\n    <ITEMID>${item.setNum}</ITEMID>\n    <MINQTY>${item.quantity}</MINQTY>\n")
                is ImportedItem.Part -> append("    <ITEMTYPE>P</ITEMTYPE>\n    <ITEMID>${item.partNum}</ITEMID>\n    <COLOR>${item.colorId}</COLOR>\n    <MINQTY>${item.quantity}</MINQTY>\n")
            }
            append("  </ITEM>\n")
        }
        append("</INVENTORY>\n")
    }

    fun brickStoreBsx(items: List<ImportedItem>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<BrickStoreXML>\n  <Inventory>\n")
        items.forEach { item ->
            append("    <Item>\n")
            when (item) {
                is ImportedItem.Set -> append("      <ItemID>${item.setNum}</ItemID>\n      <ItemTypeID>S</ItemTypeID>\n      <Qty>${item.quantity}</Qty>\n")
                is ImportedItem.Part -> append("      <ItemID>${item.partNum}</ItemID>\n      <ItemTypeID>P</ItemTypeID>\n      <ColorID>${item.colorId}</ColorID>\n      <Qty>${item.quantity}</Qty>\n")
            }
            append("    </Item>\n")
        }
        append("  </Inventory>\n</BrickStoreXML>\n")
    }

    fun liftarmCsv(items: List<ImportedItem>): String = buildString {
        append("Type,ItemID,ColorID,Quantity\n")
        items.forEach { item ->
            when (item) {
                is ImportedItem.Set -> append("S,${item.setNum},,${item.quantity}\n")
                is ImportedItem.Part -> append("P,${item.partNum},${item.colorId},${item.quantity}\n")
            }
        }
    }

    fun rebrickablePartsCsv(items: List<ImportedItem.Part>): String = buildString {
        append("Part,Color,Quantity\n")
        items.forEach { append("${it.partNum},${it.colorId},${it.quantity}\n") }
    }

    fun rebrickableSetsCsv(items: List<ImportedItem.Set>): String = buildString {
        append("Set Number,Quantity,Includes Spares,Inventory Ver\n")
        items.forEach { append("${it.setNum},${it.quantity},True,1\n") }
    }
}
