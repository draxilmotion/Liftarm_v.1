package com.draxilmotion.liftarm.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.tools.title
import com.draxilmotion.liftarm.data.ChecklistItem
import com.draxilmotion.liftarm.data.Project
import com.draxilmotion.liftarm.data.ProjectMedia
import com.draxilmotion.liftarm.data.ProjectNote
import com.draxilmotion.liftarm.ui.design.BeamProgress
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftarmLogo
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.theme.LiftColors
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftColors
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection
import com.draxilmotion.liftarm.ui.theme.LocalLiftType
import com.draxilmotion.liftarm.ui.theme.liftType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.roundToInt

private const val CARD_WIDTH_DP = 420f
private const val OUTPUT_WIDTH_PX = 1080
private const val MAX_PAGE_HEIGHT_PX = 1920
private const val THUMBS_PER_ROW = 3

private class Block(val top: Int, val bottom: Int)

object ProjectCaptureUtils {
    suspend fun captureAndShare(
        context: Context, project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>,
        media: List<ProjectMedia>, progressPercentage: Int, colors: LiftColors
    ): List<Uri> {
        val pages = createProjectPages(context, project, checklist, notes, media, progressPercentage, colors)
        return withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val stamp = System.currentTimeMillis()
            pages.mapIndexed { i, page ->
                val file = File(dir, "project_share_${stamp}_${i + 1}.png")
                FileOutputStream(file).use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
                page.recycle()
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }
    }

    suspend fun captureAndSave(
        context: Context, project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>,
        media: List<ProjectMedia>, progressPercentage: Int, colors: LiftColors
    ): Boolean {
        val pages = createProjectPages(context, project, checklist, notes, media, progressPercentage, colors)
        return withContext(Dispatchers.IO) {
            var ok = true
            pages.forEachIndexed { i, page ->
                val name = if (pages.size == 1) "Liftarm_${project.name}" else "Liftarm_${project.name}_${i + 1}of${pages.size}"
                ok = saveBitmapToGallery(context, page, name) && ok
                page.recycle()
            }
            ok
        }
    }

    private suspend fun loadImage(context: Context, data: String?, sizePx: Int): ImageBitmap? {
        if (data.isNullOrBlank()) return null
        val request = ImageRequest.Builder(context).data(data).size(sizePx).allowHardware(false).build()
        val result = withTimeoutOrNull(20_000) { context.imageLoader.execute(request) } ?: return null
        return (result as? SuccessResult)?.drawable?.toBitmap()?.asImageBitmap()
    }

    private suspend fun createProjectPages(
        context: Context, project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>,
        media: List<ProjectMedia>, progressPercentage: Int, colors: LiftColors
    ): List<Bitmap> {
        val coverUrl = project.previewImageUrl ?: project.aiRenderUrl
        val cover = loadImage(context, coverUrl, OUTPUT_WIDTH_PX)
        val thumbs = media.filter { it.isPhoto() && it.url != coverUrl }.map { it.url }.distinct().mapNotNull { loadImage(context, it, 360) }

        return withContext(Dispatchers.Main) {
            val activity = context as? Activity
            val composeView = ComposeView(context)
            if (activity != null) {
                composeView.setViewTreeLifecycleOwner(activity as? androidx.lifecycle.LifecycleOwner)
                composeView.setViewTreeViewModelStoreOwner(activity as? androidx.lifecycle.ViewModelStoreOwner)
                composeView.setViewTreeSavedStateRegistryOwner(activity as? androidx.savedstate.SavedStateRegistryOwner)
            }
            val rootView = activity?.window?.decorView?.findViewById<ViewGroup>(android.R.id.content)
            composeView.layoutParams = android.widget.FrameLayout.LayoutParams(OUTPUT_WIDTH_PX, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT)
            composeView.alpha = 0f
            rootView?.addView(composeView)
            val blocks = sortedMapOf<Int, Block>()
            var footer: Block? = null
            try {
                composeView.setContent {
                    CompositionLocalProvider(
                        LocalDensity provides Density(OUTPUT_WIDTH_PX / CARD_WIDTH_DP, 1f),
                        LocalLiftColors provides colors,
                        LocalLiftType provides liftType(1f),
                        LocalLiftSection provides LiftSection.Projects
                    ) {
                        ShareCard(
                            project, checklist, notes, media, progressPercentage, cover, thumbs,
                            onBlock = { index, block -> blocks[index] = block },
                            onFooter = { footer = it }
                        )
                    }
                }
                delay(500)
                val widthSpec = View.MeasureSpec.makeMeasureSpec(OUTPUT_WIDTH_PX, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                composeView.measure(widthSpec, heightSpec)
                composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)
                val full = Bitmap.createBitmap(composeView.measuredWidth, composeView.measuredHeight, Bitmap.Config.ARGB_8888)
                composeView.draw(Canvas(full))
                val pages = splitPages(full, blocks.values.toList(), footer, colors, context)
                if (pages.none { it === full }) full.recycle()
                pages
            } finally {
                rootView?.removeView(composeView)
            }
        }
    }

