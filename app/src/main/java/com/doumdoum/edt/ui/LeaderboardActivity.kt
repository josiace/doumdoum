package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ActivityLeaderboardBinding
import com.doumdoum.edt.databinding.ItemLeaderboardBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding
    private lateinit var adapter: LeaderboardAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = LeaderboardAdapter()
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        load()
    }

    private fun load() {
        val token = Session.token(this) ?: return
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val leaderboard = withContext(Dispatchers.IO) { DecelApi.getLeaderboard(token) }
                adapter.submit(leaderboard.entries)
                binding.textMyRank.text = getString(
                    R.string.leaderboard_my_rank, leaderboard.myRank, leaderboard.myXp
                )
                binding.textMyRank.visibility = View.VISIBLE
            } catch (e: IOException) {
                Toast.makeText(this@LeaderboardActivity, R.string.leaderboard_error, Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }
}

class LeaderboardAdapter : RecyclerView.Adapter<LeaderboardAdapter.Holder>() {

    private val items = mutableListOf<DecelApi.LeaderboardEntry>()

    fun submit(entries: List<DecelApi.LeaderboardEntry>) {
        items.clear()
        items.addAll(entries)
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemLeaderboardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemLeaderboardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val entry = items[position]
        val context = holder.binding.root.context
        holder.binding.entryPosition.text = entry.position.toString()
        holder.binding.entryName.text = entry.name
        holder.binding.entryMeta.text = context.getString(
            R.string.leaderboard_entry_meta, entry.level, entry.totalXp
        )
        holder.binding.root.strokeWidth =
            if (entry.isMe) (2 * context.resources.displayMetrics.density).toInt() else 0
        holder.binding.root.strokeColor =
            if (entry.isMe) context.getColor(R.color.primary) else context.getColor(R.color.border_light)
    }
}
