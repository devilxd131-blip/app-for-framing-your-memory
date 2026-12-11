package com.example.util

import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToLong

object FormatUtils {
    private val inrFormat = NumberFormat.getCurrencyInstance(
        Locale.Builder().setLanguage("en").setRegion("IN").build()
    ).apply {
        maximumFractionDigits = 0
    }

    fun formatInr(amount: Double): String {
        return inrFormat.format(amount.roundToLong())
    }

    fun parseColorHex(hex: String, fallback: Color = Color(0xFF6B4A32)): Color {
        return try {
            val clean = hex.trim().removePrefix("#")
            val parsed = clean.toLong(16)
            when (clean.length) {
                6 -> Color((0xFF000000L or parsed).toInt())
                8 -> Color(parsed.toInt())
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    fun parseAspectRatio(sizeLabel: String): Pair<Float, Float> {
        val nums = Regex("""[\d.]+""").findAll(sizeLabel).mapNotNull { it.value.toFloatOrNull() }.toList()
        return if (nums.size >= 2 && nums[0] > 0f && nums[1] > 0f) {
            nums[0] to nums[1]
        } else {
            8f to 10f
        }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        if (ts == null) return "Just now"
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return fmt.format(ts.toDate())
    }

    fun paymentMethodLabel(method: String): String = when (method) {
        "upi_qr" -> "UPI QR Code"
        "upi_vpa" -> "UPI ID (VPA)"
        "upi_app" -> "UPI App Pay"
        "cash_delivery" -> "Cash on Delivery"
        "cash_pickup" -> "Cash at Studio Pickup"
        "wallet" -> "Wallet Balance"
        else -> method
    }

    fun paymentStatusLabel(status: String, paid: Boolean): String {
        if (paid || status == "paid") return "Paid"
        return when (status) {
            "verification_pending" -> "UPI Verification Pending"
            else -> "Payment Due"
        }
    }
}
