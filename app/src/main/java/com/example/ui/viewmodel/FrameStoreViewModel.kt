package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FrameRepository
import com.example.model.CartItem
import com.example.model.FrameCoupon
import com.example.model.FrameOrder
import com.example.model.FrameProduct
import com.example.model.FrameStudioOptions
import com.example.model.OrderItem
import com.example.model.StudioPricingConfig
import com.example.model.UserWallet
import com.example.model.WalletTransaction
import com.example.util.PhotoUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class FrameStoreViewModel(
    private val repository: FrameRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean,
    val displayName: String
) : ViewModel() {

    private val _isStaff = MutableStateFlow(
        isEmailVerified && currentUserEmail.equals(FrameRepository.ADMIN_EMAIL, ignoreCase = true)
    )
    val isStaff: StateFlow<Boolean> = _isStaff.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _isProcessingOrder = MutableStateFlow(false)
    val isProcessingOrder: StateFlow<Boolean> = _isProcessingOrder.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var hasAttemptedAutoSeedCatalog = false
    private var hasAttemptedAutoSeedCoupons = false

    val productsState: StateFlow<UiState<List<FrameProduct>>> = repository.observeProducts()
        .map<List<FrameProduct>, UiState<List<FrameProduct>>> { list ->
            if (list.isEmpty() && _isStaff.value && !hasAttemptedAutoSeedCatalog) {
                hasAttemptedAutoSeedCatalog = true
                viewModelScope.launch { repository.seedStarterCatalog() }
            }
            UiState.Success(list.ifEmpty { FrameStudioOptions.starterCatalog })
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing products", root)
            emit(UiState.Error(root.message ?: "Failed to load frames"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val pricingConfigState: StateFlow<StudioPricingConfig> = repository.observePricingConfig()
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing pricing config", firestoreError ?: error)
            emit(StudioPricingConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StudioPricingConfig()
        )

    val couponsState: StateFlow<List<FrameCoupon>> = repository.observeCoupons()
        .map { list ->
            if (list.isEmpty() && _isStaff.value && !hasAttemptedAutoSeedCoupons) {
                hasAttemptedAutoSeedCoupons = true
                viewModelScope.launch { repository.seedStarterPricingAndCoupons() }
            }
            list.ifEmpty { FrameStudioOptions.starterCoupons }
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing coupons", firestoreError ?: error)
            emit(FrameStudioOptions.starterCoupons)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = FrameStudioOptions.starterCoupons
        )

    val walletState: StateFlow<UserWallet> = repository.observeWallet(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing wallet", firestoreError ?: error)
            emit(UserWallet(id = currentUserId, userId = currentUserId, balance = 0.0))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserWallet(id = currentUserId, userId = currentUserId, balance = 0.0)
        )

    val walletTransactionsState: StateFlow<List<WalletTransaction>> = repository.observeWalletTransactions(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing wallet transactions", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val myOrdersState: StateFlow<UiState<List<FrameOrder>>> = repository.observeMyOrders(currentUserId)
        .map<List<FrameOrder>, UiState<List<FrameOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing customer orders", root)
            emit(UiState.Error(root.message ?: "Failed to load your orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val staffOrdersState: StateFlow<UiState<List<FrameOrder>>> = _isStaff
        .flatMapLatest { staff ->
            if (!staff) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllOrders()
                    .map<List<FrameOrder>, UiState<List<FrameOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing staff orders", root)
                        emit(UiState.Error(root.message ?: "Failed to load workshop orders"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val staffAccess = repository.checkIsStaff(currentUserId, currentUserEmail, isEmailVerified)
            _isStaff.value = staffAccess
            repository.ensureWalletInitialized(currentUserId)
        }
    }

    fun addCustomizedFrameToCart(
        context: Context,
        product: FrameProduct,
        selectedSize: String,
        selectedMaterial: String,
        selectedColorHex: String,
        matStyle: String,
        frameThickness: String,
        frameDesign: String,
        boardType: String,
        laminationType: String,
        laminationPrice: Double,
        unitPrice: Double,
        photoUri: Uri?,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val base64Thumb = if (photoUri != null) {
                PhotoUtils.encodeThumbnailBase64(context, photoUri)
            } else {
                ""
            }
            val newLine = CartItem(
                cartLineId = UUID.randomUUID().toString(),
                product = product,
                selectedSize = selectedSize,
                selectedMaterial = selectedMaterial,
                selectedColorHex = selectedColorHex,
                matStyle = matStyle,
                frameThickness = frameThickness,
                frameDesign = frameDesign,
                boardType = boardType,
                laminationType = laminationType,
                laminationPrice = laminationPrice,
                unitPrice = unitPrice,
                qty = 1,
                localPhotoUri = photoUri?.toString() ?: "",
                photoPreviewBase64 = base64Thumb
            )
            _cartItems.value = _cartItems.value + newLine
            _events.tryEmit("${product.name} ($selectedSize · $frameThickness · $laminationType) added to cart")
            onComplete()
        }
    }

    fun changeCartItemQty(cartLineId: String, delta: Int) {
        _cartItems.value = _cartItems.value.mapNotNull { item ->
            if (item.cartLineId != cartLineId) {
                item
            } else {
                val maxStock = if (item.product.stock > 0L) item.product.stock.toInt() else 99
                val nextQty = (item.qty + delta).coerceAtMost(maxStock)
                if (nextQty <= 0) null else item.copy(qty = nextQty)
            }
        }
    }

    fun placeOrder(
        customerName: String,
        phone: String,
        fulfillmentType: String,
        address: String,
        pickupSlot: String?,
        paymentMethod: String,
        paymentStatus: String,
        upiVpa: String?,
        upiTxnRef: String?,
        couponCode: String?,
        couponDiscount: Double,
        walletUsed: Double,
        paid: Boolean,
        onOrderPlaced: (String) -> Unit
    ) {
        val currentCart = _cartItems.value
        if (currentCart.isEmpty() || _isProcessingOrder.value) return

        viewModelScope.launch {
            _isProcessingOrder.value = true
            val orderItems = currentCart.map { item ->
                OrderItem(
                    productId = item.product.id,
                    name = item.product.name,
                    size = item.selectedSize,
                    material = item.selectedMaterial,
                    colorHex = item.selectedColorHex,
                    matStyle = item.matStyle,
                    frameThickness = item.frameThickness,
                    frameDesign = item.frameDesign,
                    boardType = item.boardType,
                    laminationType = item.laminationType,
                    laminationPrice = item.laminationPrice,
                    qty = item.qty.toLong(),
                    unitPrice = item.unitPrice,
                    photoPreviewBase64 = item.photoPreviewBase64
                )
            }
            val subtotal = kotlin.math.round(currentCart.sumOf { it.lineTotal } * 100.0) / 100.0
            val roundedCoupon = kotlin.math.round(couponDiscount.coerceIn(0.0, subtotal) * 100.0) / 100.0
            val afterCoupon = (subtotal - roundedCoupon).coerceAtLeast(0.0)
            val roundedWallet = kotlin.math.round(walletUsed.coerceIn(0.0, afterCoupon) * 100.0) / 100.0
            val netPayable = kotlin.math.round((afterCoupon - roundedWallet).coerceAtLeast(0.0) * 100.0) / 100.0
            val order = FrameOrder(
                userId = currentUserId,
                customerEmail = currentUserEmail,
                customerName = customerName.trim().ifBlank { displayName.ifBlank { "Customer" } },
                phone = phone.trim(),
                fulfillmentType = fulfillmentType,
                address = address.trim(),
                pickupSlot = pickupSlot,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                upiVpa = upiVpa?.trim()?.takeIf { it.isNotBlank() },
                upiTxnRef = upiTxnRef?.trim()?.takeIf { it.isNotBlank() },
                couponCode = couponCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
                paid = paid,
                stockDeducted = false,
                refundedToWallet = false,
                status = "Placed",
                subtotal = subtotal,
                couponDiscount = roundedCoupon,
                walletUsed = roundedWallet,
                total = netPayable,
                items = orderItems
            )
            val result = repository.placeOrder(order)
            _isProcessingOrder.value = false
            result.onSuccess { orderId ->
                _cartItems.value = emptyList()
                _events.tryEmit("Order placed! Track live progress in Orders.")
                onOrderPlaced(orderId)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not place order. Please check details.")
            }
        }
    }

    fun submitUpiReference(orderId: String, vpa: String?, txnRef: String) {
        viewModelScope.launch {
            repository.submitUpiReference(orderId, vpa, txnRef)
                .onSuccess { _events.tryEmit("UPI reference submitted for verification.") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update UPI reference.") }
        }
    }

    fun requestReturn(orderId: String, reason: String) {
        viewModelScope.launch {
            repository.requestOrderReturn(orderId, reason)
                .onSuccess { _events.tryEmit("Return requested. Staff will credit refund to your Wallet.") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to submit return request.") }
        }
    }

    fun approveReturnAndRefundToWallet(order: FrameOrder) {
        viewModelScope.launch {
            repository.approveReturnAndRefundToWallet(order)
                .onSuccess { _events.tryEmit("Order marked Returned & refunded to customer Wallet!") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to process wallet refund.") }
        }
    }

    fun advanceOrderStatus(order: FrameOrder, newStatus: String) {
        viewModelScope.launch {
            repository.advanceOrderStatusAndDeductStock(order, newStatus)
                .onSuccess { _events.tryEmit("Order updated to $newStatus") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update order status") }
        }
    }

    fun logPaymentReceived(orderId: String, cashNote: String?, upiTxnRef: String?) {
        viewModelScope.launch {
            repository.logPaymentReceived(orderId, cashNote, upiTxnRef)
                .onSuccess { _events.tryEmit("Payment logged as Paid") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to log payment") }
        }
    }

    fun updatePricingConfig(config: StudioPricingConfig) {
        viewModelScope.launch {
            repository.updatePricingConfig(config)
                .onSuccess { _events.tryEmit("Lamination & board prices updated") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to update prices") }
        }
    }

    fun saveCoupon(coupon: FrameCoupon, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCoupon(coupon)
                .onSuccess {
                    _events.tryEmit("Coupon ${coupon.code.uppercase()} saved")
                    onSuccess()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save coupon") }
        }
    }

    fun toggleCouponActive(code: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleCouponActive(code, active)
                .onFailure { _events.tryEmit(it.message ?: "Failed to update coupon") }
        }
    }

    fun deleteCoupon(code: String) {
        viewModelScope.launch {
            repository.deleteCoupon(code)
                .onSuccess { _events.tryEmit("Coupon $code deleted") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete coupon") }
        }
    }

    fun updateProductStock(productId: String, newStock: Long) {
        viewModelScope.launch {
            repository.updateProductStock(productId, newStock)
                .onFailure { _events.tryEmit(it.message ?: "Failed to update stock") }
        }
    }

    fun addProductDesign(
        name: String,
        size: String,
        material: String,
        colorHex: String,
        price: Double,
        stock: Long,
        description: String,
        styleTag: String,
        imageUrl: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addProduct(name, size, material, colorHex, price, stock, description, styleTag, imageUrl)
                .onSuccess {
                    _events.tryEmit("$name added to catalog")
                    onSuccess()
                }
                .onFailure { _events.tryEmit(it.message ?: "Failed to save frame design") }
        }
    }

    fun deleteProduct(productId: String, name: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _events.tryEmit("$name removed from catalog") }
                .onFailure { _events.tryEmit(it.message ?: "Could not delete design") }
        }
    }

    fun seedStarterCatalogAndCoupons() {
        viewModelScope.launch {
            repository.seedStarterCatalog()
            repository.seedStarterPricingAndCoupons()
                .onSuccess { _events.tryEmit("Starter frames, lamination prices & coupons synced") }
                .onFailure { _events.tryEmit(it.message ?: "Could not sync starters") }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        const val TAG = "FrameStoreVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
