package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.OrderStatusFilter
import com.example.data.model.Rider
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandAmberSoft
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBorder
import com.example.ui.theme.BrandBorderBright
import com.example.ui.theme.BrandObsidian
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandSurface
import com.example.ui.theme.BrandSurfaceCard
import com.example.ui.theme.BrandSurfaceElevated
import com.example.ui.theme.BrandTextMuted
import com.example.ui.theme.BrandTextSecondary
import com.example.ui.theme.BrandWhite
import com.example.util.BRAND_WHATSAPP_RAW
import com.example.util.LARKANA_DEFAULT_LAT
import com.example.util.LARKANA_DEFAULT_LNG
import com.example.util.haversineKm
import com.example.util.openExternalUrl
import com.example.util.openGoogleMaps
import com.example.util.openWhatsApp
import kotlin.math.roundToInt

@Composable
fun FiveGLogoBadge(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BrandBlack)
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(BrandOrangeDeep, BrandOrange, BrandAmber)),
                shape = CircleShape
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_5g),
            contentDescription = "5G Food Delivery Service Larkana Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
fun OrderStatusChip(
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, borderColor) = when (status) {
        OrderStatus.PENDING -> Triple(BrandSurfaceElevated, BrandAmber, BrandAmber)
        OrderStatus.ASSIGNED -> Triple(BrandAmberSoft, BrandAmber, BrandAmber)
        OrderStatus.ACCEPTED -> Triple(BrandOrangeSoft, BrandOrange, BrandOrange)
        OrderStatus.PICKED_UP -> Triple(BrandOrange, BrandBlack, BrandAmber)
        OrderStatus.DELIVERED -> Triple(BrandWhite, BrandBlack, BrandWhite)
        OrderStatus.CANCELLED -> Triple(BrandSurfaceElevated, BrandTextMuted, BrandBorder)
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OrderStatusSegmentedControl(
    selectedFilter: OrderStatusFilter,
    onSelectFilter: (OrderStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "status_filter",
) {
    val options = OrderStatusFilter.entries
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_segmented_row")
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selectedFilter
            SegmentedButton(
                selected = isSelected,
                onClick = { onSelectFilter(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = BrandOrange,
                    activeContentColor = BrandBlack,
                    activeBorderColor = BrandAmber,
                    inactiveContainerColor = BrandSurfaceCard,
                    inactiveContentColor = BrandTextSecondary,
                    inactiveBorderColor = BrandBorderBright
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_${option.name.lowercase()}")
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OrderStatusStepper(
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            color = BrandSurfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BrandOrangeDeep),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = "Order Cancelled",
                color = BrandOrange,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        return
    }

    val steps = listOf(
        OrderStatus.PENDING to "Pending",
        OrderStatus.ASSIGNED to "Assigned",
        OrderStatus.ACCEPTED to "Accepted",
        OrderStatus.PICKED_UP to "Picked Up",
        OrderStatus.DELIVERED to "Delivered",
    )
    val currentIdx = steps.indexOfFirst { it.first == status }.coerceAtLeast(0)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { index, (_, label) ->
            val reached = index <= currentIdx
            val active = index == currentIdx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (active) 22.dp else 18.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> BrandAmber
                                reached -> BrandOrange
                                else -> BrandSurfaceElevated
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (reached) BrandAmber else BrandBorder,
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) BrandBlack else BrandTextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) BrandWhite else BrandTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class LarkanaLandmark(
    val name: String,
    val lat: Double,
    val lng: Double,
)

private val LARKANA_LANDMARKS = listOf(
    LarkanaLandmark("Jinnah Bagh", 27.5572, 68.2116),
    LarkanaLandmark("VIP Road", 27.5535, 68.1985),
    LarkanaLandmark("Station Rd", 27.5608, 68.2145),
    LarkanaLandmark("CMC Hospital", 27.5635, 68.2020),
    LarkanaLandmark("Empire Rd", 27.5558, 68.2055),
)

@Composable
fun LarkanaLiveMapCard(
    title: String,
    customerLat: Double?,
    customerLng: Double?,
    riderLat: Double? = null,
    riderLng: Double? = null,
    riderLabel: String? = null,
    fleetRiders: List<Rider> = emptyList(),
    interactivePinPicker: Boolean = false,
    onPickLocation: ((Double, Double) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pulseTransition = rememberInfiniteTransition(label = "gpsPulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 12f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    // Bounding box centered on Larkana City
    val centerLat = customerLat ?: riderLat ?: LARKANA_DEFAULT_LAT
    val centerLng = customerLng ?: riderLng ?: LARKANA_DEFAULT_LNG
    val spanLat = 0.032
    val spanLng = 0.038
    val minLat = centerLat - spanLat / 2
    val minLng = centerLng - spanLng / 2

    fun project(lat: Double, lng: Double, w: Float, h: Float): Offset {
        val x = (((lng - minLng) / spanLng).toFloat().coerceIn(0.06f, 0.94f)) * w
        val y = (1f - ((lat - minLat) / spanLat).toFloat().coerceIn(0.08f, 0.92f)) * h
        return Offset(x, y)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
        border = BorderStroke(1.dp, BrandBorderBright),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = BrandOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val openLat = riderLat ?: customerLat
                val openLng = riderLng ?: customerLng
                if (openLat != null && openLng != null) {
                    OutlinedButton(
                        onClick = { openGoogleMaps(context, openLat, openLng) },
                        border = BorderStroke(1.dp, BrandOrange),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandAmber),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Google Maps", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BrandBlack)
                    .border(1.dp, BrandBorder, RoundedCornerShape(14.dp))
                    .pointerInput(interactivePinPicker, minLat, minLng) {
                        if (interactivePinPicker && onPickLocation != null) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val ny = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                                val pickedLat = minLat + ny * spanLat
                                val pickedLng = minLng + nx * spanLng
                                onPickLocation(pickedLat, pickedLng)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Tactical dark grid lines
                    val gridCols = 6
                    val gridRows = 5
                    for (c in 1 until gridCols) {
                        val x = w * c / gridCols
                        drawLine(Color(0xFF1A1612), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
                    }
                    for (r in 1 until gridRows) {
                        val y = h * r / gridRows
                        drawLine(Color(0xFF1A1612), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                    }

                    // Larkana City arterial reference grid
                    drawLine(
                        color = Color(0xFF2B2118),
                        start = Offset(0f, h * 0.52f),
                        end = Offset(w, h * 0.44f),
                        strokeWidth = 6f
                    )
                    drawLine(
                        color = Color(0xFF2B2118),
                        start = Offset(w * 0.38f, 0f),
                        end = Offset(w * 0.58f, h),
                        strokeWidth = 6f
                    )

                    // Landmarks dots
                    LARKANA_LANDMARKS.forEach { lm ->
                        val pt = project(lm.lat, lm.lng, w, h)
                        drawCircle(Color(0xFF3E3024), radius = 4f, center = pt)
                    }

                    val custPt = if (customerLat != null && customerLng != null) {
                        project(customerLat, customerLng, w, h)
                    } else null

                    val riderPt = if (riderLat != null && riderLng != null) {
                        project(riderLat, riderLng, w, h)
                    } else null

                    // Route line between rider and customer
                    if (custPt != null && riderPt != null) {
                        drawLine(
                            color = BrandAmber,
                            start = riderPt,
                            end = custPt,
                            strokeWidth = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    }

                    // Customer pin (White with orange center)
                    if (custPt != null) {
                        drawCircle(Color(0x33FFFFFF), radius = 20f, center = custPt)
                        drawCircle(BrandWhite, radius = 10f, center = custPt)
                        drawCircle(BrandOrange, radius = 4f, center = custPt)
                    }

                    // Single active rider pin (pulsing Flame Orange -> Amber)
                    if (riderPt != null) {
                        drawCircle(Color(0x40FF6600), radius = pulseRadius, center = riderPt)
                        drawCircle(BrandOrange, radius = 11f, center = riderPt)
                        drawCircle(BrandAmber, radius = 11f, center = riderPt, style = Stroke(width = 2.5f))
                    }

                    // Admin fleet riders (only plot riders with real stored coordinates)
                    fleetRiders.forEach { r ->
                        val rLat = r.lat
                        val rLng = r.lng
                        if (rLat != null && rLng != null) {
                            val pt = project(rLat, rLng, w, h)
                            val color = if (r.sharingLocation) BrandOrange else if (r.active) BrandAmber else BrandTextMuted
                            if (r.sharingLocation) {
                                drawCircle(Color(0x38FF6600), radius = pulseRadius, center = pt)
                            }
                            drawCircle(color, radius = 9f, center = pt)
                            drawCircle(BrandBlack, radius = 3.5f, center = pt)
                        }
                    }
                }

                // Overlay coordinates & legend badges
                Surface(
                    color = BrandObsidian.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    val liveCount = fleetRiders.count { it.sharingLocation && it.lat != null && it.lng != null }
                    val coordText = when {
                        riderLat != null && riderLng != null ->
                            "Rider GPS: ${"%.4f".format(riderLat)}, ${"%.4f".format(riderLng)}"
                        customerLat != null && customerLng != null ->
                            "Pin: ${"%.4f".format(customerLat)}, ${"%.4f".format(customerLng)}"
                        fleetRiders.isNotEmpty() ->
                            "Larkana Fleet • $liveCount sharing live GPS"
                        else -> "No location pin set — use GPS or tap map"
                    }
                    Text(
                        text = coordText,
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (customerLat != null && customerLng != null && riderLat != null && riderLng != null) {
                    val distKm = ((haversineKm(riderLat, riderLng, customerLat, customerLng) * 10.0).roundToInt() / 10.0)
                    Surface(
                        color = BrandOrange,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${riderLabel ?: "Delivery Partner"} • $distKm km away",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBlack,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (interactivePinPicker) {
                    Surface(
                        color = BrandObsidian.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Tap map to place or adjust manual delivery pin",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FiveGBrandFooter(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurface),
        border = BorderStroke(1.dp, BrandBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FiveGLogoBadge(size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "5G FOOD DELIVERY SERVICE",
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Larkana City • Fast & Reliable Delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandAmber
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openWhatsApp(
                            context,
                            BRAND_WHATSAPP_RAW,
                            "Assalam-o-Alaikum 5G Food Delivery Larkana!"
                        )
                    },
                    border = BorderStroke(1.dp, BrandOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandOrange),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("03337577768", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = { openExternalUrl(context, "https://instagram.com/5Gfooddelivery") },
                    border = BorderStroke(1.dp, BrandBorderBright),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandWhite),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("IG / FB", style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = "5G Food Delivery Service – Larkana Help Line / WhatsApp: 03337577768",
                style = MaterialTheme.typography.labelMedium,
                color = BrandAmber
            )
            Text(
                text = "Instagram & Facebook: @5Gfooddelivery",
                style = MaterialTheme.typography.bodySmall,
                color = BrandTextMuted
            )
        }
    }
}

@Composable
fun FiveGHelpLineFooter(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(
        color = BrandBlack,
        border = BorderStroke(1.dp, BrandBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("help_line_footer")
                .clickable {
                    openWhatsApp(
                        context,
                        BRAND_WHATSAPP_RAW,
                        "Assalam-o-Alaikum 5G Food Delivery Service – Larkana Help Line!"
                    )
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = null,
                tint = BrandOrange,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "5G Food Delivery Service – Larkana Help Line / WhatsApp: 03337577768",
                style = MaterialTheme.typography.labelSmall,
                color = BrandAmber
            )
        }
    }
}
