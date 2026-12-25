package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

enum class PneumaticType(val label: Int) {
    CYLINDER(R.string.pneu_type_cylinder),
    PUMP(R.string.pneu_type_pump),
    SWITCH(R.string.pneu_type_switch),
    TANK(R.string.pneu_type_tank),
    CONNECTOR(R.string.pneu_type_connector)
}

data class PneumaticPart(
    val partNum: String,
    val name: String,
    val type: PneumaticType,
    val variants: List<String>,
    val imageUrls: List<String>,
    val colors: List<String>,
    val imageRes: Int? = PartRenders.pneumatics[partNum]
)

val legoPneumatics = listOf(
    PneumaticPart("19476", "Pneumatic Cylinder 1 x 11 with 2 Stepped Inlets [V2]", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6099775.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/19476.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/19476.png"), listOf("F2CD37")),
    PneumaticPart("74981", "Pneumatic Cylinder 1 x 5 with 2 Inlets", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6005292.jpg", "https://cdn.rebrickable.com/media/parts/elements/4529337.jpg", "https://cdn.rebrickable.com/media/parts/elements/74981.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/74981.png", "https://cdn.rebrickable.com/media/parts/ldraw/43/74981.png"), listOf("F2CD37", "AEEFEC")),
    PneumaticPart("19475", "Pneumatic Cylinder 1 x 5 with 2 Stepped Inlets [V2]", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6387401.jpg", "https://cdn.rebrickable.com/media/parts/elements/6099774.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/19475.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/19475.png"), listOf("F2CD37")),
    PneumaticPart("19478", "Pneumatic Cylinder 2 x 11 with 2 Stepped Inlets [V2]", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6152068.jpg", "https://cdn.rebrickable.com/media/parts/elements/6383181.jpg", "https://cdn.rebrickable.com/media/parts/elements/6156699.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/19478.png", "https://cdn.rebrickable.com/media/parts/ldraw/72/19478.png"), listOf("F2CD37", "6C6E68")),
    PneumaticPart("4689", "Pneumatic Cylinder with 1 Inlet Large (64mm)", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/14/335c01-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/4689c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4689c01.png"), listOf("F2CD37")),
    PneumaticPart("4688", "Pneumatic Cylinder with 1 Inlet Medium (48mm)", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/14/127c01-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/4/127c01-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/4688c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/4/4688c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4688c01.png"), listOf("F2CD37", "C91A09")),
    PneumaticPart("2793", "Pneumatic Cylinder with 2 Inlets Medium (48mm) with Black Top", PneumaticType.CYLINDER, listOf("2793c01", "2793c02"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/14/74721p01-f2.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/74721p02-f2.png", "https://cdn.rebrickable.com/media/parts/ldraw/47/74721p01-f2.png", "https://cdn.rebrickable.com/media/parts/elements/4190836.jpg", "https://cdn.rebrickable.com/media/parts/elements/4144055.jpg"), listOf("F2CD37", "FCFCFC")),
    PneumaticPart("47225", "Pneumatic Cylinder with 2 Inlets and Rounded End Medium (48mm)", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4205293.jpg", "https://cdn.rebrickable.com/media/parts/elements/4529334.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/47225.png", "https://cdn.rebrickable.com/media/parts/ldraw/43/47225.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/47225.png"), listOf("F2CD37", "AEEFEC")),
    PneumaticPart("26674", "Pneumatic Pump 1 x 6 [V2] with Reinforced Cylinder", PneumaticType.CYLINDER, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6152131.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/1/26674.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/26674.png"), listOf("0055BF")),
    PneumaticPart("26280", "Pneumatic Hand Pump with 1 x 3 Liftarm", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/256/26280.png"), emptyList(), R.drawable.part_26280),
    PneumaticPart("74982", "Pneumatic Pump 1 x 5.5", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4563137.jpg", "https://cdn.rebrickable.com/media/parts/elements/6031927.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/1/74982-f1.png", "https://cdn.rebrickable.com/media/parts/elements/74982.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/74982.png"), listOf("F2CD37", "AEEFEC", "0055BF")),
    PneumaticPart("99798", "Pneumatic Pump 1 x 6", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4652842.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/99798.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/99798.png"), listOf("A0A5A9")),
    PneumaticPart("19482", "Pneumatic Pump 1 x 6 with Stepped Outlet [V2]", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6133813.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/1/19482.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/19482.png"), listOf("0055BF")),
    PneumaticPart("26288", "Pneumatic Pump Large (11L) with 1 x 3 Liftarm", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6152004.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/1/26288.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/26288.png"), listOf("0055BF")),
    PneumaticPart("2797", "Pneumatic Pump New Style with Black Top", PneumaticType.PUMP, listOf("2797c01", "2797c02", "2797c03"), listOf("https://cdn.rebrickable.com/media/parts/elements/4563134.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/74720p02-f2.png", "https://cdn.rebrickable.com/media/parts/elements/4529341.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/0/74720p01-f2.png", "https://cdn.rebrickable.com/media/parts/elements/74720.jpg"), listOf("F2CD37", "AEEFEC", "05131D")),
    PneumaticPart("4701", "Pneumatic Pump Old Style", PneumaticType.PUMP, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/127c02-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/127c02-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/4/4701c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/4701c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4701c01.png"), listOf("C91A09", "F2CD37")),
    PneumaticPart("47223", "Pneumatic Switch with Pin Holes", PneumaticType.SWITCH, listOf("47223a", "47223b"), listOf("https://cdn.rebrickable.com/media/parts/elements/4237158.jpg", "https://cdn.rebrickable.com/media/parts/elements/6131617.jpg", "https://cdn.rebrickable.com/media/parts/elements/4205290.jpg", "https://cdn.rebrickable.com/media/parts/elements/4207886.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/47223a.png"), listOf("6C6E68", "6D6E5C", "9BA19D")),
    PneumaticPart("19474", "Pneumatic Switch with Pin Holes, Axle Hole and Stepped Outlets", PneumaticType.SWITCH, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6099773.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/19474.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/19474.png"), listOf("A0A5A9")),
    PneumaticPart("75215", "Pneumatic Switch with Top Studs", PneumaticType.SWITCH, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/4694c01-f1.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/4694c01-f1.png", "https://cdn.rebrickable.com/media/parts/elements/4190775.jpg", "https://cdn.rebrickable.com/media/parts/elements/4251470.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/75215.png"), listOf("9BA19D", "A0A5A9")),
    PneumaticPart("75974", "Pneumatic Airtank", PneumaticType.TANK, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4107073.jpg", "https://cdn.rebrickable.com/media/parts/elements/4529226.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/1/75974.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/75974.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/75974.png"), listOf("0055BF", "FFFFFF")),
    PneumaticPart("64065", "Pneumatic Pressure Gauge - Manometer (9641)", PneumaticType.TANK, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/photos/47/64065-47-ca5a8615-7bcc-4e9d-947f-1758f059d03b.jpg", "https://cdn.rebrickable.com/media/parts/elements/4529230.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/47/64065.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/64065.png"), listOf("FCFCFC")),
    PneumaticPart("53178", "Pneumatic Cylinder Bracket", PneumaticType.CONNECTOR, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/14/53178.png", "https://cdn.rebrickable.com/media/parts/elements/4267463.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/53178.png"), listOf("F2CD37")),
    PneumaticPart("99021", "Pneumatic Hose Connector with Axle Connector", PneumaticType.CONNECTOR, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6020189.jpg", "https://cdn.rebrickable.com/media/parts/elements/6167942.jpg", "https://cdn.rebrickable.com/media/parts/elements/6578887.jpg", "https://cdn.rebrickable.com/media/parts/elements/4648927.jpg", "https://cdn.rebrickable.com/media/parts/elements/6518948.jpg"), listOf("6C6E68", "352100", "4B9F4A", "0055BF", "FFFFFF")),
    PneumaticPart("4697", "Pneumatic T-Piece (T Bar) [New Style]", PneumaticType.CONNECTOR, listOf("4697a", "4697b"), listOf("https://cdn.rebrickable.com/media/parts/elements/4211508.jpg", "https://cdn.rebrickable.com/media/parts/elements/6104209.jpg", "https://cdn.rebrickable.com/media/parts/elements/469702.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/4697a.png", "https://cdn.rebrickable.com/media/parts/elements/6289866.jpg"), listOf("A0A5A9", "05131D", "9BA19D", "FFFFFF", "AA7F2E", "CA4C0B", "E4CD9E", "4B9F4A", "582A12", "AA7D55")),
    PneumaticPart("4692", "Technic Pneumatic Distribution Block 2 x 4", PneumaticType.CONNECTOR, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/4692c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4692c01.png"), listOf("9BA19D"))
)

private val pneumaticGuide = listOf(
    Triple("pneu_guide_basic", R.string.pneu_guide_basic_title, R.string.pneu_guide_basic),
    Triple("pneu_guide_direction", R.string.pneu_guide_direction_title, R.string.pneu_guide_direction),
    Triple("pneu_guide_tank", R.string.pneu_guide_tank_title, R.string.pneu_guide_tank),
    Triple("pneu_guide_parallel", R.string.pneu_guide_parallel_title, R.string.pneu_guide_parallel),
    Triple("pneu_guide_compressor", R.string.pneu_guide_compressor_title, R.string.pneu_guide_compressor),
    Triple("pneu_guide_engine", R.string.pneu_guide_engine_title, R.string.pneu_guide_engine),
    Triple("pneu_guide_leaks", R.string.pneu_guide_leaks_title, R.string.pneu_guide_leaks)
)

@Composable
fun PneumaticsToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ToolPage(stringResource(R.string.tools_pneumatics), onBack) {
        SegmentedTabs(
            listOf(stringResource(R.string.pneu_tab_parts), stringResource(R.string.pneu_tab_guide)),
            tab, { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        if (tab == 0) PartsTab() else GuideTab()
    }
}

@Composable
private fun PartsTab() {
    var type by rememberSaveable { mutableStateOf<PneumaticType?>(null) }
    val shown = legoPneumatics.filter { type == null || it.type == type }
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { LiftChip(stringResource(R.string.shocks_all), type == null, { type = null }) }
        items(PneumaticType.values().toList()) { t -> LiftChip(stringResource(t.label), type == t, { type = if (type == t) null else t }) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text(stringResource(R.string.parts_rebrickable_note), style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp)) }
        items(shown, key = { it.partNum }) { p -> CatalogCard(p.imageRes, p.imageUrls, p.partNum, p.name, p.variants, null, p.colors) }
    }
}

@Composable
private fun GuideTab() {
    val c = LiftTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(pneumaticGuide.size) { i ->
            val (name, title, body) = pneumaticGuide[i]
            LiftCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(28.dp).clip(LiftShapes.pill).background(LiftTheme.accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = LiftTheme.type.caption.copy(fontWeight = FontWeight.Bold), color = LiftTheme.accentInk)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(title), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(stringResource(body), style = LiftTheme.type.caption, color = c.muted)
                        }
                    }
                    SchemePicture(name, stringResource(title))
                }
            }
        }
    }
}
