package com.example.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LocationSource
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.OrderStatusFilter
import com.example.data.model.PaymentMethodType
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.ui.components.FiveGBrandFooter
import com.example.ui.components.FiveGHelpLineFooter
import com.example.ui.components.LarkanaLiveMapCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.OrderStatusSegmentedControl
import com.example.ui.components.OrderStatusStepper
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
import com.example.util.EASYPAISA_ACCOUNT_NUMBER
import com.example.util.EASYPAISA_TILL_ID
import com.example.util.LARKANA_DEFAULT_LAT
import com.example.util.LARKANA_DEFAULT_LNG
import com.example.util.buildCustomerOrderWhatsAppMessage
import com.example.util.decodeBase64ToBitmap
import com.example.util.encodeUriToCompactBase64
import com.example.util.fetchCurrentLocation
import com.example.util.googleMapsPinUrl
import com.example.util.hasLocationPermission
import com.example.util.openGoogleMaps
import com.example.util.openWhatsApp
import com.example.viewmodel.CustomerViewModel
import kotlinx.coroutines.launch

@Composable
fun CustomerPanelScreen(
    viewModel: CustomerViewModel,
    defaultCustomerName: String,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val lastPlacedOrder by viewModel.lastPlacedOrder.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedStatusFilter by remember { mutableStateOf(OrderStatusFilter.ALL) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BrandBlack)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = BrandSurface,
            contentColor = BrandOrange,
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
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Place Order", fontWeight = FontWeight.Bold) },
                selectedContentColor = BrandOrange,
                unselectedContentColor = BrandTextSecondary,
                modifier = Modifier.testTag("customer_tab_order")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Track Orders", fontWeight = FontWeight.Bold) },
                selectedContentColor = BrandOrange,
                unselectedContentColor = BrandTextSecondary,
                modifier = Modifier.testTag("customer_tab_track")
            )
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
                    Text(
                        text = actionMessage!!,
                        color = BrandWhite,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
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
            if (selectedTab == 0) {
                CustomerOrderFormTab(
                    defaultCustomerName = defaultCustomerName,
                    deliveryChargePkr = settings.deliveryChargePkr,
                    expressNote = settings.expressNote,
                    whatsappNumber = settings.whatsappNumber.ifBlank { BRAND_WHATSAPP_RAW },
                    isSubmitting = isSubmitting,
                    lastPlacedOrder = lastPlacedOrder,
                    onSubmitOrder = { name, phone, requestText, payMethod, addr, lat, lng, locSource ->
                        viewModel.placeOrder(
                            customerName = name,
                            customerPhone = phone,
                            requestText = requestText,
                            deliveryChargePkr = settings.deliveryChargePkr,
                            paymentMethod = payMethod,
                            deliveryAddress = addr,
                            customerLat = lat,
                            customerLng = lng,
                            locationSource = locSource,
                        )
                    },
                    onSwitchToTrack = {
                        viewModel.clearLastPlacedOrder()
                        selectedTab = 1
                    }
                )
            } else {
                CustomerTrackOrdersTab(
                    ordersState = ordersState,
                    selectedStatusFilter = selectedStatusFilter,
                    onSelectStatusFilter = { selectedStatusFilter = it },
                    whatsappNumber = settings.whatsappNumber.ifBlank { BRAND_WHATSAPP_RAW },
                    isSubmitting = isSubmitting,
                    onSubmitFinalPayment = { orderId, method, txId, proofB64 ->
                        viewModel.submitFinalBillPayment(orderId, method, txId, proofB64)
                    },
                    onCancelOrder = { viewModel.cancelOrder(it) }
                )
            }
        }
        FiveGHelpLineFooter()
    }
}

