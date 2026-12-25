package com.walhsys.foldduo

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * Support Boo(k) — Google Play Billing 9.2.1,
 * one-time consumable tip products (£1/£3/£5/£10).
 * The product IDs below are legacy Play Console
 * identifiers (created in v55); they are never shown
 * to users — every user-facing string says Support
 * Boo(k) / tip, never "coffee" (blueprint 4.1).
 * Prices shown are Play's localised prices when the query
 * succeeds. Custom amounts: Play one-time products have
 * developer-set prices, so a custom whole-pound amount is
 * paid as a combination of the fixed products above, one
 * Play payment at a time, shown before paying. No fake
 * charging: sideloaded/debug builds or missing Play
 * Console products show an honest unavailable state.
 */
val coffeeProductIds = listOf(
    "coffee_1" to 1, "coffee_3" to 3,
    "coffee_5" to 5, "coffee_10" to 10)

/** Greedy fixed-product combination for a custom amount. */
fun coffeeCombination(pounds: Int): List<String> {
    if (pounds !in 1..100) return emptyList()
    var rest = pounds
    val out = mutableListOf<String>()
    for ((id, value) in coffeeProductIds.reversed()) {
        while (rest >= value) { out += id; rest -= value }
    }
    return out
}

private class CoffeeBilling(private val activity: Activity) {
    var products by mutableStateOf<Map<String, ProductDetails>>(
        emptyMap())
    var status by mutableStateOf<String?>("Checking Google Play…")
    var busy by mutableStateOf(false)
    var thankYou by mutableStateOf(false)
    private var queue: List<String> = emptyList()

    private val client: BillingClient = BillingClient
        .newBuilder(activity)
        .setListener { result, purchases ->
            onPurchasesUpdated(result, purchases)
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts().build())
        .build()

    fun connect() {
        if (client.isReady) { refresh(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode ==
                    BillingClient.BillingResponseCode.OK) refresh()
                else unavailable(result)
            }
            override fun onBillingServiceDisconnected() {
                if (products.isEmpty()) unavailable(null)
            }
        })
    }

    fun close() { try { client.endConnection() } catch (e: Exception) { } }

    private fun unavailable(result: BillingResult?) {
        busy = false; queue = emptyList()
        status = "Available once Boo(k) is on Google Play."
    }

    private fun refresh() {
        queryProducts()
        // Consume anything left unconsumed (e.g. app killed
        // mid-purchase) so coffee can be bought again.
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP).build()
        ) { result, purchases ->
            if (result.responseCode ==
                BillingClient.BillingResponseCode.OK)
                purchases.filter {
                    it.products.any { p ->
                        coffeeProductIds.any { c -> c.first == p } }
                }.forEach { handlePurchase(it, fromQueue = false) }
        }
    }

    private fun queryProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(coffeeProductIds.map { (id, _) ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }).build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode ==
                BillingClient.BillingResponseCode.OK &&
                details.productDetailsList.isNotEmpty()) {
                products = details.productDetailsList
                    .associateBy { it.productId }
                if (!busy) status = null
            } else unavailable(result)
        }
    }

    fun priceLabel(id: String, pounds: Int): String =
        products[id]?.oneTimePurchaseOfferDetails?.formattedPrice
            ?: "£$pounds"

    fun buy(ids: List<String>) {
        if (busy || ids.isEmpty()) return
        if (products.isEmpty()) { unavailable(null); return }
        thankYou = false
        queue = ids
        launchNext()
    }

    private fun launchNext() {
        val id = queue.firstOrNull()
        if (id == null) {
            busy = false; thankYou = true; status = null; return
        }
        val details = products[id]
        if (details == null) { unavailable(null); return }
        busy = true
        status = if (queue.size > 1)
            tr("Paying in") + " ${queue.size} " + tr("Play payments…") else null
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details).build()))
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode !=
            BillingClient.BillingResponseCode.OK) {
            busy = false; queue = emptyList()
            status = if (result.responseCode ==
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED)
                "Already owned — finishing that purchase first."
            else "Google Play could not start the payment."
            if (result.responseCode ==
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED)
                refresh()
        }
    }

    private fun onPurchasesUpdated(result: BillingResult,
                                   purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                purchases?.forEach { handlePurchase(it, true) }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                busy = false; queue = emptyList()
                status = "Cancelled — nothing charged."
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                busy = false; queue = emptyList()
                status = "Already owned — finishing that purchase first."
                refresh()
            }
            else -> {
                busy = false; queue = emptyList()
                status = "Google Play could not complete the payment."
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, fromQueue: Boolean) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!purchase.isAcknowledged) {
                    client.acknowledgePurchase(
                        AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()) { }
                }
                client.consumeAsync(ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken).build()
                ) { result, _ ->
                    if (result.responseCode ==
                        BillingClient.BillingResponseCode.OK) {
                        if (fromQueue) {
                            queue = queue.drop(1)
                            launchNext()
                        }
                    } else if (fromQueue) {
                        busy = false; queue = emptyList()
                        status = "Paid, but Google Play could not finish it — reopen this page to retry."
                    }
                }
            }
            Purchase.PurchaseState.PENDING -> {
                busy = false; queue = emptyList()
                status = "Payment pending in Google Play."
            }
        }
    }
}

