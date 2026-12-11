package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FrameCoupon
import com.example.model.FrameOrder
import com.example.model.FrameProduct
import com.example.model.FrameStudioOptions
import com.example.model.OrderItem
import com.example.model.StudioPricingConfig
import com.example.ui.components.ClearLoadingScreen
import com.example.ui.components.FrameCatalogArtwork
import com.example.ui.components.FramedBase64Thumbnail
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GalleryBlue
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageEmerald
import com.example.ui.viewmodel.UiState
import com.example.util.FormatUtils
import com.example.util.PhotoUtils

private enum class StaffSection(val label: String) {
    ORDERS("Orders"),
    CUSTOMIZE("Customize"),
    PRICING("Pricing"),
    COUPONS("Coupons"),
    STOCK("Stock")
}

private const val LOW_STOCK_THRESHOLD = 5L

@Composable
fun WorkersScreen(
    staffOrdersState: UiState<List<FrameOrder>>,
    productsState: UiState<List<FrameProduct>>,
    pricingConfig: StudioPricingConfig,
    coupons: List<FrameCoupon>,
    onAdvanceOrderStatus: (order: FrameOrder, newStatus: String) -> Unit,
    onLogPayment: (orderId: String, cashNote: String?, upiTxnRef: String?) -> Unit,
    onApproveReturnToWallet: (order: FrameOrder) -> Unit,
    onAddWorkerCustomBuildToCart: (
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
        photoUri: Uri?
    ) -> Unit,
    onUpdatePricing: (StudioPricingConfig) -> Unit,
    onSaveCoupon: (FrameCoupon, onSuccess: () -> Unit) -> Unit,
    onToggleCouponActive: (code: String, active: Boolean) -> Unit,
    onDeleteCoupon: (code: String) -> Unit,
    onUpdateStock: (productId: String, newStock: Long) -> Unit,
    onAddProduct: (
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
    ) -> Unit,
    onDeleteProduct: (productId: String, name: String) -> Unit,
    onSeedCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(StaffSection.ORDERS) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StaffSection.entries.forEach { entry ->
                FilterChip(
                    selected = section == entry,
                    onClick = { section = entry },
                    label = { Text(entry.label) },
                    leadingIcon = {
                        Icon(
                            imageVector = when (entry) {
                                StaffSection.ORDERS -> Icons.AutoMirrored.Rounded.ReceiptLong
                                StaffSection.CUSTOMIZE -> Icons.Rounded.Tune
                                StaffSection.PRICING -> Icons.Rounded.Layers
                                StaffSection.COUPONS -> Icons.Rounded.LocalOffer
                                StaffSection.STOCK -> Icons.Rounded.Inventory2
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("staff_tab_${entry.name.lowercase()}")
                )
            }
        }

        when (section) {
            StaffSection.ORDERS -> StaffOrdersTab(
                ordersState = staffOrdersState,
                onAdvanceOrderStatus = onAdvanceOrderStatus,
                onLogPayment = onLogPayment,
                onApproveReturnToWallet = onApproveReturnToWallet
            )
            StaffSection.CUSTOMIZE -> StaffWorkerCustomizeTab(
                productsState = productsState,
                pricingConfig = pricingConfig,
                onAddWorkerCustomOrderToCart = onAddWorkerCustomBuildToCart
            )
            StaffSection.PRICING -> StaffPricingTab(
                pricingConfig = pricingConfig,
                onUpdatePricing = onUpdatePricing
            )
            StaffSection.COUPONS -> StaffCouponsTab(
                coupons = coupons,
                onSaveCoupon = onSaveCoupon,
                onToggleCouponActive = onToggleCouponActive,
                onDeleteCoupon = onDeleteCoupon,
                onSeedStarters = onSeedCatalog
            )
            StaffSection.STOCK -> StaffStockTab(
                productsState = productsState,
                onUpdateStock = onUpdateStock,
                onAddProduct = onAddProduct,
                onDeleteProduct = onDeleteProduct,
                onSeedCatalog = onSeedCatalog
            )
        }
    }
}

@Composable
private fun StaffOrdersTab(
    ordersState: UiState<List<FrameOrder>>,
    onAdvanceOrderStatus: (order: FrameOrder, newStatus: String) -> Unit,
    onLogPayment: (orderId: String, cashNote: String?, upiTxnRef: String?) -> Unit,
    onApproveReturnToWallet: (order: FrameOrder) -> Unit
) {
    var statusFilter by remember { mutableStateOf("All") }
    var paymentDialogOrder by remember { mutableStateOf<FrameOrder?>(null) }
    var previewPhotoItem by remember { mutableStateOf<OrderItem?>(null) }

    when (ordersState) {
        is UiState.Loading -> {
            ClearLoadingScreen(
                statusMessage = "Loading Workshop Queue...",
                subtitle = "Fetching customer orders, returns & stock alerts"
            )
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(ordersState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val allOrders = ordersState.data
            val filters = listOf("All") + FrameStudioOptions.orderSteps + listOf("Return Requested", "Returned")
            val shown = remember(allOrders, statusFilter) {
                if (statusFilter == "All") allOrders else allOrders.filter { it.status == statusFilter }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { f ->
                        val count = if (f == "All") allOrders.size else allOrders.count { it.status == f }
                        FilterChip(
                            selected = statusFilter == f,
                            onClick = { statusFilter = f },
                            label = { Text("$f ($count)") }
                        )
                    }
                }

                if (shown.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No orders in \"$statusFilter\".",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(shown, key = { it.id }) { order ->
                            StaffOrderCard(
                                order = order,
                                onAdvanceStatus = { newStatus -> onAdvanceOrderStatus(order, newStatus) },
                                onOpenPaymentLogger = { paymentDialogOrder = order },
                                onApproveReturnToWallet = { onApproveReturnToWallet(order) },
                                onPreviewPhoto = { previewPhotoItem = it }
                            )
                        }
                    }
                }
            }
        }
    }

    paymentDialogOrder?.let { target ->
        val isCash = target.paymentMethod.startsWith("cash_")
        var receiptNote by remember(target) {
            mutableStateOf(
                if (isCash) {
                    "Collected ${FormatUtils.formatInr(target.total)} cash"
                } else {
                    "Verified UPI payment"
                }
            )
        }
        var txnRefInput by remember(target) { mutableStateOf(target.upiTxnRef ?: "") }

        AlertDialog(
            onDismissRequest = { paymentDialogOrder = null },
            title = { Text(if (isCash) "Log Cash Collection" else "Confirm UPI Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Order #${target.id.take(6).uppercase()} · Total ${FormatUtils.formatInr(target.total)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = receiptNote,
                        onValueChange = { receiptNote = it },
                        label = { Text(if (isCash) "Cash Receipt / Collector Note" else "Verification Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isCash) {
                        OutlinedTextField(
                            value = txnRefInput,
                            onValueChange = { txnRefInput = it },
                            label = { Text("UPI UTR / Reference Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLogPayment(
                            target.id,
                            receiptNote.takeIf { it.isNotBlank() },
                            txnRefInput.takeIf { it.isNotBlank() }
                        )
                        paymentDialogOrder = null
                    }
                ) {
                    Text("Mark Paid")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentDialogOrder = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    previewPhotoItem?.let { item ->
        val bmp = remember(item.photoPreviewBase64) { PhotoUtils.decodeBase64Bitmap(item.photoPreviewBase64) }
        AlertDialog(
            onDismissRequest = { previewPhotoItem = null },
            title = { Text("${item.name} · ${item.size}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Customer print photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.85f)
                        )
                    } else {
                        Text("No customer photo preview attached.")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${item.frameThickness} · ${item.material} · ${item.frameDesign}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${item.boardType} · ${item.laminationType} · Mat: ${item.matStyle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GalleryBlue
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoItem = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun StaffOrderCard(
    order: FrameOrder,
    onAdvanceStatus: (String) -> Unit,
    onOpenPaymentLogger: () -> Unit,
    onApproveReturnToWallet: () -> Unit,
    onPreviewPhoto: (OrderItem) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Order #${order.id.take(6).uppercase()} · ${order.status}",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = if (order.paid || order.refundedToWallet) SageContainer else AmberContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (order.refundedToWallet) {
                            "Refunded to Wallet"
                        } else {
                            FormatUtils.paymentStatusLabel(order.paymentStatus, order.paid)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (order.paid || order.refundedToWallet) SageEmerald else AmberWarning,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "${FormatUtils.formatTimestamp(order.createdAt)} · Payable ${FormatUtils.formatInr(order.total)}" +
                    (if (order.walletUsed > 0.0) " (Wallet ${FormatUtils.formatInr(order.walletUsed)})" else ""),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = "${order.customerName} (${order.customerEmail.ifBlank { "no email" }}) · ${order.phone}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${if (order.fulfillmentType == "pickup") "Pickup" else "Deliver to"}: ${order.address}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Method: ${FormatUtils.paymentMethodLabel(order.paymentMethod)}" +
                    (order.upiTxnRef?.let { " · UTR: $it" } ?: "") +
                    (order.upiVpa?.let { " · VPA: $it" } ?: ""),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (!order.returnReason.isNullOrBlank()) {
                Surface(color = AmberContainer, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = "Return Reason: ${order.returnReason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberWarning,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            HorizontalDivider()

            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPreviewPhoto(item) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FramedBase64Thumbnail(
                        base64 = item.photoPreviewBase64,
                        frameColorHex = item.colorHex,
                        modifier = Modifier.size(54.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.qty}× ${item.name}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${item.size} · ${item.frameThickness} · ${item.material}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${item.frameDesign} · ${item.boardType} · ${item.laminationType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "Inspect customer photo",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (order.status != "Returned") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FrameStudioOptions.orderSteps.forEach { st ->
                        FilterChip(
                            selected = order.status == st,
                            onClick = { onAdvanceStatus(st) },
                            label = { Text(st) }
                        )
                    }
                }
            }

            if (!order.paid && order.status != "Returned") {
                Button(
                    onClick = onOpenPaymentLogger,
                    colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (order.paymentMethod.startsWith("cash_")) {
                            "Log Cash Received"
                        } else {
                            "Confirm UPI Paid"
                        }
                    )
                }
            }

            if ((order.status == "Return Requested" || order.status == "Delivered") && !order.refundedToWallet) {
                val eligibleRefund = if (order.paid) order.total + order.walletUsed else order.walletUsed
                OutlinedButton(
                    onClick = onApproveReturnToWallet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (eligibleRefund > 0.0) {
                            "Approve Return & Refund ${FormatUtils.formatInr(eligibleRefund)} to Wallet"
                        } else {
                            "Approve Return (No Paid Refund Due)"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffStockTab(
    productsState: UiState<List<FrameProduct>>,
    onUpdateStock: (productId: String, newStock: Long) -> Unit,
    onAddProduct: (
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
    ) -> Unit,
    onDeleteProduct: (productId: String, name: String) -> Unit,
    onSeedCatalog: () -> Unit
) {
    var filter by remember { mutableStateOf("All") }
    var isAdding by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<FrameProduct?>(null) }

    var name by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("8×10 in") }
    var material by remember { mutableStateOf("Solid Walnut") }
    var colorHex by remember { mutableStateOf("#6B4A32") }
    var priceText by remember { mutableStateOf("") }
    var stockText by remember { mutableStateOf("10") }
    var styleTag by remember { mutableStateOf("Classic") }
    var description by remember { mutableStateOf("") }
    var stockFormError by remember { mutableStateOf<String?>(null) }

    when (productsState) {
        is UiState.Loading -> {
            ClearLoadingScreen(
                statusMessage = "Loading Stock Inventory...",
                subtitle = "Checking mouldings and frame quantities"
            )
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(productsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val items = productsState.data
            fun kindOf(p: FrameProduct): String = when {
                p.stock <= 0L -> "Out of stock"
                p.stock <= LOW_STOCK_THRESHOLD -> "Low"
                else -> "In stock"
            }

            val filters = listOf("All", "In stock", "Low", "Out of stock")
            val shown = remember(items, filter) {
                if (filter == "All") items else items.filter { kindOf(it) == filter }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filters.forEach { k ->
                                val c = if (k == "All") items.size else items.count { kindOf(it) == k }
                                FilterChip(
                                    selected = filter == k,
                                    onClick = { filter = k },
                                    label = { Text("$k ($c)") }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { isAdding = !isAdding },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_add_frame_button")
                            ) {
                                Text(if (isAdding) "Cancel" else "+ Add New Design")
                            }
                            OutlinedButton(onClick = onSeedCatalog) {
                                Text("Sync Starters")
                            }
                        }

                        AnimatedVisibility(visible = isAdding) {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("New Frame Design", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("Design Name (e.g. Teak Heritage)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = size,
                                            onValueChange = { size = it },
                                            label = { Text("Default Size") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = material,
                                            onValueChange = { material = it },
                                            label = { Text("Material") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = priceText,
                                            onValueChange = { priceText = it },
                                            label = { Text("Price (₹)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = stockText,
                                            onValueChange = { stockText = it },
                                            label = { Text("Stock") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = colorHex,
                                            onValueChange = { colorHex = it },
                                            label = { Text("Hex (#6B4A32)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = styleTag,
                                            onValueChange = { styleTag = it },
                                            label = { Text("Style Tag") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = description,
                                        onValueChange = { description = it },
                                        label = { Text("Description") },
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!stockFormError.isNullOrBlank()) {
                                        Text(
                                            text = stockFormError!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CrimsonError
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
                                            val parsedStock = stockText.toLongOrNull() ?: -1L
                                            when {
                                                name.trim().isEmpty() -> stockFormError = "Please enter a frame design name."
                                                parsedPrice <= 0.0 -> stockFormError = "Please enter a valid price greater than 0."
                                                parsedStock < 0L -> stockFormError = "Stock quantity must be 0 or more."
                                                else -> {
                                                    stockFormError = null
                                                    onAddProduct(
                                                        name,
                                                        size,
                                                        material,
                                                        colorHex,
                                                        parsedPrice,
                                                        parsedStock,
                                                        description,
                                                        styleTag,
                                                        null
                                                    ) {
                                                        name = ""
                                                        priceText = ""
                                                        description = ""
                                                        isAdding = false
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Design to Catalog")
                                    }
                                }
                            }
                        }
                    }
                }

                items(shown, key = { it.id }) { product ->
                    val (statusLabel, statusColor) = when {
                        product.stock <= 0L -> "Out of stock" to CrimsonError
                        product.stock <= LOW_STOCK_THRESHOLD -> "Low: ${product.stock} left" to AmberWarning
                        else -> "In stock: ${product.stock}" to SageEmerald
                    }
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FrameCatalogArtwork(
                                colorHex = product.colorHex,
                                sizeLabel = product.size,
                                imageUrl = product.imageUrl,
                                modifier = Modifier.size(64.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${product.size} · ${FormatUtils.formatInr(product.price)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColor
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onUpdateStock(product.id, (product.stock - 1).coerceAtLeast(0L)) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease stock")
                                    }
                                    IconButton(
                                        onClick = { onUpdateStock(product.id, product.stock + 1) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase stock")
                                    }
                                    TextButton(onClick = { onUpdateStock(product.id, product.stock + 10) }) {
                                        Text("+10")
                                    }
                                }
                                IconButton(
                                    onClick = { deleteCandidate = product },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete design",
                                        tint = CrimsonError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This frame design will be removed from the storefront.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target.id, target.name)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
