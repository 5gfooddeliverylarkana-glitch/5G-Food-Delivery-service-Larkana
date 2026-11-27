package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppPanel {
    CUSTOMER,
    RIDER,
    ADMIN
}

enum class PaymentMethodType(val displayLabel: String) {
    CASH_ON_DELIVERY("Cash on Delivery"),
    ONLINE_EASYPAISA("Online Payment - Easypaisa");

    companion object {
        fun fromRaw(raw: String?): PaymentMethodType =
            entries.firstOrNull {
                it.displayLabel.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: CASH_ON_DELIVERY
    }
}

enum class PaymentStatus(val label: String) {
    COD("Cash on Delivery"),
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Verified"),
    REJECTED("Payment Rejected");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    ASSIGNED("Rider Assigned"),
    ACCEPTED("Accepted"),
    PICKED_UP("Picked Up"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    val isActiveDelivery: Boolean
        get() = this == ACCEPTED || this == PICKED_UP

    val isTerminal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class OrderStatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    DELIVERING("Delivering"),
    COMPLETED("Completed");

    fun matches(status: OrderStatus): Boolean = when (this) {
        ALL -> true
        PENDING -> status == OrderStatus.PENDING
        DELIVERING -> status == OrderStatus.ASSIGNED ||
            status == OrderStatus.ACCEPTED ||
            status == OrderStatus.PICKED_UP
        COMPLETED -> status == OrderStatus.DELIVERED
    }
}

enum class ShoppingStatus(val label: String) {
    NOT_STARTED("Awaiting Shopping"),
    SHOPPING("Shopping at Stores"),
    ITEMS_PURCHASED("Items Purchased"),
    COMPLETED("Delivery Completed");

    companion object {
        fun fromRaw(raw: String?): ShoppingStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_STARTED
    }
}

enum class LocationSource(val label: String) {
    GPS("GPS"),
    MANUAL("MANUAL");

    companion object {
        fun fromRaw(raw: String?): LocationSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class OrderBillItem(
    val itemName: String = "",
    val shopName: String = "",
    val quantity: Long = 1L,
    val pricePkr: Long = 0L,
    val notes: String = "",
) {
    val lineTotalPkr: Long
        get() = quantity.coerceAtLeast(1L) * pricePkr.coerceAtLeast(0L)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "itemName" to itemName.trim().take(120),
        "shopName" to shopName.trim().take(120),
        "quantity" to quantity.coerceIn(1L, 100L),
        "pricePkr" to pricePkr.coerceIn(0L, 500000L),
        "notes" to notes.trim().take(200),
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerEmail: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val itemsSummary: String = "",
    val orderDescription: String = "",
    val quantity: Long = 1L,
    val billItems: List<OrderBillItem> = emptyList(),
    val billConfirmed: Boolean = false,
    val itemsAmountPkr: Long = 0L,
    val deliveryChargePkr: Long = 100L,
    val totalAmountPkr: Long = 100L,
    val paymentMethod: String = PaymentMethodType.CASH_ON_DELIVERY.displayLabel,
    val paymentStatus: String = PaymentStatus.COD.name,
    val transactionId: String = "",
    val paymentProofBase64: String = "",
    val deliveryAddress: String = "",
    val customerLat: Double = 27.5570,
    val customerLng: Double = 68.2028,
    val locationSource: String = LocationSource.GPS.name,
    val status: String = OrderStatus.PENDING.name,
    val shoppingStatus: String = ShoppingStatus.NOT_STARTED.name,
    val assignedRiderId: String = "",
    val assignedRiderUid: String = "",
    val riderLat: Double? = null,
    val riderLng: Double? = null,
    @ServerTimestamp val riderLocationUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val parsedShoppingStatus: ShoppingStatus
        get() = ShoppingStatus.fromRaw(shoppingStatus)

    val parsedPaymentStatus: PaymentStatus
        get() = PaymentStatus.fromRaw(paymentStatus)

    val parsedLocationSource: LocationSource
        get() = LocationSource.fromRaw(locationSource)

    val isEasypaisa: Boolean
        get() = paymentMethod.contains("Easypaisa", ignoreCase = true)

    val uniqueShopsCount: Int
        get() = billItems.map { it.shopName.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().size
}

@Keep
@IgnoreExtraProperties
data class Rider(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val vehicleInfo: String = "",
    val active: Boolean = true,
    val sharingLocation: Boolean = false,
    val uid: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    @ServerTimestamp val locationUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RiderDispatch(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val riderId: String = "",
    val riderEmail: String = "",
    val orderNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "config",
    val deliveryChargePkr: Long = 100L,
    val expressNote: String = "Fast multi-shop shopping & delivery across Larkana City",
    val whatsappNumber: String = "03337577768",
    val paymentMethods: List<String> = listOf(
        "Cash on Delivery",
        "Online Payment - Easypaisa (03337577768 • Till ID: 993338191)"
    ),
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CustomerSummary(
    val customerId: String,
    val name: String,
    val phone: String,
    val email: String,
    val lastAddress: String,
    val totalOrders: Int,
    val totalSpentPkr: Long,
)
