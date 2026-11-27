package com.example.data.remote

import com.example.data.model.AppSettings
import com.example.data.model.LocationSource
import com.example.data.model.Order
import com.example.data.model.OrderBillItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethodType
import com.example.data.model.PaymentStatus
import com.example.data.model.Rider
import com.example.data.model.RiderDispatch
import com.example.data.model.ShoppingStatus
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class DeliveryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun requireEmailLower(): String =
        auth.currentUser?.email?.trim()?.lowercase()
            ?: throw IllegalStateException("Verified email is required.")

    fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email?.trim()?.lowercase() == ADMIN_EMAIL
    }

    suspend fun checkIsAdmin(): Boolean {
        if (isBootstrappedAdmin()) return true
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- SETTINGS ---

    fun observeSettings(): Flow<AppSettings> = flow {
        requireUserId()
        val path = "settings/config"
        emitAll(
            db.collection("settings").document("config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings()
                    } else {
                        AppSettings()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(AppSettings())
                }
        )
    }

    suspend fun saveSettings(
        deliveryChargePkr: Long,
        expressNote: String,
        whatsappNumber: String,
        paymentMethods: List<String>,
    ): Result<Unit> {
        val path = "settings/config"
        return try {
            val uid = requireUserId()
            require(deliveryChargePkr in 0L..5000L) { "Delivery charge must be between 0 and 5000 PKR." }
            val cleanMethods = paymentMethods.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            require(cleanMethods.isNotEmpty()) { "At least one payment method is required." }
            val cleanWhatsapp = whatsappNumber.trim().take(20)
            require(cleanWhatsapp.length >= 7) { "Enter a valid WhatsApp number." }

            val payload = mapOf(
                "deliveryChargePkr" to deliveryChargePkr,
                "expressNote" to expressNote.trim().take(200),
                "whatsappNumber" to cleanWhatsapp,
                "paymentMethods" to cleanMethods,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("settings").document("config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOMER ORDERS ---

    fun observeCustomerOrders(customerId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == customerId) { "Authenticated user mismatch." }
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        requestText: String,
        deliveryChargePkr: Long,
        paymentMethod: PaymentMethodType,
        deliveryAddress: String,
        customerLat: Double,
        customerLng: Double,
        locationSource: LocationSource,
    ): Result<Order> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val emailLower = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            val cleanName = customerName.trim()
            val cleanPhone = customerPhone.trim()
            val cleanRequest = requestText.trim()
            val cleanAddress = deliveryAddress.trim()
            val isEasypaisa = paymentMethod == PaymentMethodType.ONLINE_EASYPAISA
            val paymentStatus = if (isEasypaisa) {
                PaymentStatus.PENDING_VERIFICATION.name
            } else {
                PaymentStatus.COD.name
            }

            require(cleanName.length in 2..80) { "Please enter your name (2–80 characters)." }
            require(cleanPhone.length in 7..20) { "Please enter a valid mobile number (7–20 digits)." }
            require(cleanRequest.length in 2..1500) { "Please write the items you want us to shop & deliver." }
            require(deliveryChargePkr in 0L..5000L) { "Delivery charge out of bounds." }
            require(cleanAddress.length in 4..300) { "Please enter your Larkana delivery address." }
            require(customerLat in -90.0..90.0 && customerLng in -180.0..180.0) { "Invalid GPS coordinates." }

            val orderNumber = "5G-${Random.nextInt(100000, 999999)}"
            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = mapOf(
                "orderNumber" to orderNumber,
                "customerId" to uid,
                "customerEmail" to emailLower.take(120),
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "itemsSummary" to cleanRequest,
                "orderDescription" to "",
                "quantity" to 1L,
                "billItems" to emptyList<Map<String, Any>>(),
                "billConfirmed" to false,
                "itemsAmountPkr" to 0L,
                "deliveryChargePkr" to deliveryChargePkr,
                "totalAmountPkr" to deliveryChargePkr,
                "paymentMethod" to paymentMethod.displayLabel,
                "paymentStatus" to paymentStatus,
                "transactionId" to "",
                "paymentProofBase64" to "",
                "deliveryAddress" to cleanAddress,
                "customerLat" to customerLat,
                "customerLng" to customerLng,
                "locationSource" to locationSource.name,
                "status" to OrderStatus.PENDING.name,
                "shoppingStatus" to ShoppingStatus.NOT_STARTED.name,
                "assignedRiderId" to "",
                "assignedRiderUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            val createdOrder = Order(
                id = docRef.id,
                orderNumber = orderNumber,
                customerId = uid,
                customerEmail = emailLower,
                customerName = cleanName,
                customerPhone = cleanPhone,
                itemsSummary = cleanRequest,
                orderDescription = "",
                quantity = 1L,
                billItems = emptyList(),
                billConfirmed = false,
                itemsAmountPkr = 0L,
                deliveryChargePkr = deliveryChargePkr,
                totalAmountPkr = deliveryChargePkr,
                paymentMethod = paymentMethod.displayLabel,
                paymentStatus = paymentStatus,
                transactionId = "",
                paymentProofBase64 = "",
                deliveryAddress = cleanAddress,
                customerLat = customerLat,
                customerLng = customerLng,
                locationSource = locationSource.name,
                status = OrderStatus.PENDING.name,
                shoppingStatus = ShoppingStatus.NOT_STARTED.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitCustomerFinalBillPayment(
        orderId: String,
        paymentMethod: PaymentMethodType,
        transactionId: String,
        paymentProofBase64: String,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            val isEasypaisa = paymentMethod == PaymentMethodType.ONLINE_EASYPAISA
            val cleanTxId = if (isEasypaisa) transactionId.trim().take(80) else ""
            val cleanProof = if (isEasypaisa) paymentProofBase64.take(160000) else ""
            if (isEasypaisa) {
                require(cleanTxId.length >= 4) { "Enter your Easypaisa Transaction ID (min 4 characters)." }
            }
            val nextStatus = if (isEasypaisa) {
                PaymentStatus.PENDING_VERIFICATION.name
            } else {
                PaymentStatus.COD.name
            }

            db.collection("orders").document(orderId).update(
                mapOf(
                    "paymentMethod" to paymentMethod.displayLabel,
                    "paymentStatus" to nextStatus,
                    "transactionId" to cleanTxId,
                    "paymentProofBase64" to cleanProof,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- RIDER ACCESS & WORKFLOW ---

    fun observeMyRiderProfile(): Flow<Rider?> = flow {
        val uid = requireUserId()
        val emailLower = requireEmailLower()
        val path = "riders"
        emitAll(
            db.collection("riders")
                .whereEqualTo("email", emailLower)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Rider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun ensureRiderClaimed(rider: Rider): Result<Unit> {
        return try {
            val uid = requireUserId()
            val emailLower = requireEmailLower()
            if (!rider.active || rider.id.isBlank()) return Result.success(Unit)

            if (rider.uid.isBlank()) {
                db.collection("riders").document(rider.id).update(
                    mapOf(
                        "uid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val linkRef = db.collection("rider_users").document(uid)
            val linkSnap = linkRef.get().await()
            if (!linkSnap.exists()) {
                linkRef.set(
                    mapOf(
                        "uid" to uid,
                        "riderId" to rider.id,
                        "email" to emailLower,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rider_users")
            Result.failure(e)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeRiderAssignedOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val emailLower = requireEmailLower()
        emitAll(
            observeMyRiderProfile().flatMapLatest { rider ->
                if (rider == null || !rider.active || rider.id.isBlank()) {
                    flowOf(emptyList())
                } else {
                    val dispatchesPath = "riders/${rider.id}/dispatches"
                    db.collection("riders").document(rider.id).collection("dispatches")
                        .whereEqualTo("riderEmail", emailLower)
                        .snapshots()
                        .flatMapLatest { dispatchSnap ->
                            val dispatches = dispatchSnap.toObjects(
                                RiderDispatch::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            val orderIds = dispatches.map { it.orderId.ifBlank { it.id } }.filter { it.isNotBlank() }.distinct()
                            if (orderIds.isEmpty()) {
                                flowOf(emptyList())
                            } else {
                                combine(
                                    orderIds.map { orderId ->
                                        db.collection("orders").document(orderId)
                                            .snapshots()
                                            .map { snap ->
                                                if (snap.exists()) {
                                                    snap.toObject(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                                } else null
                                            }
                                            .catch { err ->
                                                if (err is CancellationException) throw err
                                                emit(null)
                                            }
                                    }
                                ) { orderArray ->
                                    orderArray.filterNotNull()
                                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                                }
                            }
                        }
                        .catch { error ->
                            handleFlowError(error, OperationType.LIST, dispatchesPath, uid)
                        }
                }
            }
        )
    }

    suspend fun advanceOrderByRider(
        orderId: String,
        nextStatus: OrderStatus? = null,
        nextShoppingStatus: ShoppingStatus? = null,
        riderId: String? = null,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus != null) {
                updates["status"] = nextStatus.name
            }
            if (nextShoppingStatus != null) {
                updates["shoppingStatus"] = nextShoppingStatus.name
            }
            db.collection("orders").document(orderId).update(updates).await()

            if (nextStatus == OrderStatus.DELIVERED && !riderId.isNullOrBlank()) {
                db.collection("riders").document(riderId).update(
                    mapOf(
                        "sharingLocation" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRiderLiveLocation(
        riderId: String,
        activeOrderIds: List<String>,
        lat: Double?,
        lng: Double?,
        sharingLocation: Boolean,
    ): Result<Unit> {
        return try {
            requireUserId()
            if (riderId.isNotBlank()) {
                val riderUpdates = mutableMapOf<String, Any>(
                    "sharingLocation" to sharingLocation,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (lat != null && lng != null) {
                    riderUpdates["lat"] = lat.coerceIn(-90.0, 90.0)
                    riderUpdates["lng"] = lng.coerceIn(-180.0, 180.0)
                    riderUpdates["locationUpdatedAt"] = FieldValue.serverTimestamp()
                }
                db.collection("riders").document(riderId).update(riderUpdates).await()
            }
            if (sharingLocation && lat != null && lng != null) {
                val safeLat = lat.coerceIn(-90.0, 90.0)
                val safeLng = lng.coerceIn(-180.0, 180.0)
                activeOrderIds.forEach { orderId ->
                    db.collection("orders").document(orderId).update(
                        mapOf(
                            "riderLat" to safeLat,
                            "riderLng" to safeLng,
                            "riderLocationUpdatedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "riders/$riderId")
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeAllRiders(): Flow<List<Rider>> = flow {
        val uid = requireUserId()
        val path = "riders"
        emitAll(
            db.collection("riders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Rider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun adminUpdateOrderBill(
        orderId: String,
        items: List<OrderBillItem>,
        deliveryChargePkr: Long,
        confirmFinalAmount: Boolean,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            require(items.size <= 40) { "Maximum 40 line items per order." }
            require(deliveryChargePkr in 0L..5000L) { "Delivery charge must be between 0 and 5000 PKR." }

            items.forEach { item ->
                require(item.itemName.trim().isNotEmpty()) { "Every item must have an item name." }
                require(item.shopName.trim().isNotEmpty()) { "Every item must specify a shop name." }
                require(item.quantity in 1L..100L) { "Quantity for ${item.itemName} must be 1–100." }
                require(item.pricePkr in 0L..500000L) { "Price for ${item.itemName} is out of bounds." }
            }
            if (confirmFinalAmount) {
                require(items.isNotEmpty()) { "Add at least one priced item before confirming the final bill." }
            }

            val itemsSubtotal = items.sumOf { it.lineTotalPkr }
            require(itemsSubtotal in 0L..500000L) { "Shopping subtotal exceeds allowed limit." }
            val grandTotal = itemsSubtotal + deliveryChargePkr
            val totalQty = items.sumOf { it.quantity }.coerceIn(1L, 100L)

            db.collection("orders").document(orderId).update(
                mapOf(
                    "billItems" to items.map { it.toFirestoreMap() },
                    "quantity" to totalQty,
                    "itemsAmountPkr" to itemsSubtotal,
                    "deliveryChargePkr" to deliveryChargePkr,
                    "totalAmountPkr" to grandTotal,
                    "billConfirmed" to confirmFinalAmount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRider(
        name: String,
        phone: String,
        email: String,
        vehicleInfo: String,
    ): Result<Unit> {
        var path = "riders"
        return try {
            requireUserId()
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            val cleanEmail = email.trim().lowercase()
            val cleanVehicle = vehicleInfo.trim()

            require(cleanName.length in 2..80) { "Rider name must be 2–80 characters." }
            require(cleanPhone.length in 7..20) { "Rider phone must be 7–20 characters." }
            require(cleanEmail.length in 5..120 && cleanEmail.contains("@")) { "Enter a valid Google email for the rider." }
            require(cleanVehicle.length <= 80) { "Vehicle info max 80 characters." }

            val docRef = db.collection("riders").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "email" to cleanEmail,
                    "vehicleInfo" to cleanVehicle,
                    "active" to true,
                    "sharingLocation" to false,
                    "uid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRider(
        rider: Rider,
        name: String,
        phone: String,
        email: String,
        vehicleInfo: String,
        active: Boolean,
    ): Result<Unit> {
        val path = "riders/${rider.id}"
        return try {
            requireUserId()
            require(rider.id.isNotBlank()) { "Invalid rider ID." }
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            val cleanEmail = email.trim().lowercase()
            val cleanVehicle = vehicleInfo.trim()

            require(cleanName.length in 2..80) { "Rider name must be 2–80 characters." }
            require(cleanPhone.length in 7..20) { "Rider phone must be 7–20 characters." }
            require(cleanEmail.length in 5..120 && cleanEmail.contains("@")) { "Enter a valid Google email for the rider." }
            require(cleanVehicle.length <= 80) { "Vehicle info max 80 characters." }

            val emailChanged = cleanEmail != rider.email.trim().lowercase()
            val batch = db.batch()
            val riderRef = db.collection("riders").document(rider.id)
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "email" to cleanEmail,
                "vehicleInfo" to cleanVehicle,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (emailChanged) {
                updates["uid"] = ""
                updates["sharingLocation"] = false
                if (rider.uid.isNotBlank()) {
                    batch.delete(db.collection("rider_users").document(rider.uid))
                }
            } else if (!active) {
                updates["sharingLocation"] = false
            }
            batch.update(riderRef, updates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRiderActive(riderId: String, active: Boolean): Result<Unit> {
        val path = "riders/$riderId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!active) {
                updates["sharingLocation"] = false
            }
            db.collection("riders").document(riderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRider(rider: Rider): Result<Unit> {
        val path = "riders/${rider.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("riders").document(rider.id))
            if (rider.uid.isNotBlank()) {
                batch.delete(db.collection("rider_users").document(rider.uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun assignRiderToOrder(order: Order, rider: Rider): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            require(rider.active) { "Cannot assign an inactive rider." }
            val batch = db.batch()
            if (order.assignedRiderId.isNotBlank() && order.assignedRiderId != rider.id) {
                val oldDispatchRef = db.collection("riders")
                    .document(order.assignedRiderId)
                    .collection("dispatches")
                    .document(order.id)
                batch.delete(oldDispatchRef)
            }
            val orderRef = db.collection("orders").document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.ASSIGNED.name,
                    "assignedRiderId" to rider.id,
                    "assignedRiderUid" to rider.uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val dispatchRef = db.collection("riders")
                .document(rider.id)
                .collection("dispatches")
                .document(order.id)
            batch.set(
                dispatchRef,
                mapOf(
                    "orderId" to order.id,
                    "riderId" to rider.id,
                    "riderEmail" to rider.email.trim().lowercase(),
                    "orderNumber" to order.orderNumber,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePaymentStatus(
        orderId: String,
        paymentStatus: PaymentStatus,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "paymentStatus" to paymentStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun handleFlowError(
        error: Throwable,
        opType: OperationType,
        path: String,
        uid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
        throw error
    }

    companion object {
        const val ADMIN_EMAIL = "muhammadmaazdasti@gmail.com"
    }
}