@Composable
fun SupportBook() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val activity = context as? Activity
    if (activity == null) {
        Text(tr("Available once Boo(k) is on Google Play."),
            color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp)
        return
    }
    val billing = remember(activity) { CoffeeBilling(activity) }
    DisposableEffect(billing) {
        billing.connect()
        onDispose { billing.close() }
    }
    var custom by remember { mutableStateOf("") }
    val customPounds = custom.toIntOrNull()
    val combination = customPounds?.let { coffeeCombination(it) }
        ?: emptyList()
    Column {
        // v156: no inner heading — the settings card
        // already titles this page (duplicate
        // "Support" headings in Barney's screenshot).
        Text(tr("A voluntary tip to support development. Every feature stays free for everyone — nothing is ever locked behind a tip."),
            color = theme.onSheet.copy(alpha = .72f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()) {
            coffeeProductIds.forEach { (id, pounds) ->
                OutlinedButton(
                    onClick = { billing.buy(listOf(id)) },
                    enabled = !billing.busy &&
                        billing.products.containsKey(id),
                    shape = RoundedCornerShape(18.dp),
                    // v156: £10 tip wrapped/clipped in
                    // the equal-width row — tighter
                    // padding, smaller label, one line.
                    contentPadding = androidx.compose
                        .foundation.layout.PaddingValues(
                            horizontal = 2.dp,
                            vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(54.dp)) {
                    Text("£$pounds " + tr("tip"),
                        color = theme.onSheet, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment
            .CenterVertically) {
            OutlinedTextField(
                value = custom,
                onValueChange = {
                    custom = it.filter { c -> c.isDigit() }.take(3)
                },
                label = { Text(tr("Custom £")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number),
                modifier = Modifier.width(130.dp))
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { billing.buy(combination) },
                enabled = !billing.busy && combination.isNotEmpty() &&
                    combination.all { billing.products.containsKey(it) },
                shape = RoundedCornerShape(50)) {
                Text(if (customPounds != null &&
                    combination.isNotEmpty())
                    tr("Tip") + " £$customPounds" else tr("Tip"),
                    maxLines = 1, softWrap = false)
            }
        }
        if (combination.size > 1) Text(
            tr("Play uses fixed prices, so this is") + " " +
                combination.joinToString(" + ") {
                    "£" + it.removePrefix("coffee_")
                } + tr(", one payment at a time."),
            color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp))
        else if (custom.isNotEmpty() && combination.isEmpty()) Text(
            tr("Whole pounds, £1–£100."),
            color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp))
        if (billing.thankYou) Text(
            tr("Thank you — tip received."),
            color = theme.link, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp))
        billing.status?.let {
            Text(tr(it), color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp))
        }
        Text(tr("Charged through Google Play."),
            color = theme.onSheet.copy(alpha = .55f), fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp))
    }
}
