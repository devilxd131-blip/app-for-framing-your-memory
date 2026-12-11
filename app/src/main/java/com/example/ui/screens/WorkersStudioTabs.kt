package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FrameCoupon
import com.example.model.FrameProduct
import com.example.model.FrameStudioOptions
import com.example.model.StudioPricingConfig
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GalleryBlue
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageEmerald
import com.example.ui.viewmodel.UiState
import com.example.util.FormatUtils

@Composable
fun StaffWorkerCustomizeTab(
    productsState: UiState<List<FrameProduct>>,
    pricingConfig: StudioPricingConfig,
    onAddWorkerCustomOrderToCart: (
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
    ) -> Unit
) {
    val catalog = when (productsState) {
        is UiState.Success -> productsState.data
        else -> FrameStudioOptions.starterCatalog
    }
    var selectedBase by remember(catalog) {
        mutableStateOf(catalog.firstOrNull() ?: FrameStudioOptions.starterCatalog.first())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = GalleryBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Worker Counter Customizer (0.5\"–2\" · Prints · Boards · 3D)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    catalog.forEach { prod ->
                        FilterChip(
                            selected = prod.id == selectedBase.id,
                            onClick = { selectedBase = prod },
                            label = { Text(prod.name) }
                        )
                    }
                }
            }
        }

        FrameCustomizerWorkspace(
            product = selectedBase,
            pricingConfig = pricingConfig,
            allowOptionalPhoto = true,
            ctaButtonLabel = "Add Worker Build to Cart",
            onConfirmConfiguration = { size, material, colorHex, matStyle, thickness, design, board, lamType, lamPrice, unitPrice, uri ->
                onAddWorkerCustomOrderToCart(
                    selectedBase,
                    size,
                    material,
                    colorHex,
                    matStyle,
                    thickness,
                    design,
                    board,
                    lamType,
                    lamPrice,
                    unitPrice,
                    uri
                )
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StaffPricingTab(
    pricingConfig: StudioPricingConfig,
    onUpdatePricing: (StudioPricingConfig) -> Unit
) {
    var resinText by remember(pricingConfig) { mutableStateOf(pricingConfig.resinPrice.toInt().toString()) }
    var matteText by remember(pricingConfig) { mutableStateOf(pricingConfig.mattePrice.toInt().toString()) }
    var glossyText by remember(pricingConfig) { mutableStateOf(pricingConfig.glossyPrice.toInt().toString()) }
    var sparkleText by remember(pricingConfig) { mutableStateOf(pricingConfig.sparklePrice.toInt().toString()) }
    var mdfText by remember(pricingConfig) { mutableStateOf(pricingConfig.mdfBoardPrice.toInt().toString()) }
    var particleText by remember(pricingConfig) { mutableStateOf(pricingConfig.particleBoardPrice.toInt().toString()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("staff_pricing_tab")
    ) {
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
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = GalleryBlue)
                        Text(
                            text = "Lamination Prices (Live Update)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = "Adjust Resin, Matte, Glossy, and Sparkle lamination add-on prices anytime. Customers and worker builds update immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = resinText,
                            onValueChange = { resinText = it },
                            label = { Text("Resin Lamination (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = matteText,
                            onValueChange = { matteText = it },
                            label = { Text("Matte Lamination (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = glossyText,
                            onValueChange = { glossyText = it },
                            label = { Text("Glossy Lamination (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sparkleText,
                            onValueChange = { sparkleText = it },
                            label = { Text("Sparkle Lamination (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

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
                        text = "Backing Board Prices",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = mdfText,
                            onValueChange = { mdfText = it },
                            label = { Text("MDF Board (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = particleText,
                            onValueChange = { particleText = it },
                            label = { Text("Particle Board (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            val updated = StudioPricingConfig(
                                resinPrice = (resinText.toDoubleOrNull() ?: pricingConfig.resinPrice).coerceIn(0.0, 50000.0),
                                mattePrice = (matteText.toDoubleOrNull() ?: pricingConfig.mattePrice).coerceIn(0.0, 50000.0),
                                glossyPrice = (glossyText.toDoubleOrNull() ?: pricingConfig.glossyPrice).coerceIn(0.0, 50000.0),
                                sparklePrice = (sparkleText.toDoubleOrNull() ?: pricingConfig.sparklePrice).coerceIn(0.0, 50000.0),
                                mdfBoardPrice = (mdfText.toDoubleOrNull() ?: pricingConfig.mdfBoardPrice).coerceIn(0.0, 50000.0),
                                particleBoardPrice = (particleText.toDoubleOrNull() ?: pricingConfig.particleBoardPrice).coerceIn(0.0, 50000.0)
                            )
                            onUpdatePricing(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_pricing_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Lamination & Board Prices")
                    }
                }
            }
        }
    }
}

@Composable
fun StaffCouponsTab(
    coupons: List<FrameCoupon>,
    onSaveCoupon: (FrameCoupon, onSuccess: () -> Unit) -> Unit,
    onToggleCouponActive: (code: String, active: Boolean) -> Unit,
    onDeleteCoupon: (code: String) -> Unit,
    onSeedStarters: () -> Unit
) {
    var showCreateForm by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var discountType by remember { mutableStateOf("flat") }
    var discountValue by remember { mutableStateOf("") }
    var applicableSize by remember { mutableStateOf("All") }
    var minOrder by remember { mutableStateOf("500") }
    var description by remember { mutableStateOf("") }
    var couponFormError by remember { mutableStateOf<String?>(null) }

    val sizeOptions = listOf("All") + FrameStudioOptions.dimensions.map { it.label }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("staff_coupons_tab")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showCreateForm = !showCreateForm },
                        colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showCreateForm) "Cancel" else "New Size Coupon")
                    }
                    OutlinedButton(onClick = onSeedStarters) {
                        Text("Reset Initial Coupons")
                    }
                }

                AnimatedVisibility(visible = showCreateForm) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Create Coupon", style = MaterialTheme.typography.titleMedium)

                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it.uppercase() },
                                label = { Text("Coupon Code (e.g. FESTIVE15)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                listOf("flat" to "Flat ₹ Off", "percent" to "Percent % Off").forEachIndexed { idx, (wire, lbl) ->
                                    SegmentedButton(
                                        selected = discountType == wire,
                                        onClick = { discountType = wire },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                                    ) {
                                        Text(lbl)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = discountValue,
                                    onValueChange = { discountValue = it },
                                    label = { Text(if (discountType == "percent") "Percent (%)" else "Amount (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = minOrder,
                                    onValueChange = { minOrder = it },
                                    label = { Text("Min Order (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("Target Frame Size", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sizeOptions.forEach { sz ->
                                    FilterChip(
                                        selected = applicableSize == sz,
                                        onClick = { applicableSize = sz },
                                        label = { Text(sz) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!couponFormError.isNullOrBlank()) {
                                Text(
                                    text = couponFormError!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrimsonError
                                )
                            }

                            Button(
                                onClick = {
                                    val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
                                    val valNum = discountValue.toDoubleOrNull() ?: 0.0
                                    val minNum = minOrder.toDoubleOrNull() ?: 0.0
                                    when {
                                        cleanCode.length !in 2..24 -> couponFormError = "Code must be 2–24 letters or numbers."
                                        valNum <= 0.0 -> couponFormError = "Discount value must be greater than 0."
                                        discountType == "percent" && valNum > 100.0 -> couponFormError = "Percent discount cannot exceed 100%."
                                        else -> {
                                            couponFormError = null
                                            onSaveCoupon(
                                                FrameCoupon(
                                                    id = cleanCode,
                                                    code = cleanCode,
                                                    description = description.ifBlank {
                                                        if (applicableSize == "All") "Discount on all frame sizes"
                                                        else "Discount on $applicableSize frames"
                                                    },
                                                    discountType = discountType,
                                                    discountValue = valNum,
                                                    applicableSize = applicableSize,
                                                    minOrder = minNum.coerceAtLeast(0.0),
                                                    active = true
                                                )
                                            ) {
                                                code = ""
                                                discountValue = ""
                                                description = ""
                                                showCreateForm = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Coupon")
                            }
                        }
                    }
                }
            }
        }

        items(coupons, key = { it.code }) { coupon ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = GalleryBlue)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = coupon.code,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Surface(color = SageContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = coupon.applicableSize,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        val valueStr = if (coupon.discountType == "percent") {
                            "${coupon.discountValue.toInt()}% off"
                        } else {
                            "${FormatUtils.formatInr(coupon.discountValue)} off"
                        }
                        Text(
                            text = "$valueStr · Min ${FormatUtils.formatInr(coupon.minOrder)} · ${coupon.description}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = coupon.active,
                        onCheckedChange = { onToggleCouponActive(coupon.code, it) }
                    )
                    IconButton(
                        onClick = { onDeleteCoupon(coupon.code) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete coupon",
                            tint = CrimsonError
                        )
                    }
                }
            }
        }
    }
}
