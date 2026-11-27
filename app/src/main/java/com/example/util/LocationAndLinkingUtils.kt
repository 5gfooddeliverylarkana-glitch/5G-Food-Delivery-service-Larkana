package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.data.model.Order
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val BRAND_WHATSAPP_RAW = "03337577768"
const val EASYPAISA_ACCOUNT_NUMBER = "03337577768"
const val EASYPAISA_TILL_ID = "993338191"
const val LARKANA_DEFAULT_LAT = 27.5570
const val LARKANA_DEFAULT_LNG = 68.2028

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    return suspendCancellableCoroutine { cont ->
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    cont.resume(loc.latitude to loc.longitude)
                } else {
                    client.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) cont.resume(last.latitude to last.longitude)
                            else cont.resume(null)
                        }
                        .addOnFailureListener { cont.resume(null) }
                }
            }
            .addOnFailureListener { cont.resume(null) }
    }
}

@SuppressLint("MissingPermission")
fun observeRiderGpsFlow(context: Context): Flow<Pair<Double, Double>> = callbackFlow {
    if (!hasLocationPermission(context)) {
        close()
        return@callbackFlow
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 6000L)
        .setMinUpdateIntervalMillis(4000L)
        .setMinUpdateDistanceMeters(5f)
        .build()

    val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { loc ->
                trySend(loc.latitude to loc.longitude)
            }
        }
    }

    client.lastLocation.addOnSuccessListener { last ->
        last?.let { trySend(it.latitude to it.longitude) }
    }

    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    awaitClose {
        client.removeLocationUpdates(callback)
    }
}

fun formatWhatsAppNumber(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.startsWith("92") -> digits
        digits.startsWith("0") && digits.length >= 10 -> "92" + digits.drop(1)
        else -> digits
    }
}

fun googleMapsPinUrl(lat: Double, lng: Double): String =
    "https://www.google.com/maps/search/?api=1&query=${"%.6f".format(lat)},${"%.6f".format(lng)}"

fun buildCustomerOrderWhatsAppMessage(order: Order): String {
    val mapLink = googleMapsPinUrl(order.customerLat, order.customerLng)
    return buildString {
        appendLine("*5G FOOD DELIVERY SERVICE - LARKANA*")
        appendLine("Order #: ${order.orderNumber}")
        appendLine("Customer: ${order.customerName}")
        appendLine("Phone: ${order.customerPhone}")
        appendLine("Customer Request:")
        appendLine(order.itemsSummary)
        if (order.billItems.isNotEmpty()) {
            appendLine("--- Itemized Multi-Shop Bill ---")
            order.billItems.forEachIndexed { idx, item ->
                val note = if (item.notes.isNotBlank()) " (${item.notes})" else ""
                appendLine("${idx + 1}. ${item.itemName} [${item.shopName}] x${item.quantity} = Rs. ${item.lineTotalPkr}$note")
            }
            appendLine("Items Subtotal: Rs. ${order.itemsAmountPkr}")
        } else {
            appendLine("Items Subtotal: Pending Admin Confirmation")
        }
        appendLine("Delivery Fee: Rs. ${order.deliveryChargePkr}")
        if (order.billConfirmed) {
            appendLine("Grand Total: Rs. ${order.totalAmountPkr}")
        } else {
            appendLine("Grand Total: Pending Admin Confirmation")
        }
        appendLine("Delivery Address: ${order.deliveryAddress}")
        appendLine("Location Source: ${order.parsedLocationSource.label}")
        appendLine("Google Maps Pin: $mapLink")
        append("Payment: ${order.paymentMethod} (${order.parsedPaymentStatus.label})")
        if (order.transactionId.isNotBlank()) {
            appendLine()
            append("Easypaisa Tx ID: ${order.transactionId}")
        }
    }
}

fun buildRiderCustomerWhatsAppMessage(order: Order): String {
    val mapLink = googleMapsPinUrl(order.customerLat, order.customerLng)
    return buildString {
        appendLine("Assalam-o-Alaikum ${order.customerName},")
        appendLine("This is your 5G Delivery Partner from *5G Food Delivery Service - Larkana*.")
        appendLine("Order #${order.orderNumber} (${order.parsedStatus.label} • ${order.parsedShoppingStatus.label})")
        if (order.billConfirmed) {
            appendLine("Grand Total: Rs. ${order.totalAmountPkr} (${order.paymentMethod})")
        }
        appendLine("Delivery Address: ${order.deliveryAddress}")
        append("Google Maps Pin: $mapLink")
    }
}

fun openWhatsApp(context: Context, phoneNumber: String, message: String) {
    val intlNumber = formatWhatsAppNumber(phoneNumber)
    val encoded = URLEncoder.encode(message, StandardCharsets.UTF_8.toString())
    val uri = Uri.parse("https://wa.me/$intlNumber?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open WhatsApp on this device.", Toast.LENGTH_SHORT).show()
    }
}

fun openGoogleMaps(context: Context, lat: Double, lng: Double) {
    val uri = Uri.parse(googleMapsPinUrl(lat, lng))
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No maps app available.", Toast.LENGTH_SHORT).show()
    }
}

fun openGoogleMapsNavigation(context: Context, lat: Double, lng: Double) {
    val navUri = Uri.parse("google.navigation:q=${"%.6f".format(lat)},${"%.6f".format(lng)}")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(navIntent)
    } catch (_: Exception) {
        openGoogleMaps(context, lat, lng)
    }
}

fun dialPhoneNumber(context: Context, phoneNumber: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Cannot open phone dialer.", Toast.LENGTH_SHORT).show()
    }
}

fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open link.", Toast.LENGTH_SHORT).show()
    }
}

fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

fun encodeUriToCompactBase64(context: Context, uri: Uri): String? {
    return try {
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream)
        } ?: return null

        val maxDim = 540
        val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1))
        val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
        } else {
            rawBitmap
        }
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 60, out)
        if (scaled != rawBitmap) scaled.recycle()
        rawBitmap.recycle()
        val encoded = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
        if (encoded.length <= 150000) encoded else null
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64ToBitmap(base64: String): android.graphics.Bitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
