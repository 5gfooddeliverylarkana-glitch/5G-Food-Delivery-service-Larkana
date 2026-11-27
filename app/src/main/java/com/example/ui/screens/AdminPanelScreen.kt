package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.CustomerSummary
import com.example.data.model.Order
import com.example.data.model.OrderBillItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderStatusFilter
import com.example.data.model.PaymentStatus
import com.example.data.model.Rider
import com.example.data.model.UiState
import com.example.ui.components.FiveGHelpLineFooter
import com.example.ui.components.LarkanaLiveMapCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.OrderStatusSegmentedControl
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBorder
import com.example.ui.theme.BrandBorderBright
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
import com.example.util.buildCustomerOrderWhatsAppMessage
import com.example.util.decodeBase64ToBitmap
import com.example.util.dialPhoneNumber
import com.example.util.openGoogleMaps
import com.example.util.openWhatsApp
import com.example.viewmodel.AdminDashboardMetrics
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminPanelScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier,
) {
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val ridersState by viewModel.ridersState.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedStatusFilter by remember { mutableStateOf(OrderStatusFilter.ALL) }
    var assignTargetOrder by remember { mutableStateOf<Order?>(null) }
    var billTargetOrder by remember { mutableStateOf<Order?>(null) }
    var inspectProofOrder by remember { mutableStateOf<Order?>(null) }
    var showAddRiderDialog by remember { mutableStateOf(false) }
    var editTargetRider by remember { mutableStateOf<Rider?>(null) }
    var deleteTargetRider by remember { mutableStateOf<Rider?>(null) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val riders = (ridersState as? UiState.Success)?.data.orEmpty()
    val whatsappNumber = settings.whatsappNumber.ifBlank { BRAND_WHATSAPP_RAW }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BrandBlack)
    ) {
        val tabs = listOf("Dashboard", "Orders", "Riders & GPS", "Customers", "Settings")
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = BrandSurface,
            contentColor = BrandOrange,
            edgePadding = 8.dp,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = BrandOrange,
                        height = 3.dp
                    )
                }
            }
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = FontWeight.Bold) },
                    selectedContentColor = BrandOrange,
                    unselectedContentColor = BrandTextSecondary
                )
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> AdminDashboardTab(
                    metrics = metrics,
                    orders = orders,
                    riders = riders,
                    selectedStatusFilter = selectedStatusFilter,
                    onSelectStatusFilter = { selectedStatusFilter = it },
                    whatsappNumber = whatsappNumber,
                    onAssignClick = { assignTargetOrder = it },
                    onEditBillClick = { billTargetOrder = it },
                    onViewProofClick = { inspectProofOrder = it },
                    onVerifyPayment = { order, status -> viewModel.updatePaymentStatus(order, status) },
                    onCancelOrder = { order -> viewModel.updateOrderStatus(order, OrderStatus.CANCELLED) }
                )
                1 -> AdminOrdersTab(
                    ordersState = ordersState,
                    riders = riders,
                    selectedStatusFilter = selectedStatusFilter,
                    onSelectStatusFilter = { selectedStatusFilter = it },
                    whatsappNumber = whatsappNumber,
                    onAssignClick = { assignTargetOrder = it },
                    onEditBillClick = { billTargetOrder = it },
                    onViewProofClick = { inspectProofOrder = it },
                    onVerifyPayment = { order, status -> viewModel.updatePaymentStatus(order, status) },
                    onUpdateStatus = { order, status -> viewModel.updateOrderStatus(order, status) }
                )
                2 -> AdminRidersTab(
                    riders = riders,
                    onAddRiderClick = { showAddRiderDialog = true },
                    onEditRiderClick = { editTargetRider = it },
                    onToggleActive = { viewModel.toggleRiderActive(it) },
                    onDeleteRiderClick = { deleteTargetRider = it }
                )
                3 -> AdminCustomersTab(customers = customers)
                4 -> AdminSettingsTab(
                    settings = settings,
                    onSaveSettings = { fee, note, wa, methods ->
                        viewModel.saveSettings(fee, note, wa, methods)
                    }
                )
            }
        }
        FiveGHelpLineFooter()
    }

    if (assignTargetOrder != null) {
        AssignRiderDialog(
            order = assignTargetOrder!!,
            riders = riders.filter { it.active },
            onDismiss = { assignTargetOrder = null },
            onAssign = { rider ->
                viewModel.assignRider(assignTargetOrder!!, rider)
                assignTargetOrder = null
            }
        )
    }

    if (billTargetOrder != null) {
        EditOrderBillDialog(
            order = billTargetOrder!!,
            onDismiss = { billTargetOrder = null },
            onSaveBill = { items, deliveryFee, confirmFinal ->
                viewModel.saveOrderBill(
                    order = billTargetOrder!!,
                    items = items,
                    deliveryChargePkr = deliveryFee,
                    confirmFinalAmount = confirmFinal
                )
                billTargetOrder = null
            }
        )
    }

    if (inspectProofOrder != null) {
        PaymentProofDialog(
            order = inspectProofOrder!!,
            onDismiss = { inspectProofOrder = null },
            onVerify = {
                viewModel.updatePaymentStatus(inspectProofOrder!!, PaymentStatus.VERIFIED)
                inspectProofOrder = null
            },
            onReject = {
                viewModel.updatePaymentStatus(inspectProofOrder!!, PaymentStatus.REJECTED)
                inspectProofOrder = null
            }
        )
    }

    if (showAddRiderDialog) {
        AddRiderDialog(
            onDismiss = { showAddRiderDialog = false },
            onAdd = { name, phone, email, vehicle ->
                viewModel.addRider(name, phone, email, vehicle)
                showAddRiderDialog = false
            }
        )
    }

    if (editTargetRider != null) {
        EditRiderDialog(
            rider = editTargetRider!!,
            onDismiss = { editTargetRider = null },
            onSave = { name, phone, email, vehicle, active ->
                viewModel.updateRider(editTargetRider!!, name, phone, email, vehicle, active)
                editTargetRider = null
            }
        )
    }

    if (deleteTargetRider != null) {
        val target = deleteTargetRider!!
        AlertDialog(
            onDismissRequest = { deleteTargetRider = null },
            containerColor = BrandSurfaceCard,
            title = { Text("Remove Rider Account?", color = BrandWhite) },
            text = {
                Text(
                    text = "Remove ${target.name} (${target.email}) from 5G Food Delivery? They will immediately lose Rider Portal access.",
                    color = BrandTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRider(target)
                        deleteTargetRider = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrangeDeep, contentColor = BrandWhite)
                ) {
                    Text("Remove Rider", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetRider = null }) {
                    Text("Cancel", color = BrandAmber)
                }
            }
        )
    }
}

