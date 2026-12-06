package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ActivityWalletBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WalletActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWalletBinding

    private val paymentMethods = listOf(
        Triple("orange_money", "Orange Money", R.string.pay_orange),
        Triple("wave", "Wave", R.string.pay_wave),
        Triple("bank_transfer", "Virement bancaire", R.string.pay_bank),
        Triple("cash", "Espèces", R.string.pay_cash)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityWalletBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.buttonRecharge.setOnClickListener { applyRechargeCode() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val token = Session.token(this) ?: return
        lifecycleScope.launch {
            try {
                val wallet = withContext(Dispatchers.IO) { DecelApi.wallet(token) }
                Session.updateUser(
                    this@WalletActivity,
                    Session.user(this@WalletActivity).copy(dcBalance = wallet.balance)
                )
                binding.textBalance.text = getString(R.string.home_dc_balance, wallet.balance)
                renderTransactions(wallet.transactions)
                val orders = withContext(Dispatchers.IO) { DecelApi.getOrders(token) }
                renderOrders(orders)
                val packs = withContext(Dispatchers.IO) { DecelApi.getPacks() }
                renderPacks(packs)
            } catch (e: IOException) {
                if (e.message?.contains("401") == true) {
                    Session.clear(this@WalletActivity)
                    startActivity(android.content.Intent(this@WalletActivity, AuthActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(
                        this@WalletActivity,
                        getString(R.string.decel_load_error, e.message ?: "erreur réseau"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun applyRechargeCode() {
        val code = binding.fieldRecharge.text?.toString()?.trim().orEmpty()
        if (code.isEmpty()) {
            Toast.makeText(this, R.string.wallet_code_required, Toast.LENGTH_SHORT).show()
            return
        }
        val token = Session.token(this) ?: return
        lifecycleScope.launch {
            try {
                val message = withContext(Dispatchers.IO) { DecelApi.applyRechargeCode(token, code) }
                Toast.makeText(this@WalletActivity, message, Toast.LENGTH_LONG).show()
                binding.fieldRecharge.setText("")
                refresh()
            } catch (e: IOException) {
                Toast.makeText(this@WalletActivity, e.message ?: "Erreur", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun renderTransactions(transactions: List<DecelApi.Transaction>) {
        binding.transactionsContainer.removeAllViews()
        binding.transactionsSection.visibility =
            if (transactions.isEmpty()) View.GONE else View.VISIBLE
        val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        transactions.forEach { transaction ->
            val view = layoutInflater.inflate(R.layout.item_transaction, binding.transactionsContainer, false)
            view.findViewById<android.widget.TextView>(R.id.transaction_title).text =
                transaction.description.ifBlank { transaction.type }
            val date = try {
                OffsetDateTime.parse(transaction.createdAt).format(dateFmt)
            } catch (e: Exception) {
                ""
            }
            view.findViewById<android.widget.TextView>(R.id.transaction_subtitle).text =
                getString(R.string.wallet_transaction_meta, transaction.amount, transaction.balanceAfter, date)
            binding.transactionsContainer.addView(view)
        }
    }

    private fun renderOrders(orders: List<DecelApi.Order>) {
        binding.ordersContainer.removeAllViews()
        binding.ordersSection.visibility = if (orders.isEmpty()) View.GONE else View.VISIBLE
        val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        orders.forEach { order ->
            val view = layoutInflater.inflate(R.layout.item_order, binding.ordersContainer, false)
            view.findViewById<android.widget.TextView>(R.id.order_title).text =
                getString(R.string.wallet_order_title, order.packName, order.dcAmount)
            view.findViewById<android.widget.TextView>(R.id.order_subtitle).text =
                getString(R.string.wallet_order_meta, order.priceCfa, orderLabel(order.method))
            val statusView = view.findViewById<android.widget.TextView>(R.id.order_status)
            statusView.text = statusLabel(order.status)
            val color = when (order.status) {
                "completed" -> R.color.success_green
                "rejected" -> R.color.exam_red
                else -> R.color.warning_orange
            }
            statusView.setTextColor(ContextCompat.getColor(this, color))
            view.findViewById<android.widget.TextView>(R.id.order_date).text =
                try {
                    OffsetDateTime.parse(order.createdAt).format(dateFmt)
                } catch (e: Exception) {
                    ""
                }
            binding.ordersContainer.addView(view)
        }
    }

    private fun renderPacks(packs: List<DecelApi.Pack>) {
        binding.packsContainer.removeAllViews()
        packs.forEach { pack ->
            val view = layoutInflater.inflate(R.layout.item_pack, binding.packsContainer, false)
            view.findViewById<android.widget.TextView>(R.id.pack_name).text = pack.name
            view.findViewById<android.widget.TextView>(R.id.pack_details).text =
                getString(R.string.wallet_pack_details, pack.dcAmount, pack.priceCfa)
            view.findViewById<android.widget.TextView>(R.id.pack_popular).visibility =
                if (pack.isPopular) View.VISIBLE else View.GONE
            view.findViewById<com.google.android.material.button.MaterialButton>(R.id.pack_order).setOnClickListener {
                confirmOrder(pack)
            }
            binding.packsContainer.addView(view)
        }
    }

    private fun confirmOrder(pack: DecelApi.Pack) {
        val methods = paymentMethods.map { it.second }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.wallet_order_for, pack.name))
            .setItems(methods) { _, which ->
                showReferenceDialog(pack, paymentMethods[which])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showReferenceDialog(pack: DecelApi.Pack, method: Triple<String, String, Int>) {
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val padding = (16 * resources.displayMetrics.density).toInt()
        container.setPadding(padding, padding, padding, 0)

        val instructions = android.widget.TextView(this)
        instructions.text = getString(method.third, getString(R.string.wallet_price, pack.priceCfa))
        container.addView(instructions)

        val referenceInput = com.google.android.material.textfield.TextInputEditText(this)
        referenceInput.hint = getString(R.string.wallet_reference_hint)
        container.addView(referenceInput)

        MaterialAlertDialogBuilder(this)
            .setTitle(method.second)
            .setView(container)
            .setPositiveButton(R.string.wallet_order_send) { _, _ ->
                val reference = referenceInput.text?.toString()?.trim().orEmpty()
                if (reference.isEmpty()) {
                    Toast.makeText(this, R.string.wallet_reference_required, Toast.LENGTH_SHORT).show()
                } else {
                    createOrder(pack, method.first, reference)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun createOrder(pack: DecelApi.Pack, method: String, reference: String) {
        val token = Session.token(this) ?: return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { DecelApi.createOrder(token, pack.id, method, reference) }
                Toast.makeText(this@WalletActivity, R.string.wallet_order_created, Toast.LENGTH_LONG).show()
                refresh()
            } catch (e: IOException) {
                Toast.makeText(this@WalletActivity, e.message ?: "Erreur", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun orderLabel(method: String): String =
        paymentMethods.firstOrNull { it.first == method }?.second ?: method

    private fun statusLabel(status: String): String = when (status) {
        "completed" -> getString(R.string.status_completed)
        "rejected" -> getString(R.string.status_rejected)
        else -> getString(R.string.status_pending)
    }
}
