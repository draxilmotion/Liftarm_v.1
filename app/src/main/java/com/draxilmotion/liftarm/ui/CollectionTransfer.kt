package com.draxilmotion.liftarm.ui

import com.draxilmotion.liftarm.data.LegoColor
import com.draxilmotion.liftarm.data.OwnedLegoSet
import com.draxilmotion.liftarm.data.Part
import com.draxilmotion.liftarm.data.ProjectRepository
import com.draxilmotion.liftarm.data.RebrickableApiService
import com.draxilmotion.liftarm.data.UserPart
import com.draxilmotion.liftarm.util.CollectionParser
import com.draxilmotion.liftarm.util.IdSystem
import com.draxilmotion.liftarm.util.ImportedItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

enum class ExportKind(val fileName: String) {
    LIFTARM_CSV("Liftarm_Collection.csv"),
    BRICKLINK_ALL_XML("BrickLink_All_Parts.xml"),
    BRICKLINK_SETS_XML("BrickLink_Sets_And_Parts.xml"),
    BRICKSTORE_ALL_BSX("BrickStore_All_Parts.bsx"),
    REBRICKABLE_PARTS_CSV("Rebrickable_All_Parts.csv"),
    REBRICKABLE_SETS_CSV("Rebrickable_Sets.csv")
}

data class ImportReport(val sets: Int, val parts: Int, val lots: Int, val missing: List<String>)

