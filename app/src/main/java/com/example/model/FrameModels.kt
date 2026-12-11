package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FrameProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val size: String = "8×10 in",
    val material: String = "Solid Walnut",
    val colorHex: String = "#6B4A32",
    val price: Double = 0.0,
    val stock: Long = 0L,
    val description: String = "",
    val styleTag: String = "Classic",
    val imageUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "name" to name.trim().take(80),
            "size" to size.trim().take(30),
            "material" to material.trim().take(40),
            "colorHex" to normalizeHex(colorHex),
            "price" to price,
            "stock" to stock.coerceAtLeast(0L),
            "description" to description.trim().take(300),
            "styleTag" to styleTag.trim().ifBlank { "Classic" }.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!imageUrl.isNullOrBlank()) {
            map["imageUrl"] = imageUrl.trim().take(500)
        }
        return map
    }

    companion object {
        fun normalizeHex(raw: String): String {
            val cleaned = raw.trim().let { if (it.startsWith("#")) it else "#$it" }
            return if (Regex("^#[0-9a-fA-F]{6}$").matches(cleaned)) cleaned else "#6B4A32"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StudioPricingConfig(
    @DocumentId val id: String = "pricing",
    val resinPrice: Double = 300.0,
    val mattePrice: Double = 120.0,
    val glossyPrice: Double = 150.0,
    val sparklePrice: Double = 250.0,
    val mdfBoardPrice: Double = 80.0,
    val particleBoardPrice: Double = 40.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun laminationPriceFor(type: String): Double = when {
        type.contains("Resin", ignoreCase = true) -> resinPrice
        type.contains("Matte", ignoreCase = true) || type.contains("Mat ", ignoreCase = true) -> mattePrice
        type.contains("Glossy", ignoreCase = true) -> glossyPrice
        type.contains("Sparkle", ignoreCase = true) -> sparklePrice
        else -> mattePrice
    }

    fun boardPriceFor(boardType: String): Double = when {
        boardType.contains("Particle", ignoreCase = true) -> particleBoardPrice
        else -> mdfBoardPrice
    }

    fun toWriteMap(): Map<String, Any> = mapOf(
        "resinPrice" to resinPrice.coerceAtLeast(0.0),
        "mattePrice" to mattePrice.coerceAtLeast(0.0),
        "glossyPrice" to glossyPrice.coerceAtLeast(0.0),
        "sparklePrice" to sparklePrice.coerceAtLeast(0.0),
        "mdfBoardPrice" to mdfBoardPrice.coerceAtLeast(0.0),
        "particleBoardPrice" to particleBoardPrice.coerceAtLeast(0.0),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FrameCoupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountType: String = "flat", // "flat" | "percent"
    val discountValue: Double = 0.0,
    val applicableSize: String = "All", // "All" or e.g. "5×7 in", "8×10 in", "11×14 in", "16×20 in"
    val minOrder: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computeDiscount(cartItems: List<CartItem>, subtotal: Double): Double {
        if (!active || subtotal < minOrder || subtotal <= 0.0) return 0.0
        val sizeEligibleSubtotal = if (applicableSize == "All") {
            subtotal
        } else {
            cartItems.filter { it.selectedSize.equals(applicableSize, ignoreCase = true) }
                .sumOf { it.lineTotal }
        }
        if (sizeEligibleSubtotal <= 0.0) return 0.0
        val rawDiscount = if (discountType == "percent") {
            sizeEligibleSubtotal * (discountValue / 100.0)
        } else {
            discountValue
        }
        return rawDiscount.coerceIn(0.0, subtotal)
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().uppercase().take(24),
        "description" to description.trim().take(140),
        "discountType" to if (discountType == "percent") "percent" else "flat",
        "discountValue" to discountValue.coerceAtLeast(1.0),
        "applicableSize" to applicableSize.trim().ifBlank { "All" }.take(30),
        "minOrder" to minOrder.coerceAtLeast(0.0),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balance: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "refund", // "refund" | "credit" | "debit"
    val amount: Double = 0.0,
    val orderId: String? = null,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val size: String = "8×10 in",
    val material: String = "Solid Walnut",
    val colorHex: String = "#6B4A32",
    val matStyle: String = "Gallery Cream",
    val frameThickness: String = "1 in",
    val frameDesign: String = "Classic Grain",
    val boardType: String = "MDF Board",
    val laminationType: String = "Matte Lamination",
    val laminationPrice: Double = 120.0,
    val qty: Long = 1L,
    val unitPrice: Double = 0.0,
    val photoPreviewBase64: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "size" to size,
        "material" to material,
        "colorHex" to FrameProduct.normalizeHex(colorHex),
        "matStyle" to matStyle,
        "frameThickness" to frameThickness,
        "frameDesign" to frameDesign,
        "boardType" to boardType,
        "laminationType" to laminationType,
        "laminationPrice" to laminationPrice,
        "qty" to qty.coerceAtLeast(1L),
        "unitPrice" to unitPrice,
        "photoPreviewBase64" to photoPreviewBase64
    )
}

@Keep
@IgnoreExtraProperties
data class FrameOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerEmail: String = "",
    val customerName: String = "",
    val phone: String = "",
    val fulfillmentType: String = "delivery",
    val address: String = "",
    val pickupSlot: String? = null,
    val paymentMethod: String = "upi_qr",
    val paymentStatus: String = "pending",
    val upiVpa: String? = null,
    val upiTxnRef: String? = null,
    val cashCollectedNote: String? = null,
    val couponCode: String? = null,
    val returnReason: String? = null,
    val paid: Boolean = false,
    val stockDeducted: Boolean = false,
    val refundedToWallet: Boolean = false,
    val status: String = "Placed",
    val subtotal: Double = 0.0,
    val couponDiscount: Double = 0.0,
    val walletUsed: Double = 0.0,
    val total: Double = 0.0,
    val items: List<OrderItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "customerEmail" to customerEmail.take(120),
            "customerName" to customerName.ifBlank { "Customer" }.take(80),
            "phone" to phone.trim().take(25),
            "fulfillmentType" to fulfillmentType,
            "address" to address.trim().take(300),
            "paymentMethod" to paymentMethod,
            "paymentStatus" to paymentStatus,
            "paid" to paid,
            "stockDeducted" to false,
            "refundedToWallet" to false,
            "status" to "Placed",
            "subtotal" to subtotal.coerceAtLeast(1.0),
            "couponDiscount" to couponDiscount.coerceAtLeast(0.0),
            "walletUsed" to walletUsed.coerceAtLeast(0.0),
            "total" to total.coerceAtLeast(0.0),
            "items" to items.map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!pickupSlot.isNullOrBlank()) map["pickupSlot"] = pickupSlot.trim().take(80)
        if (!upiVpa.isNullOrBlank()) map["upiVpa"] = upiVpa.trim().take(100)
        if (!upiTxnRef.isNullOrBlank()) map["upiTxnRef"] = upiTxnRef.trim().take(80)
        if (!cashCollectedNote.isNullOrBlank()) map["cashCollectedNote"] = cashCollectedNote.trim().take(160)
        if (!couponCode.isNullOrBlank()) map["couponCode"] = couponCode.trim().uppercase().take(24)
        if (!returnReason.isNullOrBlank()) map["returnReason"] = returnReason.trim().take(200)
        return map
    }
}

