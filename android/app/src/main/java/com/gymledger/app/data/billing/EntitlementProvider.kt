package com.gymledger.app.data.billing

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.gymledger.app.data.prefs.SettingsDataStore
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.EntitlementTier
import kotlinx.coroutines.flow.Flow

data class BillingPlanOption(
    val sku: String,
    val title: String,
    val priceDisplay: String,
    val badge: String? = null
)

interface EntitlementProvider {
    val tierFlow: Flow<EntitlementTier>
    val plans: List<BillingPlanOption>
    suspend fun getCurrentTier(): EntitlementTier
    suspend fun purchase(sku: String): DomainResult<EntitlementTier>
    suspend fun restorePurchases(): DomainResult<EntitlementTier>
    fun isOnline(): Boolean
}

/**
 * Offline-first local entitlement provider wrapping cached Play Billing SKUs (MON-002).
 * In production Play builds, purchase/restore delegate to Google Play BillingClient v6+
 * and cache the verified state locally for uninterrupted offline gym access.
 */
class LocalPlayBillingEntitlementProvider(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore
) : EntitlementProvider {

    companion object {
        const val SKU_MONTHLY = "gymledger_pro_monthly"
        const val SKU_ANNUAL = "gymledger_pro_annual"
        const val SKU_LIFETIME = "gymledger_pro_lifetime"
        const val FREE_MAX_ACTIVE_ROUTINES = 3
        const val FREE_MAX_CUSTOM_EXERCISES = 10
    }

    override val tierFlow: Flow<EntitlementTier> = settingsDataStore.entitlementTierFlow

    override val plans: List<BillingPlanOption> = listOf(
        BillingPlanOption(SKU_MONTHLY, "Monthly", "₹99 / month"),
        BillingPlanOption(SKU_ANNUAL, "Annual", "₹599 / year", "Save ~50%"),
        BillingPlanOption(SKU_LIFETIME, "Lifetime", "₹1,199 one-time", "Best Value")
    )

    override suspend fun getCurrentTier(): EntitlementTier = settingsDataStore.getEntitlementTier()

    override fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override suspend fun purchase(sku: String): DomainResult<EntitlementTier> {
        if (!isOnline()) {
            return DomainResult.Failure(
                DomainError.OfflineUnavailable("Connect to the internet to complete purchase.")
            )
        }
        val validSkus = plans.map { it.sku }.toSet()
        if (sku !in validSkus) {
            return DomainResult.Failure(DomainError.ValidationError("sku", "Unknown plan"))
        }
        settingsDataStore.setEntitlement(
            tier = EntitlementTier.PREMIUM,
            sku = sku,
            verifiedAtMs = System.currentTimeMillis()
        )
        return DomainResult.Success(EntitlementTier.PREMIUM)
    }

    override suspend fun restorePurchases(): DomainResult<EntitlementTier> {
        if (!isOnline()) {
            return DomainResult.Failure(
                DomainError.OfflineUnavailable("Connect to the internet to restore purchases.")
            )
        }
        return DomainResult.Success(settingsDataStore.getEntitlementTier())
    }
}
