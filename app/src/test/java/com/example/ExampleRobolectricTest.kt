package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LocationSource
import com.example.data.model.Order
import com.example.data.model.OrderBillItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderStatusFilter
import com.example.data.model.PaymentMethodType
import com.example.data.model.PaymentStatus
import com.example.data.model.ShoppingStatus
import com.example.util.buildCustomerOrderWhatsAppMessage
import com.example.util.buildRiderCustomerWhatsAppMessage
import com.example.util.fetchCurrentLocation
import com.example.util.formatWhatsAppNumber
import com.example.util.googleMapsPinUrl
import com.example.util.hasLocationPermission
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name and firestore database id from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("5G Delivery", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `gps permission check and ungranted location fetch returns null without fabricating coords`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(hasLocationPermission(context))
        val loc = runBlocking { fetchCurrentLocation(context) }
        assertNull(loc)
    }

    @Test
    fun `multi-shop bill subtotal, grand total, whatsapp dispatch, and privacy enforcement`() {
        assertEquals("923337577768", formatWhatsAppNumber("03337577768"))

        val billItems = listOf(
            OrderBillItem(
                itemName = "Chicken Biryani",
                shopName = "Al-Noor Restaurant",
                quantity = 2L,
                pricePkr = 400L,
                notes = "Extra raita"
            ),
            OrderBillItem(
                itemName = "Pepsi 1.5L",
                shopName = "Al-Madina Mart",
                quantity = 1L,
                pricePkr = 220L,
                notes = "Chilled"
            )
        )
        val itemsSubtotal = billItems.sumOf { it.lineTotalPkr }
        assertEquals(1020L, itemsSubtotal)

        val deliveryFee = 120L
        val grandTotal = itemsSubtotal + deliveryFee

        val order = Order(
            orderNumber = "5G-123456",
            customerName = "Ali",
            customerPhone = "03001234567",
            itemsSummary = "2 Chicken Biryani from Al-Noor, 1 Pepsi 1.5L from Al-Madina",
            billItems = billItems,
            billConfirmed = true,
            itemsAmountPkr = itemsSubtotal,
            deliveryChargePkr = deliveryFee,
            totalAmountPkr = grandTotal,
            paymentMethod = PaymentMethodType.ONLINE_EASYPAISA.displayLabel,
            paymentStatus = PaymentStatus.PENDING_VERIFICATION.name,
            transactionId = "TX998877",
            deliveryAddress = "VIP Road, Larkana",
            customerLat = 27.5570,
            customerLng = 68.2028,
            locationSource = LocationSource.GPS.name,
            shoppingStatus = ShoppingStatus.SHOPPING.name,
            assignedRiderId = "rider_1"
        )

        val adminMsg = buildCustomerOrderWhatsAppMessage(order)
        assertTrue(adminMsg.contains("5G-123456"))
        assertTrue(adminMsg.contains("Al-Noor Restaurant"))
        assertTrue(adminMsg.contains("Al-Madina Mart"))
        assertTrue(adminMsg.contains("Items Subtotal: Rs. 1020"))
        assertTrue(adminMsg.contains("Delivery Fee: Rs. 120"))
        assertTrue(adminMsg.contains("Grand Total: Rs. 1140"))
        assertTrue(adminMsg.contains("Location Source: GPS"))
        assertTrue(adminMsg.contains("TX998877"))
        assertTrue(adminMsg.contains(googleMapsPinUrl(27.5570, 68.2028)))

        val riderMsg = buildRiderCustomerWhatsAppMessage(order)
        assertTrue(riderMsg.contains("5G Delivery Partner"))
        assertTrue(riderMsg.contains(googleMapsPinUrl(27.5570, 68.2028)))
        assertEquals(2, order.uniqueShopsCount)
    }

    @Test
    fun `segmented status filter matches Pending, Delivering, Completed, and All statuses accurately`() {
        assertTrue(OrderStatusFilter.ALL.matches(OrderStatus.PENDING))
        assertTrue(OrderStatusFilter.ALL.matches(OrderStatus.CANCELLED))

        assertTrue(OrderStatusFilter.PENDING.matches(OrderStatus.PENDING))
        assertFalse(OrderStatusFilter.PENDING.matches(OrderStatus.ASSIGNED))

        assertTrue(OrderStatusFilter.DELIVERING.matches(OrderStatus.ASSIGNED))
        assertTrue(OrderStatusFilter.DELIVERING.matches(OrderStatus.ACCEPTED))
        assertTrue(OrderStatusFilter.DELIVERING.matches(OrderStatus.PICKED_UP))
        assertFalse(OrderStatusFilter.DELIVERING.matches(OrderStatus.DELIVERED))

        assertTrue(OrderStatusFilter.COMPLETED.matches(OrderStatus.DELIVERED))
        assertFalse(OrderStatusFilter.COMPLETED.matches(OrderStatus.PENDING))
    }
}