data class CartItem(
    val cartLineId: String,
    val product: FrameProduct,
    val selectedSize: String,
    val selectedMaterial: String,
    val selectedColorHex: String,
    val matStyle: String,
    val frameThickness: String,
    val frameDesign: String,
    val boardType: String,
    val laminationType: String,
    val laminationPrice: Double,
    val unitPrice: Double,
    val qty: Int,
    val localPhotoUri: String,
    val photoPreviewBase64: String
) {
    val lineTotal: Double get() = unitPrice * qty
}

data class FrameDimensionOption(
    val label: String,
    val widthRatio: Float,
    val heightRatio: Float,
    val priceAddon: Double
)

data class FrameThicknessOption(
    val label: String,
    val inches: Float,
    val borderDp: Int,
    val priceAddon: Double
)

data class FrameDesignOption(
    val name: String,
    val subtitle: String,
    val priceAddon: Double
)

data class FrameMaterialOption(
    val name: String,
    val colorHex: String,
    val priceAddon: Double,
    val finishTag: String
)

data class BackingBoardOption(
    val name: String,
    val subtitle: String
)

data class LaminationOption(
    val name: String,
    val shortLabel: String,
    val subtitle: String
)

data class MatStyleOption(
    val name: String,
    val matColorHex: String,
    val paddingDp: Int
)

