package com.draxilmotion.liftarm.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftSearchField
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

data class WheelRim(
    val partNum: String,
    val name: String,
    val diameter: Double?,
    val width: Double?,
    val singlePiece: Boolean,
    val variants: List<String>,
    val imageUrls: List<String>,
    val colors: List<String>,
    val imageRes: Int? = PartRenders.rims[partNum]
)

data class WheelTire(
    val partNum: String,
    val name: String,
    val diameter: Double?,
    val width: Double?,
    val rims: List<String>,
    val variants: List<String>,
    val imageUrls: List<String>,
    val colors: List<String>,
    val imageRes: Int? = PartRenders.tires[partNum]
)

val legoRims = listOf(
    WheelRim("7230", "Wheel 7 x 7 with Center Axle Hole, 6 Pin Holes, Curved Spokes", 7.0, 7.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6530010.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/7230.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7230.png"), listOf("FFFFFF")),
    WheelRim("34337", "Wheel 8 x 6 with Slot", 8.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6194808.jpg", "https://cdn.rebrickable.com/media/parts/elements/6194809.jpg", "https://cdn.rebrickable.com/media/parts/elements/6310372.jpg", "https://cdn.rebrickable.com/media/parts/elements/6255103.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/34337.png"), listOf("A0A5A9", "FFFFFF", "FF698F", "05131D", "582A12", "F2CD37")),
    WheelRim("3464", "Wheel Centre Small with Stub Axles (Pulley Wheel)", 8.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/346421.jpg", "https://cdn.rebrickable.com/media/parts/elements/4296997.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/47/3464b.png", "https://cdn.rebrickable.com/media/parts/elements/6005463.jpg", "https://cdn.rebrickable.com/media/parts/elements/4186585.jpg"), listOf("C91A09", "FFFFFF", "FCFCFC", "6C6E68", "9BA19D")),
    WheelRim("4624", "Wheel 8 x 6", 8.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/462401.jpg", "https://cdn.rebrickable.com/media/parts/elements/4211506.jpg", "https://cdn.rebrickable.com/media/parts/elements/462402.jpg", "https://cdn.rebrickable.com/media/parts/elements/462424.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/6/4624.png"), listOf("FFFFFF", "A0A5A9", "9BA19D", "F2CD37", "583927", "C91A09", "582A12", "0055BF", "F785B1", "3F3691", "BBE90B")),
    WheelRim("5805", "Wheel 8 x 7.2 with Pin Hole", 8.0, 7.2, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6572265.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/5805.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5805.png"), listOf("A0A5A9")),
    WheelRim("30027", "Wheel 8 x 9 with Hole Notched for Wheels Holder Pin", 8.0, 9.0, false, listOf("30027a", "30027b"), listOf("https://cdn.rebrickable.com/media/parts/elements/3002701.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/30027a.png", "https://cdn.rebrickable.com/media/parts/elements/4211765.jpg", "https://cdn.rebrickable.com/media/parts/elements/4186769.jpg", "https://cdn.rebrickable.com/media/parts/elements/4141632.jpg"), listOf("FFFFFF", "A0A5A9", "05131D", "9BA19D", "F2CD37", "C91A09", "582A12", "5A93DB", "FE8A18", "237841", "E4CD9E", "BBE90B")),
    WheelRim("74967", "Wheel 8 x 9 with Hole Notched for Wheels Holder Pin, Re-inforced Back", 8.0, 9.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6011375.jpg", "https://cdn.rebrickable.com/media/parts/elements/6011380.jpg", "https://cdn.rebrickable.com/media/parts/elements/6011382.jpg", "https://cdn.rebrickable.com/media/parts/elements/6133543.jpg", "https://cdn.rebrickable.com/media/parts/elements/6011383.jpg"), listOf("A0A5A9", "FFFFFF", "05131D", "F2CD37", "C91A09", "4B9F4A", "582A12")),
    WheelRim("30838", "Wheel 11mm D. x 6mm with 7 Spokes", 11.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6193981.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/30838.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/30838.png"), listOf("6C6E68")),
    WheelRim("50944", "Wheel 11 x 6 mm with Five Spokes [Plain]", 11.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4246900.jpg", "https://cdn.rebrickable.com/media/parts/elements/4625222.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/50944.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/50944.png"), listOf("05131D", "A0A5A9")),
    WheelRim("93593", "Wheel 11 x 6 with 8 Spokes", 11.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4621178.jpg", "https://cdn.rebrickable.com/media/parts/elements/4613159.jpg", "https://cdn.rebrickable.com/media/parts/elements/6183146.jpg", "https://cdn.rebrickable.com/media/parts/elements/6176887.jpg", "https://cdn.rebrickable.com/media/parts/elements/6186052.jpg"), listOf("A0A5A9", "C91A09", "898788", "FFFFFF")),
    WheelRim("93594", "Wheel 11 x 6 with Smooth Hubcap", 11.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4624473.jpg", "https://cdn.rebrickable.com/media/parts/elements/6390206.jpg", "https://cdn.rebrickable.com/media/parts/elements/4613160.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/93594.png", "https://cdn.rebrickable.com/media/parts/ldraw/297/93594.png"), listOf("898788", "AA7F2E", "A0A5A9")),
    WheelRim("93595", "Wheel 11 x 6 with 8 'Y' Spokes [Plain]", 11.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4613162.jpg", "https://cdn.rebrickable.com/media/parts/elements/4623351.jpg", "https://cdn.rebrickable.com/media/parts/elements/4648131.jpg", "https://cdn.rebrickable.com/media/parts/elements/4652459.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/93595.png"), listOf("05131D", "FFFFFF", "6C6E68", "A0A5A9")),
    WheelRim("42610", "Wheel 11 x 8 with Center Groove", 11.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4211758.jpg", "https://cdn.rebrickable.com/media/parts/elements/6291068.jpg", "https://cdn.rebrickable.com/media/parts/elements/4168161.jpg", "https://cdn.rebrickable.com/media/parts/elements/6467942.jpg", "https://cdn.rebrickable.com/media/parts/elements/4185944.jpg"), listOf("A0A5A9", "05131D", "9BA19D", "C91A09", "720E0F", "237841", "FFFFFF")),
    WheelRim("6683", "Wheel 11 x 8 with Center Groove, One Smooth Side", 11.0, 8.0, false, listOf("6683", "6683c01"), listOf("https://cdn.rebrickable.com/media/parts/photos/71/6683-71-7d78d07b-d5ff-47bf-905c-8e1ec9573f13.jpg", "https://cdn.rebrickable.com/media/parts/elements/6600064.jpg", "https://cdn.rebrickable.com/media/parts/elements/6609290.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/6683.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/6683c01.png"), listOf("A0A5A9", "FFFFFF")),
    WheelRim("5806", "Wheel 11 x 11 with Pin Hole, Stud", 11.0, 11.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6575704.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/5806.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5806.png"), listOf("A0A5A9")),
    WheelRim("6014", "Wheel 11 x 12 with Hole Notched for Wheels Holder Pin", 11.0, 12.0, false, listOf("6014a", "6014b"), listOf("https://cdn.rebrickable.com/media/parts/elements/4170457.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/6014a.png", "https://cdn.rebrickable.com/media/parts/elements/4211764.jpg", "https://cdn.rebrickable.com/media/parts/elements/4170460.jpg", "https://cdn.rebrickable.com/media/parts/photos/14/6014a-14-8ea8b0b7-e177-4cdb-b2f5-17741c027201.jpg"), listOf("FFFFFF", "A0A5A9", "F2CD37", "9BA19D", "05131D", "C91A09", "5A93DB", "AA7F2E", "FE8A18", "237841", "BBE90B", "6C6E68", "FF698F", "0055BF")),
    WheelRim("11208", "Wheel 14mm D. x 9.9mm with Centre Groove, Fake Bolts and 6 Spokes", 14.0, 9.9, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6029209.jpg", "https://cdn.rebrickable.com/media/parts/elements/6218226.jpg", "https://cdn.rebrickable.com/media/parts/elements/6050828.jpg", "https://cdn.rebrickable.com/media/parts/elements/6268401.jpg", "https://cdn.rebrickable.com/media/parts/elements/6289310.jpg"), listOf("A0A5A9", "898788", "05131D", "AA7F2E", "078BC9", "DBAC34", "FFFFFF")),
    WheelRim("5807", "Wheel 14mm D. x 9.9mm with Centre Groove, Fake Bolts Large and 6 Spokes", 14.0, 9.9, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6594293.jpg", "https://cdn.rebrickable.com/media/parts/elements/6575706.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/5807.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/5807.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5807.png"), listOf("6C6E68", "A0A5A9")),
    WheelRim("30190", "Wheel Centre Wide with Stub Axles [Tricycle]", 14.0, 12.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/15/30190.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/30190.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/30190.png", "https://cdn.rebrickable.com/media/parts/ldraw/1/30190.png", "https://cdn.rebrickable.com/media/parts/ldraw/0/30190.png"), listOf("FFFFFF", "A0A5A9", "9BA19D", "0055BF", "05131D")),
    WheelRim("65630", "Wheel 14.4 mm with Bar", 14.4, null, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6285598.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/65630.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/65630.png"), listOf("A0A5A9")),
    WheelRim("41864", "Wheel Small Wide Hard Plastic with Axle Hole, Tread", 14.6, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4164007.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/41864.png"), listOf("05131D")),
    WheelRim("41865", "Wheel Small Wide Hard Plastic with Axle Hole, Slick", 14.6, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4171080.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/41865.png"), listOf("05131D")),
    WheelRim("50862", "Wheel Centre 15 x 6 City Motorcycle with Stub Axles", 15.0, 6.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4259653.jpg", "https://cdn.rebrickable.com/media/parts/elements/6055351.jpg", "https://cdn.rebrickable.com/media/parts/elements/6074771.jpg", "https://cdn.rebrickable.com/media/parts/elements/6055350.jpg", "https://cdn.rebrickable.com/media/parts/elements/6356479.jpg"), listOf("A0A5A9", "898788", "C91A09", "AA7F2E", "FE8A18", "BBE90B", "6C6E68", "923978", "F8BB3D", "F2CD37", "FFFFFF")),
    WheelRim("242", "Wheel Spoked with Stud", 17.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/242c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/242c01.png"), listOf("C91A09")),
    WheelRim("7039", "Wheel Old with 4 Studs", 17.0, 8.0, false, listOf("7039", "7039b", "7039c", "7039d"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/7039.png", "https://cdn.rebrickable.com/media/parts/ldraw/4/497c01.png", "https://cdn.rebrickable.com/media/parts/photos/4/7039c-4-c5bb4510-0d3a-42d5-b145-8774b3fd65fa.jpg", "https://cdn.rebrickable.com/media/parts/photos/4/7039d-4-74bcec03-dd85-4c1f-a93b-a8e85f9a56fd.jpg", "https://cdn.rebrickable.com/media/parts/elements/7039.jpg"), listOf("C91A09")),
    WheelRim("30155", "Wheel Spoked 2 x 2 with Pin Hole", 17.0, 10.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4113924.jpg", "https://cdn.rebrickable.com/media/parts/elements/4156948.jpg", "https://cdn.rebrickable.com/media/parts/elements/4113250.jpg", "https://cdn.rebrickable.com/media/parts/elements/4109967.jpg", "https://cdn.rebrickable.com/media/parts/elements/4528278.jpg"), listOf("6D6E5C", "05131D", "9BA19D", "E4CD9E", "A0A5A9", "6C6E68", "583927", "FFFFFF")),
    WheelRim("4259", "Wheel Freestyle with Freestyle Pin Hole", 17.0, 10.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/425921.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/4/4259.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4259.png"), listOf("C91A09")),
    WheelRim("6248", "Wheel Freestyle with 2 x 2 Studs and Pin Hole", 17.0, 10.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/6248.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/6248.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/6248.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/6248.png", "https://cdn.rebrickable.com/media/parts/ldraw/85/6248.png"), listOf("C91A09", "F2CD37", "FFFFFF", "9BA19D", "3F3691")),
    WheelRim("3482", "Wheel with Split Axle Hole", 17.5, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/3482.png", "https://cdn.rebrickable.com/media/parts/elements/348224.jpg", "https://cdn.rebrickable.com/media/parts/elements/4194244.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/4/3482.png", "https://cdn.rebrickable.com/media/parts/ldraw/0/3482.png"), listOf("9BA19D", "F2CD37", "FFFFFF", "C91A09", "05131D", "008F9B", "237841", "0055BF", "6D6E5C", "583927", "E4CD9E", "582A12", "A0A5A9")),
    WheelRim("80441", "Wheel Wheelchair with Pin Hole, Fixed Black Hard Rubber Tire", 17.6, 3.9, true, listOf("80441pat0001", "80441pat0002"), listOf("https://cdn.rebrickable.com/media/parts/elements/6400773.jpg", "https://cdn.rebrickable.com/media/parts/elements/6527050.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/47/80441pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/47/80441pat0002.png", "https://cdn.rebrickable.com/media/parts/ldraw/19/80441pat0001.png"), listOf("FCFCFC", "E4CD9E")),
    WheelRim("13971", "Wheel 18 x 8 with Fake Bolts and Deep Spokes with Inner Ring", 18.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6044729.jpg", "https://cdn.rebrickable.com/media/parts/elements/6048859.jpg", "https://cdn.rebrickable.com/media/parts/elements/6194485.jpg", "https://cdn.rebrickable.com/media/parts/elements/6435037.jpg", "https://cdn.rebrickable.com/media/parts/elements/6501913.jpg"), listOf("A0A5A9", "C91A09", "05131D", "AA7F2E", "720E0F", "EBD800", "F2CD37")),
    WheelRim("56902", "Wheel 18 x 8 with Fake Bolts and Shallow Spokes", 18.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4499259.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/4/56902.png", "https://cdn.rebrickable.com/media/parts/elements/4512353.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/56902.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/56902.png"), listOf("A0A5A9", "C91A09")),
    WheelRim("56903", "Wheel 18 x 8 with Fake Bolts and Shallow Spokes and Axle Hole", 18.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6013484.jpg", "https://cdn.rebrickable.com/media/parts/elements/6357599.jpg", "https://cdn.rebrickable.com/media/parts/elements/6443708.jpg", "https://cdn.rebrickable.com/media/parts/elements/6593483.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/56903.png"), listOf("FFFFFF", "A0A5A9", "0A3463", "05131D")),
    WheelRim("112355", "Wheel 18 x 12 with Pin Hole and Stud with Black Tyre and Bright Light Blue Axle", 18.0, 12.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6544253.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/112355c01.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/112355c01.png"), listOf("898788")),
    WheelRim("18976", "Wheel 18 x 12 with Axle Hole and Stud", 18.0, 12.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6102594.jpg", "https://cdn.rebrickable.com/media/parts/elements/6104403.jpg", "https://cdn.rebrickable.com/media/parts/elements/6177508.jpg", "https://cdn.rebrickable.com/media/parts/elements/6173935.jpg", "https://cdn.rebrickable.com/media/parts/elements/6132265.jpg"), listOf("898788", "05131D", "237841", "AA7F2E", "FFFFFF", "F2CD37", "C91A09", "FE8A18")),
    WheelRim("66727", "Wheel 18 x 12 with Pin Hole and Stud", 18.0, 12.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6290263.jpg", "https://cdn.rebrickable.com/media/parts/elements/6290261.jpg", "https://cdn.rebrickable.com/media/parts/elements/6290262.jpg", "https://cdn.rebrickable.com/media/parts/elements/6365808.jpg", "https://cdn.rebrickable.com/media/parts/elements/6554496.jpg"), listOf("05131D", "898788", "FFFFFF", "AA7F2E", "6C6E68", "FF698F", "CA4C0B", "3F3691", "C91A09")),
    WheelRim("30285", "Wheel 18 x 14 with Tread Small Hub", 18.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/15/30285.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/30285.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/30285.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/30285.png", "https://cdn.rebrickable.com/media/parts/elements/4153836.jpg"), listOf("FFFFFF", "F2CD37", "A0A5A9", "9BA19D", "C91A09", "6C6E68", "05131D", "FE8A18", "237841", "0055BF")),
    WheelRim("51377", "Wheel 18 x 14 Spoked", 18.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/80/51377.png", "https://cdn.rebrickable.com/media/parts/ldraw/297/51377.png", "https://cdn.rebrickable.com/media/parts/elements/51569301.jpg", "https://cdn.rebrickable.com/media/parts/elements/4493340.jpg", "https://cdn.rebrickable.com/media/parts/elements/4277184.jpg"), listOf("A5A9B4", "AA7F2E", "E4CD9E", "05131D", "A0A5A9", "DBAC34")),
    WheelRim("55889", "Wheel 18 x 14 with Pin Hole", 18.0, 14.0, false, listOf("5253", "55889"), listOf("https://cdn.rebrickable.com/media/parts/elements/6273330.jpg", "https://cdn.rebrickable.com/media/parts/elements/6482581.jpg", "https://cdn.rebrickable.com/media/parts/elements/6403912.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/55889.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5253.png"), listOf("05131D", "AA7F2E")),
    WheelRim("55981", "Wheel 18 x 14 with Pin Hole, Fake Bolts and Shallow Spokes", 18.0, 14.0, false, listOf("55981", "55981c01"), listOf("https://cdn.rebrickable.com/media/parts/elements/4299119.jpg", "https://cdn.rebrickable.com/media/parts/elements/4500394.jpg", "https://cdn.rebrickable.com/media/parts/elements/4490141.jpg", "https://cdn.rebrickable.com/media/parts/elements/4490142.jpg", "https://cdn.rebrickable.com/media/parts/elements/4495991.jpg"), listOf("A0A5A9", "05131D", "FFFFFF", "F2CD37", "AA7F2E", "C91A09", "6C6E68", "3F3691", "0055BF", "A5A9B4", "9B9A5A", "FE8A18", "BBE90B")),
    WheelRim("55982", "Wheel 18mm x 14mm with Axle Hole, Fake Bolts and Shallow Spokes", 18.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4490127.jpg", "https://cdn.rebrickable.com/media/parts/elements/4517737.jpg", "https://cdn.rebrickable.com/media/parts/elements/4490128.jpg", "https://cdn.rebrickable.com/media/parts/elements/4570807.jpg", "https://cdn.rebrickable.com/media/parts/elements/6294526.jpg"), listOf("A0A5A9", "05131D", "FFFFFF", "C91A09", "DBAC34", "898788", "078BC9")),
    WheelRim("4288", "Wheel Balloon with Axle Hole", 20.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/4288.png", "https://cdn.rebrickable.com/media/parts/elements/4113076.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/4288.png"), listOf("05131D")),
    WheelRim("6582", "Wheel 20 x 30 Balloon Medium", 20.0, 30.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/14/6582.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/6582.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/6582.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/6582.png", "https://cdn.rebrickable.com/media/parts/ldraw/462/6582.png"), listOf("F2CD37", "FFFFFF", "A0A5A9", "9BA19D", "FFA70B", "008F9B", "81007B")),
    WheelRim("24314", "Wheel Wheelchair with Fixed Black Hard Rubber Tire, with Clip Hole", 21.0, 2.0, true, listOf("24314c01", "24314c02"), listOf("https://cdn.rebrickable.com/media/parts/elements/6154086.jpg", "https://cdn.rebrickable.com/media/parts/elements/6334175.jpg", "https://cdn.rebrickable.com/media/parts/elements/6372616.jpg", "https://cdn.rebrickable.com/media/parts/elements/6503208.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/47/24314c01.png"), listOf("FCFCFC", "D9E4A7", "05131D")),
    WheelRim("6600", "Wheel 21 x 4 with Spokes with Black Tire", 21.0, 4.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6508264.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/6600pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/6600pat0001.png"), listOf("6C6E68")),
    WheelRim("7834", "Wheel, Sport 21 x 11", 21.0, 11.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6610986.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/383/7834.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7834.png"), listOf("E0E0E0")),
    WheelRim("32193", "Wheel Flat with Axle Hole", 21.0, 13.8, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32193.png", "https://cdn.rebrickable.com/media/parts/elements/4117062.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32193.png"), listOf("05131D")),
    WheelRim("6118", "Wheel Hard Plastic Small (22mm D. x 24mm)", 22.0, 24.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4106928.jpg", "https://cdn.rebrickable.com/media/parts/elements/6124924.jpg", "https://cdn.rebrickable.com/media/parts/elements/4505861.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/6118.png", "https://cdn.rebrickable.com/media/parts/elements/4520122.jpg"), listOf("05131D", "3E3C39", "FE8A18", "FFFFFF", "C91A09", "0055BF", "9BA19D", "720E0F")),
    WheelRim("74214", "Wheel Rim 24 x 7 with Black Tyre", 24.0, 7.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6639402.jpg", "https://cdn.rebrickable.com/media/parts/elements/6336638.jpg", "https://cdn.rebrickable.com/media/parts/elements/6344199.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/74214.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/74214.png"), listOf("FFFFFF", "A0A5A9", "AA7F2E")),
    WheelRim("72206", "Wheel Rim 24 x 12 with Black Tyre", 24.0, 12.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6336858.jpg", "https://cdn.rebrickable.com/media/parts/elements/6337780.jpg", "https://cdn.rebrickable.com/media/parts/elements/6438086.jpg", "https://cdn.rebrickable.com/media/parts/elements/6496807.jpg", "https://cdn.rebrickable.com/media/parts/elements/6452829.jpg"), listOf("05131D", "3E3C39", "898788", "6C6E68", "923978", "BBE90B", "C91A09", "AA7F2E", "F2CD37")),
    WheelRim("105162", "Wheel Rim 24 x 13.4 with Black Slick Tyre [Hard Rubber]", 24.0, 13.4, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6634916.jpg", "https://cdn.rebrickable.com/media/parts/elements/6531932.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/105162.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/105162.png"), listOf("05131D", "FFFFFF")),
    WheelRim("7056", "Wheel Rim 24 x 13.4 with Black Slick Tyre [Soft Rubber]", 24.0, 13.4, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6597150.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/7056.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7056.png"), listOf("898788")),
    WheelRim("2994", "Wheel Rim 24 x 14 VR with Center Axle Hole", 24.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/299401.jpg", "https://cdn.rebrickable.com/media/parts/elements/299424.jpg", "https://cdn.rebrickable.com/media/parts/elements/4111951.jpg", "https://cdn.rebrickable.com/media/parts/elements/4163756.jpg", "https://cdn.rebrickable.com/media/parts/elements/4211749.jpg"), listOf("FFFFFF", "F2CD37", "05131D", "9BA19D", "A0A5A9", "6D6E5C", "FE8A18", "E4CD9E", "C91A09", "583927", "237841", "0055BF")),
    WheelRim("110100", "Wheel Rim 24 x 14.9 Wide with Black Slick Tyre", 24.0, 14.9, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6591210.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/297/110100.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/110100.png"), listOf("AA7F2E")),
    WheelRim("7057", "Wheel Rim 24 x 15 with Black Slick Tyre [Soft Rubber]", 24.0, 15.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/256/7057.png"), emptyList(), R.drawable.part_7057),
    WheelRim("6278", "Wheel 24 x 20 with Black Tire", 24.0, 20.0, true, listOf("6278pat0001", "6278pat0002", "6278pat0003", "6278pat0004"), listOf("https://cdn.rebrickable.com/media/parts/elements/6524453.jpg", "https://cdn.rebrickable.com/media/parts/elements/6524454.jpg", "https://cdn.rebrickable.com/media/parts/elements/6524455.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6278pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/6278pat0002.png"), listOf("05131D", "0055BF", "F8BB3D", "AA7F2E")),
    WheelRim("3739", "Wheel 24 x 43 Technic", 24.0, 43.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/3739.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/3739.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/3739.png", "https://cdn.rebrickable.com/media/parts/elements/4248525.jpg", "https://cdn.rebrickable.com/media/parts/elements/4248523.jpg"), listOf("9BA19D", "FFFFFF", "F2CD37", "05131D")),
    WheelRim("2470", "Wheel Wagon Small (27mm D.)", 27.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/6/2470.png", "https://cdn.rebrickable.com/media/parts/elements/4159392.jpg", "https://cdn.rebrickable.com/media/parts/elements/247025.jpg", "https://cdn.rebrickable.com/media/parts/elements/247026.jpg", "https://cdn.rebrickable.com/media/parts/elements/247028.jpg"), listOf("583927", "05131D", "237841", "0055BF", "F2CD37", "E4CD9E", "9BA19D", "FFFFFF", "C91A09", "6D6E5C")),
    WheelRim("41179", "Rim 30 mm with 4 Pin Holes", 30.0, null, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6264181.jpg", "https://cdn.rebrickable.com/media/parts/elements/6292949.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/297/41179.png", "https://cdn.rebrickable.com/media/parts/ldraw/179/41179.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/41179.png"), listOf("AA7F2E", "898788")),
    WheelRim("2695", "Wheel 30 x 13 Model Team", 30.0, 13.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/269501.jpg", "https://cdn.rebrickable.com/media/parts/elements/4141535.jpg", "https://cdn.rebrickable.com/media/parts/elements/4212501.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/0/2695.png", "https://cdn.rebrickable.com/media/parts/elements/4211643.jpg"), listOf("FFFFFF", "9BA19D", "F2CD37", "05131D", "A0A5A9", "720E0F", "008F9B", "FFA70B", "A5A9B4", "0055BF", "C91A09", "6D6E5C", "237841", "E4CD9E", "583927", "0A3463")),
    WheelRim("56904", "Wheel 30 x 14", 30.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4539270.jpg", "https://cdn.rebrickable.com/media/parts/elements/4541318.jpg", "https://cdn.rebrickable.com/media/parts/elements/6251174.jpg", "https://cdn.rebrickable.com/media/parts/elements/6191986.jpg", "https://cdn.rebrickable.com/media/parts/elements/6064711.jpg"), listOf("FFFFFF", "A0A5A9", "05131D", "720E0F", "F2CD37", "078BC9", "898788", "A5A9B4", "6C6E68", "0055BF", "DBAC34", "AA7F2E")),
    WheelRim("8093", "Wheel Sport 30 x 14", 30.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6595778.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/8093.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/8093.png"), listOf("A0A5A9")),
    WheelRim("4266", "Wheel 20 x 30 Technic", 30.0, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/4266.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/4266.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/4266.png", "https://cdn.rebrickable.com/media/parts/elements/4107462.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/4/4266.png"), listOf("9BA19D", "F2CD37", "FFFFFF", "05131D", "C91A09", "0055BF", "E0E0E0", "A0A5A9", "237841", "6D6E5C", "E4CD9E", "583927")),
    WheelRim("42716", "Wheel 30 x 20 5-Spoke", 30.0, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6250349.jpg", "https://cdn.rebrickable.com/media/parts/elements/6339150.jpg", "https://cdn.rebrickable.com/media/parts/elements/6530925.jpg", "https://cdn.rebrickable.com/media/parts/elements/6609660.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/42716.png"), listOf("898788", "05131D", "BBE90B", "A5A9B4")),
    WheelRim("6115", "Wheel 30 x 20 with Black Tire", 30.0, 20.0, true, listOf("6115pat0001", "6115pat0002", "6115pat0003"), listOf("https://cdn.rebrickable.com/media/parts/elements/6524452.jpg", "https://cdn.rebrickable.com/media/parts/elements/6551100.jpg", "https://cdn.rebrickable.com/media/parts/elements/6524450.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/6115pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/6115pat0002.png"), listOf("F2CD37", "C91A09", "E4CD9E", "898788")),
    WheelRim("66155", "Wheel 30 x 20 with Center Axle Holes", 30.0, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6305023.jpg", "https://cdn.rebrickable.com/media/parts/elements/6294647.jpg", "https://cdn.rebrickable.com/media/parts/elements/6296959.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/297/66155.png", "https://cdn.rebrickable.com/media/parts/ldraw/179/66155.png"), listOf("AA7F2E", "898788", "4B9F4A")),
    WheelRim("7655", "Wheel 30 x 20", 30.0, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6623736.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7655.png"), listOf("05131D")),
    WheelRim("6580", "Wheel 43.2 x 28 Balloon Small", 30.0, 22.5, false, listOf("6580", "6580a"), listOf("https://cdn.rebrickable.com/media/parts/elements/4106354.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/6580b.png", "https://cdn.rebrickable.com/media/parts/elements/4106353.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/6580b.png", "https://cdn.rebrickable.com/media/parts/elements/4101749.jpg"), listOf("F2CD37", "FFFFFF", "9BA19D", "A0A5A9", "C91A09", "6C6E68", "BBE90B")),
    WheelRim("32146", "Wheel 30.4 x 14 Solid Smooth", 30.4, 14.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4120425.jpg", "https://cdn.rebrickable.com/media/parts/elements/4141715.jpg", "https://cdn.rebrickable.com/media/parts/elements/4141714.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32146.png", "https://cdn.rebrickable.com/media/parts/ldraw/22/32146.png"), listOf("05131D", "81007B", "008F9B", "0055BF", "F2CD37", "FFFFFF", "C91A09")),
    WheelRim("44292", "Wheel 30.4 x 20 with 3 Pinholes", 30.4, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/44292.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/44292.png", "https://cdn.rebrickable.com/media/parts/ldraw/80/44292.png", "https://cdn.rebrickable.com/media/parts/elements/4184287.jpg", "https://cdn.rebrickable.com/media/parts/elements/4211809.jpg"), listOf("9BA19D", "A0A5A9", "A5A9B4", "FE8A18", "F08F1C")),
    WheelRim("54087", "Wheel 30.4 x 20 without Pinholes and with Unreinforced Rim", 30.4, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/photos/0/54087-0-bc1199d2-b02d-49c7-accc-df15d589998f.jpg", "https://cdn.rebrickable.com/media/parts/photos/25/54087-25-cad1540a-e9b0-4d3b-a873-93f19cffedec.jpg", "https://cdn.rebrickable.com/media/parts/elements/4284947.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/54087.png", "https://cdn.rebrickable.com/media/parts/ldraw/25/54087.png"), listOf("05131D", "FE8A18", "A0A5A9")),
    WheelRim("56145", "Wheel 30.4 x 20 without Pinholes, with Reinforced Rim", 30.4, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4299389.jpg", "https://cdn.rebrickable.com/media/parts/elements/4297210.jpg", "https://cdn.rebrickable.com/media/parts/elements/4648531.jpg", "https://cdn.rebrickable.com/media/parts/elements/4496197.jpg", "https://cdn.rebrickable.com/media/parts/elements/6106303.jpg"), listOf("05131D", "A0A5A9", "AA7F2E", "FFFFFF", "898788", "F2CD37", "C91A09", "FE8A18", "EBD800", "582A12", "BBE90B", "3F3691", "F8BB3D", "FFF03A", "C870A0", "36AEBF", "078BC9", "DBAC34", "0055BF", "9BA19D")),
    WheelRim("5650", "Wheel 30.4 x 20 with 5 Holes", 30.4, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6481570.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/5650.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5650.png"), listOf("898788")),
    WheelRim("7301", "Wheel 30.4 x 20, 6 Spokes", 30.4, 20.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6550931.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/7301.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7301.png"), listOf("A0A5A9")),
    WheelRim("60208", "Wheel 31 x 15 Technic, 7 Pin Holes", 31.4, 16.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4511007.jpg", "https://cdn.rebrickable.com/media/parts/elements/4549886.jpg", "https://cdn.rebrickable.com/media/parts/elements/4512751.jpg", "https://cdn.rebrickable.com/media/parts/elements/4513904.jpg", "https://cdn.rebrickable.com/media/parts/elements/4512750.jpg"), listOf("A0A5A9", "6C6E68", "FFFFFF", "720E0F", "0A3463", "F2CD37", "958A73", "05131D", "C91A09", "352100", "FE8A18", "F8BB3D", "582A12", "0055BF", "BBE90B", "E4CD9E")),
    WheelRim("4489", "Wheel Wagon Large (33mm D.), Hole Notched for Wheels Holder Pin", 33.0, null, true, listOf("4489a", "4489b"), listOf("https://cdn.rebrickable.com/media/parts/elements/4211279.jpg", "https://cdn.rebrickable.com/media/parts/elements/4174039.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/6/4489a.png", "https://cdn.rebrickable.com/media/parts/elements/6093573.jpg", "https://cdn.rebrickable.com/media/parts/elements/4161036.jpg"), listOf("582A12", "583927", "AA7F2E", "05131D", "3E3C39", "A0A5A9", "ADC3C0", "FFFFFF", "9BA19D", "C91A09", "6D6E5C", "237841", "F2CD37", "0055BF", "E4CD9E")),
    WheelRim("35", "Wheel Spoked Large", 35.0, 8.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/35.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/35.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/35.png"), listOf("C91A09", "FFFFFF")),
    WheelRim("715", "Wheel Old with 12 Studs", 35.0, 8.0, false, listOf("715", "715a"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/4/715.png", "https://cdn.rebrickable.com/media/parts/photos/4/715a-4-44ddb2fe-16e6-4d88-b041-f50547c5685b.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/4/715a.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/715.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/715a.png"), listOf("C91A09")),
    WheelRim("2593", "Wheel Hard Plastic Medium (35mm D. x 31mm)", 35.0, 31.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2593.png", "https://cdn.rebrickable.com/media/parts/ldraw/1/2593.png", "https://cdn.rebrickable.com/media/parts/ldraw/4/2593.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/2593.png", "https://cdn.rebrickable.com/media/parts/ldraw/2/2593.png"), listOf("05131D", "0055BF", "C91A09", "F2CD37", "237841", "9BA19D")),
    WheelRim("3486", "Wheel Hard Plastic Large, D.36, with 4 Studs", 36.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6440829.jpg", "https://cdn.rebrickable.com/media/parts/elements/6430993.jpg", "https://cdn.rebrickable.com/media/parts/elements/6524885.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3486.png", "https://cdn.rebrickable.com/media/parts/ldraw/322/3486.png"), listOf("05131D", "36AEBF", "0055BF")),
    WheelRim("44293", "Wheel 36.8 x 14 ZR with Axle Hole, 3 Pin Holes, and Black Rubber Tyre Glued On", 36.8, 14.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/44293.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/44293.png", "https://cdn.rebrickable.com/media/parts/elements/4270685.jpg", "https://cdn.rebrickable.com/media/parts/elements/4275422.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/44293c01.png"), listOf("9BA19D", "A0A5A9")),
    WheelRim("6595", "Wheel 49.6 x 28 VR (36.8 x 26) with Axle Hole", 36.8, 26.0, false, listOf("22253", "6595"), listOf("https://cdn.rebrickable.com/media/parts/elements/4179486.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/22253.png", "https://cdn.rebrickable.com/media/parts/elements/4179488.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/80/22253.png", "https://cdn.rebrickable.com/media/parts/elements/4163403.jpg"), listOf("FFFFFF", "F2CD37", "A5A9B4", "9BA19D", "6D6E5C", "9CA3A8")),
    WheelRim("7274", "Wheel with Tyre Smooth, 37 x 3", 37.0, 3.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6534708.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/272/7274.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7274.png"), listOf("0A3463")),
    WheelRim("1148", "Wheel Hard Plastic, Treaded with 7 Pin Holes, Inner Ring (37mm D. x 22mm)", 37.0, 22.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6445222.jpg", "https://cdn.rebrickable.com/media/parts/elements/6472788.jpg", "https://cdn.rebrickable.com/media/parts/elements/6587603.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/87/1148.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/1148.png"), listOf("3E3C39", "FFFFFF")),
    WheelRim("2148", "Wheel 37mm D. x 22mm, Pin Hole", 37.0, 22.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6413638.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2148.png"), listOf("05131D")),
    WheelRim("22410", "Wheel Hard Plastic, Treaded with 7 Pin Holes (37mm D. x 22mm)", 37.0, 22.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6122170.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/87/22410.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/22410.png"), listOf("3E3C39")),
    WheelRim("68327", "Wheel 41 x 15", 41.0, 15.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6303442.jpg", "https://cdn.rebrickable.com/media/parts/elements/6462460.jpg", "https://cdn.rebrickable.com/media/parts/elements/6466803.jpg", "https://cdn.rebrickable.com/media/parts/elements/6465444.jpg", "https://cdn.rebrickable.com/media/parts/elements/6554417.jpg"), listOf("A0A5A9", "A95500", "FFFFFF", "6C6E68", "6074A1", "0055BF", "F2CD37", "05131D", "C91A09", "A0BCAC")),
    WheelRim("30324", "Wheel Hard Plastic Spoked", 42.5, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4121697.jpg", "https://cdn.rebrickable.com/media/parts/elements/4142996.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/30324.png", "https://cdn.rebrickable.com/media/parts/elements/4260051.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/30324.png"), listOf("05131D", "9BA19D", "FFFFFF")),
    WheelRim("33211", "Wheel Wagon Huge (43mm D.)", 43.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4143343.jpg", "https://cdn.rebrickable.com/media/parts/elements/4625993.jpg", "https://cdn.rebrickable.com/media/parts/elements/4636279.jpg", "https://cdn.rebrickable.com/media/parts/elements/4494069.jpg", "https://cdn.rebrickable.com/media/parts/elements/4129867.jpg"), listOf("6D6E5C", "582A12", "05131D", "9CA3A8", "0055BF", "AA7F2E", "3F3691", "958A73", "6C6E68")),
    WheelRim("65834", "Wheel 43 x 14 with 4 Spokes, Axle Hole, and Black Integral Tire", 43.0, 14.0, true, listOf("65834pat0001", "65834pat0002"), listOf("https://cdn.rebrickable.com/media/parts/elements/6482584.jpg", "https://cdn.rebrickable.com/media/parts/elements/6549408.jpg", "https://cdn.rebrickable.com/media/parts/elements/6395295.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/353/65834pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/353/65834pat0002.png"), listOf("FF698F", "3E3C39", "AA7F2E", "FFFFFF")),
    WheelRim("86652", "Wheel 43.2 x 18 with Flush Axle Stem", 43.2, 18.0, false, listOf("32020", "86652"), listOf("https://cdn.rebrickable.com/media/parts/elements/4551421.jpg", "https://cdn.rebrickable.com/media/parts/elements/4496707.jpg", "https://cdn.rebrickable.com/media/parts/elements/4107789.jpg", "https://cdn.rebrickable.com/media/parts/elements/6423381.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/32020.png"), listOf("A0A5A9", "FFFFFF", "A0BCAC", "F2CD37", "A5A9B4", "C91A09")),
    WheelRim("41896", "Wheel 43.2 x 26 Technic Racing Small with 3 Pinholes", 43.2, 26.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4211788.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/14/41896.png", "https://cdn.rebrickable.com/media/parts/elements/4180144.jpg", "https://cdn.rebrickable.com/media/parts/elements/4498353.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/0/41896.png"), listOf("A0A5A9", "F2CD37", "9BA19D", "FFFFFF", "05131D", "AA7F2E", "720E0F", "BBE90B", "9CA3A8")),
    WheelRim("56908", "Wheel 43.2 x 26 Technic Racing Small with 6 Pinholes", 43.2, 26.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4644088.jpg", "https://cdn.rebrickable.com/media/parts/elements/4634091.jpg", "https://cdn.rebrickable.com/media/parts/elements/6326764.jpg", "https://cdn.rebrickable.com/media/parts/elements/6331047.jpg", "https://cdn.rebrickable.com/media/parts/elements/4644087.jpg"), listOf("05131D", "A0A5A9", "AA7F2E", "FFFFFF", "F2CD37", "F8BB3D", "BBE90B", "C91A09", "4B9F4A", "0055BF", "720E0F", "0A3463")),
    WheelRim("100942", "Wheel 49.5 Mars Rover with Flat Silver Spokes", 49.5, null, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6414501.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/179/100942pat0001.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/100942pat0001.png"), listOf("898788")),
    WheelRim("105645", "Wheel Rim 50 with Black Slick Tyre", 50.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6464551.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/105645pat0001.png"), listOf("05131D")),
    WheelRim("2515", "Wheel Hard Plastic Large (54mm D. x 30mm)", 54.0, 30.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4265294.jpg", "https://cdn.rebrickable.com/media/parts/elements/4106929.jpg", "https://cdn.rebrickable.com/media/parts/elements/6120917.jpg", "https://cdn.rebrickable.com/media/parts/elements/4168954.jpg", "https://cdn.rebrickable.com/media/parts/elements/4504602.jpg"), listOf("6C6E68", "05131D", "3E3C39", "9BA19D", "FE8A18", "FFFFFF", "3F3691", "0055BF", "A0A5A9")),
    WheelRim("33212", "Wheel Wagon Giant (56mm D., 7 Studs Dia.)", 56.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4129868.jpg", "https://cdn.rebrickable.com/media/parts/elements/4625247.jpg", "https://cdn.rebrickable.com/media/parts/elements/6212675.jpg", "https://cdn.rebrickable.com/media/parts/elements/4287896.jpg", "https://cdn.rebrickable.com/media/parts/elements/4548975.jpg"), listOf("0055BF", "AA7F2E", "AA7D55", "3F3691", "582A12", "958A73", "3E3C39")),
    WheelRim("116664", "Wheel 56 x 13 with Axle Hole, Bugatti Type 35", 56.0, 13.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6616715.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/80/116664.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/116664.png"), listOf("A5A9B4")),
    WheelRim("7877", "Wheel 56 x 13 with Spokes", 56.0, 13.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6575789.jpg", "https://cdn.rebrickable.com/media/parts/elements/6635719.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7877.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/7877.png"), listOf("05131D", "A0A5A9")),
    WheelRim("55817", "Wheel Wagon Viking with 12 Holes [7 Studs Diameter]", 56.0, 22.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4490374.jpg", "https://cdn.rebrickable.com/media/parts/elements/4519210.jpg", "https://cdn.rebrickable.com/media/parts/elements/4499580.jpg", "https://cdn.rebrickable.com/media/parts/elements/6192356.jpg", "https://cdn.rebrickable.com/media/parts/elements/6192358.jpg"), listOf("6C6E68", "05131D", "C91A09", "FFFFFF", "720E0F", "CA4C0B", "3F3691", "A0A5A9", "898788")),
    WheelRim("15038", "Wheel 56 x 34 Technic Racing Medium with 6 Pin Holes", 56.0, 34.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6061050.jpg", "https://cdn.rebrickable.com/media/parts/elements/6065490.jpg", "https://cdn.rebrickable.com/media/parts/elements/6149984.jpg", "https://cdn.rebrickable.com/media/parts/elements/6045310.jpg", "https://cdn.rebrickable.com/media/parts/elements/6435769.jpg"), listOf("05131D", "F2CD37", "C91A09", "A0A5A9", "3E3C39")),
    WheelRim("44772", "Wheel 56 x 34 Technic Racing Medium with 3 Pin Holes", 56.0, 34.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4211845.jpg", "https://cdn.rebrickable.com/media/parts/elements/4262086.jpg", "https://cdn.rebrickable.com/media/parts/elements/4193457.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/44772.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/44772.png"), listOf("A0A5A9", "05131D", "9BA19D")),
    WheelRim("49294", "Wheel 56 x 34 Technic Racing Medium with 6 Pin Holes, Open Spokes", 56.0, 34.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6257076.jpg", "https://cdn.rebrickable.com/media/parts/elements/6353795.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/49294.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/49294.png"), listOf("05131D", "A0A5A9")),
    WheelRim("39367", "Wheel 57 x 14 with 4 Spokes with 2 Holes and Integral Tire [Plain]", 57.0, 14.0, true, listOf("39367", "39367pat0001", "39367pat0002"), listOf("https://cdn.rebrickable.com/media/parts/elements/6460453.jpg", "https://cdn.rebrickable.com/media/parts/elements/6287602.jpg", "https://cdn.rebrickable.com/media/parts/elements/6305509.jpg", "https://cdn.rebrickable.com/media/parts/elements/6287607.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/39367.png"), listOf("05131D", "C91A09", "FFFFFF")),
    WheelRim("2903", "Wheel 61.6 x 13.6 Motorcycle", 61.6, 13.6, false, listOf("2903", "2903c01"), listOf("https://cdn.rebrickable.com/media/parts/elements/290301.jpg", "https://cdn.rebrickable.com/media/parts/elements/4580588.jpg", "https://cdn.rebrickable.com/media/parts/elements/4168951.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/2903.png", "https://cdn.rebrickable.com/media/parts/elements/6247407.jpg"), listOf("FFFFFF", "6C6E68", "720E0F", "A0A5A9", "3E3C39", "FE8A18", "05131D", "E4CD9E", "C91A09", "F2CD37")),
    WheelRim("64711", "Wheel Hard Plastic with Small Cleats", 62.0, null, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4538781.jpg", "https://cdn.rebrickable.com/media/parts/elements/6007027.jpg", "https://cdn.rebrickable.com/media/parts/elements/4540299.jpg", "https://cdn.rebrickable.com/media/parts/elements/6250304.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/64711.png"), listOf("05131D", "6C6E68", "FE8A18", "3E3C39")),
    WheelRim("27254", "Wheel Hard Plastic with Large Cleats and Flanges (Rock Design)", 62.0, 40.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6166866.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/27254.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/27254.png"), listOf("6C6E68")),
    WheelRim("56424", "Wheel 62 x 46 Technic Racing Large", 62.0, 46.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/80/22969a.png", "https://cdn.rebrickable.com/media/parts/elements/4141516.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/80/56424.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/56424.png"), listOf("A5A9B4")),
    WheelRim("84772", "Wheel 62.3 x 20.3 Motorcycle [Plain]", 62.3, 20.3, false, listOf("84772", "84772pat0001"), listOf("https://cdn.rebrickable.com/media/parts/elements/6523049.jpg", "https://cdn.rebrickable.com/media/parts/elements/6483729.jpg", "https://cdn.rebrickable.com/media/parts/elements/6375447.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/84772.png", "https://cdn.rebrickable.com/media/parts/ldraw/72/84772pat0001.png"), listOf("6C6E68", "A0A5A9")),
    WheelRim("23800", "Wheel 62.3 x 42 Technic Racing Large", 62.3, 42.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6144001.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/23800.png"), listOf("05131D")),
    WheelRim("68577", "Wheel 62.3 x 42 Lamborghini", 62.3, 42.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6306718.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/82/68577.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/68577.png"), listOf("DBAC34")),
    WheelRim("35187", "Wheel 62.3 x 42 Technic Racing Large with Silver Outline", 62.3, 42.0, false, listOf("35187pb01", "37383"), emptyList(), listOf("0D325B")),
    WheelRim("32004", "Wheel 68.8 x 24 Model Team Type 1 [Circle Holes around Wheel Ring]", 68.8, 24.0, false, listOf("32004a", "32004b"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/7/32004a.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/32004b.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/32004a.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/32004b.png"), listOf("9BA19D")),
    WheelRim("44777", "Wheel 68.8 x 36 ZR Solid Smooth", 68.8, 36.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/photos/0/44777-0-6cc5983d-75c8-4153-90dd-86236d84ddcf.jpg", "https://cdn.rebrickable.com/media/parts/elements/4198419.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/44777.png"), listOf("05131D")),
    WheelRim("2996", "Wheel 68.8 x 40 Balloon Large", 68.8, 40.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/15/2996.png", "https://cdn.rebrickable.com/media/parts/ldraw/14/2996.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/2996.png", "https://cdn.rebrickable.com/media/parts/elements/299601.jpg", "https://cdn.rebrickable.com/media/parts/elements/4107746.jpg"), listOf("FFFFFF", "F2CD37", "9BA19D", "A0A5A9")),
    WheelRim("32057", "Wheel 70 x 14 mm Futuristic", 70.0, 14.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/80/32057.png", "https://cdn.rebrickable.com/media/parts/elements/4112876.jpg", "https://cdn.rebrickable.com/media/parts/elements/4113081.jpg", "https://cdn.rebrickable.com/media/parts/elements/4191008.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/32057.png"), listOf("A5A9B4", "9BA19D", "9CA3A8")),
    WheelRim("32077", "Wheel 70 x 28 mm Futuristic", 70.0, 28.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/80/32077.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/32077.png", "https://cdn.rebrickable.com/media/parts/elements/4119223.jpg", "https://cdn.rebrickable.com/media/parts/elements/4113082.jpg", "https://cdn.rebrickable.com/media/parts/elements/4140330.jpg"), listOf("A5A9B4", "FFFFFF", "BBE90B", "9CA3A8", "9BA19D", "FE8A18")),
    WheelRim("2573", "Wheel Hard Plastic Giant (71mm D. x 47mm)", 71.0, 47.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2573.png", "https://cdn.rebrickable.com/media/parts/ldraw/25/2573.png", "https://cdn.rebrickable.com/media/parts/elements/4295565.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/2573.png", "https://cdn.rebrickable.com/media/parts/elements/4508724.jpg"), listOf("05131D", "FE8A18", "A0A5A9", "9BA19D", "237841")),
    WheelRim("51378", "Wheel Technic Street Bike", 74.8, 20.4, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/71/51378.png", "https://cdn.rebrickable.com/media/parts/elements/4263437.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/51378.png"), listOf("A0A5A9")),
    WheelRim("46334", "Wheel 75 x 17 Motorcycle", 75.0, 17.0, false, listOf("46334", "88517"), listOf("https://cdn.rebrickable.com/media/parts/elements/6176748.jpg", "https://cdn.rebrickable.com/media/parts/elements/6409584.jpg", "https://cdn.rebrickable.com/media/parts/elements/4658051.jpg", "https://cdn.rebrickable.com/media/parts/elements/6268590.jpg", "https://cdn.rebrickable.com/media/parts/elements/4568006.jpg"), listOf("05131D", "A0A5A9", "6C6E68", "FCFCFC", "AA7F2E", "3F3691", "F08F1C", "36AEBF")),
    WheelRim("5428", "Wheel 75 x 41 McLaren P1", 75.0, 41.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6470764.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/87/5428.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/5428.png"), listOf("3E3C39")),
    WheelRim("7444", "Wheel 75 x 41 Koenigsegg Right", 75.0, 41.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6546504.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/87/7444.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7444.png"), listOf("3E3C39")),
    WheelRim("7783", "Wheel 75 x 41 Koenigsegg Left", 75.0, 41.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6569660.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/87/7783.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7783.png"), listOf("3E3C39")),
    WheelRim("80280", "Wheel 75 x 41 Ferrari Daytona #1 (Left)", 75.0, 41.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6327540.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/80/80280.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/80280.png"), listOf("A5A9B4")),
    WheelRim("80281", "Wheel 75 x 41 Ferrari Daytona #2 (Right)", 75.0, 41.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6327546.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/80/80281.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/80281.png"), listOf("A5A9B4")),
    WheelRim("2998", "Wheel 81.6 x 34 Six Spoke", 81.6, 34.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/15/2998.png", "https://cdn.rebrickable.com/media/parts/elements/299801.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2998.png"), listOf("FFFFFF")),
    WheelRim("32197", "Wheel 81.6 x 34 ZR Three Spoke Swirl", 81.6, 34.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/80/32197.png", "https://cdn.rebrickable.com/media/parts/elements/4124086.jpg", "https://cdn.rebrickable.com/media/parts/elements/4121639.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/32197.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/32197.png"), listOf("A5A9B4", "9BA19D")),
    WheelRim("49295", "Wheel 88 x 14 with 4 Spokes with 4 Holes, 4 Inserts and Integral Tire [Plain]", 88.0, 14.0, true, listOf("49295", "49295pat0001", "49295pat0002", "49295pat0003"), listOf("https://cdn.rebrickable.com/media/parts/elements/6261593.jpg", "https://cdn.rebrickable.com/media/parts/elements/6287605.jpg", "https://cdn.rebrickable.com/media/parts/elements/6483506.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/49295.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/49295pat0001.png"), listOf("05131D", "FFFFFF", "AA7F2E")),
    WheelRim("71720", "Wheel 107.1 x 24 Motorcycle", 107.1, 24.0, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6330595.jpg", "https://cdn.rebrickable.com/media/parts/elements/6416089.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/71720.png", "https://cdn.rebrickable.com/media/parts/ldraw/1/71720.png"), listOf("05131D", "0055BF")),
    WheelRim("59521", "Wheel Hard Plastic Spoked Giant Thin 160 x 28", 160.0, 28.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4505520.jpg", "https://cdn.rebrickable.com/media/parts/elements/4545113.jpg", "https://cdn.rebrickable.com/media/parts/elements/4545216.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/27/59521.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/59521.png"), listOf("BBE90B", "05131D")),
    WheelRim("11094", "Wheel Hard Plastic, Treaded with 7 Pin Holes and 6 Small Holes", 62.2, 29.6, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6019988.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/11094.png"), listOf("05131D")),
    WheelRim("112175", "Wheel with 4 Spokes with 2 Holes, 4 Inserts and Black Integral Tire", 62.0, 14.3, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6598038.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/112175pat0001.png"), listOf("05131D")),
    WheelRim("4720", "Wheel Bicycle without Tire", 14.4, 3.2, false, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/47/4720.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4720.png"), listOf("FCFCFC")),
    WheelRim("6230", "Tyre Smooth Small with White Hollow Fixed Center (Space Shuttle Wheel)", 11.0, 4.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/6230.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/6230.png"), listOf("05131D")),
    WheelRim("64712", "Wheel Hard Plastic with Small Cleats and Flanges", 62.0, 32.0, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4538782.jpg", "https://cdn.rebrickable.com/media/parts/elements/6208834.jpg", "https://cdn.rebrickable.com/media/parts/elements/6094081.jpg", "https://cdn.rebrickable.com/media/parts/elements/4540178.jpg", "https://cdn.rebrickable.com/media/parts/elements/4540177.jpg"), listOf("05131D", "3E3C39", "898788", "6C6E68", "FE8A18", "9B9A5A", "F8BB3D", "AA7F2E", "C91A09")),
    WheelRim("7201", "Wheel Wheelchair Balloon, with Pin Hole", 17.6, 6.4, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6527056.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/71/7201.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/7201.png"), listOf("A0A5A9")),
    WheelRim("92851", "Wheel Bicycle, Fixed Black Tire", 17.0, 5.2, true, emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6503209.jpg", "https://cdn.rebrickable.com/media/parts/elements/6372618.jpg", "https://cdn.rebrickable.com/media/parts/elements/4622574.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/47/92851.png", "https://cdn.rebrickable.com/media/parts/ldraw/43/92851.png"), listOf("FCFCFC", "AEEFEC"))
)

val legoTires = listOf(
    WheelTire("3139", "Tyre 14 x 4 Smooth Small Single", 14.0, 4.0, listOf("34337", "3464", "4624"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/313926.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/15/3139b.png", "https://cdn.rebrickable.com/media/parts/elements/4114780.jpg", "https://cdn.rebrickable.com/media/parts/elements/313976.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3139.png"), listOf("05131D", "FFFFFF", "B3D7D1")),
    WheelTire("59895", "Tyre 14 x 4 Smooth Small Single [New Style]", 14.0, 4.0, listOf("34337", "3464", "4624"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4507700.jpg", "https://cdn.rebrickable.com/media/parts/elements/6541316.jpg", "https://cdn.rebrickable.com/media/parts/elements/4516843.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/59895.png", "https://cdn.rebrickable.com/media/parts/ldraw/72/59895.png"), listOf("05131D", "6C6E68")),
    WheelTire("50951", "Tyre 14 x 6 Solid Smooth", 14.0, 6.0, listOf("30838", "42610", "50944", "6683", "93593", "93594", "93595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4246901.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/50951.png"), listOf("05131D")),
    WheelTire("30028", "Tyre 14 x 9 Smooth Small Wide Slick", 14.0, 9.0, listOf("30027", "5805", "74967"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/3002826.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/30028.png"), listOf("05131D")),
    WheelTire("5809", "Tyre 14 x 11 Slick", 14.0, 11.0, listOf("5806", "6014"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6575724.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/5809.png"), listOf("05131D")),
    WheelTire("3641", "Tyre 15 x 6 Offset Tread Small", 15.0, 6.0, listOf("34337", "3464", "4624"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/364126.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3641.png"), listOf("05131D")),
    WheelTire("87414", "Tyre 15 x 6 Offset Tread Small with Band around Center", 15.0, 6.0, listOf("34337", "3464", "4624"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4578677.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/87414.png"), listOf("05131D")),
    WheelTire("51011", "Tyre 17.5 x 6 with Shallow Staggered Treads", 17.5, 6.0, listOf("30838", "42610", "50944", "6683", "93593", "93594", "93595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4168163.jpg", "https://cdn.rebrickable.com/media/parts/elements/4189252.jpg", "https://cdn.rebrickable.com/media/parts/elements/4239237.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/51011.png", "https://cdn.rebrickable.com/media/parts/ldraw/79/51011.png"), listOf("05131D", "FFFFFF")),
    WheelTire("92409", "Tyre 17.5 x 6 with Shallow Staggered Treads and Middle Band", 17.5, 6.0, listOf("30838", "42610", "50944", "6683", "93593", "93594", "93595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4617848.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/92409.png"), listOf("05131D")),
    WheelTire("6581", "Tyre 20 x 30 Balloon Medium 49.6 x 20", 20.0, 30.0, listOf("6582"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/6581.png", "https://cdn.rebrickable.com/media/parts/elements/658126.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6581.png"), listOf("05131D")),
    WheelTire("50861", "Tyre 21 x 6 City Motorcycle", 21.0, 6.0, listOf("50862"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4244953.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/50861.png"), listOf("05131D")),
    WheelTire("5813", "Tyre, 21 x 6", 21.0, 6.0, listOf("30838", "42610", "50944", "6683", "93593", "93594", "93595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6568982.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/5813.png"), listOf("05131D")),
    WheelTire("4084", "Tyre 21 x 8 Offset Tread Medium", 21.0, 8.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/4084.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4084.png"), listOf("05131D")),
    WheelTire("11209", "Tyre 21 x 9.9", 21.0, 9.9, listOf("11208", "30190", "5807"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6029208.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/11209.png"), listOf("05131D")),
    WheelTire("6015", "Tyre 21 x 12 with Offset Tread Small Wide", 21.0, 12.0, listOf("5806", "6014"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/601526.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6015.png"), listOf("05131D")),
    WheelTire("60700", "Tyre 21 x 12 with Offset Tread Small Wide and Beveled Tread Edge", 21.0, 12.0, listOf("5806", "6014"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4514560.jpg", "https://cdn.rebrickable.com/media/parts/elements/4520683.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/60700.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/60700.png"), listOf("05131D", "FFFFFF")),
    WheelTire("87697", "Tyre 21 x 12 with Offset Tread Small Wide and Center Band", 21.0, 12.0, listOf("5806", "6014"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4568644.jpg", "https://cdn.rebrickable.com/media/parts/elements/6575727.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/87697.png"), listOf("05131D")),
    WheelTire("61254", "Tyre Offset Tread with Center Band 23 x 7", 23.0, 7.0, listOf("13971", "3482", "56902", "56903"), listOf("61254", "61254b"), listOf("https://cdn.rebrickable.com/media/parts/elements/4541455.jpg", "https://cdn.rebrickable.com/media/parts/photos/0/61254b-0-35e9a1e5-d177-41ed-98b3-6f500772b81b.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/61254.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/61254b.png"), listOf("05131D")),
    WheelTire("132", "Tyre Smooth Old Style - Small", 24.0, 6.8, listOf("242", "30155", "3482", "4259", "6248", "7039"), listOf("132a", "132b", "132c"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/u9131.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/u9131.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/u9131.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/132a.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/132b.png"), listOf("05131D", "9BA19D", "FFFFFF")),
    WheelTire("3483", "Tyre Offset Tread 24 x 8", 24.0, 8.0, listOf("242", "30155", "3482", "4259", "6248", "7039"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4501048.jpg", "https://cdn.rebrickable.com/media/parts/elements/348326.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3483.png"), listOf("05131D")),
    WheelTire("5033", "Tyre 24 x 9.9", 24.0, 9.9, listOf("11208", "30190", "5807"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6457145.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/5033.png"), listOf("05131D")),
    WheelTire("5810", "Tyre 21/24 x 11", 24.0, 11.0, listOf("7834"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6575731.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/5810.png"), listOf("05131D")),
    WheelTire("18977", "Tyre 24 x 12 Low Profile", 24.0, 12.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6102596.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/18977.png"), listOf("05131D")),
    WheelTire("56890", "Tyre 24 x 12 R Balloon", 24.0, 12.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4498340.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/56890.png"), listOf("05131D")),
    WheelTire("2696", "Tyre 24 x 13 Model Team", 24.0, 13.0, listOf("2695"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2696.png", "https://cdn.rebrickable.com/media/parts/elements/269676.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2696.png"), listOf("05131D")),
    WheelTire("30648", "Tyre 24 x 14 Shallow Tread (Tread Small Hub)", 24.0, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4153005.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/30648.png"), listOf("05131D")),
    WheelTire("89201", "Tyre 24 x 14 Shallow Tread (Tread Small Hub), Band Around Center of Tread", 24.0, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6132299.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/89201.png"), listOf("05131D")),
    WheelTire("3740", "Tyre 24 x 43 Technic", 24.0, 43.0, listOf("3739"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/3740.png", "https://cdn.rebrickable.com/media/parts/elements/374026.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3740.png"), listOf("05131D")),
    WheelTire("2346", "Tyre 30 x 10.5 Offset Tread", 30.0, 10.5, listOf("13971", "3482", "56902", "56903"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/234626.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/7/2346.png", "https://cdn.rebrickable.com/media/parts/elements/4112832.jpg", "https://cdn.rebrickable.com/media/parts/elements/4111981.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2346.png"), listOf("05131D", "9BA19D", "FFFFFF")),
    WheelTire("56897", "Tyre 30 x 10.5 Offset Tread [Centre Band]", 30.0, 10.5, listOf("13971", "3482", "56902", "56903"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4545295.jpg", "https://cdn.rebrickable.com/media/parts/elements/6043700.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/56897.png"), listOf("05131D")),
    WheelTire("2857", "Tyre 30 x 20 Solid Balloon", 30.0, 20.0, listOf("4266"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2857.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/2857.png"), listOf("05131D")),
    WheelTire("4267", "Tyre 30 x 20 Technic", 30.0, 20.0, listOf("4266"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/4267.png", "https://cdn.rebrickable.com/media/parts/elements/4259804.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/4267.png"), listOf("05131D")),
    WheelTire("30391", "Tyre 30.4 x 14 Offset Tread", 30.4, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4140670.jpg", "https://cdn.rebrickable.com/media/parts/elements/3039126.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/30391.png"), listOf("05131D")),
    WheelTire("58090", "Tyre 30.4 x 14 VR Solid", 30.4, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4500518.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/58090.png"), listOf("05131D")),
    WheelTire("6578", "Tyre 30.4 x 14 VR", 30.4, 14.0, listOf("2994"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/75777.jpg", "https://cdn.rebrickable.com/media/parts/elements/657826.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6578.png"), listOf("05131D")),
    WheelTire("92402", "Tyre 30.4 x 14 Offset Tread [Centre Band]", 30.4, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4619323.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/92402.png"), listOf("05131D")),
    WheelTire("35578", "Tyre Offroad 37 x 14", 37.0, 14.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6248793.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/35578.png"), listOf("05131D")),
    WheelTire("56891", "Tyre 37 x 18 R Balloon", 37.0, 18.0, listOf("18976", "30285", "51377", "55981", "55982", "66727"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4506553.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/56891.png"), listOf("05131D")),
    WheelTire("55978", "Tyre 37 x 22 ZR", 37.0, 22.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4499234.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/55978.png"), listOf("05131D")),
    WheelTire("3634", "Tyre 43 x 11, 17 mm Inside Diameter", 43.0, 11.0, emptyList(), listOf("3634", "3634b"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/3634.png", "https://cdn.rebrickable.com/media/parts/ldraw/0/574.png", "https://cdn.rebrickable.com/media/parts/elements/363426.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/3634.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/3634b.png"), listOf("05131D")),
    WheelTire("7847", "Tyre 43 x 14 Tractor", 43.0, 14.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6575242.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7847.png"), listOf("05131D")),
    WheelTire("7616", "Tyre, Tractor 43 x 22", 43.0, 22.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6562989.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7616.png"), listOf("05131D")),
    WheelTire("30699", "Tyre 43.2 x 14", 43.2, 14.0, listOf("56904", "8093"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6182551.jpg", "https://cdn.rebrickable.com/media/parts/elements/6518575.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/30699.png"), listOf("05131D")),
    WheelTire("56898", "Tyre 43.2 x 14 Offset Tread", 43.2, 14.0, listOf("56904", "8093"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4539268.jpg", "https://cdn.rebrickable.com/media/parts/elements/6518544.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/56898.png"), listOf("05131D")),
    WheelTire("44308", "Tyre 43.2 x 22 H", 43.2, 22.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/44308.png", "https://cdn.rebrickable.com/media/parts/elements/4184285.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/44308.png"), listOf("05131D")),
    WheelTire("44309", "Tyre 43.2 x 22 ZR", 43.2, 22.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4184286.jpg", "https://cdn.rebrickable.com/media/parts/elements/6516975.jpg", "https://cdn.rebrickable.com/media/parts/elements/6466349.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/44309.png", "https://cdn.rebrickable.com/media/parts/ldraw/35/44309.png"), listOf("05131D", "D9E4A7", "E4ADC8")),
    WheelTire("61481", "Tyre 43.2 x 26 Balloon Small", 43.2, 26.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4518826.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/61481.png"), listOf("05131D")),
    WheelTire("6579", "Tyre 43.2 x 28 Balloon Small", 43.2, 28.0, listOf("6580"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/657926.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6579.png"), listOf("05131D")),
    WheelTire("70490", "Tyre 49.5 x 14", 49.5, 14.0, listOf("56904", "8093"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6319995.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/70490.png"), listOf("05131D")),
    WheelTire("7653", "Tyre 49.5 x 22 ZR", 49.5, 22.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6563270.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7653.png"), listOf("05131D")),
    WheelTire("15413", "Tyre 49.53 x 20", 49.53, 20.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6055626.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/15413.png"), listOf("05131D")),
    WheelTire("6594", "Tyre 49.6 x 28 VR", 49.6, 28.0, listOf("6595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/6594.png", "https://cdn.rebrickable.com/media/parts/elements/75778.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6594.png"), listOf("05131D")),
    WheelTire("6620", "Tyre 55.9 x 22", 55.9, 22.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6508528.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6620.png"), listOf("05131D")),
    WheelTire("55976", "Tyre 56 x 26 Balloon", 56.0, 26.0, listOf("41179", "42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4297209.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/55976.png"), listOf("05131D")),
    WheelTire("70695", "Tyre 56 x 26 Tractor", 56.0, 26.0, listOf("42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6325260.jpg", "https://cdn.rebrickable.com/media/parts/elements/6471479.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/70695.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/70695.png"), listOf("05131D", "A0A5A9")),
    WheelTire("7683", "Tyre 56 x 26 Off Road", 56.0, 26.0, listOf("41179", "42716", "44292", "54087", "56145", "5650", "66155", "7301", "7655"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6564529.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7683.png"), listOf("05131D")),
    WheelTire("41897", "Tyre 56 x 28 ZR Street", 56.0, 28.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4192763.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/41897.png"), listOf("05131D")),
    WheelTire("32180", "Tyre 56 x 30 R Balloon", 56.0, 30.0, listOf("6595"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4119020.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32180.png"), listOf("05131D")),
    WheelTire("32019", "Tyre 62.4 x 20", 62.4, 20.0, listOf("86652"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4547373.jpg", "https://cdn.rebrickable.com/media/parts/elements/6411639.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32019.png"), listOf("05131D")),
    WheelTire("52985", "Tyre 68.7 x 27 S", 68.7, 27.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6262361.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/52985.png"), listOf("05131D")),
    WheelTire("61480", "Tyre 68.7 x 34 R", 68.7, 34.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4539110.jpg", "https://cdn.rebrickable.com/media/parts/elements/6468046.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/61480.png", "https://cdn.rebrickable.com/media/parts/ldraw/71/61480.png"), listOf("05131D", "A0A5A9")),
    WheelTire("32003", "Tyre 68.8 x 24", 68.8, 24.0, listOf("32004"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32003.png", "https://cdn.rebrickable.com/media/parts/elements/4100384.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32003.png"), listOf("05131D")),
    WheelTire("41893", "Tyre 68.8 x 36 H", 68.8, 36.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/41893.png", "https://cdn.rebrickable.com/media/parts/elements/4189326.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/41893.png"), listOf("05131D")),
    WheelTire("44771", "Tyre 68.8 x 36 ZR", 68.8, 36.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4192535.jpg", "https://cdn.rebrickable.com/media/parts/elements/4614801.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/44771.png"), listOf("05131D")),
    WheelTire("2995", "Tyre 68.8 x 40 Balloon Large", 68.8, 40.0, listOf("2996"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2995.png", "https://cdn.rebrickable.com/media/parts/elements/4156414.jpg", "https://cdn.rebrickable.com/media/parts/elements/4156413.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2995.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/2995.png"), listOf("05131D", "9BA19D")),
    WheelTire("32076", "Tyre 70 x 14 Futuristic", 70.0, 14.0, listOf("32057"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32076.png", "https://cdn.rebrickable.com/media/parts/elements/4112878.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32076.png"), listOf("05131D")),
    WheelTire("32078", "Tyre 70 x 28 Futuristic", 70.0, 28.0, listOf("32077"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32078.png", "https://cdn.rebrickable.com/media/parts/elements/4112879.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32078.png"), listOf("05131D")),
    WheelTire("7860", "Tyre 75 x 13", 75.0, 13.0, listOf("116664", "7877"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6619661.jpg", "https://cdn.rebrickable.com/media/parts/elements/6575457.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7860.png", "https://cdn.rebrickable.com/media/parts/ldraw/15/7860.png"), listOf("05131D", "FFFFFF")),
    WheelTire("80542", "Tyre 75 x 20 Motorcycle", 75.0, 20.0, listOf("84772"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6369790.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/80542.png"), listOf("05131D")),
    WheelTire("69909", "Tyre 75 x 28 Off Road", 75.0, 28.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6321710.jpg", "https://cdn.rebrickable.com/media/parts/elements/6536713.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/69909.png"), listOf("05131D")),
    WheelTire("2491", "Tyre 81 x 29", 81.0, 29.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6408187.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2491.png"), listOf("05131D")),
    WheelTire("69912", "Tyre 81 x 35 Tractor", 81.0, 35.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6322450.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/69912.png"), listOf("05131D")),
    WheelTire("6596", "Tyre 81.6 x 14.2 Motorcycle Z Racing Tread", 81.6, 14.2, listOf("2903"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/6596.png", "https://cdn.rebrickable.com/media/parts/elements/75779.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/6596.png"), listOf("05131D")),
    WheelTire("2902", "Tyre 81.6 x 15 Motorcycle", 81.6, 15.0, listOf("2903"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2902.png", "https://cdn.rebrickable.com/media/parts/elements/4562873.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2902.png"), listOf("05131D")),
    WheelTire("2997", "Tyre 81.6 x 34 ZR Technic Straight Tread", 81.6, 34.0, listOf("2998", "32197"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2997.png", "https://cdn.rebrickable.com/media/parts/elements/299726.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/2997.png"), listOf("05131D")),
    WheelTire("32196", "Tyre 81.6 x 34 ZR Technic Thin Sporty Tread", 81.6, 34.0, listOf("2998", "32197"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32196.png", "https://cdn.rebrickable.com/media/parts/elements/4121638.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32196.png"), listOf("05131D")),
    WheelTire("56907", "Tyre 81.6 x 36 R", 81.6, 36.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6022941.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/56907.png"), listOf("05131D")),
    WheelTire("45982", "Tyre 81.6 x 38 R Balloon", 81.6, 38.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4198613.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/45982.png"), listOf("05131D")),
    WheelTire("18450", "Tyre 81.6 x 44 R", 81.6, 44.0, listOf("41896", "56908"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6084656.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/18450.png"), listOf("05131D")),
    WheelTire("23799", "Tyre 81.6 x 44 ZR Technic Straight Tread", 81.6, 44.0, listOf("23800", "35187", "68577"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6139227.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/23799.png"), listOf("05131D")),
    WheelTire("4410", "Tyre 81.6 x 44 Slick", 81.6, 44.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6475469.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/4410.png"), listOf("05131D")),
    WheelTire("32296", "Tyre 81.8 x 50 Technic Racing Large", 81.8, 50.0, listOf("56424"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32296.png", "https://cdn.rebrickable.com/media/parts/elements/4294850.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32296.png"), listOf("05131D")),
    WheelTire("4455", "Tyre 87.9 x 36", 87.9, 36.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6452864.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/4455.png"), listOf("05131D")),
    WheelTire("80279", "Tyre 87.9 x 44 Low", 87.9, 44.0, listOf("5428", "7444", "7783", "80280", "80281"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6362559.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/80279.png"), listOf("05131D")),
    WheelTire("47345", "Tire 94 x 40 Balloon Offset Tread", 94.0, 40.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4236007.jpg", "https://cdn.rebrickable.com/media/parts/elements/4247368.jpg", "https://cdn.rebrickable.com/media/parts/elements/4286284.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/47345.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/47345.png"), listOf("6C6E68", "05131D", "BBE90B", "C91A09", "FE8A18", "0055BF")),
    WheelTire("67140", "Tyre 94.2 x 22 Motorcycle Racing Tread", 94.2, 22.0, listOf("46334"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6294605.jpg", "https://cdn.rebrickable.com/media/parts/elements/6609951.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/67140.png"), listOf("05131D")),
    WheelTire("88516", "Tyre 94.2 x 22 Motorcycle Racing Tread, Narrow", 94.2, 22.0, listOf("46334"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4567999.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/88516.png"), listOf("05131D")),
    WheelTire("46335", "Tyre 94.3 x 38 Motorcycle Racing Tread", 94.3, 38.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6264060.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/46335.png"), listOf("05131D")),
    WheelTire("92912", "Tyre 94.3 x 38 R", 94.3, 38.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/4610381.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/92912.png"), listOf("05131D")),
    WheelTire("54120", "Tyre 94.8 x 44 R Balloon", 94.8, 44.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6005202.jpg", "https://cdn.rebrickable.com/media/parts/elements/4291178.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/54120.png"), listOf("05131D")),
    WheelTire("51380", "Tyre Technic Street Bike Narrow, Front", 95.0, 20.8, listOf("51378"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/photos/0/51380-0-3e715708-7f65-4ec8-b268-c1a895cb3449.jpg", "https://cdn.rebrickable.com/media/parts/elements/4259498.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/51380.png"), listOf("05131D")),
    WheelTire("51379", "Tyre Technic Street Bike Wide, Rear", 95.0, 28.0, listOf("51378"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/photos/0/51379-0-7444aeb8-cb58-4d53-b3b2-bd1d846c934e.jpg", "https://cdn.rebrickable.com/media/parts/elements/4259497.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/51379.png"), listOf("05131D")),
    WheelTire("11957", "Tyre 100.6 x 22 Motorcycle", 100.6, 22.0, listOf("46334"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6021952.jpg", "https://cdn.rebrickable.com/media/parts/elements/6584943.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/11957.png"), listOf("05131D")),
    WheelTire("4456", "Tyre 100.6 x 28", 100.6, 28.0, listOf("46334"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6452865.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/72/4456.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/4456.png"), listOf("6C6E68")),
    WheelTire("23798", "Tyre 107 x 44 Tractor", 107.0, 44.0, listOf("15038", "44772", "49294"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6141782.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/23798.png"), listOf("05131D")),
    WheelTire("32298", "Tyre Technic Power Puller", 107.2, 62.0, listOf("56424"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/32298.png", "https://cdn.rebrickable.com/media/parts/elements/4141303.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/32298.png"), listOf("05131D")),
    WheelTire("71721", "Tyre Motorcycle Racing Tread, Narrow", 132.6, 27.0, listOf("71720"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6330607.jpg", "https://cdn.rebrickable.com/media/parts/elements/6609952.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/71721.png"), listOf("05131D")),
    WheelTire("71722", "Tyre Motorcycle Racing Tread", 139.0, 37.0, listOf("71720"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6330608.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/71722.png"), listOf("05131D")),
    WheelTire("7970", "Tyre 241 x 12 Bicycle Narrow", 241.0, 12.0, emptyList(), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/elements/6584779.jpg", "https://cdn.rebrickable.com/media/parts/elements/6680593.jpg", "https://cdn.rebrickable.com/media/parts/ldraw/256/7970.png"), listOf("05131D")),
    WheelTire("2807", "Tyre for Bicycle Wheel", 17.0, 1.9, listOf("4720"), emptyList(), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/2807.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/2807.png"), listOf("05131D")),
    WheelTire("36", "Tyre Smooth Old Style - Large", 42.4, 7.2, listOf("35", "715"), listOf("36", "36h"), listOf("https://cdn.rebrickable.com/media/parts/ldraw/0/36.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/36.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/36.png", "https://cdn.rebrickable.com/media/parts/ldraw/256/36h.png", "https://cdn.rebrickable.com/media/parts/ldraw/7/36h.png"), listOf("05131D", "9BA19D"))
)

private val sizeBands = listOf(0.0 to 0.0, 0.0 to 25.0, 25.0 to 40.0, 40.0 to 60.0, 60.0 to 80.0, 80.0 to 1000.0, -1.0 to -1.0)

private fun sizeBandLabel(i: Int): String {
    val (a, b) = sizeBands[i]
    return when {
        a == 0.0 -> "< ${b.toInt()} mm"
        b >= 1000.0 -> "${a.toInt()}+ mm"
        else -> "${a.toInt()}–${b.toInt()} mm"
    }
}

private fun mm(v: Double) = String.format(Locale.US, "%.1f", v).removeSuffix(".0")

private fun tiresFor(rim: WheelRim) = legoTires.filter { rim.partNum in it.rims }

private fun rimsFor(tire: WheelTire) = legoRims.filter { it.partNum in tire.rims }

private val rimsWithTires: Set<String> = legoTires.flatMap { it.rims }.toSet()

private fun rimTab(rim: WheelRim) = if (!rim.singlePiece && rim.partNum in rimsWithTires) 0 else 2

private fun sizeText(d: Double?, w: Double?) = if (d == null) null else "Ø ${mm(d)}" + (w?.let { " × ${mm(it)}" } ?: "") + " mm"

@Composable
private fun RimPicture(rim: WheelRim, size: Dp) {
    val c = LiftTheme.colors
    PartPicture(rim.imageRes, rim.imageUrls, rim.partNum, size) {
        val metal = c.muted
        val hole = c.picturePlate
        val rubber = c.text.copy(alpha = 0.75f)
        Canvas(Modifier.size(size * 0.8f)) {
            val r = this.size.minDimension / 2f
            if (rim.singlePiece) drawCircle(rubber, r)
            val rr = if (rim.singlePiece) r * 0.7f else r
            drawCircle(metal, rr)
            drawCircle(hole, rr * 0.82f)
            repeat(5) { i ->
                val a = i * 72.0 * Math.PI / 180.0
                drawLine(metal, center, center + Offset((cos(a) * rr * 0.82).toFloat(), (sin(a) * rr * 0.82).toFloat()), rr * 0.16f)
            }
            drawCircle(metal, rr * 0.3f)
            drawCircle(hole, rr * 0.1f)
        }
    }
}

@Composable
private fun TirePicture(tire: WheelTire, size: Dp) {
    val c = LiftTheme.colors
    PartPicture(tire.imageRes, tire.imageUrls, tire.partNum, size) {
        val rubber = c.text.copy(alpha = 0.75f)
        val outer = tire.diameter ?: 1.0
        val inner = (rimsFor(tire).firstOrNull()?.diameter ?: outer * 0.7) / outer
        Canvas(Modifier.size(size * 0.8f)) {
            val r = this.size.minDimension / 2f
            val thick = r * (1f - inner.toFloat().coerceIn(0.3f, 0.95f))
            drawCircle(rubber, r - thick / 2f, style = Stroke(thick))
        }
    }
}

@Composable
fun WheelsToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var band by rememberSaveable { mutableIntStateOf(0) }
    val rimState = rememberLazyListState()
    val tireState = rememberLazyListState()
    val solidState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val q = query.trim()
    fun inBand(d: Double?) = when {
        band == 0 -> true
        sizeBands[band].first < 0 -> d == null
        else -> d != null && d >= sizeBands[band].first && d < sizeBands[band].second
    }
    val rims = legoRims.filter { rimTab(it) == tab && inBand(it.diameter) && (q.isEmpty() || it.partNum.contains(q, true) || it.name.contains(q, true) || it.variants.any { v -> v.contains(q, true) }) }
    val tires = legoTires.filter { inBand(it.diameter) && (q.isEmpty() || it.partNum.contains(q, true) || it.name.contains(q, true) || it.variants.any { v -> v.contains(q, true) } || it.rims.any { r -> r.contains(q, true) }) }

    fun openTire(t: WheelTire) {
        query = ""
        band = 0
        tab = 1
        scope.launch { tireState.scrollToItem(legoTires.indexOf(t) + 1) }
    }
    fun openRim(r: WheelRim) {
        query = ""
        band = 0
        tab = 0
        scope.launch { rimState.scrollToItem(legoRims.filter { rimTab(it) == 0 }.indexOf(r) + 1) }
    }

    ToolPage(stringResource(R.string.tools_wheels), onBack) {
        SegmentedTabs(
            listOf(stringResource(R.string.wheels_tab_rims), stringResource(R.string.wheels_tab_tires), stringResource(R.string.wheels_tab_solid)),
            tab, { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LiftSearchField(query, { query = it }, stringResource(R.string.wheels_search_hint), Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sizeBands.size) { i ->
                val label = when {
                    i == 0 -> stringResource(R.string.shocks_all)
                    sizeBands[i].first < 0 -> stringResource(R.string.wheels_size_unknown)
                    else -> sizeBandLabel(i)
                }
                LiftChip(label, band == i, { band = if (band == i) 0 else i })
            }
        }
        val padding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 16.dp + LocalBottomBarSpace.current)
        if (tab != 1) {
            LazyColumn(Modifier.fillMaxSize(), state = if (tab == 0) rimState else solidState, contentPadding = padding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Note(stringResource(R.string.wheels_note)) }
                items(rims, key = { it.partNum }) { rim -> RimRow(rim, ::openTire) }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), state = tireState, contentPadding = padding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Note(stringResource(R.string.wheels_note)) }
                items(tires, key = { it.partNum }) { tire -> TireRow(tire, ::openRim) }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun FitsButton(count: Int, open: Boolean, onClick: () -> Unit) {
    Text(
        stringResource(R.string.wheels_fits, count) + if (open) "  ▴" else "  ▾",
        style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
        color = LiftTheme.accentInk,
        modifier = Modifier.padding(top = 4.dp).clip(LiftShapes.pill).background(LiftTheme.colors.card2).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun FitsStrip(open: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Box(Modifier.fillMaxWidth().padding(top = 12.dp)) { content() }
    }
}

@Composable
private fun StripTile(label: String, onClick: () -> Unit, picture: @Composable () -> Unit) {
    Column(Modifier.width(76.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        picture()
        Text(label, style = LiftTheme.type.caption, color = LiftTheme.colors.text, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun RimRow(rim: WheelRim, onTire: (WheelTire) -> Unit) {
    val c = LiftTheme.colors
    var open by remember { mutableStateOf(false) }
    val fits = remember(rim) { tiresFor(rim) }
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RimPicture(rim, 72.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(rim.partNum, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(rim.name, style = LiftTheme.type.caption, color = c.text)
                sizeText(rim.diameter, rim.width)?.let { Text(it, style = LiftTheme.type.caption, color = c.muted) }
                VersionsLine(rim.variants)
                ColourDots(rim.colors)
                if (fits.isNotEmpty()) FitsButton(fits.size, open) { open = !open }
            }
        }
        FitsStrip(open) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(fits, key = { it.partNum }) { t -> StripTile(t.partNum, { onTire(t) }) { TirePicture(t, 64.dp) } }
            }
        }
    }
}

@Composable
private fun TireRow(tire: WheelTire, onRim: (WheelRim) -> Unit) {
    val c = LiftTheme.colors
    var open by remember { mutableStateOf(false) }
    val fits = remember(tire) { rimsFor(tire) }
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TirePicture(tire, 72.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tire.partNum, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(tire.name, style = LiftTheme.type.caption, color = c.text)
                tire.diameter?.let { Text(stringResource(R.string.wheels_tire_studs, mm(it), mm(it / 8.0)), style = LiftTheme.type.caption, color = c.muted) }
                VersionsLine(tire.variants)
                ColourDots(tire.colors)
                if (fits.isNotEmpty()) FitsButton(fits.size, open) { open = !open }
            }
        }
        FitsStrip(open) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(fits, key = { it.partNum }) { r -> StripTile(r.partNum, { onRim(r) }) { RimPicture(r, 64.dp) } }
            }
        }
    }
}