class CollectionTransfer(
    private val api: RebrickableApiService,
    private val apiKey: () -> String,
    private val repository: ProjectRepository
) {
    private var colorCache: List<LegoColor> = emptyList()

    suspend fun colors(): List<LegoColor> {
        if (colorCache.isEmpty()) colorCache = call { api.getColors(apiKey()) }?.results.orEmpty()
        return colorCache
    }

    private suspend fun <T> call(block: suspend () -> T): T? {
        repeat(4) { attempt ->
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 404) return null
                delay(if (e.code() == 429) 3000L else 1200L * (attempt + 1))
            } catch (e: Exception) {
                delay(1200L * (attempt + 1))
            }
        }
        return null
    }

    private data class Resolved(val partNum: String, val colorId: Int, val colorKnown: Boolean, val quantity: Int, val part: Part?, val elementId: String?, val elementImg: String?)

    suspend fun importItems(
        items: List<ImportedItem>,
        replace: Boolean,
        progress: suspend (done: Int, total: Int, label: String) -> Unit
    ): ImportReport {
        val cols = colors()
        val rbIds = cols.map { it.id }.toSet()
        val fromBrickLink = mutableMapOf<Int, Int>()
        val fromLdraw = mutableMapOf<Int, Int>()
        cols.forEach { c ->
            c.externalIds?.brickLink?.extIds?.forEach { fromBrickLink.putIfAbsent(it, c.id) }
            c.externalIds?.ldraw?.extIds?.forEach { fromLdraw.putIfAbsent(it, c.id) }
        }

        val sets = items.filterIsInstance<ImportedItem.Set>()
        val parts = items.filterIsInstance<ImportedItem.Part>()
        val missing = mutableListOf<String>()
        val resolved = mutableListOf<Resolved>()
        val details = mutableMapOf<String, Part>()

        val elements = parts.filter { it.system == IdSystem.LEGO_ELEMENT }
        val others = parts.filter { it.system != IdSystem.LEGO_ELEMENT }
        val uniqueIds = others.map { it.partNum }.distinct()
        val lookups = elements.map { it.partNum }.distinct()
        var done = 0
        val total = uniqueIds.size + lookups.size

        lookups.forEach { id ->
            progress(done, total, id)
            val element = call { api.getElement(apiKey(), id) }
            elements.filter { it.partNum == id }.forEach { item ->
                if (element == null) missing.add(id)
                else {
                    details[element.part.partNum] = element.part
                    resolved.add(Resolved(element.part.partNum, element.color.id, true, item.quantity, element.part, id, element.elementImgUrl))
                }
            }
            done++
            delay(700)
        }

        uniqueIds.chunked(100).forEach { chunk ->
            progress(done, total, chunk.first())
            call { api.getPartsByNums(apiKey(), chunk.joinToString(",")) }?.results?.forEach { details[it.partNum] = it }
            done += chunk.size
            delay(700)
        }

        val mapped = mutableMapOf<String, String?>()
        others.filter { it.system != IdSystem.REBRICKABLE }.map { it.system to it.partNum }.distinct().forEach { (system, id) ->
            if (details.containsKey(id)) { mapped[id] = id; return@forEach }
            progress(done, total, id)
            val found = call {
                if (system == IdSystem.BRICKLINK) api.findPartsByExternalId(apiKey(), brickLinkId = id)
                else api.findPartsByExternalId(apiKey(), ldrawId = id)
            }?.results?.firstOrNull()
            if (found != null) details[found.partNum] = found
            mapped[id] = found?.partNum
            delay(700)
        }

        others.forEach { item ->
            val partNum = if (item.system == IdSystem.REBRICKABLE) item.partNum.takeIf { details.containsKey(it) } else mapped[item.partNum]
            if (partNum == null) { missing.add(item.partNum); return@forEach }
            val raw = item.colorId.toIntOrNull()
            val color = when (item.system) {
                IdSystem.BRICKLINK -> raw?.let { fromBrickLink[it] }
                IdSystem.LDRAW -> raw?.let { fromLdraw[it] }
                else -> raw?.takeIf { it in rbIds }
            }
            resolved.add(Resolved(partNum, color ?: 9999, color != null, item.quantity, details[partNum], null, null))
        }
        progress(total, total, "")

        if (replace) {
            repository.clearUserParts()
            repository.clearOwnedSets()
        }

        val existingParts = repository.allUserParts.first().associateBy { it.partNum to it.colorId }
        val merged = resolved.groupBy { it.partNum to it.colorId.toString() }
        merged.forEach { (key, group) ->
            val first = group.first()
            val qty = group.sumOf { it.quantity }
            val old = existingParts[key]
            val color = cols.firstOrNull { it.id == first.colorId }
            val elementImg = group.firstNotNullOfOrNull { it.elementImg }
            repository.insertUserPart(
                UserPart(
                    partNum = first.partNum,
                    name = first.part?.name ?: old?.name ?: first.partNum,
                    quantity = qty + (old?.quantity ?: 0),
                    colorId = first.colorId.toString(),
                    colorName = color?.name ?: old?.colorName ?: getLegoColorName(first.colorId.toString()),
                    colorRgb = color?.rgb ?: old?.colorRgb ?: getLegoColorRgb(first.colorId.toString()),
                    imageUrl = elementImg ?: old?.imageUrl ?: first.part?.partImgUrl,
                    categoryId = first.part?.categoryId ?: old?.categoryId,
                    elementId = group.firstNotNullOfOrNull { it.elementId } ?: old?.elementId,
                    isColorError = !first.colorKnown,
                    imageColored = elementImg != null || old?.imageColored == true || !first.colorKnown
                )
            )
        }

        val existingSets = repository.allOwnedSets.first().associateBy { it.setNum }
        sets.groupBy { it.setNum }.forEach { (setNum, group) ->
            val old = existingSets[setNum]
            val qty = group.sumOf { it.quantity } + (old?.quantity ?: 0)
            repository.insertOwnedSet(
                old?.copy(quantity = qty) ?: OwnedLegoSet(setNum, "Set $setNum", 0, 0, 0, null, quantity = qty)
            )
        }

        return ImportReport(sets.sumOf { it.quantity }, resolved.sumOf { it.quantity }, merged.size, missing.distinct())
    }

    suspend fun nextPartImage(): Boolean {
        val part = repository.allUserParts.first().firstOrNull { !it.imageColored } ?: return false
        val colorId = part.colorId.toIntOrNull() ?: 0
        val detail = call { api.getPartColorDetail(apiKey(), part.partNum, colorId) }
        repository.insertUserPart(
            part.copy(
                imageUrl = detail?.partImgUrl ?: part.imageUrl,
                isColorError = detail == null,
                imageColored = true
            )
        )
        return true
    }

    suspend fun pendingImages(): Int = repository.allUserParts.first().count { !it.imageColored }

    suspend fun buildExport(kind: ExportKind): String {
        val sets = repository.allOwnedSets.first()
        val loose = repository.allUserParts.first()
        val setItems = sets.map { ImportedItem.Set(it.setNum, it.quantity.coerceAtLeast(1)) }
        val looseItems = loose.map { ImportedItem.Part(it.partNum, it.colorId, it.quantity, IdSystem.REBRICKABLE) }

        fun allParts(setParts: List<Triple<String, String, Int>>): List<ImportedItem.Part> {
            val sum = linkedMapOf<Pair<String, String>, Int>()
            looseItems.forEach { sum[it.partNum to it.colorId] = (sum[it.partNum to it.colorId] ?: 0) + it.quantity }
            setParts.forEach { (p, c, q) -> sum[p to c] = (sum[p to c] ?: 0) + q }
            return sum.map { (k, q) -> ImportedItem.Part(k.first, k.second, q, IdSystem.REBRICKABLE) }
        }

        suspend fun setParts(): List<Triple<String, String, Int>> {
            val copies = sets.associate { it.setNum to it.quantity.coerceAtLeast(1) }
            val stored = repository.getOwnedSetParts()
            val result = stored.map { Triple(it.partNum, it.colorId.toString(), it.quantity * (copies[it.setNum] ?: 1)) }.toMutableList()
            val unpacked = stored.map { it.setNum }.toSet()
            sets.filter { it.setNum !in unpacked }.forEach { set ->
                call { api.getSetParts(apiKey(), set.setNum, incMinifigParts = 1) }?.body()?.results?.filter { !it.isSpare }?.forEach {
                    result.add(Triple(it.part.partNum, it.color.id.toString(), it.quantity * (copies[set.setNum] ?: 1)))
                }
                delay(700)
            }
            return result
        }

        suspend fun toBrickLink(list: List<ImportedItem>): List<ImportedItem> {
            val cols = colors()
            val colorMap = cols.associate { c -> c.id.toString() to (c.externalIds?.brickLink?.extIds?.firstOrNull()?.toString() ?: c.id.toString()) }
            val partMap = mutableMapOf<String, String>()
            list.filterIsInstance<ImportedItem.Part>().map { it.partNum }.distinct().chunked(100).forEach { chunk ->
                call { api.getPartsByNums(apiKey(), chunk.joinToString(","), incDetails = 1) }?.results?.forEach { p ->
                    p.externalIds?.get("BrickLink")?.firstOrNull()?.let { partMap[p.partNum] = it }
                }
                delay(700)
            }
            return list.map { item ->
                when (item) {
                    is ImportedItem.Part -> item.copy(partNum = partMap[item.partNum] ?: item.partNum, colorId = colorMap[item.colorId] ?: item.colorId)
                    else -> item
                }
            }
        }

        return when (kind) {
            ExportKind.LIFTARM_CSV -> CollectionParser.liftarmCsv(setItems + looseItems)
            ExportKind.BRICKLINK_ALL_XML -> CollectionParser.brickLinkXml(toBrickLink(allParts(setParts())))
            ExportKind.BRICKLINK_SETS_XML -> CollectionParser.brickLinkXml(toBrickLink(setItems + looseItems))
            ExportKind.BRICKSTORE_ALL_BSX -> CollectionParser.brickStoreBsx(toBrickLink(allParts(setParts())))
            ExportKind.REBRICKABLE_PARTS_CSV -> CollectionParser.rebrickablePartsCsv(allParts(setParts()))
            ExportKind.REBRICKABLE_SETS_CSV -> CollectionParser.rebrickableSetsCsv(setItems)
        }
    }
}
