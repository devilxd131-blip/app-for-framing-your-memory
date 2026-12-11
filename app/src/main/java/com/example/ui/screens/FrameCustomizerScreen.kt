package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FrameProduct
import com.example.model.FrameStudioOptions
import com.example.model.StudioPricingConfig
import com.example.ui.components.Interactive3DFramePreview
import com.example.ui.theme.GalleryBlue
import com.example.ui.theme.GalleryObsidian
import com.example.util.FormatUtils

@Composable
fun FrameCustomizerScreen(
    product: FrameProduct,
    pricingConfig: StudioPricingConfig,
    onClose: () -> Unit,
    onAddToCart: (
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
    BackHandler { onClose() }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GalleryObsidian)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.customizer_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFAEC0C7)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_customizer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close frame studio",
                        tint = Color.White
                    )
                }
            }

            FrameCustomizerWorkspace(
                product = product,
                pricingConfig = pricingConfig,
                allowOptionalPhoto = false,
                ctaButtonLabel = stringResource(R.string.add_to_cart),
                onConfirmConfiguration = { size, material, colorHex, matStyle, thickness, design, board, lamType, lamPrice, unitPrice, uri ->
                    onAddToCart(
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
}

@Composable
fun FrameCustomizerWorkspace(
    product: FrameProduct,
    pricingConfig: StudioPricingConfig,
    allowOptionalPhoto: Boolean,
    ctaButtonLabel: String,
    onConfirmConfiguration: (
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
    modifier: Modifier = Modifier
) {
    val initialDim = remember(product) {
        FrameStudioOptions.dimensions.firstOrNull { it.label == product.size }
            ?: FrameStudioOptions.dimensions[1]
    }
    val initialMat = remember(product) {
        FrameStudioOptions.materials.firstOrNull {
            it.name.equals(product.material, ignoreCase = true)
        } ?: FrameStudioOptions.materials[0].copy(
            name = product.material.ifBlank { "Solid Walnut" },
            colorHex = product.colorHex
        )
    }

    var is3DView by remember { mutableStateOf(true) }
    var selectedDimension by remember(product.id) { mutableStateOf(initialDim) }
    var selectedThickness by remember(product.id) { mutableStateOf(FrameStudioOptions.frameThicknesses[2]) } // 1 in
    var selectedDesign by remember(product.id) { mutableStateOf(FrameStudioOptions.frameDesigns[0]) }
    var selectedMaterial by remember(product.id) { mutableStateOf(initialMat) }
    var selectedBoard by remember(product.id) { mutableStateOf(FrameStudioOptions.backingBoards[0]) } // MDF Board
    var selectedLamination by remember(product.id) { mutableStateOf(FrameStudioOptions.laminations[1]) } // Matte
    var selectedMatStyle by remember(product.id) { mutableStateOf(FrameStudioOptions.matStyles[0]) }
    var pickedPhotoUri by remember(product.id) { mutableStateOf<Uri?>(null) }
    var isAdding by remember(product.id) { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    val laminationPrice = pricingConfig.laminationPriceFor(selectedLamination.name)
    val boardPrice = pricingConfig.boardPriceFor(selectedBoard.name)
    val baseDimAddon = initialDim.priceAddon
    val baseMatAddon = initialMat.priceAddon
    val computedPrice = (
        product.price +
            (selectedDimension.priceAddon - baseDimAddon) +
            (selectedMaterial.priceAddon - baseMatAddon) +
            selectedThickness.priceAddon +
            selectedDesign.priceAddon +
            boardPrice +
            laminationPrice
        ).coerceAtLeast(399.0)

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 3D vs 2D View Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = GalleryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (is3DView) "3D Interactive View" else "2D Flat Blueprint",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                SingleChoiceSegmentedButtonRow {
                    listOf(true to "3D View", false to "2D Flat").forEachIndexed { idx, (mode3D, label) ->
                        SegmentedButton(
                            selected = is3DView == mode3D,
                            onClick = { is3DView = mode3D },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Live 3D / 2D Frame Preview
            Interactive3DFramePreview(
                frameColorHex = selectedMaterial.colorHex,
                matColorHex = selectedMatStyle.matColorHex,
                matPaddingDp = selectedMatStyle.paddingDp,
                aspectWidth = selectedDimension.widthRatio,
                aspectHeight = selectedDimension.heightRatio,
                photoUri = pickedPhotoUri?.toString(),
                materialName = selectedMaterial.name,
                sizeLabel = selectedDimension.label,
                is3DView = is3DView,
                frameBorderDp = selectedThickness.borderDp,
                thicknessLabel = selectedThickness.label,
                frameDesign = selectedDesign.name,
                boardType = selectedBoard.name,
                laminationType = selectedLamination.name,
                modifier = Modifier.height(315.dp)
            )

            Text(
                text = if (is3DView) {
                    stringResource(R.string.customizer_drag_hint)
                } else {
                    "Flat elevation view · Switch to 3D View to tilt and inspect bevels"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Photo Upload Button
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pick_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pickedPhotoUri == null) {
                        if (allowOptionalPhoto) "Attach Photo (Optional for Worker)" else stringResource(R.string.choose_photo)
                    } else {
                        stringResource(R.string.change_photo)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // 1. Photo Dimensions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Print Size / Dimensions",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameStudioOptions.dimensions.forEach { dim ->
                        FilterChip(
                            selected = dim.label == selectedDimension.label,
                            onClick = { selectedDimension = dim },
                            label = { Text(dim.label) }
                        )
                    }
                }
            }

            // 2. Frame Border Thickness (0.5 in, 0.75 in, 1 in, 1.5 in, 2 in)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. Frame Border Size (0.5\" – 2\")",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameStudioOptions.frameThicknesses.forEach { thick ->
                        val addonText = if (thick.priceAddon > 0) " (+${FormatUtils.formatInr(thick.priceAddon)})" else ""
                        FilterChip(
                            selected = thick.label == selectedThickness.label,
                            onClick = { selectedThickness = thick },
                            label = { Text("${thick.label}$addonText") }
                        )
                    }
                }
            }

            // 3. Frame Prints & Designs
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "3. Frame Print & Design",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameStudioOptions.frameDesigns.forEach { design ->
                        val isSelected = design.name == selectedDesign.name
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GalleryBlue else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { selectedDesign = design }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = design.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = if (design.priceAddon > 0) "+${FormatUtils.formatInr(design.priceAddon)}" else "Included",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Frame Material & Finish
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "4. Frame Material & Color",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrameStudioOptions.materials.forEach { mat ->
                        val isSelected = mat.name == selectedMaterial.name
                        val swatchColor = FormatUtils.parseColorHex(mat.colorHex)
                        Surface(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GalleryBlue else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { selectedMaterial = mat }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = mat.name,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = mat.finishTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Backing Board Type (MDF Board vs Particle Board)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "5. Backing Board Type",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrameStudioOptions.backingBoards.forEach { board ->
                        val isSelected = board.name == selectedBoard.name
                        val bPrice = pricingConfig.boardPriceFor(board.name)
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GalleryBlue else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { selectedBoard = board }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = board.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "+${FormatUtils.formatInr(bPrice)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GalleryBlue
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = board.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 6. Lamination Type (Resin / Matte / Glossy / Sparkle with live pricing)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "6. Lamination Finish",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrameStudioOptions.laminations.forEach { lam ->
                        val isSelected = lam.name == selectedLamination.name
                        val lamCost = pricingConfig.laminationPriceFor(lam.name)
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GalleryBlue else MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clickable { selectedLamination = lam }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = lam.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "+${FormatUtils.formatInr(lamCost)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GalleryBlue
                                )
                                Text(
                                    text = lam.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 7. Museum Mat Board
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "7. Museum Mat Board",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameStudioOptions.matStyles.forEach { matStyle ->
                        FilterChip(
                            selected = matStyle.name == selectedMatStyle.name,
                            onClick = { selectedMatStyle = matStyle },
                            label = { Text(matStyle.name) }
                        )
                    }
                }
            }
        }

        // Bottom sticky summary + CTA
        Surface(
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Custom Frame Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatInr(computedPrice),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                val canSubmit = (allowOptionalPhoto || pickedPhotoUri != null) && !isAdding
                Button(
                    onClick = {
                        isAdding = true
                        onConfirmConfiguration(
                            selectedDimension.label,
                            selectedMaterial.name,
                            selectedMaterial.colorHex,
                            selectedMatStyle.name,
                            selectedThickness.label,
                            selectedDesign.name,
                            selectedBoard.name,
                            selectedLamination.name,
                            laminationPrice,
                            computedPrice,
                            pickedPhotoUri
                        )
                        isAdding = false
                    },
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("add_to_cart_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (!allowOptionalPhoto && pickedPhotoUri == null) "Select Photo First" else ctaButtonLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
