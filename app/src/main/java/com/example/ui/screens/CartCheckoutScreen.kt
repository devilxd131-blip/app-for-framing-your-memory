package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CartItem
import com.example.model.FrameCoupon
import com.example.model.FrameStudioOptions
import com.example.ui.components.FramedBase64Thumbnail
import com.example.ui.theme.GalleryBlue
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageEmerald
import com.example.util.FormatUtils
import com.example.util.QrCodeGenerator
import com.example.util.UpiUtils

private enum class FulfillmentOption(val wireValue: String, val label: String) {
    DELIVERY("delivery", "Home Delivery"),
    PICKUP("pickup", "Store Pickup")
}

private enum class PaymentCategory {
    UPI, CASH
}

private enum class UpiSubMethod(val wireValue: String, val label: String) {
    QR("upi_qr", "UPI QR Code"),
    VPA("upi_vpa", "UPI ID (VPA)"),
    APP("upi_app", "UPI App")
}

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    coupons: List<FrameCoupon>,
    walletBalance: Double,
    defaultCustomerName: String,
    isProcessing: Boolean,
    onChangeQty: (cartLineId: String, delta: Int) -> Unit,
    onPlaceOrder: (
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
        paid: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val merchantVpa = stringResource(R.string.merchant_upi_id)
    val merchantName = stringResource(R.string.merchant_upi_name)

    if (cartItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Your Cart is Empty",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.empty_cart_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val subtotal = remember(cartItems) { cartItems.sumOf { it.lineTotal } }

    var couponInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<FrameCoupon?>(null) }
    var couponError by remember { mutableStateOf<String?>(null) }

    val activeCoupons = remember(coupons) { coupons.filter { it.active } }
    val couponDiscount = remember(appliedCoupon, cartItems, subtotal) {
        appliedCoupon?.computeDiscount(cartItems, subtotal) ?: 0.0
    }
    val afterCoupon = (subtotal - couponDiscount).coerceAtLeast(0.0)

    var useWalletBalance by remember { mutableStateOf(false) }
    val walletUsed = remember(useWalletBalance, walletBalance, afterCoupon) {
        if (useWalletBalance && walletBalance > 0.0) {
            minOf(walletBalance, afterCoupon)
        } else {
            0.0
        }
    }
    val netPayable = (afterCoupon - walletUsed).coerceAtLeast(0.0)

    var customerName by remember(defaultCustomerName) { mutableStateOf(defaultCustomerName) }
    var phone by remember { mutableStateOf("") }
    var fulfillment by remember { mutableStateOf(FulfillmentOption.DELIVERY) }
    var deliveryAddress by remember { mutableStateOf("") }
    var selectedPickupSlot by remember { mutableStateOf(FrameStudioOptions.pickupSlots.first()) }

    var paymentCategory by remember { mutableStateOf(PaymentCategory.UPI) }
    var upiSubMethod by remember { mutableStateOf(UpiSubMethod.QR) }
    var customerVpa by remember { mutableStateOf("") }
    var upiTxnRef by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val txnSessionId = remember(netPayable) { "FYM${System.currentTimeMillis() % 100000000}" }
    val upiPaymentUri = remember(merchantVpa, merchantName, netPayable, txnSessionId) {
        UpiUtils.buildUpiPaymentUri(
            payeeVpa = merchantVpa,
            payeeName = merchantName,
            amountInr = netPayable.coerceAtLeast(0.01),
            transactionNote = "Frame Your Memory Order",
            txnRefId = txnSessionId
        )
    }
    val qrBitmap = remember(upiPaymentUri, netPayable) {
        if (netPayable > 0.0) {
            QrCodeGenerator.generateQrBitmap(upiPaymentUri.toString(), sizePx = 520)
        } else {
            null
        }
    }

    val upiIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val responseStr = activityResult.data?.getStringExtra("response")
        val parsed = UpiUtils.parseUpiResponse(responseStr)
        if (parsed.isSuccess) {
            val resolvedAddress = if (fulfillment == FulfillmentOption.DELIVERY) {
                deliveryAddress
            } else {
                "Frame Your Memory Flagship Studio · 18 Gallery Arcade"
            }
            onPlaceOrder(
                customerName,
                phone,
                fulfillment.wireValue,
                resolvedAddress,
                if (fulfillment == FulfillmentOption.PICKUP) selectedPickupSlot else null,
                UpiSubMethod.APP.wireValue,
                "paid",
                customerVpa.ifBlank { null },
                parsed.txnRef ?: parsed.approvalRefNo ?: txnSessionId,
                appliedCoupon?.takeIf { couponDiscount > 0.0 }?.code,
                couponDiscount,
                walletUsed,
                true
            )
        } else {
            validationError = "UPI app returned status: ${parsed.status}. You can retry or complete via QR / VPA."
        }
    }

    fun applyCouponCandidate(candidate: FrameCoupon?) {
        if (candidate == null) {
            couponError = "Coupon code not found."
            appliedCoupon = null
            return
        }
        if (!candidate.active) {
            couponError = "Coupon ${candidate.code} is currently inactive."
            appliedCoupon = null
            return
        }
        if (subtotal < candidate.minOrder) {
            couponError = "Minimum order of ${FormatUtils.formatInr(candidate.minOrder)} required for ${candidate.code}."
            appliedCoupon = null
            return
        }
        val computed = candidate.computeDiscount(cartItems, subtotal)
        if (computed <= 0.0) {
            couponError = if (candidate.applicableSize != "All") {
                "${candidate.code} applies only to ${candidate.applicableSize} frames in your cart."
            } else {
                "Coupon ${candidate.code} is not eligible for the current cart."
            }
            appliedCoupon = null
            return
        }
        couponError = null
        appliedCoupon = candidate
        couponInput = candidate.code
    }

    fun validateContact(): Boolean {
        if (customerName.trim().isEmpty()) {
            validationError = "Please enter your name."
            return false
        }
        if (phone.trim().length < 5) {
            validationError = "Please enter a valid phone number."
            return false
        }
        if (fulfillment == FulfillmentOption.DELIVERY && deliveryAddress.trim().length < 5) {
            validationError = "Please enter your complete delivery address."
            return false
        }
        validationError = null
        return true
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Your Framed Pieces (${cartItems.sumOf { it.qty }})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(cartItems, key = { it.cartLineId }) { item ->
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
                    FramedBase64Thumbnail(
                        base64 = item.photoPreviewBase64,
                        frameColorHex = item.selectedColorHex,
                        modifier = Modifier.size(64.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.product.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${item.selectedSize} · ${item.frameThickness} · ${item.selectedMaterial}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${item.frameDesign} · ${item.boardType} · ${item.laminationType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Mat: ${item.matStyle} · ${FormatUtils.formatInr(item.unitPrice)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GalleryBlue
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onChangeQty(item.cartLineId, -1) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = "${item.qty}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onChangeQty(item.cartLineId, 1) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }
        }

        // Coupons & Wallet Savings Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = GalleryBlue)
                        Text(
                            text = "Coupons & Wallet Credits",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = couponInput,
                            onValueChange = { couponInput = it.uppercase() },
                            label = { Text("Enter Coupon Code") },
                            placeholder = { Text("e.g. WELCOME10 or SIZE810") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coupon_code_input")
                        )
                        Button(
                            onClick = {
                                val found = coupons.firstOrNull {
                                    it.code.equals(couponInput.trim(), ignoreCase = true)
                                }
                                applyCouponCandidate(found)
                            },
                            enabled = couponInput.isNotBlank(),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Apply")
                        }
                    }

                    if (activeCoupons.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeCoupons.forEach { c ->
                                val isApplied = appliedCoupon?.code.equals(c.code, ignoreCase = true)
                                val sizeTag = if (c.applicableSize == "All") "All" else c.applicableSize
                                val offLabel = if (c.discountType == "percent") {
                                    "${c.discountValue.toInt()}% off"
                                } else {
                                    "₹${c.discountValue.toInt()} off"
                                }
                                FilterChip(
                                    selected = isApplied,
                                    onClick = {
                                        if (isApplied) {
                                            appliedCoupon = null
                                            couponError = null
                                        } else {
                                            applyCouponCandidate(c)
                                        }
                                    },
                                    label = { Text("${c.code} ($offLabel · $sizeTag)") }
                                )
                            }
                        }
                    }

                    if (appliedCoupon != null && couponDiscount > 0.0) {
                        Surface(
                            color = SageContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${appliedCoupon!!.code} applied (-${FormatUtils.formatInr(couponDiscount)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SageEmerald
                                )
                                TextButton(onClick = {
                                    appliedCoupon = null
                                    couponError = null
                                }) {
                                    Text("Remove")
                                }
                            }
                        }
                    } else if (appliedCoupon != null && couponDiscount <= 0.0) {
                        Text(
                            text = "${appliedCoupon!!.code} needs min order ${FormatUtils.formatInr(appliedCoupon!!.minOrder)} (or matching size ${appliedCoupon!!.applicableSize}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (!couponError.isNullOrBlank()) {
                        Text(
                            text = couponError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Store Wallet Balance",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (walletBalance > 0.0) {
                                    "Available: ${FormatUtils.formatInr(walletBalance)}"
                                } else {
                                    "Balance: ₹0 (Return refunds credit here)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useWalletBalance,
                            onCheckedChange = { useWalletBalance = it },
                            enabled = walletBalance > 0.0,
                            modifier = Modifier.testTag("use_wallet_switch")
                        )
                    }
                }
            }
        }

        // Fulfillment Section
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. Fulfillment & Contact",
                        style = MaterialTheme.typography.titleLarge
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        FulfillmentOption.entries.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = fulfillment == option,
                                onClick = { fulfillment = option },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = FulfillmentOption.entries.size
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (option == FulfillmentOption.DELIVERY) {
                                            Icons.Rounded.LocalShipping
                                        } else {
                                            Icons.Rounded.Storefront
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            ) {
                                Text(option.label)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    if (fulfillment == FulfillmentOption.DELIVERY) {
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Delivery Address (Street, City, PIN)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Frame Your Memory Flagship Studio",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "18 Gallery Arcade, Indiranagar · Open 10 AM – 8 PM",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Select Pickup Window",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FrameStudioOptions.pickupSlots.forEach { slot ->
                                FilterChip(
                                    selected = selectedPickupSlot == slot,
                                    onClick = { selectedPickupSlot = slot },
                                    label = { Text(slot) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Payment Module Section
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Payment Method",
                        style = MaterialTheme.typography.titleLarge
                    )

                    if (netPayable <= 0.0) {
                        Surface(
                            color = SageContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SageEmerald
                                )
                                Column {
                                    Text(
                                        text = "Covered Fully by Wallet Balance",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SageEmerald
                                    )
                                    Text(
                                        text = "No extra UPI or Cash payment required. Your wallet will be debited ${FormatUtils.formatInr(walletUsed)}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF154E33)
                                    )
                                }
                            }
                        }
                    } else {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PaymentCategory.entries.forEachIndexed { index, cat ->
                                SegmentedButton(
                                    selected = paymentCategory == cat,
                                    onClick = {
                                        paymentCategory = cat
                                        validationError = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = PaymentCategory.entries.size
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (cat == PaymentCategory.UPI) {
                                                Icons.Rounded.QrCode2
                                            } else {
                                                Icons.Rounded.Payments
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                ) {
                                    Text(if (cat == PaymentCategory.UPI) "Online UPI" else "Cash Payment")
                                }
                            }
                        }

                        if (paymentCategory == PaymentCategory.UPI) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UpiSubMethod.entries.forEach { method ->
                                    FilterChip(
                                        selected = upiSubMethod == method,
                                        onClick = {
                                            upiSubMethod = method
                                            validationError = null
                                        },
                                        label = { Text(method.label) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (method) {
                                                    UpiSubMethod.QR -> Icons.Rounded.QrCode2
                                                    UpiSubMethod.VPA -> Icons.Rounded.AlternateEmail
                                                    UpiSubMethod.APP -> Icons.Rounded.AccountBalanceWallet
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            when (upiSubMethod) {
                                UpiSubMethod.QR -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                            .padding(16.dp)
                                    ) {
                                        Text(
                                            text = "Scan with GPay, PhonePe, Paytm, or any UPI app",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        if (qrBitmap != null) {
                                            Surface(
                                                color = Color.White,
                                                shape = RoundedCornerShape(12.dp),
                                                shadowElevation = 2.dp
                                            ) {
                                                Image(
                                                    bitmap = qrBitmap,
                                                    contentDescription = "Scannable UPI QR Code for ${FormatUtils.formatInr(netPayable)}",
                                                    modifier = Modifier
                                                        .size(196.dp)
                                                        .padding(10.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.clickable {
                                                clipboard.setText(AnnotatedString(merchantVpa))
                                                Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = merchantVpa,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy UPI ID",
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = upiTxnRef,
                                            onValueChange = { upiTxnRef = it },
                                            label = { Text("UPI UTR / Transaction Ref (after scanning)") },
                                            placeholder = { Text("e.g. 419283746512") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                UpiSubMethod.VPA -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = customerVpa,
                                            onValueChange = { customerVpa = it },
                                            label = { Text("Your UPI Virtual Payment Address (VPA)") },
                                            placeholder = { Text("name@okicici or 9876543210@ybl") },
                                            singleLine = true,
                                            isError = customerVpa.isNotBlank() && !UpiUtils.isValidVpa(customerVpa),
                                            supportingText = {
                                                if (customerVpa.isNotBlank() && !UpiUtils.isValidVpa(customerVpa)) {
                                                    Text("Enter a valid VPA like username@bankhandle")
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("upi_vpa_input")
                                        )
                                        OutlinedTextField(
                                            value = upiTxnRef,
                                            onValueChange = { upiTxnRef = it },
                                            label = { Text("UPI Reference / UTR (Optional, or add after approval)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                UpiSubMethod.APP -> {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                            .padding(14.dp)
                                    ) {
                                        Text(
                                            text = "Tap below to open your installed UPI app with ${FormatUtils.formatInr(netPayable)} pre-filled for $merchantName.",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                if (!validateContact()) return@OutlinedButton
                                                val intent = Intent(Intent.ACTION_VIEW, upiPaymentUri)
                                                val resolved = intent.resolveActivity(context.packageManager)
                                                if (resolved != null) {
                                                    try {
                                                        upiIntentLauncher.launch(
                                                            Intent.createChooser(intent, "Pay ${FormatUtils.formatInr(netPayable)} with UPI")
                                                        )
                                                    } catch (_: Exception) {
                                                        validationError = "Unable to open a UPI app on this device. Switch to UPI QR Code or UPI ID (VPA) above."
                                                    }
                                                } else {
                                                    validationError = "No UPI app installed on this device. Switch to UPI QR Code or UPI ID (VPA) above."
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Launch UPI App (${FormatUtils.formatInr(netPayable)})")
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = SageContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (fulfillment == FulfillmentOption.DELIVERY) {
                                            "Cash on Delivery (COD)"
                                        } else {
                                            "Pay Cash at Studio Counter"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SageEmerald
                                    )
                                    Text(
                                        text = if (fulfillment == FulfillmentOption.DELIVERY) {
                                            "Pay ${FormatUtils.formatInr(netPayable)} in cash when your framed artwork arrives. Our staff will log your cash receipt upon delivery."
                                        } else {
                                            "Pay ${FormatUtils.formatInr(netPayable)} in cash when you collect your frame during your studio pickup slot."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF154E33)
                                    )
                                }
                            }
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    HorizontalDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SummaryRow("Items Subtotal", FormatUtils.formatInr(subtotal))
                        if (couponDiscount > 0.0) {
                            SummaryRow("Coupon (${appliedCoupon?.code})", "-${FormatUtils.formatInr(couponDiscount)}", SageEmerald)
                        }
                        if (walletUsed > 0.0) {
                            SummaryRow("Wallet Credit Applied", "-${FormatUtils.formatInr(walletUsed)}", GalleryBlue)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Net Payable",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = FormatUtils.formatInr(netPayable),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!validateContact()) return@Button
                            if (netPayable > 0.0 && paymentCategory == PaymentCategory.UPI && upiSubMethod == UpiSubMethod.VPA) {
                                if (!UpiUtils.isValidVpa(customerVpa)) {
                                    validationError = "Enter a valid UPI ID (e.g., name@okaxis)."
                                    return@Button
                                }
                            }
                            val resolvedAddress = if (fulfillment == FulfillmentOption.DELIVERY) {
                                deliveryAddress
                            } else {
                                "Frame Your Memory Flagship Studio · 18 Gallery Arcade"
                            }
                            val slot = if (fulfillment == FulfillmentOption.PICKUP) selectedPickupSlot else null
                            val methodWire = when {
                                netPayable <= 0.0 -> "wallet"
                                paymentCategory == PaymentCategory.CASH && fulfillment == FulfillmentOption.DELIVERY -> "cash_delivery"
                                paymentCategory == PaymentCategory.CASH -> "cash_pickup"
                                else -> upiSubMethod.wireValue
                            }
                            val payStatus = when {
                                netPayable <= 0.0 -> "paid"
                                paymentCategory == PaymentCategory.UPI -> "verification_pending"
                                else -> "pending"
                            }
                            val isPaid = netPayable <= 0.0
                            onPlaceOrder(
                                customerName,
                                phone,
                                fulfillment.wireValue,
                                resolvedAddress,
                                slot,
                                methodWire,
                                payStatus,
                                customerVpa.takeIf { netPayable > 0.0 && paymentCategory == PaymentCategory.UPI && it.isNotBlank() },
                                upiTxnRef.takeIf { netPayable > 0.0 && paymentCategory == PaymentCategory.UPI && it.isNotBlank() },
                                appliedCoupon?.takeIf { couponDiscount > 0.0 }?.code,
                                couponDiscount,
                                walletUsed,
                                isPaid
                            )
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            val ctaLabel = when {
                                netPayable <= 0.0 -> "Place Order via Wallet · ₹0"
                                paymentCategory == PaymentCategory.UPI -> "Confirm UPI Order · ${FormatUtils.formatInr(netPayable)}"
                                fulfillment == FulfillmentOption.DELIVERY -> "Place COD Order · ${FormatUtils.formatInr(netPayable)}"
                                else -> "Reserve for Cash Pickup · ${FormatUtils.formatInr(netPayable)}"
                            }
                            Text(
                                text = ctaLabel,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}