    private fun splitPages(full: Bitmap, blocks: List<Block>, footer: Block?, colors: LiftColors, context: Context): List<Bitmap> {
        if (footer == null || blocks.isEmpty() || full.height <= MAX_PAGE_HEIGHT_PX) return listOf(full)
        val density = OUTPUT_WIDTH_PX / CARD_WIDTH_DP
        val pad = (20 * density).toInt()
        val gap = (14 * density).toInt()
        val footerTop = (footer.top - gap).coerceAtLeast(0)
        val footerHeight = full.height - footerTop
        val maxBody = MAX_PAGE_HEIGHT_PX - footerHeight
        val ranges = mutableListOf<Triple<Int, Int, Int>>()
        var i = 0
        while (i < blocks.size) {
            val first = ranges.isEmpty()
            val start = if (first) 0 else blocks[i].top
            val lead = if (first) 0 else pad
            var j = i
            while (j + 1 < blocks.size && lead + blocks[j + 1].bottom - start <= maxBody) j++
            ranges += Triple(start, blocks[j].bottom, lead)
            i = j + 1
        }
        if (ranges.size == 1) return listOf(full)
        val counter = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            textSize = 12f * density * context.resources.configuration.fontScale.coerceAtMost(1f)
            textAlign = android.graphics.Paint.Align.RIGHT
        }
        val footerCenter = (footer.top + footer.bottom) / 2f - footerTop
        return ranges.mapIndexed { index, (top, bottom, lead) ->
            val bodyHeight = lead + bottom - top
            val page = Bitmap.createBitmap(full.width, bodyHeight + footerHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(page)
            canvas.drawColor(colors.bg.toArgb())
            canvas.drawBitmap(full, android.graphics.Rect(0, top, full.width, bottom), android.graphics.Rect(0, lead, full.width, bodyHeight), null)
            canvas.drawBitmap(full, android.graphics.Rect(0, footerTop, full.width, full.height), android.graphics.Rect(0, bodyHeight, full.width, page.height), null)
            val baseline = bodyHeight + footerCenter - (counter.descent() + counter.ascent()) / 2f
            canvas.drawText("${index + 1} / ${ranges.size}", full.width - pad.toFloat(), baseline, counter)
            page
        }
    }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, name: String): Boolean {
        val filename = "${name.replace(Regex("[\\\\/:*?\"<>|]"), "_")}_${System.currentTimeMillis()}.png"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Liftarm")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                val written = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
                if (!written) {
                    resolver.delete(uri, null, null)
                    return false
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Liftarm").apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}

private fun ProjectMedia.isPhoto() = type == "photo" && !url.endsWith(".mp4", ignoreCase = true)

private fun plainNote(text: String): String = text
    .replace(Regex("!\\[.*?\\]\\((.*?)\\)"), "")
    .lines()
    .joinToString("\n") { line ->
        val t = line.trimEnd()
        when {
            t.startsWith("#") -> t.trimStart('#').trim()
            t.startsWith("- ") || t.startsWith("* ") -> "• " + t.substring(2)
            else -> t
        }.replace("**", "")
    }
    .replace(Regex("\n{3,}"), "\n\n")
    .trim()

@Composable
private fun ShareCard(
    project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>, media: List<ProjectMedia>,
    percent: Int, cover: ImageBitmap?, thumbs: List<ImageBitmap>,
    onBlock: (Int, Block) -> Unit, onFooter: (Block) -> Unit
) {
    val c = LiftTheme.colors
    val photos = media.count { it.isPhoto() }
    val videos = media.count { it.type == "video" || (it.type != "link" && it.url.endsWith(".mp4", ignoreCase = true)) }
    val links = media.count { it.type == "link" }
    val done = checklist.count { it.isCompleted }
    var index = 0
    fun Modifier.block(): Modifier {
        val i = index++
        return onGloballyPositioned { coords ->
            val y = coords.positionInRoot().y.roundToInt()
            onBlock(i, Block(y, y + coords.size.height))
        }
    }

    Column(
        Modifier.width(CARD_WIDTH_DP.dp).background(c.bg).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (cover != null) {
            val ratio = (cover.width.toFloat() / cover.height.coerceAtLeast(1)).coerceIn(COVER_MIN_RATIO, COVER_MAX_RATIO)
            Image(cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.block().fillMaxWidth().aspectRatio(ratio).clip(LiftShapes.card))
        }
        Column(Modifier.block(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(project.name, style = LiftTheme.type.screenTitle, color = c.text)
            Row(verticalAlignment = Alignment.CenterVertically) {
                StageTag(project.stage)
                Spacer(Modifier.weight(1f))
                if (checklist.isNotEmpty()) Text("$percent%", style = LiftTheme.type.heading, color = LiftTheme.accentInk)
            }
            if (checklist.isNotEmpty()) BeamProgress(fraction = percent / 100f)
        }
        if (!project.comment.isNullOrBlank()) {
            Text(project.comment, style = LiftTheme.type.body, color = c.text, modifier = Modifier.block())
        }
        if (photos + videos + links > 0) {
            Row(Modifier.block(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (photos > 0) CountChip(LiftIcons.Image, pluralStringResource(R.plurals.share_photos, photos, photos))
                if (videos > 0) CountChip(LiftIcons.Video, pluralStringResource(R.plurals.share_videos, videos, videos))
                if (links > 0) CountChip(LiftIcons.Link, pluralStringResource(R.plurals.share_links, links, links))
            }
        }
        thumbs.chunked(THUMBS_PER_ROW).forEach { row ->
            Row(Modifier.block(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).aspectRatio(1f).clip(LiftShapes.small)) }
                repeat(THUMBS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (checklist.isNotEmpty()) {
            Column(Modifier.block().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionLabel(stringResource(R.string.share_tasks, done, checklist.size))
                ShareTask(checklist.first(), Modifier)
            }
            checklist.drop(1).forEach { task -> ShareTask(task, Modifier.block()) }
        }
        if (notes.isNotEmpty()) {
            Column(Modifier.block().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionLabel(stringResource(R.string.capture_notes))
                ShareNote(notes.first(), Modifier)
            }
            notes.drop(1).forEach { note -> ShareNote(note, Modifier.block()) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp).onGloballyPositioned { coords ->
                val y = coords.positionInRoot().y.roundToInt()
                onFooter(Block(y, y + coords.size.height))
            },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiftarmLogo(size = 26.dp)
            Column {
                Text(stringResource(R.string.share_footer, Calendar.getInstance().get(Calendar.YEAR)), style = LiftTheme.type.caption, color = c.muted)
                if (media.any { File(it.url).name.startsWith("ai_render_") }) Text(stringResource(R.string.share_footer_ai), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}

@Composable
private fun ShareNote(note: ProjectNote, modifier: Modifier) {
    val mechanismId = com.draxilmotion.liftarm.ui.tools.mechanismIdOf(note.content)
    if (mechanismId != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val name = com.draxilmotion.liftarm.ui.tools.MechanismRepository.index(context)?.mechanisms?.find { it.id == mechanismId }
        LiftCard(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(LiftIcons.Mech, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.projects_mechanism_share, name?.title(com.draxilmotion.liftarm.ui.tools.mechanismLanguage()) ?: mechanismId),
                    style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold),
                    color = LiftTheme.colors.text
                )
            }
        }
    } else {
        LiftCard(modifier.fillMaxWidth()) {
            Text(plainNote(note.content), style = LiftTheme.type.body, color = LiftTheme.colors.text)
        }
    }
}

@Composable
private fun CountChip(icon: ImageVector, text: String) {
    val c = LiftTheme.colors
    Row(
        Modifier.clip(LiftShapes.pill).background(c.card).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(16.dp))
        Text(text, style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = c.text)
    }
}

@Composable
private fun ShareTask(task: ChecklistItem, modifier: Modifier) {
    val c = LiftTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (task.isCompleted) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(LiftTheme.accent), contentAlignment = Alignment.Center) {
                Icon(LiftIcons.Check, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(13.dp))
            }
        } else {
            Box(Modifier.size(20.dp).clip(CircleShape).border(1.5.dp, c.muted, CircleShape))
        }
        Text(
            task.text,
            style = LiftTheme.type.body.copy(textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None),
            color = if (task.isCompleted) c.muted else c.text
        )
    }
}
