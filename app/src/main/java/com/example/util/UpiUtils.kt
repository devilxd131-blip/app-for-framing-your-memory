package com.example.util

import android.net.Uri
import java.util.Locale

data class UpiIntentResult(
    val isSuccess: Boolean,
    val status: String,
    val txnRef: String?,
    val approvalRefNo: String?
)

object UpiUtils {
    private val vpaRegex = Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9]{2,32}$")

    fun isValidVpa(vpa: String): Boolean = vpaRegex.matches(vpa.trim())

    fun buildUpiPaymentUri(
        payeeVpa: String,
        payeeName: String,
        amountInr: Double,
        transactionNote: String,
        txnRefId: String
    ): Uri {
        val formattedAmount = String.format(Locale.US, "%.2f", amountInr)
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", payeeVpa.trim())
            .appendQueryParameter("pn", payeeName.trim())
            .appendQueryParameter("tr", txnRefId)
            .appendQueryParameter("tn", transactionNote.take(50))
            .appendQueryParameter("am", formattedAmount)
            .appendQueryParameter("cu", "INR")
            .build()
    }

    fun parseUpiResponse(responseString: String?): UpiIntentResult {
        if (responseString.isNullOrBlank()) {
            return UpiIntentResult(isSuccess = false, status = "CANCELLED", txnRef = null, approvalRefNo = null)
        }
        val params = responseString.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                pair.substring(0, idx).lowercase(Locale.US) to Uri.decode(pair.substring(idx + 1))
            } else null
        }.toMap()

        val status = params["status"]?.uppercase(Locale.US) ?: "UNKNOWN"
        val txnRef = params["txnref"] ?: params["txnid"]
        val approvalRef = params["approvalrefno"]
        return UpiIntentResult(
            isSuccess = status == "SUCCESS",
            status = status,
            txnRef = txnRef,
            approvalRefNo = approvalRef
        )
    }
}