@Composable
private fun AdminDashboardTab(
    metrics: AdminDashboardMetrics,
    orders: List<Order>,
    riders: List<Rider>,
    selectedStatusFilter: OrderStatusFilter,
    onSelectStatusFilter: (OrderStatusFilter) -> Unit,
    whatsappNumber: String,
    onAssignClick: (Order) -> Unit,
    onEditBillClick: (Order) -> Unit,
    onViewProofClick: (Order) -> Unit,
    onVerifyPayment: (Order, PaymentStatus) -> Unit,
    onCancelOrder: (Order) -> Unit,
) {
    val filteredOrders = remember(orders, selectedStatusFilter) {
        orders.filter { selectedStatusFilter.matches(it.parsedStatus) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OrderStatusSegmentedControl(
            selectedFilter = selectedStatusFilter,
            onSelectFilter = onSelectStatusFilter,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            testTagPrefix = "admin_dashboard_status_filter"
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Orders", "${metrics.totalOrders}", Modifier.weight(1f))
                    KpiCard("Pending Orders", "${metrics.pendingOrders}", Modifier.weight(1f), highlight = metrics.pendingOrders > 0)
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Active Riders", "${metrics.activeRiders}/${metrics.totalRiders}", Modifier.weight(1f))
                    KpiCard("Completed", "${metrics.completedOrders}", Modifier.weight(1f))
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(1.dp, BrandBorderBright),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Confirmed Order Revenue", style = MaterialTheme.typography.labelMedium, color = BrandTextSecondary)
                            Text("Rs. ${metrics.totalRevenuePkr}", style = MaterialTheme.typography.headlineMedium, color = BrandAmber)
                        }
                        Text("${metrics.activeOrders} live now", style = MaterialTheme.typography.labelLarge, color = BrandOrange)
                    }
                }
            }

            item {
                val sectionTitle = if (selectedStatusFilter == OrderStatusFilter.ALL) {
                    "All Orders (${filteredOrders.size})"
                } else {
                    "${selectedStatusFilter.label} Orders (${filteredOrders.size})"
                }
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandWhite
                )
            }
            if (filteredOrders.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandSurface),
                        border = BorderStroke(1.dp, BrandBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No ${selectedStatusFilter.label.lowercase()} orders found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandTextSecondary
                            )
                            if (selectedStatusFilter != OrderStatusFilter.ALL) {
                                OutlinedButton(
                                    onClick = { onSelectStatusFilter(OrderStatusFilter.ALL) },
                                    border = BorderStroke(1.dp, BrandOrange)
                                ) {
                                    Text("Show All Orders (${orders.size})", color = BrandAmber)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredOrders, key = { it.id }) { order ->
                    val assignedRider = riders.firstOrNull { it.id == order.assignedRiderId }
                    AdminOrderCard(
                        order = order,
                        assignedRider = assignedRider,
                        whatsappNumber = whatsappNumber,
                        onAssignClick = { onAssignClick(order) },
                        onEditBillClick = { onEditBillClick(order) },
                        onViewProofClick = { onViewProofClick(order) },
                        onVerifyPayment = { onVerifyPayment(order, it) },
                        onCancel = { onCancelOrder(order) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (highlight) BrandOrangeSoft else BrandSurfaceCard),
        border = BorderStroke(1.dp, if (highlight) BrandOrange else BrandBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = BrandTextSecondary)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = if (highlight) BrandAmber else BrandWhite)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    riders: List<Rider>,
    selectedStatusFilter: OrderStatusFilter,
    onSelectStatusFilter: (OrderStatusFilter) -> Unit,
    whatsappNumber: String,
    onAssignClick: (Order) -> Unit,
    onEditBillClick: (Order) -> Unit,
    onViewProofClick: (Order) -> Unit,
    onVerifyPayment: (Order, PaymentStatus) -> Unit,
    onUpdateStatus: (Order, OrderStatus) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OrderStatusSegmentedControl(
            selectedFilter = selectedStatusFilter,
            onSelectFilter = onSelectStatusFilter,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            testTagPrefix = "admin_orders_status_filter"
        )

        when (ordersState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandOrange)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(ordersState.message, color = BrandAmber)
            }
            is UiState.Success -> {
                val filtered = remember(ordersState.data, selectedStatusFilter) {
                    ordersState.data.filter { selectedStatusFilter.matches(it.parsedStatus) }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No ${selectedStatusFilter.label.lowercase()} orders",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandWhite
                            )
                            if (selectedStatusFilter != OrderStatusFilter.ALL) {
                                OutlinedButton(
                                    onClick = { onSelectStatusFilter(OrderStatusFilter.ALL) },
                                    border = BorderStroke(1.dp, BrandOrange)
                                ) {
                                    Text("Show All Orders (${ordersState.data.size})", color = BrandAmber)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            val assignedRider = riders.firstOrNull { it.id == order.assignedRiderId }
                            AdminOrderCard(
                                order = order,
                                assignedRider = assignedRider,
                                whatsappNumber = whatsappNumber,
                                onAssignClick = { onAssignClick(order) },
                                onEditBillClick = { onEditBillClick(order) },
                                onViewProofClick = { onViewProofClick(order) },
                                onVerifyPayment = { onVerifyPayment(order, it) },
                                onCancel = { onUpdateStatus(order, OrderStatus.CANCELLED) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: Order,
    assignedRider: Rider?,
    whatsappNumber: String,
    onAssignClick: () -> Unit,
    onEditBillClick: () -> Unit,
    onViewProofClick: () -> Unit,
    onVerifyPayment: (PaymentStatus) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    val payStatus = order.parsedPaymentStatus

    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
        border = BorderStroke(1.dp, BrandBorderBright),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = BrandAmber)
                    Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                    Text(
                        text = "Shopping: ${order.parsedShoppingStatus.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandTextSecondary
                    )
                }
                OrderStatusChip(status = status)
            }

            Text("Customer Request:", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, color = BrandWhite)
            Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
            Text(
                text = "GPS (${order.parsedLocationSource.label}): ${"%.5f".format(order.customerLat)}, ${"%.5f".format(order.customerLng)} • Open Google Maps",
                style = MaterialTheme.typography.labelSmall,
                color = BrandOrange,
                modifier = Modifier.clickable {
                    openGoogleMaps(context, order.customerLat, order.customerLng)
                }
            )

            // Multi-shop billing status card
            Surface(
                color = BrandSurfaceElevated,
                border = BorderStroke(1.dp, if (order.billConfirmed) BrandOrange else BrandAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (order.billConfirmed) "Final Bill Confirmed" else "Bill Draft / Unconfirmed",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (order.billConfirmed) BrandOrange else BrandAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${order.billItems.size} item(s) • ${order.uniqueShopsCount} shop(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandTextSecondary
                        )
                    }
                    if (order.billItems.isNotEmpty()) {
                        order.billItems.forEach { item ->
                            Text(
                                text = "• ${item.itemName} [${item.shopName}] ×${item.quantity} = Rs. ${item.lineTotalPkr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandWhite
                            )
                        }
                    }
                    Text(
                        text = "Subtotal: Rs. ${order.itemsAmountPkr} + Delivery: Rs. ${order.deliveryChargePkr} = Grand Total: Rs. ${order.totalAmountPkr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandAmber
                    )
                    if (!status.isTerminal) {
                        OutlinedButton(
                            onClick = onEditBillClick,
                            border = BorderStroke(1.dp, BrandOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("admin_edit_bill_button")
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (order.billItems.isEmpty()) "Add Multi-Shop Items & Prices" else "Edit Multi-Shop Bill / Confirm",
                                color = BrandWhite,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Admin Private Payment Details & Easypaisa Verification
            Surface(
                color = BrandSurface,
                border = BorderStroke(1.dp, if (payStatus == PaymentStatus.PENDING_VERIFICATION) BrandAmber else BrandBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Payment: ${order.paymentMethod} • ${payStatus.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (payStatus == PaymentStatus.VERIFIED) BrandOrange else BrandAmber
                    )
                    if (order.isEasypaisa) {
                        Text(
                            text = "Transaction ID: ${order.transactionId.ifBlank { "Awaiting customer proof" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (order.paymentProofBase64.isNotBlank()) {
                                OutlinedButton(
                                    onClick = onViewProofClick,
                                    border = BorderStroke(1.dp, BrandAmber),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("View Proof", color = BrandAmber, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (payStatus != PaymentStatus.VERIFIED && order.transactionId.isNotBlank()) {
                                Button(
                                    onClick = { onVerifyPayment(PaymentStatus.VERIFIED) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                                    modifier = Modifier.height(40.dp).testTag("admin_verify_payment_button")
                                ) {
                                    Text("Verify Payment", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (assignedRider != null) {
                Text(
                    text = "Assigned Rider (Private): ${assignedRider.name} (${assignedRider.phone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandOrange
                )
            } else if (order.assignedRiderId.isNotBlank()) {
                Text(
                    text = "Assigned Rider ID: ${order.assignedRiderId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandOrange
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openGoogleMaps(context, order.customerLat, order.customerLng) },
                    border = BorderStroke(1.dp, BrandBorderBright),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Map", color = BrandWhite, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        openWhatsApp(context, whatsappNumber, buildCustomerOrderWhatsAppMessage(order))
                    },
                    border = BorderStroke(1.dp, BrandOrange),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WA", color = BrandOrange, style = MaterialTheme.typography.labelMedium)
                }
                if (!status.isTerminal) {
                    Button(
                        onClick = onAssignClick,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("admin_assign_rider_button")
                    ) {
                        Text(
                            if (order.assignedRiderId.isBlank()) "Assign Rider" else "Reassign",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, BrandOrangeDeep),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Cancel", color = BrandOrangeDeep, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRidersTab(
    riders: List<Rider>,
    onAddRiderClick: () -> Unit,
    onEditRiderClick: (Rider) -> Unit,
    onToggleActive: (Rider) -> Unit,
    onDeleteRiderClick: (Rider) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandSurface),
                border = BorderStroke(1.dp, BrandOrange),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Secure Rider Management (Admin Only)",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Only Admin can add, edit, activate, deactivate, or remove riders. Riders cannot self-register or view other riders' orders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandTextSecondary
                        )
                    }
                }
            }
        }
        item {
            LarkanaLiveMapCard(
                title = "Live Fleet GPS Locations",
                customerLat = null,
                customerLng = null,
                fleetRiders = riders
            )
        }
        item {
            Button(
                onClick = onAddRiderClick,
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_rider_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add New Rider Account", fontWeight = FontWeight.ExtraBold)
            }
        }
        if (riders.isEmpty()) {
            item {
                Text("No riders created yet. Add a verified rider Google email above.", color = BrandTextMuted)
            }
        } else {
            items(riders, key = { it.id }) { rider ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(1.dp, if (rider.active) BrandBorderBright else BrandBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rider.name, style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                                Text(rider.email, style = MaterialTheme.typography.bodySmall, color = BrandAmber)
                                Text("${rider.phone} • ${rider.vehicleInfo}", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = rider.active,
                                    onCheckedChange = { onToggleActive(rider) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = BrandBlack,
                                        checkedTrackColor = BrandOrange,
                                        uncheckedThumbColor = BrandTextMuted,
                                        uncheckedTrackColor = BrandSurfaceElevated
                                    )
                                )
                                Text(
                                    text = if (rider.active) "Active" else "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rider.active) BrandAmber else BrandTextMuted
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val rLat = rider.lat
                            val rLng = rider.lng
                            OutlinedButton(
                                onClick = { if (rLat != null && rLng != null) openGoogleMaps(context, rLat, rLng) },
                                enabled = rLat != null && rLng != null,
                                border = BorderStroke(1.dp, BrandBorderBright),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(
                                    text = when {
                                        rLat == null || rLng == null -> "No GPS yet"
                                        rider.sharingLocation -> "Live GPS Pin"
                                        else -> "Last GPS Pin"
                                    },
                                    color = if (rLat != null && rLng != null) BrandAmber else BrandTextMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            OutlinedButton(
                                onClick = { dialPhoneNumber(context, rider.phone) },
                                border = BorderStroke(1.dp, BrandBorderBright),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Call", color = BrandWhite, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = { onEditRiderClick(rider) },
                                modifier = Modifier.testTag("admin_edit_rider_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit rider", tint = BrandAmber)
                            }
                            IconButton(
                                onClick = { onDeleteRiderClick(rider) },
                                modifier = Modifier.testTag("admin_delete_rider_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove rider", tint = BrandOrangeDeep)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomersTab(customers: List<CustomerSummary>) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (customers.isEmpty()) {
            item {
                Text("Customers appear here automatically once orders are placed.", color = BrandTextMuted)
            }
        } else {
            items(customers, key = { it.customerId }) { c ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(1.dp, BrandBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                            Text("${c.totalOrders} orders • Rs.${c.totalSpentPkr}", style = MaterialTheme.typography.labelMedium, color = BrandAmber)
                        }
                        Text("${c.phone} • ${c.email}", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                        Text("Last Address: ${c.lastAddress}", style = MaterialTheme.typography.bodySmall, color = BrandTextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { dialPhoneNumber(context, c.phone) },
                                border = BorderStroke(1.dp, BrandBorderBright),
                                modifier = Modifier.height(40.dp)
                            ) { Text("Call", color = BrandWhite, style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { openWhatsApp(context, c.phone, "Assalam-o-Alaikum ${c.name} from 5G Food Delivery Larkana!") },
                                border = BorderStroke(1.dp, BrandOrange),
                                modifier = Modifier.height(40.dp)
                            ) { Text("WhatsApp", color = BrandOrange, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    settings: AppSettings,
    onSaveSettings: (Long, String, String, List<String>) -> Unit,
) {
    var feeText by remember(settings.deliveryChargePkr) { mutableStateOf(settings.deliveryChargePkr.toString()) }
    var expressNote by remember(settings.expressNote) { mutableStateOf(settings.expressNote) }
    var whatsapp by remember(settings.whatsappNumber) { mutableStateOf(settings.whatsappNumber) }
    var methodsText by remember(settings.paymentMethods) { mutableStateOf(settings.paymentMethods.joinToString("\n")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                border = BorderStroke(1.dp, BrandBorderBright),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = BrandOrange)
                        Spacer(Modifier.width(8.dp))
                        Text("Delivery Charges & Payment Settings", style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                    }
                    BrandTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { c -> c.isDigit() } },
                        label = "Delivery Charge (PKR)",
                        keyboardType = KeyboardType.Number
                    )
                    BrandTextField(
                        value = expressNote,
                        onValueChange = { expressNote = it },
                        label = "Express Delivery Note"
                    )
                    BrandTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = "Business WhatsApp Number",
                        keyboardType = KeyboardType.Phone
                    )
                    BrandTextField(
                        value = methodsText,
                        onValueChange = { methodsText = it },
                        label = "Manual Payment Methods (one per line)",
                        singleLine = false
                    )
                    Button(
                        onClick = {
                            val fee = feeText.toLongOrNull() ?: 100L
                            val list = methodsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            onSaveSettings(fee, expressNote, whatsapp, list)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Save Settings", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditOrderBillDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSaveBill: (items: List<OrderBillItem>, deliveryFeePkr: Long, confirmFinal: Boolean) -> Unit,
) {
    val draftItems = remember(order.id) {
        mutableStateListOf<OrderBillItem>().apply { addAll(order.billItems) }
    }
    var deliveryFeeText by remember(order.id) { mutableStateOf(order.deliveryChargePkr.toString()) }

    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var itemName by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val subtotal = draftItems.sumOf { it.lineTotalPkr }
    val fee = deliveryFeeText.toLongOrNull()?.coerceIn(0L, 5000L) ?: 0L
    val grandTotal = subtotal + fee

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurfaceCard,
        title = {
            Text("Multi-Shop Bill • ${order.orderNumber}", color = BrandWhite, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BrandBlack,
                    border = BorderStroke(1.dp, BrandBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Customer Request:", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
                        Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                    }
                }

                if (draftItems.isNotEmpty()) {
                    Text("Added Items (${draftItems.size})", style = MaterialTheme.typography.labelLarge, color = BrandAmber)
                    draftItems.forEachIndexed { idx, item ->
                        Surface(
                            color = BrandSurfaceElevated,
                            border = BorderStroke(1.dp, BrandBorderBright),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.itemName} × ${item.quantity}", color = BrandWhite, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${item.shopName} • Rs. ${item.pricePkr} ea = Rs. ${item.lineTotalPkr}",
                                        color = BrandAmber,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (item.notes.isNotBlank()) {
                                        Text(item.notes, color = BrandTextMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingIndex = idx
                                            itemName = item.itemName
                                            shopName = item.shopName
                                            qtyText = item.quantity.toString()
                                            priceText = item.pricePkr.toString()
                                            notes = item.notes
                                            formError = null
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit item", tint = BrandAmber, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            draftItems.removeAt(idx)
                                            if (editingIndex == idx) {
                                                editingIndex = null
                                                itemName = ""
                                                shopName = ""
                                                qtyText = "1"
                                                priceText = ""
                                                notes = ""
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = BrandOrangeDeep, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = BrandBorder)
                Text(
                    text = if (editingIndex != null) "Edit Item #${editingIndex!! + 1}" else "Add Item from Any Shop",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandOrange
                )
                BrandTextField(value = itemName, onValueChange = { itemName = it }, label = "Item Name (e.g. Chicken Biryani)")
                BrandTextField(value = shopName, onValueChange = { shopName = it }, label = "Shop Name (e.g. Al-Noor, Al-Madina)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrandTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                        label = "Qty",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    BrandTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                        label = "Actual Unit Price (PKR)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(2f)
                    )
                }
                BrandTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")

                if (!formError.isNullOrBlank()) {
                    Text(formError!!, color = BrandOrangeDeep, style = MaterialTheme.typography.bodySmall)
                }

                OutlinedButton(
                    onClick = {
                        val cleanItem = itemName.trim()
                        val cleanShop = shopName.trim()
                        val qty = qtyText.toLongOrNull() ?: 0L
                        val price = priceText.toLongOrNull()
                        if (cleanItem.isEmpty() || cleanShop.isEmpty() || qty !in 1L..100L || price == null) {
                            formError = "Enter item name, shop name, qty (1-100), and actual PKR price."
                            return@OutlinedButton
                        }
                        val entry = OrderBillItem(
                            itemName = cleanItem,
                            shopName = cleanShop,
                            quantity = qty,
                            pricePkr = price,
                            notes = notes.trim()
                        )
                        val targetIdx = editingIndex
                        if (targetIdx != null && targetIdx in draftItems.indices) {
                            draftItems[targetIdx] = entry
                        } else {
                            draftItems.add(entry)
                        }
                        editingIndex = null
                        itemName = ""
                        shopName = ""
                        qtyText = "1"
                        priceText = ""
                        notes = ""
                        formError = null
                    },
                    border = BorderStroke(1.dp, BrandAmber),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (editingIndex != null) "Update Item in Bill" else "Add Item to Bill",
                        color = BrandAmber,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = BrandBorder)
                BrandTextField(
                    value = deliveryFeeText,
                    onValueChange = { deliveryFeeText = it.filter { c -> c.isDigit() } },
                    label = "Delivery Charge (PKR)",
                    keyboardType = KeyboardType.Number
                )

                Surface(
                    color = BrandBlack,
                    border = BorderStroke(1.dp, BrandOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shopping Subtotal", color = BrandTextSecondary, style = MaterialTheme.typography.bodySmall)
                            Text("Rs. $subtotal", color = BrandWhite, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Charge", color = BrandTextSecondary, style = MaterialTheme.typography.bodySmall)
                            Text("Rs. $fee", color = BrandWhite, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", color = BrandAmber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Rs. $grandTotal", color = BrandOrange, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveBill(draftItems.toList(), fee, true) },
                enabled = draftItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack)
            ) {
                Text("Confirm Final", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onSaveBill(draftItems.toList(), fee, false) }) {
                    Text("Save Draft", color = BrandAmber)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = BrandTextSecondary)
                }
            }
        }
    )
}

@Composable
private fun AssignRiderDialog(
    order: Order,
    riders: List<Rider>,
    onDismiss: () -> Unit,
    onAssign: (Rider) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurfaceCard,
        title = { Text("Assign Rider • ${order.orderNumber}", color = BrandWhite) },
        text = {
            if (riders.isEmpty()) {
                Text("No active riders found. Add or activate a rider in the Riders & GPS tab first.", color = BrandAmber)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    riders.forEach { r ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandSurfaceElevated),
                            border = BorderStroke(1.dp, BrandBorderBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAssign(r) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(r.name, color = BrandWhite, style = MaterialTheme.typography.titleSmall)
                                Text("${r.phone} • ${r.vehicleInfo}", color = BrandAmber, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = BrandAmber) }
        }
    )
}

@Composable
private fun PaymentProofDialog(
    order: Order,
    onDismiss: () -> Unit,
    onVerify: () -> Unit,
    onReject: () -> Unit,
) {
    val bmp = remember(order.paymentProofBase64) { decodeBase64ToBitmap(order.paymentProofBase64) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurfaceCard,
        title = { Text("Easypaisa Proof • ${order.orderNumber}", color = BrandWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Amount: Rs. ${order.totalAmountPkr}", color = BrandAmber, style = MaterialTheme.typography.titleSmall)
                Text("Transaction ID: ${order.transactionId}", color = BrandWhite, style = MaterialTheme.typography.bodyMedium)
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Customer payment proof screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("No screenshot attached.", color = BrandTextMuted)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onVerify,
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Verify", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReject) { Text("Reject", color = BrandOrangeDeep) }
                TextButton(onClick = onDismiss) { Text("Close", color = BrandTextSecondary) }
            }
        }
    )
}

@Composable
private fun AddRiderDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, phone: String, email: String, vehicle: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("Honda CD-70") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurfaceCard,
        title = { Text("Add Delivery Rider", color = BrandWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandTextField(value = name, onValueChange = { name = it }, label = "Rider Full Name")
                BrandTextField(value = phone, onValueChange = { phone = it }, label = "Phone Number", keyboardType = KeyboardType.Phone)
                BrandTextField(value = email, onValueChange = { email = it }, label = "Rider Google Email", keyboardType = KeyboardType.Email)
                BrandTextField(value = vehicle, onValueChange = { vehicle = it }, label = "Bike / Vehicle Info")
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, phone, email, vehicle) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack)
            ) { Text("Create Rider", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BrandTextSecondary) }
        }
    )
}

@Composable
private fun EditRiderDialog(
    rider: Rider,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String, vehicle: String, active: Boolean) -> Unit,
) {
    var name by remember(rider.id) { mutableStateOf(rider.name) }
    var phone by remember(rider.id) { mutableStateOf(rider.phone) }
    var email by remember(rider.id) { mutableStateOf(rider.email) }
    var vehicle by remember(rider.id) { mutableStateOf(rider.vehicleInfo) }
    var active by remember(rider.id) { mutableStateOf(rider.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurfaceCard,
        title = { Text("Edit Rider Account", color = BrandWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandTextField(value = name, onValueChange = { name = it }, label = "Rider Full Name")
                BrandTextField(value = phone, onValueChange = { phone = it }, label = "Phone Number", keyboardType = KeyboardType.Phone)
                BrandTextField(value = email, onValueChange = { email = it }, label = "Rider Google Email", keyboardType = KeyboardType.Email)
                BrandTextField(value = vehicle, onValueChange = { vehicle = it }, label = "Bike / Vehicle Info")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account Active", color = BrandWhite, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BrandBlack,
                            checkedTrackColor = BrandOrange,
                            uncheckedThumbColor = BrandTextMuted,
                            uncheckedTrackColor = BrandSurfaceElevated
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, email, vehicle, active) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack)
            ) { Text("Save Changes", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BrandTextSecondary) }
        }
    )
}
