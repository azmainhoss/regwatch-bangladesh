package com.amarcircular.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** One drawn icon and one hue per Bangladesh Bank department, so a list can be scanned without reading. */
data class DeptLook(val icon: ImageVector, val hue: Color, val name: String)

fun deptLook(code: String?, issuer: String? = null): DeptLook {
    val c = (code ?: "").uppercase().substringBefore('-')
    // BSEC and NBR documents get their regulator's own look; their department codes are not Bangladesh Bank's.
    when (issuer?.uppercase()) {
        "BSEC" -> return DeptLook(Icons.Outlined.ShowChart, Color(0xFF4C7A1E), "BSEC")
        "NBR" -> return DeptLook(Icons.Outlined.ReceiptLong, Color(0xFF5B4BA8), "NBR")
    }
    return when (c) {
        "FEPD", "FE" -> DeptLook(Icons.Outlined.CurrencyExchange, Color(0xFF2F7D6B), "Foreign exchange")
        "BRPD" -> DeptLook(Icons.Outlined.AccountBalance, Color(0xFF225E48), "Banking regulation")
        "DOS" -> DeptLook(Icons.Outlined.Policy, Color(0xFF52607A), "Off-site supervision")
        "DFIM" -> DeptLook(Icons.Outlined.Apartment, Color(0xFF6A5A8C), "Financial institutions")
        "PSD" -> DeptLook(Icons.Outlined.CreditCard, Color(0xFF2E6C96), "Payment systems")
        "DMD" -> DeptLook(Icons.Outlined.ShowChart, Color(0xFF8A5A2B), "Debt management")
        "SMESPD" -> DeptLook(Icons.Outlined.Storefront, Color(0xFF9A6A12), "SME finance")
        "ACD", "ACSPD" -> DeptLook(Icons.Outlined.Agriculture, Color(0xFF5E7A22), "Agricultural credit")
        "SFD" -> DeptLook(Icons.Outlined.Eco, Color(0xFF3B8048), "Sustainable finance")
        "FID" -> DeptLook(Icons.Outlined.Groups, Color(0xFF7A4E7A), "Financial inclusion")
        "BFIU" -> DeptLook(Icons.Outlined.ManageSearch, Color(0xFF8C3B3B), "Financial intelligence")
        "FCRPD", "FCSD" -> DeptLook(Icons.Outlined.SupportAgent, Color(0xFF3D6F8C), "Customer protection")
        "MPD" -> DeptLook(Icons.Outlined.Tune, Color(0xFF4E5E9A), "Monetary policy")
        "DCM", "CMD" -> DeptLook(Icons.Outlined.Payments, Color(0xFF5B7F3A), "Currency")
        "BRD" -> DeptLook(Icons.Outlined.HealthAndSafety, Color(0xFF8C4E3B), "Bank resolution")
        "DBI" -> DeptLook(Icons.Outlined.VerifiedUser, Color(0xFF52607A), "Bank inspection")
        "LD", "LEGAL" -> DeptLook(Icons.Outlined.Gavel, Color(0xFF6B5D4F), "Legal")
        "DFS", "SDAD" -> DeptLook(Icons.Outlined.AccountBalanceWallet, Color(0xFF4F6F6A), "Deposit & savings")
        "IBRPD" -> DeptLook(Icons.Outlined.Balance, Color(0xFF2E7060), "Islamic banking")
        else -> DeptLook(Icons.Outlined.Article, Color(0xFF5A6B64), "Bangladesh Bank")
    }
}

/** "Bangladesh Bank", "BSEC", "NBR" for a document's issuer code (null is Bangladesh Bank). */
fun regulatorName(code: String?): String = when (code?.uppercase()) {
    null, "", "BB" -> "Bangladesh Bank"
    else -> code.uppercase()
}

/** The website's row label for a document with no number: "Directive · SRMIC", else the reference. */
fun rowRef(reference: String?, dept: String?, issuer: String?, docType: String): String {
    if (!reference.isNullOrBlank()) return shortRef(reference, dept)
    if (issuer != null && issuer.uppercase() != "BB") {
        val kind = docType.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Document" }
        return listOfNotNull(kind, dept?.takeIf { it.isNotBlank() }).joinToString(" · ")
    }
    return dept ?: "Circular"
}