object FrameStudioOptions {
    val dimensions = listOf(
        FrameDimensionOption("5×7 in", 5f, 7f, 0.0),
        FrameDimensionOption("8×10 in", 8f, 10f, 300.0),
        FrameDimensionOption("11×14 in", 11f, 14f, 650.0),
        FrameDimensionOption("16×20 in", 16f, 20f, 1100.0)
    )

    val frameThicknesses = listOf(
        FrameThicknessOption("0.5 in", 0.5f, 8, 0.0),
        FrameThicknessOption("0.75 in", 0.75f, 11, 75.0),
        FrameThicknessOption("1 in", 1.0f, 14, 150.0),
        FrameThicknessOption("1.5 in", 1.5f, 19, 250.0),
        FrameThicknessOption("2 in", 2.0f, 24, 380.0)
    )

    val frameDesigns = listOf(
        FrameDesignOption("Classic Grain", "Natural architectural woodgrain", 0.0),
        FrameDesignOption("Fluted Ribbed", "Vertical grooved gallery profile", 120.0),
        FrameDesignOption("Carved Ornate", "Heritage beveled corner filigree", 220.0),
        FrameDesignOption("Gold Foil Edge", "Metallic inner lip trim", 180.0),
        FrameDesignOption("Heritage Floral", "Artisanal floral print moulding", 200.0),
        FrameDesignOption("Minimalist Smooth", "Clean satin gallery finish", 50.0)
    )

    val materials = listOf(
        FrameMaterialOption("Solid Walnut", "#6B4A32", 0.0, "Warm Grain"),
        FrameMaterialOption("Brushed Brass", "#C99A3B", 350.0, "Metallic"),
        FrameMaterialOption("Matte Obsidian", "#1E2229", 150.0, "Aluminum"),
        FrameMaterialOption("Nordic Oak", "#C59E70", 100.0, "Natural Wood"),
        FrameMaterialOption("Gallery Ivory", "#EAE6DC", 50.0, "Satin Ash"),
        FrameMaterialOption("Heritage Rosewood", "#4A251D", 250.0, "Rich Stain")
    )

    val backingBoards = listOf(
        BackingBoardOption("MDF Board", "Dense, warp-resistant smooth studio backing"),
        BackingBoardOption("Particle Board", "Lightweight rigid honeycomb core backing")
    )

    val laminations = listOf(
        LaminationOption("Resin Lamination", "Resin", "Thick crystal-clear poured epoxy depth"),
        LaminationOption("Matte Lamination", "Matte", "Anti-glare velvety museum finish"),
        LaminationOption("Glossy Lamination", "Glossy", "Vibrant high-clarity glass-like shine"),
        LaminationOption("Sparkle Lamination", "Sparkle", "Fine crystalline shimmer for celebrations")
    )

    val matStyles = listOf(
        MatStyleOption("Gallery Cream", "#F5F2EA", 16),
        MatStyleOption("Crisp White", "#FFFFFF", 16),
        MatStyleOption("Charcoal Museum", "#252A30", 16),
        MatStyleOption("No Mat (Full Bleed)", "#FFFFFF", 0)
    )

    val orderSteps = listOf("Placed", "Packed", "Shipped", "Delivered")

