package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FrameCoupon
import com.example.model.FrameOrder
import com.example.model.FrameProduct
import com.example.model.FrameStudioOptions
import com.example.model.StudioPricingConfig
import com.example.model.UserWallet
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FrameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun checkIsStaff(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (uid.isBlank()) return false
        if (emailVerified && email.equals(ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("staff").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "staff/$uid")
            false
        }
    }

    fun observeProducts(): Flow<List<FrameProduct>> = flow {
        requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FrameProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePricingConfig(): Flow<StudioPricingConfig> = flow {
        requireUserId()
        val path = "studio_config/pricing"
        emitAll(
            db.collection("studio_config").document("pricing")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StudioPricingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: StudioPricingConfig()
                    } else {
                        StudioPricingConfig()
                    }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeCoupons(): Flow<List<FrameCoupon>> = flow {
        requireUserId()
        val path = "coupons"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FrameCoupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.code }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeWallet(userId: String): Flow<UserWallet> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for wallet." }
        val path = "wallets/$uid"
        emitAll(
            db.collection("wallets").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: UserWallet(id = uid, userId = uid, balance = 0.0)
                    } else {
                        UserWallet(id = uid, userId = uid, balance = 0.0)
                    }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for wallet transactions." }
        val path = "wallets/$uid/transactions"
        emitAll(
            db.collection("wallets").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureWalletInitialized(userId: String): Result<Unit> {
        val docPath = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Wallet mismatch" }
            val ref = db.collection("wallets").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "balance" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyOrders(userId: String): Flow<List<FrameOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FrameOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<FrameOrder>> = flow {
        requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FrameOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun seedStarterCatalog(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            for (product in FrameStudioOptions.starterCatalog) {
                val docRef = db.collection("products").document(product.id)
                batch.set(docRef, product.toCreateMap())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    suspend fun seedStarterPricingAndCoupons(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val pricingRef = db.collection("studio_config").document("pricing")
            batch.set(pricingRef, StudioPricingConfig().toWriteMap())
            for (coupon in FrameStudioOptions.starterCoupons) {
                val cRef = db.collection("coupons").document(coupon.code)
                batch.set(cRef, coupon.toCreateMap())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "coupons")
            Result.failure(e)
        }
    }

    suspend fun updatePricingConfig(config: StudioPricingConfig): Result<Unit> {
        val docPath = "studio_config/pricing"
        return try {
            requireUserId()
            db.collection("studio_config").document("pricing")
                .set(config.toWriteMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: FrameCoupon): Result<Unit> {
        val cleanCode = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val docPath = "coupons/$cleanCode"
        return try {
            requireUserId()
            require(cleanCode.length in 2..24) { "Coupon code must be 2-24 letters/digits." }
            require(coupon.discountValue > 0.0) { "Discount value must be greater than 0." }
            val ref = db.collection("coupons").document(cleanCode)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "code" to cleanCode,
                        "description" to coupon.description.trim().take(140),
                        "discountType" to if (coupon.discountType == "percent") "percent" else "flat",
                        "discountValue" to coupon.discountValue,
                        "applicableSize" to coupon.applicableSize.trim().ifBlank { "All" }.take(30),
                        "minOrder" to coupon.minOrder.coerceAtLeast(0.0),
                        "active" to coupon.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(coupon.copy(code = cleanCode).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCouponActive(couponCode: String, active: Boolean): Result<Unit> {
        val docPath = "coupons/$couponCode"
        return try {
            requireUserId()
            val ref = db.collection("coupons").document(couponCode)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val starter = FrameStudioOptions.starterCoupons.firstOrNull {
                    it.code.equals(couponCode, ignoreCase = true)
                } ?: throw IllegalStateException("Coupon $couponCode not found.")
                ref.set(starter.copy(active = active).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponCode: String): Result<Unit> {
        val docPath = "coupons/$couponCode"
        return try {
            requireUserId()
            db.collection("coupons").document(couponCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addProduct(
        name: String,
        size: String,
        material: String,
        colorHex: String,
        price: Double,
        stock: Long,
        description: String,
        styleTag: String,
        imageUrl: String?
    ): Result<Unit> {
        var docPath = "products"
        return try {
            requireUserId()
            require(name.trim().length in 1..80) { "Frame name must be 1 to 80 characters." }
            require(size.trim().length in 1..30) { "Size must be 1 to 30 characters." }
            require(material.trim().length in 1..40) { "Material must be 1 to 40 characters." }
            require(price > 0.0 && price <= 1_000_000.0) { "Price must be greater than zero." }
            require(stock in 0L..100_000L) { "Stock must be between 0 and 100,000." }

            val docRef = db.collection("products").document()
            docPath = docRef.path
            val model = FrameProduct(
                name = name.trim(),
                size = size.trim(),
                material = material.trim(),
                colorHex = FrameProduct.normalizeHex(colorHex),
                price = price,
                stock = stock,
                description = description.trim(),
                styleTag = styleTag.trim().ifBlank { "Classic" },
                imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }
            )
            docRef.set(model.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProductStock(productId: String, newStock: Long): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            val clamped = newStock.coerceIn(0L, 100_000L)
            val ref = db.collection("products").document(productId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "stock" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val starter = FrameStudioOptions.starterCatalog.firstOrNull { it.id == productId }
                    ?: throw IllegalStateException("Frame design $productId not found.")
                ref.set(starter.copy(stock = clamped).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(order: FrameOrder): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(order.items.isNotEmpty() && order.items.size <= 20) { "Order must contain 1 to 20 items." }
            require(order.phone.trim().length in 5..25) { "Enter a valid phone number." }
            require(order.address.trim().length in 2..300) { "Enter a valid delivery address or pickup branch." }
            require(order.subtotal > 0.0) { "Order subtotal must be positive." }

            val orderRef = db.collection("orders").document()
            docPath = orderRef.path
            val prepared = order.copy(
                userId = uid,
                customerEmail = auth.currentUser?.email ?: order.customerEmail,
                status = "Placed",
                stockDeducted = false,
                refundedToWallet = false
            )

            if (order.walletUsed > 0.0) {
                val walletRef = db.collection("wallets").document(uid)
                val txRef = walletRef.collection("transactions").document()
                db.runTransaction { tx ->
                    val walletSnap = tx.get(walletRef)
                    val currentBalance = walletSnap.getDouble("balance") ?: 0.0
                    check(currentBalance + 0.01 >= order.walletUsed) { "Insufficient wallet balance." }
                    val actualDebit = minOf(order.walletUsed, currentBalance).coerceAtLeast(0.0)
                    val newBalance = kotlin.math.round((currentBalance - actualDebit).coerceAtLeast(0.0) * 100.0) / 100.0
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (actualDebit > 0.0) {
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "type" to "debit",
                                "amount" to actualDebit,
                                "orderId" to orderRef.id,
                                "note" to "Applied to Order #${orderRef.id.take(6).uppercase()}",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(orderRef, prepared.copy(walletUsed = actualDebit).toCreateMap())
                }.await()
            } else {
                orderRef.set(prepared.toCreateMap()).await()
            }

            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitUpiReference(orderId: String, upiVpa: String?, upiTxnRef: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID missing." }
            require(upiTxnRef.trim().length in 4..80) { "Enter a valid UPI transaction/UTR reference." }
            val updates = mutableMapOf<String, Any>(
                "upiTxnRef" to upiTxnRef.trim().take(80),
                "paymentStatus" to "verification_pending",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!upiVpa.isNullOrBlank()) {
                updates["upiVpa"] = upiVpa.trim().take(100)
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestOrderReturn(orderId: String, reason: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID missing." }
            require(reason.trim().length in 3..200) { "Please provide a brief return reason." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to "Return Requested",
                        "returnReason" to reason.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveReturnAndRefundToWallet(order: FrameOrder): Result<Unit> {
        val docPath = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank() && order.userId.isNotBlank()) { "Invalid order for refund." }
            val rawRefund = if (order.paid) {
                order.total + order.walletUsed
            } else {
                order.walletUsed
            }
            val refundAmount = kotlin.math.round(rawRefund.coerceAtLeast(0.0) * 100.0) / 100.0
            val orderRef = db.collection("orders").document(order.id)
            val walletRef = db.collection("wallets").document(order.userId)
            val txRef = walletRef.collection("transactions").document()

            db.runTransaction { tx ->
                val freshOrder = tx.get(orderRef)
                val alreadyRefunded = freshOrder.getBoolean("refundedToWallet") ?: false
                check(!alreadyRefunded) { "This order has already been refunded to wallet." }

                if (refundAmount > 0.0) {
                    val walletSnap = tx.get(walletRef)
                    val currentBalance = walletSnap.getDouble("balance") ?: 0.0
                    val updatedBalance = kotlin.math.round((currentBalance + refundAmount) * 100.0) / 100.0

                    if (walletSnap.exists()) {
                        tx.update(
                            walletRef,
                            mapOf(
                                "balance" to updatedBalance,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            walletRef,
                            mapOf(
                                "userId" to order.userId,
                                "balance" to updatedBalance,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to order.userId,
                            "type" to "refund",
                            "amount" to refundAmount,
                            "orderId" to order.id,
                            "note" to "Return refund for Order #${order.id.take(6).uppercase()}",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "Returned",
                        "refundedToWallet" to (refundAmount > 0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatusAndDeductStock(order: FrameOrder, newStatus: String): Result<Unit> {
        val docPath = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID must not be blank." }
            require(newStatus in FrameStudioOptions.orderSteps) { "Invalid order status." }

            val orderRef = db.collection("orders").document(order.id)
            if (newStatus != "Placed" && !order.stockDeducted) {
                db.runTransaction { tx ->
                    val freshOrder = tx.get(orderRef)
                    val alreadyDeducted = freshOrder.getBoolean("stockDeducted") ?: false
                    if (alreadyDeducted) {
                        tx.update(
                            orderRef,
                            mapOf(
                                "status" to newStatus,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val qtyByProductId = order.items
                            .filter { it.productId.isNotBlank() }
                            .groupBy { it.productId }
                            .mapValues { (_, list) -> list.sumOf { it.qty } }

                        val productRefs = qtyByProductId.keys.associateWith { pid ->
                            db.collection("products").document(pid)
                        }
                        val productSnapshots = productRefs.mapValues { (_, ref) -> tx.get(ref) }

                        productSnapshots.forEach { (pid, snap) ->
                            if (snap.exists()) {
                                val currentStock = snap.getLong("stock")
                                val deductQty = qtyByProductId[pid] ?: 0L
                                if (currentStock != null && deductQty > 0L) {
                                    tx.update(
                                        productRefs.getValue(pid),
                                        mapOf(
                                            "stock" to (currentStock - deductQty).coerceAtLeast(0L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                            }
                        }

                        tx.update(
                            orderRef,
                            mapOf(
                                "status" to newStatus,
                                "stockDeducted" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            } else {
                orderRef.update(
                    mapOf(
                        "status" to newStatus,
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

    suspend fun logPaymentReceived(
        orderId: String,
        cashNote: String?,
        upiTxnRef: String?
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            val updates = mutableMapOf<String, Any>(
                "paid" to true,
                "paymentStatus" to "paid",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!cashNote.isNullOrBlank()) updates["cashCollectedNote"] = cashNote.trim().take(160)
            if (!upiTxnRef.isNullOrBlank()) updates["upiTxnRef"] = upiTxnRef.trim().take(80)
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser != null) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "anitahansraj888@gmail.com"
    }
}
