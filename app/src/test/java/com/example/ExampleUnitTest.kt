package com.example

import com.example.model.CartItem
import com.example.model.FrameStudioOptions
import com.example.model.StudioPricingConfig
import com.example.util.FormatUtils
import com.example.util.UpiUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun sizeSpecificAndGlobalCouponsComputeExpectedDiscounts() {
        val sampleProduct = FrameStudioOptions.starterCatalog.first()
        val item8x10 = CartItem(
            cartLineId = "line_1",
            product = sampleProduct,
            selectedSize = "8×10 in",
            selectedMaterial = "Solid Walnut",
            selectedColorHex = "#6B4A32",
            matStyle = "Gallery Cream",
            frameThickness = "1 in",
            frameDesign = "Classic Grain",
            boardType = "MDF Board",
            laminationType = "Resin Lamination",
            laminationPrice = 300.0,
            unitPrice = 1200.0,
            qty = 1,
            localPhotoUri = "",
            photoPreviewBase64 = ""
        )

        val sizeCoupon810 = FrameStudioOptions.starterCoupons.first { it.code == "SIZE810" }
        val sizeCoupon5x7 = FrameStudioOptions.starterCoupons.first { it.code == "FRAME50" }
        val globalWelcome = FrameStudioOptions.starterCoupons.first { it.code == "WELCOME10" }

        assertEquals(120.0, sizeCoupon810.computeDiscount(listOf(item8x10), 1200.0), 0.01)
        assertEquals(0.0, sizeCoupon5x7.computeDiscount(listOf(item8x10), 1200.0), 0.01)
        assertEquals(120.0, globalWelcome.computeDiscount(listOf(item8x10), 1200.0), 0.01)
    }

    @Test
    fun pricingConfigResolvesDynamicLaminationAndBoardPrices() {
        val config = StudioPricingConfig(
            resinPrice = 450.0,
            mattePrice = 140.0,
            glossyPrice = 190.0,
            sparklePrice = 320.0,
            mdfBoardPrice = 95.0,
            particleBoardPrice = 55.0
        )

        assertEquals(450.0, config.laminationPriceFor("Resin Lamination"), 0.01)
        assertEquals(140.0, config.laminationPriceFor("Matte Lamination"), 0.01)
        assertEquals(190.0, config.laminationPriceFor("Glossy Lamination"), 0.01)
        assertEquals(320.0, config.laminationPriceFor("Sparkle Lamination"), 0.01)
        assertEquals(95.0, config.boardPriceFor("MDF Board"), 0.01)
        assertEquals(55.0, config.boardPriceFor("Particle Board"), 0.01)
    }

    @Test
    fun upiVpaValidationAndAspectParsingWorkAccurately() {
        assertTrue(UpiUtils.isValidVpa("framememory@okicici"))
        assertFalse(UpiUtils.isValidVpa("invalid-upi-id"))
        assertEquals(8f to 10f, FormatUtils.parseAspectRatio("8×10 in"))
        assertEquals("Wallet Balance", FormatUtils.paymentMethodLabel("wallet"))
    }
}