@Composable
private fun CustomerOrderFormTab(
    defaultCustomerName: String,
    deliveryChargePkr: Long,
    expressNote: String,
    whatsappNumber: String,
    isSubmitting: Boolean,
    lastPlacedOrder: Order?,
    onSubmitOrder: (
        name: String,
        phone: String,
        requestText: String,
        paymentMethod: PaymentMethodType,
        address: String,
        lat: Double,
        lng: Double,
        locationSource: LocationSource,
    ) -> Unit,
    onSwitchToTrack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var customerName by remember(defaultCustomerName) { mutableStateOf(defaultCustomerName) }
    var customerPhone by remember { mutableStateOf("") }
    var requestText by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }

    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var locationSource by remember { mutableStateOf<LocationSource?>(null) }
    var gpsStatus by remember { mutableStateOf("Tap Send Order to request GPS, or capture/tap map manually.") }
    var isFetchingGps by remember { mutableStateOf(false) }
    var showManualLocationFallback by remember { mutableStateOf(false) }
    var pendingSubmitAfterGps by remember { mutableStateOf(false) }
    var manualLatText by remember { mutableStateOf("") }
    var manualLngText by remember { mutableStateOf("") }

    var selectedPayment by remember { mutableStateOf(PaymentMethodType.CASH_ON_DELIVERY) }

    fun validateBasicInputs(): String? {
        if (customerName.trim().length < 2) return "Please enter your full name."
        if (customerPhone.trim().length < 7) return "Please enter a valid mobile number."
        if (requestText.trim().length < 2) return "Please write the items you need in the request box."
        if (deliveryAddress.trim().length < 4) return "Please enter your Larkana delivery address."
        return null
    }

    fun triggerSubmit(resolvedLat: Double, resolvedLng: Double, resolvedSource: LocationSource) {
        onSubmitOrder(
            customerName,
            customerPhone,
            requestText,
            selectedPayment,
            deliveryAddress,
            resolvedLat,
            resolvedLng,
            resolvedSource
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                isFetchingGps = true
                gpsStatus = "Fetching current GPS coordinates..."
                val loc = fetchCurrentLocation(context)
                isFetchingGps = false
                if (loc != null) {
                    lat = loc.first
                    lng = loc.second
                    locationSource = LocationSource.GPS
                    manualLatText = "%.6f".format(loc.first)
                    manualLngText = "%.6f".format(loc.second)
                    gpsStatus = "GPS locked (${"%.5f".format(loc.first)}, ${"%.5f".format(loc.second)})"
                    if (pendingSubmitAfterGps) {
                        pendingSubmitAfterGps = false
                        triggerSubmit(loc.first, loc.second, LocationSource.GPS)
                    }
                } else {
                    pendingSubmitAfterGps = false
                    showManualLocationFallback = true
                    gpsStatus = "GPS signal unavailable — share location manually by tapping the map or entering pin below."
                }
            }
        } else {
            pendingSubmitAfterGps = false
            showManualLocationFallback = true
            gpsStatus = "GPS permission denied — please share your location manually using the map or pin below."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (lastPlacedOrder != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(2.dp, BrandAmber),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BrandAmber)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Request Received • ${lastPlacedOrder.orderNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandWhite
                            )
                        }
                        Text(
                            text = "Shopping Subtotal: Pending Admin Confirmation • Delivery Fee: Rs. ${lastPlacedOrder.deliveryChargePkr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandAmber
                        )
                        Text(
                            text = "Location (${lastPlacedOrder.parsedLocationSource.label}): ${googleMapsPinUrl(lastPlacedOrder.customerLat, lastPlacedOrder.customerLng)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandTextSecondary,
                            modifier = Modifier.clickable {
                                openGoogleMaps(context, lastPlacedOrder.customerLat, lastPlacedOrder.customerLng)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    openGoogleMaps(context, lastPlacedOrder.customerLat, lastPlacedOrder.customerLng)
                                },
                                border = BorderStroke(1.dp, BrandAmber),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open Maps Pin", color = BrandWhite, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onSwitchToTrack,
                                border = BorderStroke(1.dp, BrandOrange),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Track & View Bill", color = BrandOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                openWhatsApp(
                                    context,
                                    whatsappNumber,
                                    buildCustomerOrderWhatsAppMessage(lastPlacedOrder)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_whatsapp_order_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Order on WhatsApp ($whatsappNumber)", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Express multi-shop service banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                border = BorderStroke(1.dp, BrandBorderBright),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, tint = BrandOrange)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Larkana Multi-Shop Shopping & Delivery",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandWhite
                            )
                            Text(
                                text = expressNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandTextSecondary
                            )
                        }
                    }
                    Surface(
                        color = BrandOrange,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Fee Rs. $deliveryChargePkr",
                            color = BrandBlack,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Simple 1-box customer request form (NO price inputs or fake guesses)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandSurface),
                border = BorderStroke(1.dp, BrandBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Your Order Request", style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                    Text(
                        text = "Write everything you need from any restaurants, bakeries, marts, or medical stores in Larkana. No need to enter prices — Admin will verify real shop prices and send your final bill.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandTextSecondary
                    )

                    BrandTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = "Your Full Name",
                        tag = "customer_name_input"
                    )
                    BrandTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = "Mobile Number (e.g. 03001234567)",
                        keyboardType = KeyboardType.Phone,
                        tag = "customer_phone_input"
                    )
                    OutlinedTextField(
                        value = requestText,
                        onValueChange = { requestText = it },
                        label = { Text("What do you need? (Items, shops, quantities, notes)") },
                        placeholder = {
                            Text(
                                "Example: 2x Chicken Biryani from Al-Noor, 1x 1.5L Pepsi from Al-Madina Mart, 1x Panadol strip from City Medical",
                                color = BrandTextMuted
                            )
                        },
                        singleLine = false,
                        minLines = 4,
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandOrange,
                            unfocusedBorderColor = BrandBorderBright,
                            focusedLabelColor = BrandAmber,
                            unfocusedLabelColor = BrandTextMuted,
                            focusedTextColor = BrandWhite,
                            unfocusedTextColor = BrandWhite,
                            cursorColor = BrandOrange,
                            focusedContainerColor = BrandBlack,
                            unfocusedContainerColor = BrandBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_request_input")
                    )
                    BrandTextField(
                        value = deliveryAddress,
                        onValueChange = { deliveryAddress = it },
                        label = "Larkana Delivery Address (House, Street, Area)",
                        singleLine = false,
                        tag = "customer_address_input"
                    )
                }
            }
        }

        // GPS location + manual fallback card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pendingSubmitAfterGps = false
                            if (hasLocationPermission(context)) {
                                scope.launch {
                                    isFetchingGps = true
                                    gpsStatus = "Fetching current GPS..."
                                    val loc = fetchCurrentLocation(context)
                                    isFetchingGps = false
                                    if (loc != null) {
                                        lat = loc.first
                                        lng = loc.second
                                        locationSource = LocationSource.GPS
                                        manualLatText = "%.6f".format(loc.first)
                                        manualLngText = "%.6f".format(loc.second)
                                        gpsStatus = "Live GPS pinned (${"%.5f".format(loc.first)}, ${"%.5f".format(loc.second)})"
                                    } else {
                                        showManualLocationFallback = true
                                        gpsStatus = "GPS unavailable right now — share location manually below."
                                    }
                                }
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandSurfaceElevated, contentColor = BrandAmber),
                        border = BorderStroke(1.dp, BrandOrange),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("get_gps_button")
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFetchingGps) "Locating..." else "Use Current GPS", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showManualLocationFallback = !showManualLocationFallback },
                        border = BorderStroke(1.dp, BrandBorderBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Manual Pin", color = BrandWhite, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Text(gpsStatus, style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)

                val capturedLat = lat
                val capturedLng = lng
                if (capturedLat != null && capturedLng != null) {
                    val mapLink = googleMapsPinUrl(capturedLat, capturedLng)
                    Surface(
                        color = BrandSurfaceCard,
                        border = BorderStroke(1.dp, BrandAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openGoogleMaps(context, capturedLat, capturedLng) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Location Shared (${locationSource?.label ?: "PIN"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandAmber
                                )
                                Text(
                                    text = mapLink,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.Map, contentDescription = "Open Google Maps Link", tint = BrandOrange)
                        }
                    }
                }

                if (showManualLocationFallback) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandSurface),
                        border = BorderStroke(1.dp, BrandAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Manual Location Sharing",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandAmber
                            )
                            Text(
                                text = "Tap anywhere on the Larkana map below to drop your pin, or enter/use Larkana Center manually:",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandTextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrandTextField(
                                    value = manualLatText,
                                    onValueChange = { manualLatText = it },
                                    label = "Latitude",
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1f)
                                )
                                BrandTextField(
                                    value = manualLngText,
                                    onValueChange = { manualLngText = it },
                                    label = "Longitude",
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val parsedLat = manualLatText.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
                                        val parsedLng = manualLngText.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
                                        if (parsedLat != null && parsedLng != null) {
                                            lat = parsedLat
                                            lng = parsedLng
                                            locationSource = LocationSource.MANUAL
                                            gpsStatus = "Manual pin confirmed (${"%.5f".format(parsedLat)}, ${"%.5f".format(parsedLng)})"
                                        } else {
                                            Toast.makeText(context, "Enter valid Latitude & Longitude or tap map.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    border = BorderStroke(1.dp, BrandAmber),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text("Apply Coords", color = BrandAmber, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        lat = LARKANA_DEFAULT_LAT
                                        lng = LARKANA_DEFAULT_LNG
                                        manualLatText = LARKANA_DEFAULT_LAT.toString()
                                        manualLngText = LARKANA_DEFAULT_LNG.toString()
                                        locationSource = LocationSource.MANUAL
                                        gpsStatus = "Manual Larkana City Center pin set."
                                    },
                                    border = BorderStroke(1.dp, BrandBorderBright),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text("Larkana Center", color = BrandWhite, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                LarkanaLiveMapCard(
                    title = "Delivery Pin Location",
                    customerLat = lat,
                    customerLng = lng,
                    interactivePinPicker = true,
                    onPickLocation = { pickedLat, pickedLng ->
                        lat = pickedLat
                        lng = pickedLng
                        manualLatText = "%.6f".format(pickedLat)
                        manualLngText = "%.6f".format(pickedLng)
                        locationSource = LocationSource.MANUAL
                        gpsStatus = "Pin set manually (${"%.5f".format(pickedLat)}, ${"%.5f".format(pickedLng)})"
                    }
                )
            }
        }

        // CUSTOMER DASHBOARD ONLY: Payment preference preview (Cash on Delivery + Easypaisa)
        item {
            CustomerPaymentSectionCard(
                selectedPayment = selectedPayment,
                onSelectPayment = { selectedPayment = it },
                showProofUpload = false,
                transactionId = "",
                onTransactionIdChange = {},
                paymentProofBase64 = "",
                onCopyNumber = {
                    clipboard.setText(AnnotatedString(EASYPAISA_ACCOUNT_NUMBER))
                    Toast.makeText(context, "Easypaisa number $EASYPAISA_ACCOUNT_NUMBER copied!", Toast.LENGTH_SHORT).show()
                },
                onPickScreenshot = {},
                onClearScreenshot = {}
            )
        }

        // Submit request button (triggers GPS permission / capture automatically if not yet captured)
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Items Bill", color = BrandTextSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text("Confirmed by Admin after check", color = BrandAmber, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Standard Delivery Charge", color = BrandTextSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text("Rs. $deliveryChargePkr", color = BrandWhite, style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider(color = BrandBorder)

                    Button(
                        onClick = {
                            val validationError = validateBasicInputs()
                            if (validationError != null) {
                                Toast.makeText(context, validationError, Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val existingLat = lat
                            val existingLng = lng
                            val existingSource = locationSource
                            if (existingLat != null && existingLng != null && existingSource != null) {
                                triggerSubmit(existingLat, existingLng, existingSource)
                            } else if (hasLocationPermission(context)) {
                                scope.launch {
                                    isFetchingGps = true
                                    gpsStatus = "Fetching GPS location before sending order..."
                                    val loc = fetchCurrentLocation(context)
                                    isFetchingGps = false
                                    if (loc != null) {
                                        lat = loc.first
                                        lng = loc.second
                                        locationSource = LocationSource.GPS
                                        gpsStatus = "GPS locked (${"%.5f".format(loc.first)}, ${"%.5f".format(loc.second)})"
                                        triggerSubmit(loc.first, loc.second, LocationSource.GPS)
                                    } else {
                                        showManualLocationFallback = true
                                        gpsStatus = "GPS unavailable right now — tap map or set Manual Pin, then press Send Order."
                                        Toast.makeText(context, "GPS unavailable — please set manual pin on map.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                pendingSubmitAfterGps = true
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isSubmitting && !isFetchingGps,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandOrange,
                            contentColor = BrandBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("submit_order_button")
                    ) {
                        if (isSubmitting || isFetchingGps) {
                            CircularProgressIndicator(
                                color = BrandBlack,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Send Order & Share Location",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        item { FiveGBrandFooter() }
    }
}

@Composable
private fun CustomerPaymentSectionCard(
    selectedPayment: PaymentMethodType,
    onSelectPayment: (PaymentMethodType) -> Unit,
    showProofUpload: Boolean,
    transactionId: String,
    onTransactionIdChange: (String) -> Unit,
    paymentProofBase64: String,
    onCopyNumber: () -> Unit,
    onPickScreenshot: () -> Unit,
    onClearScreenshot: () -> Unit,
) {
    val context = LocalContext.current
    val qrResId = remember(context) {
        context.resources.getIdentifier("easypaisa_qr", "drawable", context.packageName)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurface),
        border = BorderStroke(1.dp, BrandBorderBright),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_payment_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = BrandOrange)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandWhite
                )
            }

            PaymentOptionCard(
                title = "1. CASH ON DELIVERY",
                subtitle = "Customer pays cash when receiving the order.",
                selected = selectedPayment == PaymentMethodType.CASH_ON_DELIVERY,
                onClick = { onSelectPayment(PaymentMethodType.CASH_ON_DELIVERY) },
                testTag = "payment_cod_option"
            )

            PaymentOptionCard(
                title = "2. ONLINE PAYMENT – EASYPAISA",
                subtitle = "5G Food Delivery • 03337577768 • Till ID: $EASYPAISA_TILL_ID (Pending Admin Verification)",
                selected = selectedPayment == PaymentMethodType.ONLINE_EASYPAISA,
                onClick = { onSelectPayment(PaymentMethodType.ONLINE_EASYPAISA) },
                testTag = "payment_easypaisa_option"
            )

            if (selectedPayment == PaymentMethodType.ONLINE_EASYPAISA) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
                    border = BorderStroke(1.dp, BrandOrange),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "5G Food Delivery — Easypaisa",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandAmber,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Account Number", style = MaterialTheme.typography.labelSmall, color = BrandTextMuted)
                                Text(
                                    text = EASYPAISA_ACCOUNT_NUMBER,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrandWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Till ID: $EASYPAISA_TILL_ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandAmber
                                )
                            }
                            Button(
                                onClick = onCopyNumber,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("copy_easypaisa_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Number", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (qrResId != 0) {
                            Surface(
                                color = BrandWhite,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = qrResId),
                                    contentDescription = "Official 5G Food Delivery Easypaisa QR Code (Till ID $EASYPAISA_TILL_ID)",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .padding(8.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = BrandBlack,
                                border = BorderStroke(1.dp, BrandBorderBright),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = BrandAmber,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "5G Food Delivery • Till ID: $EASYPAISA_TILL_ID",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BrandWhite
                                    )
                                    Text(
                                        text = "Use Account 03337577768 or Till ID $EASYPAISA_TILL_ID (QR asset slot: res/drawable/easypaisa_qr.jpg).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandTextSecondary
                                    )
                                }
                            }
                        }

                        if (showProofUpload) {
                            BrandTextField(
                                value = transactionId,
                                onValueChange = onTransactionIdChange,
                                label = "Easypaisa Transaction ID (Required)",
                                tag = "easypaisa_tx_id_input"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onPickScreenshot,
                                    border = BorderStroke(1.dp, BrandAmber),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("upload_payment_screenshot_button")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (paymentProofBase64.isBlank()) "Upload Screenshot Proof" else "Change Screenshot",
                                        color = BrandWhite,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (paymentProofBase64.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = onClearScreenshot,
                                        border = BorderStroke(1.dp, BrandOrangeDeep),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Remove", color = BrandOrangeDeep)
                                    }
                                }
                            }

                            val previewBitmap = remember(paymentProofBase64) { decodeBase64ToBitmap(paymentProofBase64) }
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Uploaded Easypaisa payment screenshot",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        } else {
                            Text(
                                text = "Once Admin confirms your final multi-shop bill, enter your Easypaisa Transaction ID and screenshot in Track Orders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) BrandOrangeSoft else BrandSurfaceCard
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BrandOrange else BrandBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) BrandAmber else BrandWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandTextSecondary
                )
            }
            if (selected) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = BrandOrange)
            }
        }
    }
}

@Composable
private fun CustomerTrackOrdersTab(
    ordersState: UiState<List<Order>>,
    selectedStatusFilter: OrderStatusFilter,
    onSelectStatusFilter: (OrderStatusFilter) -> Unit,
    whatsappNumber: String,
    isSubmitting: Boolean,
    onSubmitFinalPayment: (orderId: String, method: PaymentMethodType, txId: String, proofB64: String) -> Unit,
    onCancelOrder: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OrderStatusSegmentedControl(
            selectedFilter = selectedStatusFilter,
            onSelectFilter = onSelectStatusFilter,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            testTagPrefix = "customer_status_filter"
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (ordersState) {
                UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrandOrange)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(ordersState.message, color = BrandAmber, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is UiState.Success -> {
                    val allOrders = ordersState.data
                    val filteredOrders = remember(allOrders, selectedStatusFilter) {
                        allOrders.filter { selectedStatusFilter.matches(it.parsedStatus) }
                    }

                    if (allOrders.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Fastfood, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(48.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("No orders yet", style = MaterialTheme.typography.titleMedium, color = BrandWhite)
                                Text(
                                    "Send your shopping & delivery request from the Place Order tab!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandTextSecondary
                                )
                            }
                        }
                    } else if (filteredOrders.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Fastfood, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(42.dp))
                                Text(
                                    text = "No ${selectedStatusFilter.label.lowercase()} orders",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrandWhite
                                )
                                OutlinedButton(
                                    onClick = { onSelectStatusFilter(OrderStatusFilter.ALL) },
                                    border = BorderStroke(1.dp, BrandOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Show All Orders (${allOrders.size})", color = BrandAmber)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filteredOrders, key = { it.id }) { order ->
                                CustomerTrackedOrderCard(
                                    order = order,
                                    whatsappNumber = whatsappNumber,
                                    isSubmitting = isSubmitting,
                                    onSubmitFinalPayment = onSubmitFinalPayment,
                                    onCancelOrder = { onCancelOrder(order.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerTrackedOrderCard(
    order: Order,
    whatsappNumber: String,
    isSubmitting: Boolean,
    onSubmitFinalPayment: (orderId: String, method: PaymentMethodType, txId: String, proofB64: String) -> Unit,
    onCancelOrder: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val status = order.parsedStatus
    val pStatus = order.parsedPaymentStatus

    var payMethod by remember(order.id, order.paymentMethod) {
        mutableStateOf(PaymentMethodType.fromRaw(order.paymentMethod))
    }
    var txIdInput by remember(order.id, order.transactionId) {
        mutableStateOf(order.transactionId)
    }
    var proofB64 by remember(order.id, order.paymentProofBase64) {
        mutableStateOf(order.paymentProofBase64)
    }

    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeUriToCompactBase64(context, uri)
            if (encoded != null) {
                proofB64 = encoded
                Toast.makeText(context, "Payment screenshot attached.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Image too large — choose a clearer smaller screenshot.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = BrandSurfaceCard),
        border = BorderStroke(1.dp, BrandBorderBright),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = BrandAmber)
                    Text(
                        text = if (order.billConfirmed) {
                            "Final Bill: Rs. ${order.totalAmountPkr} • ${order.paymentMethod}"
                        } else {
                            "Awaiting Final Bill • Fee Rs. ${order.deliveryChargePkr}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandWhite
                    )
                }
                OrderStatusChip(status = status)
            }

            OrderStatusStepper(status = status)

            Surface(
                color = BrandSurface,
                border = BorderStroke(1.dp, BrandBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Your Request", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, color = BrandWhite)
                    Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                    Text(
                        text = "Drop Pin (${order.parsedLocationSource.label}): Open in Google Maps",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandOrange,
                        modifier = Modifier.clickable {
                            openGoogleMaps(context, order.customerLat, order.customerLng)
                        }
                    )
                }
            }

            // Itemized Multi-Shop Bill Card
            Surface(
                color = BrandSurfaceElevated,
                border = BorderStroke(1.dp, if (order.billConfirmed) BrandOrange else BrandBorderBright),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (order.billConfirmed) "FINAL ORDER BILL" else "ORDER BILL (PENDING)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (order.billConfirmed) BrandAmber else BrandWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            color = if (order.billConfirmed) BrandOrange else BrandSurface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (order.billConfirmed) "CONFIRMED" else "DRAFT / PENDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (order.billConfirmed) BrandBlack else BrandTextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (order.billItems.isEmpty()) {
                        Text(
                            text = "Admin will add actual item prices from each shop shortly. Delivery fee: Rs. ${order.deliveryChargePkr}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandTextSecondary
                        )
                    } else {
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
                                    Text(
                                        text = buildString {
                                            append("Shop: ${item.shopName}")
                                            append(" • Rs. ${item.pricePkr} each")
                                            if (item.notes.isNotBlank()) append(" • ${item.notes}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandTextSecondary
                                    )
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
                            Text("Items Subtotal", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                            Text("Rs. ${order.itemsAmountPkr}", style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Charges", style = MaterialTheme.typography.bodySmall, color = BrandTextSecondary)
                            Text("Rs. ${order.deliveryChargePkr}", style = MaterialTheme.typography.bodySmall, color = BrandWhite)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", style = MaterialTheme.typography.titleSmall, color = BrandWhite, fontWeight = FontWeight.ExtraBold)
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

            // Payment status & final bill payment action (ONLY Customer Dashboard)
            Surface(
                color = if (pStatus == PaymentStatus.VERIFIED) BrandOrangeSoft else BrandSurfaceElevated,
                border = BorderStroke(1.dp, if (pStatus == PaymentStatus.VERIFIED) BrandOrange else BrandBorderBright),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val txNote = if (order.transactionId.isNotBlank()) " • Tx: ${order.transactionId}" else ""
                Text(
                    text = "Payment Status: ${pStatus.label}$txNote",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pStatus == PaymentStatus.VERIFIED) BrandAmber else BrandTextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            if (order.billConfirmed && !status.isTerminal && pStatus != PaymentStatus.VERIFIED) {
                CustomerPaymentSectionCard(
                    selectedPayment = payMethod,
                    onSelectPayment = { payMethod = it },
                    showProofUpload = true,
                    transactionId = txIdInput,
                    onTransactionIdChange = { txIdInput = it },
                    paymentProofBase64 = proofB64,
                    onCopyNumber = {
                        clipboard.setText(AnnotatedString(EASYPAISA_ACCOUNT_NUMBER))
                        Toast.makeText(context, "Easypaisa number $EASYPAISA_ACCOUNT_NUMBER copied!", Toast.LENGTH_SHORT).show()
                    },
                    onPickScreenshot = {
                        proofPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearScreenshot = { proofB64 = "" }
                )

                Button(
                    onClick = { onSubmitFinalPayment(order.id, payMethod, txIdInput, proofB64) },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange, contentColor = BrandBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_final_payment_button")
                ) {
                    Text(
                        text = if (payMethod == PaymentMethodType.ONLINE_EASYPAISA) {
                            "Submit Easypaisa Proof (Pending Verification)"
                        } else {
                            "Confirm Cash on Delivery • Rs. ${order.totalAmountPkr}"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // STRICT PRIVACY: Generic partner status ONLY (no Rider name, phone, or email exposed to Customer)
            if (order.assignedRiderId.isNotBlank()) {
                Surface(
                    color = BrandSurfaceElevated,
                    border = BorderStroke(1.dp, BrandBorderBright),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "5G Delivery Partner Assigned",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandWhite
                            )
                            Text(
                                text = "Shopping & Delivery: ${order.parsedShoppingStatus.label} (Rider identity protected)",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandAmber
                            )
                        }
                    }
                }
            }

            // Live Rider GPS Map shown ONLY while delivery is active (ACCEPTED / PICKED_UP)
            if (status.isActiveDelivery && order.riderLat != null && order.riderLng != null) {
                LarkanaLiveMapCard(
                    title = "Live 5G Delivery Location",
                    customerLat = order.customerLat,
                    customerLng = order.customerLng,
                    riderLat = order.riderLat,
                    riderLng = order.riderLng,
                    riderLabel = "5G Delivery Partner"
                )
            } else if (status == OrderStatus.DELIVERED) {
                Text(
                    text = "Delivery completed — live GPS sharing stopped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openWhatsApp(context, whatsappNumber, buildCustomerOrderWhatsAppMessage(order))
                    },
                    border = BorderStroke(1.dp, BrandOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("WhatsApp Admin", color = BrandOrange, style = MaterialTheme.typography.labelLarge)
                }
                if (status == OrderStatus.PENDING) {
                    OutlinedButton(
                        onClick = onCancelOrder,
                        border = BorderStroke(1.dp, BrandBorderBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Cancel", color = BrandTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun BrandTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    tag: String = "",
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandOrange,
            unfocusedBorderColor = BrandBorderBright,
            focusedLabelColor = BrandAmber,
            unfocusedLabelColor = BrandTextMuted,
            focusedTextColor = BrandWhite,
            unfocusedTextColor = BrandWhite,
            cursorColor = BrandOrange,
            focusedContainerColor = BrandBlack,
            unfocusedContainerColor = BrandBlack
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    )
}