    val pickupSlots = listOf(
        "Today · 4:00 PM – 7:00 PM",
        "Tomorrow · 10:30 AM – 1:30 PM",
        "Tomorrow · 4:00 PM – 7:00 PM",
        "Weekend · 11:00 AM – 5:00 PM"
    )

    val starterCoupons = listOf(
        FrameCoupon(
            id = "WELCOME10",
            code = "WELCOME10",
            description = "10% off on any custom frame size",
            discountType = "percent",
            discountValue = 10.0,
            applicableSize = "All",
            minOrder = 500.0,
            active = true
        ),
        FrameCoupon(
            id = "FRAME50",
            code = "FRAME50",
            description = "Flat ₹50 off on 5×7 in portrait frames",
            discountType = "flat",
            discountValue = 50.0,
            applicableSize = "5×7 in",
            minOrder = 400.0,
            active = true
        ),
        FrameCoupon(
            id = "SIZE810",
            code = "SIZE810",
            description = "Flat ₹120 off on 8×10 in gallery frames",
            discountType = "flat",
            discountValue = 120.0,
            applicableSize = "8×10 in",
            minOrder = 800.0,
            active = true
        ),
        FrameCoupon(
            id = "GALLERY200",
            code = "GALLERY200",
            description = "Flat ₹200 off on 11×14 in studio frames",
            discountType = "flat",
            discountValue = 200.0,
            applicableSize = "11×14 in",
            minOrder = 1200.0,
            active = true
        ),
        FrameCoupon(
            id = "JUMBO350",
            code = "JUMBO350",
            description = "Flat ₹350 off on 16×20 in statement frames",
            discountType = "flat",
            discountValue = 350.0,
            applicableSize = "16×20 in",
            minOrder = 1800.0,
            active = true
        )
    )

    val starterCatalog = listOf(
        FrameProduct(
            id = "walnut_gallery",
            name = "Walnut Gallery",
            size = "8×10 in",
            material = "Solid Walnut",
            colorHex = "#6B4A32",
            price = 1299.0,
            stock = 18L,
            description = "Hand-oiled American walnut profile with anti-glare gallery acrylic and acid-free mat.",
            styleTag = "Bestseller"
        ),
        FrameProduct(
            id = "brushed_brass_studio",
            name = "Brushed Brass Studio",
            size = "11×14 in",
            material = "Brushed Brass",
            colorHex = "#C99A3B",
            price = 1899.0,
            stock = 12L,
            description = "Slim architectural brass frame engineered for wedding portraits and heirloom prints.",
            styleTag = "Luxury"
        ),
        FrameProduct(
            id = "matte_obsidian_edge",
            name = "Matte Obsidian Edge",
            size = "8×10 in",
            material = "Matte Obsidian",
            colorHex = "#1E2229",
            price = 1099.0,
            stock = 24L,
            description = "Anodized matte black aluminum moulding with crisp mitered corners.",
            styleTag = "Modern"
        ),
        FrameProduct(
            id = "nordic_oak_classic",
            name = "Nordic Oak Classic",
            size = "5×7 in",
            material = "Nordic Oak",
            colorHex = "#C59E70",
            price = 899.0,
            stock = 4L,
            description = "Sunlit Scandinavian oak tabletop and wall frame with warm natural woodgrain.",
            styleTag = "Minimal"
        ),
        FrameProduct(
            id = "gallery_ivory_float",
            name = "Gallery Ivory Float",
            size = "11×14 in",
            material = "Gallery Ivory",
            colorHex = "#EAE6DC",
            price = 1499.0,
            stock = 9L,
            description = "Satin off-white ash frame designed for bright interior walls and pastel art.",
            styleTag = "Minimal"
        ),
        FrameProduct(
            id = "heritage_rosewood",
            name = "Heritage Rosewood",
            size = "16×20 in",
            material = "Heritage Rosewood",
            colorHex = "#4A251D",
            price = 2299.0,
            stock = 7L,
            description = "Deep sculpted rosewood moulding crafted for statement family portraits.",
            styleTag = "Heritage"
        )
    )
}
