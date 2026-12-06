package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ActivityAdminBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding

    private var tab = TAB_COURSES
    private var filter: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.tabCourses.setOnClickListener { switchTab(TAB_COURSES) }
        binding.tabTds.setOnClickListener { switchTab(TAB_TDS) }
        binding.tabOrders.setOnClickListener { switchTab(TAB_ORDERS) }
        binding.filterAll.setOnClickListener { setFilter(null) }
        binding.filterUnpublished.setOnClickListener { setFilter(false) }
        binding.filterPublished.setOnClickListener { setFilter(true) }

        updateTabs()
        updateFilters()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun switchTab(newTab: String) {
        tab = newTab
        if (tab == TAB_ORDERS) filter = null
        updateTabs()
        updateFilters()
        refresh()
    }

    private fun setFilter(newFilter: Boolean?) {
        filter = newFilter
        updateFilters()
        refresh()
    }

    private fun updateTabs() {
        binding.tabCourses.setTextColor(
            ContextCompat.getColor(this, if (tab == TAB_COURSES) R.color.primary else R.color.text_secondary)
        )
        binding.tabTds.setTextColor(
            ContextCompat.getColor(this, if (tab == TAB_TDS) R.color.primary else R.color.text_secondary)
        )
        binding.tabOrders.setTextColor(
            ContextCompat.getColor(this, if (tab == TAB_ORDERS) R.color.primary else R.color.text_secondary)
        )
        binding.filterRow.visibility = if (tab == TAB_ORDERS) View.GONE else View.VISIBLE
    }

    private fun updateFilters() {
        binding.filterAll.alpha = if (filter == null) 1f else 0.45f
        binding.filterUnpublished.alpha = if (filter == false) 1f else 0.45f
        binding.filterPublished.alpha = if (filter == true) 1f else 0.45f
    }

    private fun refresh() {
        val token = Session.token(this) ?: return
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val stats = withContext(Dispatchers.IO) { DecelApi.getAdminStats(token) }
                binding.statUsers.text = getString(R.string.admin_stat_users, stats.totalUsers)
                binding.statCourses.text =
                    getString(R.string.admin_stat_courses, stats.publishedCourses, stats.totalCourses)
                binding.statTds.text =
                    getString(R.string.admin_stat_tds, stats.publishedTds, stats.totalTds)
                binding.statExams.text =
                    getString(R.string.admin_stat_exams, stats.activeExams, stats.totalExams)
                binding.statOrders.text = getString(R.string.admin_stat_orders, stats.pendingOrders)
                when (tab) {
                    TAB_TDS -> renderContent(token, "tds")
                    TAB_ORDERS -> renderOrders(token)
                    else -> renderContent(token, "courses")
                }
            } catch (e: IOException) {
                binding.progress.visibility = View.GONE
                handleError(e)
            }
        }
    }

    private suspend fun renderContent(token: String, type: String) {
        val items = withContext(Dispatchers.IO) { DecelApi.getAdminContent(token, type, filter) }
        binding.progress.visibility = View.GONE
        binding.itemsContainer.removeAllViews()
        binding.textEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        items.forEach { item ->
            val view = layoutInflater.inflate(R.layout.item_admin_content, binding.itemsContainer, false)
            view.findViewById<android.widget.TextView>(R.id.item_title).text = item.title
            view.findViewById<android.widget.TextView>(R.id.item_subtitle).text =
                getString(R.string.admin_item_subtitle, item.authorName, item.subjectName, item.dcPrice)
            val statusView = view.findViewById<android.widget.TextView>(R.id.item_status)
            statusView.setText(if (item.isPublished) R.string.admin_published_badge else R.string.admin_unpublished_badge)
            statusView.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (item.isPublished) R.color.success_green else R.color.warning_orange
                )
            )
            val actionButton =
                view.findViewById<com.google.android.material.button.MaterialButton>(R.id.item_action)
            actionButton.setText(if (item.isPublished) R.string.admin_unpublish else R.string.admin_publish)
            actionButton.setOnClickListener { togglePublished(token, type, item) }
            binding.itemsContainer.addView(view)
        }
    }

    private suspend fun renderOrders(token: String) {
        val orders = withContext(Dispatchers.IO) { DecelApi.getAdminOrders(token, "pending") }
        binding.progress.visibility = View.GONE
        binding.itemsContainer.removeAllViews()
        binding.textEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        orders.forEach { order ->
            val view = layoutInflater.inflate(R.layout.item_admin_order, binding.itemsContainer, false)
            view.findViewById<android.widget.TextView>(R.id.order_line).text =
                getString(
                    R.string.admin_order_line,
                    order.userName,
                    order.packName,
                    order.dcAmount,
                    order.priceCfa
                )
            view.findViewById<android.widget.TextView>(R.id.order_ref).text =
                getString(R.string.admin_order_ref, order.reference, orderLabel(order.method))
            val statusView = view.findViewById<android.widget.TextView>(R.id.order_status)
            statusView.text = statusLabel(order.status)
            statusView.setTextColor(
                ContextCompat.getColor(
                    this,
                    when (order.status) {
                        "completed" -> R.color.success_green
                        "rejected" -> R.color.exam_red
                        else -> R.color.warning_orange
                    }
                )
            )
            view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_validate)
                .setOnClickListener { decideOrder(token, order, true) }
            view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_reject)
                .setOnClickListener { decideOrder(token, order, false) }
            binding.itemsContainer.addView(view)
        }
    }

    private fun togglePublished(token: String, type: String, item: DecelApi.AdminItem) {
        lifecycleScope.launch {
            try {
                val message = withContext(Dispatchers.IO) {
                    DecelApi.setAdminPublished(token, type, item.id, !item.isPublished)
                }
                Toast.makeText(this@AdminActivity, message, Toast.LENGTH_SHORT).show()
                refresh()
            } catch (e: IOException) {
                Toast.makeText(this@AdminActivity, e.message ?: "Erreur", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun decideOrder(token: String, order: DecelApi.AdminOrder, approve: Boolean) {
        lifecycleScope.launch {
            try {
                val message = withContext(Dispatchers.IO) {
                    if (approve) DecelApi.validateAdminOrder(token, order.id)
                    else DecelApi.rejectAdminOrder(token, order.id)
                }
                Toast.makeText(this@AdminActivity, message, Toast.LENGTH_SHORT).show()
                refresh()
            } catch (e: IOException) {
                Toast.makeText(this@AdminActivity, e.message ?: "Erreur", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun handleError(e: IOException) {
        if (e.message?.contains("401") == true) {
            Session.clear(this)
            startActivity(android.content.Intent(this, AuthActivity::class.java))
            finish()
        } else {
            Toast.makeText(
                this,
                getString(R.string.decel_load_error, e.message ?: "erreur réseau"),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun orderLabel(method: String): String = when (method) {
        "orange_money" -> "Orange Money"
        "wave" -> "Wave"
        "bank_transfer" -> "Virement bancaire"
        "cash" -> "Espèces"
        else -> method
    }

    private fun statusLabel(status: String): String = when (status) {
        "completed" -> getString(R.string.status_completed)
        "rejected" -> getString(R.string.status_rejected)
        else -> getString(R.string.status_pending)
    }

    companion object {
        private const val TAB_COURSES = "courses"
        private const val TAB_TDS = "tds"
        private const val TAB_ORDERS = "orders"
    }
}
