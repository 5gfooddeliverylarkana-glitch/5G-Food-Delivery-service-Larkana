package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppPanel
import com.example.data.model.AppSettings
import com.example.data.model.CustomerSummary
import com.example.data.model.LocationSource
import com.example.data.model.Order
import com.example.data.model.OrderBillItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethodType
import com.example.data.model.PaymentStatus
import com.example.data.model.Rider
import com.example.data.model.ShoppingStatus
import com.example.data.model.UiState
import com.example.data.remote.DeliveryRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionAccessState(
    val isChecking: Boolean = true,
    val isAdmin: Boolean = false,
    val riderProfile: Rider? = null,
    val selectedPanel: AppPanel = AppPanel.CUSTOMER,
) {
    val isActiveRider: Boolean
        get() = riderProfile?.active == true

    val availablePanels: List<AppPanel>
        get() = buildList {
            add(AppPanel.CUSTOMER)
            if (isActiveRider || isAdmin) add(AppPanel.RIDER)
            if (isAdmin) add(AppPanel.ADMIN)
        }
}

class SessionViewModel(
    private val repository: DeliveryRepository,
    @Suppress("unused") private val currentUserId: String,
) : ViewModel() {

    private val _selectedPanel = MutableStateFlow(AppPanel.CUSTOMER)
    private val _isAdmin = MutableStateFlow(repository.isBootstrappedAdmin())
    private val _isChecking = MutableStateFlow(true)

    val accessState: StateFlow<SessionAccessState> = combine(
        _isChecking,
        _isAdmin,
        repository.observeMyRiderProfile(),
        _selectedPanel
    ) { checking, admin, rider, selected ->
        if (rider != null && rider.active) {
            viewModelScope.launch { repository.ensureRiderClaimed(rider) }
        }
        val effectivePanel = when (selected) {
            AppPanel.ADMIN -> if (admin) AppPanel.ADMIN else AppPanel.CUSTOMER
            AppPanel.RIDER -> if (rider?.active == true || admin) AppPanel.RIDER else AppPanel.CUSTOMER
            AppPanel.CUSTOMER -> AppPanel.CUSTOMER
        }
        SessionAccessState(
            isChecking = checking,
            isAdmin = admin,
            riderProfile = rider,
            selectedPanel = effectivePanel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SessionAccessState()
    )

    init {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin()
            _isChecking.value = false
        }
    }

    fun selectPanel(panel: AppPanel) {
        _selectedPanel.value = panel
    }
}

