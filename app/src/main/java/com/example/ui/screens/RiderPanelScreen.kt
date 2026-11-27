package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.ShoppingStatus
import com.example.data.model.UiState
import com.example.ui.components.FiveGHelpLineFooter
import com.example.ui.components.LarkanaLiveMapCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBorder
import com.example.ui.theme.BrandBorderBright
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandSurface
import com.example.ui.theme.BrandSurfaceCard
import com.example.ui.theme.BrandSurfaceElevated
import com.example.ui.theme.BrandTextMuted
import com.example.ui.theme.BrandTextSecondary
import com.example.ui.theme.BrandWhite
import com.example.util.BRAND_WHATSAPP_RAW
import com.example.util.RiderAlertManager
import com.example.util.buildRiderCustomerWhatsAppMessage
import com.example.util.dialPhoneNumber
import com.example.util.googleMapsPinUrl
import com.example.util.hasLocationPermission
import com.example.util.observeRiderGpsFlow
import com.example.util.openGoogleMaps
import com.example.util.openGoogleMapsNavigation
import com.example.util.openWhatsApp
import com.example.viewmodel.RiderViewModel

@Composable
fun RiderPanelScreen(
    viewModel: RiderViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val riderProfile by viewModel.riderProfile.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val busyOrderId by viewModel.busyOrderId.collectAsStateWithLifecycle()

    var hasGpsPerm by remember { mutableStateOf(hasLocationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasGpsPerm = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    var hasNotifPerm by remember {
        mutableStateOf(RiderAlertManager.hasNotificationPermission(context))
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val activeDeliveries = remember(orders) { orders.filter { it.parsedStatus.isActiveDelivery } }
    val hasActiveDelivery = activeDeliveries.isNotEmpty()

    // Loud incoming alert ONLY for orders assigned to THIS rider
    val incomingAssignedOrder = remember(orders) {
        orders.firstOrNull { it.parsedStatus == OrderStatus.ASSIGNED }
    }
    var dismissedOrderIds by remember { mutableStateOf(setOf<String>()) }
    val ringingOrder = remember(incomingAssignedOrder, dismissedOrderIds) {
        incomingAssignedOrder?.takeIf { it.id !in dismissedOrderIds }
    }

    LaunchedEffect(ringingOrder?.id) {
        if (ringingOrder != null) {
            RiderAlertManager.startLoudAlert(context, ringingOrder)
        } else {
            RiderAlertManager.stopLoudAlert(context)
        }
    }

    // Real-time GPS sharing ONLY while rider has active deliveries; stops after DELIVERED
    LaunchedEffect(hasActiveDelivery, hasGpsPerm, riderProfile?.active) {
        if (hasActiveDelivery && hasGpsPerm && riderProfile?.active == true) {
            observeRiderGpsFlow(context).collect { (lat, lng) ->
                viewModel.publishLiveGps(lat, lng)
            }
        } else if (!hasActiveDelivery) {
            viewModel.stopLiveGps()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            RiderAlertManager.stopLoudAlert(context)
            viewModel.stopLiveGps()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BrandBlack)
    ) {
        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                color = BrandSurfaceCard,
                border = BorderStroke(1.dp, BrandAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Allow notifications so new order alerts ring reliably.",
                        color = BrandWhite,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        border = BorderStroke(1.dp, BrandOrange),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("Allow", color = BrandAmber, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (!actionMessage.isNullOrBlank()) {
            Surface(
                color = BrandOrangeSoft,
                border = BorderStroke(1.dp, BrandOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(actionMessage!!, color = BrandWhite, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(
                        text = "Dismiss",
                        color = BrandAmber,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clickable { viewModel.clearMessage() }
                            .padding(start = 12.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(1.dp, BrandBorderBright),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = riderProfile?.name ?: "Rider Portal",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrandWhite
                                    )
                                    Text(
                                        text = riderProfile?.vehicleInfo?.ifBlank { "5G Larkana Delivery Partner" }
                                            ?: "Only Admin-registered riders can view & deliver assigned orders",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandTextSecondary
                                    )
                                }
                            }
                            Surface(
                                color = if (riderProfile?.active == true) BrandOrange else BrandSurfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (riderProfile?.active == true) "ACTIVE" else "OFFLINE",
                                    color = if (riderProfile?.active == true) BrandBlack else BrandTextMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Surface(
                            color = if (hasActiveDelivery && hasGpsPerm) BrandOrangeSoft else BrandSurface,
                            border = BorderStroke(1.dp, if (hasActiveDelivery && hasGpsPerm) BrandOrange else BrandBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Default.GpsFixed,
                                        contentDescription = null,
                                        tint = if (hasActiveDelivery && hasGpsPerm) BrandOrange else BrandTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            !hasGpsPerm -> "Grant GPS permission to share live location on active orders."
                                            hasActiveDelivery -> "Live GPS Sharing ACTIVE for ${activeDeliveries.size} order(s) (stops on Delivered)."
                                            else -> "Live GPS idle — starts automatically when you Accept an assigned order."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandWhite
                                    )
                                }
                                if (!hasGpsPerm) {
                                    OutlinedButton(
                                        onClick = {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        border = BorderStroke(1.dp, BrandOrange),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Text("Enable GPS", color = BrandAmber, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (val state = ordersState) {
                UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BrandOrange)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(state.message, color = BrandAmber, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is UiState.Success -> {
                    if (orders.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BrandSurface),
                                border = BorderStroke(1.dp, BrandBorder),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text("No Assigned Orders", style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                                    Text(
                                        "Only orders assigned specifically to your account appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            RiderOrderCard(
                                order = order,
                                isBusy = busyOrderId == order.id,
                                onAcceptOrder = { viewModel.acceptOrder(order) },
                                onStartShopping = { viewModel.updateShoppingStatus(order, ShoppingStatus.SHOPPING) },
                                onConfirmItemsPurchased = { viewModel.confirmItemsPurchasedAndPickedUp(order) },
                                onConfirmDelivered = { viewModel.confirmDeliveryCompleted(order) },
                                onRequestGpsPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        FiveGHelpLineFooter()
    }

    if (ringingOrder != null) {
        AlertDialog(
            onDismissRequest = {
                dismissedOrderIds = dismissedOrderIds + ringingOrder.id
            },
            containerColor = BrandSurfaceCard,
            title = {
                Text(
                    text = "5G – New Order Received",
                    color = BrandAmber,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Order #${ringingOrder.orderNumber}",
                        color = BrandOrange,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("Customer: ${ringingOrder.customerName} (${ringingOrder.customerPhone})", color = BrandWhite)
                    Text("Address: ${ringingOrder.deliveryAddress}", color = BrandTextSecondary)
                    Text("Request: ${ringingOrder.itemsSummary}", color = BrandWhite)
                    if (ringingOrder.billConfirmed) {
                        Text(
                            text = "Grand Total: Rs. ${ringingOrder.totalAmountPkr} (${ringingOrder.billItems.size} items)",
                            color = BrandAmber,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "Delivery Fee: Rs. ${ringingOrder.deliveryChargePkr} (Items bill updating)",
                            color = BrandAmber
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        RiderAlertManager.stopLoudAlert(context)
                        if (!hasGpsPerm) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                        viewModel.acceptOrder(ringingOrder)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                    modifier = Modifier.testTag("ringing_accept_order_button")
                ) {
                    Text("Accept Order", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        RiderAlertManager.stopLoudAlert(context)
                        dismissedOrderIds = dismissedOrderIds + ringingOrder.id
                    },
                    border = BorderStroke(1.dp, BrandBorderBright)
                ) {
                    Text("Dismiss", color = BrandTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RiderOrderCard(
    order: Order,
    isBusy: Boolean,
    onAcceptOrder: () -> Unit,
    onStartShopping: () -> Unit,
    onConfirmItemsPurchased: () -> Unit,
    onConfirmDelivered: () -> Unit,
    onRequestGpsPermission: () -> Unit,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    val shopStatus = order.parsedShoppingStatus

    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
        border = BorderStroke(1.dp, if (status.isActiveDelivery) BrandOrange else BrandBorderBright),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = BrandAmber)
                    Text(
                        text = "${shopStatus.label} • ${order.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandWhite
                    )
                }
                OrderStatusChip(status = status)
            }

            // Assigned Customer Details & Exact Maps Pin (NO Easypaisa QR/proof controls here)
            Surface(
                color = BrandSurface,
                border = BorderStroke(1.dp, BrandBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Customer: ${order.customerName}", style = MaterialTheme.typography.titleSmall, color = BrandWhite)
                    Text("Phone: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = BrandAmber)
                    Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                    Text(
                        text = "GPS Pin (${order.parsedLocationSource.label}): ${"%.5f".format(order.customerLat)}, ${"%.5f".format(order.customerLng)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandOrange,
                        modifier = Modifier.clickable {
                            openGoogleMaps(context, order.customerLat, order.customerLng)
                        }
                    )
                }
            }

            // Multi-Shop Shopping Breakdown
            Surface(
                color = BrandSurfaceElevated,
                border = BorderStroke(1.dp, BrandBorderBright),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (order.billItems.isNotEmpty()) {
                                "Shopping List (${order.billItems.size} items • ${order.uniqueShopsCount.coerceAtLeast(1)} shop(s))"
                            } else {
                                "Customer Request (Admin pricing pending)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandAmber
                        )
                    }

                    Text(
                        text = "Request: ${order.itemsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandTextSecondary
                    )

                    if (order.billItems.isNotEmpty()) {
                        HorizontalDivider(color = BrandBorder)
                        order.billItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.itemName} × ${item.quantity}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BrandWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Store, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${item.shopName} • Rs.${item.pricePkr} ea" +
                                                if (item.notes.isNotBlank()) " • ${item.notes}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandTextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = "Rs. ${item.lineTotalPkr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrandAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HorizontalDivider(color = BrandBorder)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shopping Subtotal", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                            Text("Rs. ${order.itemsAmountPkr}", style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Charges", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                            Text("Rs. ${order.deliveryChargePkr}", style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (order.billConfirmed) "Grand Total" else "Draft Total",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Rs. ${order.totalAmountPkr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandOrange,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            LarkanaLiveMapCard(
                title = "Customer Drop Location",
                customerLat = order.customerLat,
                customerLng = order.customerLng,
                riderLat = if (status.isActiveDelivery) order.riderLat else null,
                riderLng = if (status.isActiveDelivery) order.riderLng else null,
                riderLabel = "You"
            )

            // Prominent Navigate button + Call + WhatsApp Customer
            Button(
                onClick = { openGoogleMapsNavigation(context, order.customerLat, order.customerLng) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandSurfaceElevated, contentColor = BrandAmber),
                border = BorderStroke(1.dp, BrandAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rider_navigate_button")
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Navigate in Google Maps (${googleMapsPinUrl(order.customerLat, order.customerLng).take(32)}...)", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { dialPhoneNumber(context, order.customerPhone) },
                    border = BorderStroke(1.dp, BrandBorderBright),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = BrandWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call", color = BrandWhite)
                }
                OutlinedButton(
                    onClick = {
                        openWhatsApp(context, order.customerPhone, buildRiderCustomerWhatsAppMessage(order))
                    },
                    border = BorderStroke(1.dp, BrandOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", color = BrandOrange)
                }
            }

            // Step-by-step shopping & delivery workflow buttons
            when (status) {
                OrderStatus.ASSIGNED -> {
                    Button(
                        onClick = {
                            if (!hasLocationPermission(context)) onRequestGpsPermission()
                            onAcceptOrder()
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("rider_accept_button")
                    ) {
                        Text("Accept Order & Start Live GPS", fontWeight = FontWeight.ExtraBold)
                    }
                }
                OrderStatus.ACCEPTED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (shopStatus == ShoppingStatus.NOT_STARTED) {
                            OutlinedButton(
                                onClick = onStartShopping,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, BrandOrange),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rider_start_shopping_button")
                            ) {
                                Icon(Icons.Default.Store, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Mark Shopping at Stores", color = BrandAmber, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = onConfirmItemsPurchased,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = BrandBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("rider_pickup_button")
                        ) {
                            Text("Confirm Items Purchased & Picked Up", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                OrderStatus.PICKED_UP -> {
                    Button(
                        onClick = onConfirmDelivered,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandWhite, contentColor = BrandBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("rider_deliver_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Confirm Delivery Completed & Stop GPS", fontWeight = FontWeight.ExtraBold)
                    }
                }
                OrderStatus.DELIVERED -> {
                    OutlinedButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                BRAND_WHATSAPP_RAW,
                                "5G Rider Update: Order ${order.orderNumber} delivered to ${order.customerName}."
                            )
                        },
                        border = BorderStroke(1.dp, BrandBorderBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Report Delivery to Dispatch (03337577768)", color = BrandTextSecondary)
                    }
                }
                else -> Unit
            }
        }
    }
}
