package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FrameOrder
import com.example.model.FrameStudioOptions
import com.example.ui.components.ClearLoadingScreen
import com.example.ui.components.FramedBase64Thumbnail
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GalleryBlue
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageEmerald
import com.example.ui.viewmodel.UiState
import com.example.util.FormatUtils

@Composable
fun OrdersScreen(
    ordersState: UiState<List<FrameOrder>>,
    onSubmitUpiReference: (orderId: String, vpa: String?, txnRef: String) -> Unit,
    onRequestReturn: (orderId: String, reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var utrDialogOrder by remember { mutableStateOf<FrameOrder?>(null) }
    var returnDialogOrder by remember { mutableStateOf<FrameOrder?>(null) }

    when (ordersState) {
        is UiState.Loading -> {
            ClearLoadingScreen(
                statusMessage = "Loading Your Orders...",
                subtitle = "Checking live workshop progress & wallet refunds",
                modifier = modifier
            )
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ordersState.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val orders = ordersState.data
            if (orders.isEmpty()) {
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
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Orders Yet",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_orders_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = modifier.fillMaxSize()
                ) {
                    items(orders, key = { it.id }) { order ->
                        CustomerOrderCard(
                            order = order,
                            onAddUpiRef = { utrDialogOrder = order },
                            onRequestReturn = { returnDialogOrder = order }
                        )
                    }
                }
            }
        }
    }

    utrDialogOrder?.let { target ->
        var vpaInput by remember(target) { mutableStateOf(target.upiVpa ?: "") }
        var refInput by remember(target) { mutableStateOf(target.upiTxnRef ?: "") }
        AlertDialog(
            onDismissRequest = { utrDialogOrder = null },
            title = { Text("Submit UPI Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your 12-digit UTR or transaction reference for Order #${target.id.take(6).uppercase()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = vpaInput,
                        onValueChange = { vpaInput = it },
                        label = { Text("Your UPI ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it },
                        label = { Text("UTR / Transaction Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitUpiReference(
                            target.id,
                            vpaInput.takeIf { it.isNotBlank() },
                            refInput
                        )
                        utrDialogOrder = null
                    },
                    enabled = refInput.trim().length >= 4
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { utrDialogOrder = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    returnDialogOrder?.let { target ->
        var reasonInput by remember(target) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { returnDialogOrder = null },
            title = { Text("Request Return & Wallet Refund") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Once verified by our studio staff, ${FormatUtils.formatInr(target.total + target.walletUsed)} will be credited directly to your Frame Your Memory Wallet.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Reason for return") },
                        placeholder = { Text("e.g. Wrong border size or transit damage") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestReturn(target.id, reasonInput)
                        returnDialogOrder = null
                    },
                    enabled = reasonInput.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue)
                ) {
                    Text("Submit Return")
                }
            },
            dismissButton = {
                TextButton(onClick = { returnDialogOrder = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomerOrderCard(
    order: FrameOrder,
    onAddUpiRef: () -> Unit,
    onRequestReturn: () -> Unit
) {
    val activeStep = FrameStudioOptions.orderSteps.indexOf(order.status).coerceAtLeast(0)
    val isReturnFlow = order.status == "Return Requested" || order.status == "Returned"
    val (payLabel, payBg, payFg) = when {
        order.refundedToWallet || order.status == "Returned" -> Triple("Refunded to Wallet", SageContainer, SageEmerald)
        order.status == "Return Requested" -> Triple("Return Requested", CrimsonContainer, CrimsonError)
        order.paid -> Triple("Paid", SageContainer, SageEmerald)
        order.paymentStatus == "verification_pending" -> Triple(
            "UPI Verification Pending",
            AmberContainer,
            AmberWarning
        )
        else -> Triple(
            if (order.fulfillmentType == "pickup") "Cash Due at Pickup" else "Cash Due on Delivery",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Order #${order.id.take(6).uppercase()}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = FormatUtils.formatTimestamp(order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = payBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = payLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = payFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (isReturnFlow) {
                Surface(
                    color = if (order.refundedToWallet) SageContainer else AmberContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (order.refundedToWallet) {
                                "Returned & Credited to Wallet (${FormatUtils.formatInr(order.total + order.walletUsed)})"
                            } else {
                                "Return Requested · Under Studio Review"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (order.refundedToWallet) SageEmerald else AmberWarning
                        )
                        if (!order.returnReason.isNullOrBlank()) {
                            Text(
                                text = "Reason: ${order.returnReason}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                // Live 4-step tracking progress bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FrameStudioOptions.orderSteps.forEachIndexed { idx, stepLabel ->
                        val reached = idx <= activeStep
                        val displayLabel = if (order.fulfillmentType == "pickup" && stepLabel == "Shipped") {
                            "Ready"
                        } else if (order.fulfillmentType == "pickup" && stepLabel == "Delivered") {
                            "Picked Up"
                        } else {
                            stepLabel
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) GalleryBlue else MaterialTheme.colorScheme.outline)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (idx == activeStep) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            order.items.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FramedBase64Thumbnail(
                        base64 = item.photoPreviewBase64,
                        frameColorHex = item.colorHex,
                        modifier = Modifier.size(52.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.qty}× ${item.name}",
                            style = MaterialTheme.typography.titleMedium
                        )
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
                    Text(
                        text = FormatUtils.formatInr(item.unitPrice * item.qty),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${FormatUtils.paymentMethodLabel(order.paymentMethod)} · ${
                            if (order.fulfillmentType == "pickup") "Store Pickup" else "Delivery"
                        }",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = order.address + (order.pickupSlot?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!order.couponCode.isNullOrBlank() && order.couponDiscount > 0.0) {
                        Text(
                            text = "Coupon ${order.couponCode}: -${FormatUtils.formatInr(order.couponDiscount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageEmerald
                        )
                    }
                    if (order.walletUsed > 0.0) {
                        Text(
                            text = "Wallet Used: -${FormatUtils.formatInr(order.walletUsed)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GalleryBlue
                        )
                    }
                    if (!order.upiTxnRef.isNullOrBlank()) {
                        Text(
                            text = "UTR: ${order.upiTxnRef}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GalleryBlue
                        )
                    }
                    if (!order.cashCollectedNote.isNullOrBlank()) {
                        Text(
                            text = "Receipt: ${order.cashCollectedNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageEmerald
                        )
                    }
                }
                Text(
                    text = FormatUtils.formatInr(order.total),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (order.paymentMethod.startsWith("upi_") && !order.paid && order.status != "Delivered" && !isReturnFlow) {
                OutlinedButton(
                    onClick = onAddUpiRef,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (order.upiTxnRef.isNullOrBlank()) "Add UPI UTR Reference" else "Update UPI UTR Reference")
                }
            }

            if (order.status == "Delivered" && !order.refundedToWallet) {
                OutlinedButton(
                    onClick = onRequestReturn,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AssignmentReturn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return Order (Refund to Wallet)")
                }
            }
        }
    }
}