class CustomerViewModel(
    private val repository: DeliveryRepository,
    private val currentUserId: String,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppSettings()
        )

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("CustomerVM", "Error observing orders", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your orders."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _lastPlacedOrder = MutableStateFlow<Order?>(null)
    val lastPlacedOrder: StateFlow<Order?> = _lastPlacedOrder.asStateFlow()

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        requestText: String,
        deliveryChargePkr: Long,
        paymentMethod: PaymentMethodType,
        deliveryAddress: String,
        customerLat: Double,
        customerLng: Double,
        locationSource: LocationSource,
        onSuccess: (Order) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionMessage.value = null
            val result = repository.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                requestText = requestText,
                deliveryChargePkr = deliveryChargePkr,
                paymentMethod = paymentMethod,
                deliveryAddress = deliveryAddress,
                customerLat = customerLat,
                customerLng = customerLng,
                locationSource = locationSource,
            )
            _isSubmitting.value = false
            result.onSuccess { order ->
                _lastPlacedOrder.value = order
                _actionMessage.value = "Order ${order.orderNumber} submitted! Admin will confirm itemized prices shortly."
                onSuccess(order)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to place order."
            }
        }
    }

    fun submitFinalBillPayment(
        orderId: String,
        paymentMethod: PaymentMethodType,
        transactionId: String,
        paymentProofBase64: String,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitCustomerFinalBillPayment(
                orderId = orderId,
                paymentMethod = paymentMethod,
                transactionId = transactionId,
                paymentProofBase64 = paymentProofBase64,
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = if (paymentMethod == PaymentMethodType.ONLINE_EASYPAISA) {
                    "Easypaisa proof submitted — Pending Admin Verification."
                } else {
                    "Payment set to Cash on Delivery."
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to update payment."
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.cancelOrderByCustomer(orderId)
            result.onSuccess {
                _actionMessage.value = "Order cancelled."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to cancel order."
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun clearLastPlacedOrder() {
        _lastPlacedOrder.value = null
    }
}

class RiderViewModel(
    private val repository: DeliveryRepository,
    @Suppress("unused") private val currentUserId: String,
) : ViewModel() {

    val riderProfile: StateFlow<Rider?> = repository.observeMyRiderProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeRiderAssignedOrders()
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("RiderVM", "Error observing rider orders", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load assigned deliveries."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _busyOrderId = MutableStateFlow<String?>(null)
    val busyOrderId: StateFlow<String?> = _busyOrderId.asStateFlow()

    fun acceptOrder(order: Order) {
        runRiderOrderUpdate(order.id, nextStatus = OrderStatus.ACCEPTED) {
            "Order ${order.orderNumber} accepted — Live GPS active."
        }
    }

    fun updateShoppingStatus(order: Order, shoppingStatus: ShoppingStatus) {
        runRiderOrderUpdate(order.id, nextShoppingStatus = shoppingStatus) {
            "Order ${order.orderNumber}: ${shoppingStatus.label}."
        }
    }

    fun confirmItemsPurchasedAndPickedUp(order: Order) {
        runRiderOrderUpdate(
            orderId = order.id,
            nextStatus = OrderStatus.PICKED_UP,
            nextShoppingStatus = ShoppingStatus.ITEMS_PURCHASED
        ) {
            "Items purchased & picked up for ${order.orderNumber}."
        }
    }

    fun confirmDeliveryCompleted(order: Order) {
        runRiderOrderUpdate(
            orderId = order.id,
            nextStatus = OrderStatus.DELIVERED,
            nextShoppingStatus = ShoppingStatus.COMPLETED
        ) {
            "Order ${order.orderNumber} delivered — live GPS tracking stopped."
        }
    }

    private fun runRiderOrderUpdate(
        orderId: String,
        nextStatus: OrderStatus? = null,
        nextShoppingStatus: ShoppingStatus? = null,
        successMsg: () -> String,
    ) {
        viewModelScope.launch {
            _busyOrderId.value = orderId
            val rider = riderProfile.value
            if (rider != null) {
                repository.ensureRiderClaimed(rider)
            }
            val result = repository.advanceOrderByRider(
                orderId = orderId,
                nextStatus = nextStatus,
                nextShoppingStatus = nextShoppingStatus,
                riderId = rider?.id,
            )
            _busyOrderId.value = null
            result.onSuccess {
                _actionMessage.value = successMsg()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update order."
            }
        }
    }

    fun publishLiveGps(lat: Double, lng: Double) {
        val rider = riderProfile.value ?: return
        if (!rider.active) return
        val currentOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val activeOrderIds = currentOrders
            .filter { it.parsedStatus.isActiveDelivery }
            .map { it.id }
        if (activeOrderIds.isEmpty()) return

        viewModelScope.launch {
            repository.ensureRiderClaimed(rider)
            repository.updateRiderLiveLocation(
                riderId = rider.id,
                activeOrderIds = activeOrderIds,
                lat = lat,
                lng = lng,
                sharingLocation = true
            )
        }
    }

    fun stopLiveGps() {
        val rider = riderProfile.value ?: return
        if (!rider.sharingLocation) return
        viewModelScope.launch {
            repository.updateRiderLiveLocation(
                riderId = rider.id,
                activeOrderIds = emptyList(),
                lat = null,
                lng = null,
                sharingLocation = false
            )
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}

data class AdminDashboardMetrics(
    val totalOrders: Int = 0,
    val pendingOrders: Int = 0,
    val activeOrders: Int = 0,
    val completedOrders: Int = 0,
    val activeRiders: Int = 0,
    val totalRiders: Int = 0,
    val totalRevenuePkr: Long = 0L,
)

class AdminViewModel(
    private val repository: DeliveryRepository,
    @Suppress("unused") private val currentUserId: String,
) : ViewModel() {

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeAllOrders()
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("AdminVM", "Error observing all orders", rootError)
            emit(UiState.Error(rootError.message ?: "Admin permission required to load orders."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val ridersState: StateFlow<UiState<List<Rider>>> = repository.observeAllRiders()
        .map<List<Rider>, UiState<List<Rider>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("AdminVM", "Error observing riders", rootError)
            emit(UiState.Error(rootError.message ?: "Admin permission required to load riders."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val settings: StateFlow<AppSettings> = repository.observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppSettings()
        )

    val metrics: StateFlow<AdminDashboardMetrics> = combine(ordersState, ridersState) { oState, rState ->
        val orders = (oState as? UiState.Success)?.data.orEmpty()
        val riders = (rState as? UiState.Success)?.data.orEmpty()
        AdminDashboardMetrics(
            totalOrders = orders.size,
            pendingOrders = orders.count { it.parsedStatus == OrderStatus.PENDING },
            activeOrders = orders.count {
                it.parsedStatus == OrderStatus.ASSIGNED ||
                    it.parsedStatus == OrderStatus.ACCEPTED ||
                    it.parsedStatus == OrderStatus.PICKED_UP
            },
            completedOrders = orders.count { it.parsedStatus == OrderStatus.DELIVERED },
            activeRiders = riders.count { it.active },
            totalRiders = riders.size,
            totalRevenuePkr = orders
                .filter { it.parsedStatus != OrderStatus.CANCELLED && it.billConfirmed }
                .sumOf { it.totalAmountPkr }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AdminDashboardMetrics()
    )

    val customers: StateFlow<List<CustomerSummary>> = ordersState.map { state ->
        val orders = (state as? UiState.Success)?.data.orEmpty()
        orders.groupBy { it.customerId.ifBlank { it.customerPhone } }
            .map { (key, list) ->
                val latest = list.first()
                CustomerSummary(
                    customerId = key,
                    name = latest.customerName,
                    phone = latest.customerPhone,
                    email = latest.customerEmail,
                    lastAddress = latest.deliveryAddress,
                    totalOrders = list.size,
                    totalSpentPkr = list.filter { it.parsedStatus != OrderStatus.CANCELLED && it.billConfirmed }.sumOf { it.totalAmountPkr }
                )
            }
            .sortedByDescending { it.totalOrders }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun saveOrderBill(
        order: Order,
        items: List<OrderBillItem>,
        deliveryChargePkr: Long,
        confirmFinalAmount: Boolean,
    ) {
        viewModelScope.launch {
            val res = repository.adminUpdateOrderBill(
                orderId = order.id,
                items = items,
                deliveryChargePkr = deliveryChargePkr,
                confirmFinalAmount = confirmFinalAmount
            )
            res.onSuccess {
                val total = items.sumOf { it.lineTotalPkr } + deliveryChargePkr
                _actionMessage.value = if (confirmFinalAmount) {
                    "Final bill confirmed for ${order.orderNumber}: Rs. $total."
                } else {
                    "Draft bill updated for ${order.orderNumber} (Rs. $total)."
                }
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to update order bill."
            }
        }
    }

    fun addRider(name: String, phone: String, email: String, vehicleInfo: String) {
        viewModelScope.launch {
            val res = repository.addRider(name, phone, email, vehicleInfo)
            res.onSuccess { _actionMessage.value = "Rider $name added." }
                .onFailure { _actionMessage.value = it.message ?: "Failed to add rider." }
        }
    }

    fun updateRider(
        rider: Rider,
        name: String,
        phone: String,
        email: String,
        vehicleInfo: String,
        active: Boolean,
    ) {
        viewModelScope.launch {
            val res = repository.updateRider(rider, name, phone, email, vehicleInfo, active)
            res.onSuccess { _actionMessage.value = "Updated rider $name." }
                .onFailure { _actionMessage.value = it.message ?: "Failed to update rider." }
        }
    }

    fun toggleRiderActive(rider: Rider) {
        viewModelScope.launch {
            val next = !rider.active
            val res = repository.toggleRiderActive(rider.id, next)
            res.onSuccess {
                _actionMessage.value = "${rider.name} is now ${if (next) "Active" else "Deactivated"}."
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to update rider."
            }
        }
    }

    fun deleteRider(rider: Rider) {
        viewModelScope.launch {
            val res = repository.deleteRider(rider)
            res.onSuccess { _actionMessage.value = "Removed rider ${rider.name}." }
                .onFailure { _actionMessage.value = it.message ?: "Failed to remove rider." }
        }
    }

    fun assignRider(order: Order, rider: Rider) {
        viewModelScope.launch {
            val res = repository.assignRiderToOrder(order, rider)
            res.onSuccess {
                _actionMessage.value = "Assigned ${rider.name} to Order ${order.orderNumber}."
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to assign rider."
            }
        }
    }

    fun updateOrderStatus(order: Order, status: OrderStatus) {
        viewModelScope.launch {
            val res = repository.adminUpdateOrderStatus(order.id, status)
            res.onSuccess {
                _actionMessage.value = "Order ${order.orderNumber} set to ${status.label}."
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to update order."
            }
        }
    }

    fun updatePaymentStatus(order: Order, paymentStatus: PaymentStatus) {
        viewModelScope.launch {
            val res = repository.adminUpdatePaymentStatus(order.id, paymentStatus)
            res.onSuccess {
                _actionMessage.value = "Payment for ${order.orderNumber} marked ${paymentStatus.label}."
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to update payment status."
            }
        }
    }

    fun saveSettings(
        deliveryChargePkr: Long,
        expressNote: String,
        whatsappNumber: String,
        paymentMethods: List<String>,
    ) {
        viewModelScope.launch {
            val res = repository.saveSettings(deliveryChargePkr, expressNote, whatsappNumber, paymentMethods)
            res.onSuccess { _actionMessage.value = "Settings saved live." }
                .onFailure { _actionMessage.value = it.message ?: "Failed to save settings." }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
