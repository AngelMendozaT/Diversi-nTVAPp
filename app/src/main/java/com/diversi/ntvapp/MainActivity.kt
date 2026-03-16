package com.diversi.ntvapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.diversi.ntvapp.adapter.ChannelGroupAdapter
import com.diversi.ntvapp.databinding.ActivityMainBinding
import com.diversi.ntvapp.model.Channel
import com.diversi.ntvapp.viewmodel.MainViewModel
import com.google.android.material.chip.Chip

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var channelAdapter: ChannelGroupAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        setupRecyclerView()
        setupSearch()
        setupObservers()
        setupFab()
        setupSwipeRefresh()

        viewModel.loadPlaylists()
    }

    private fun setupRecyclerView() {
        channelAdapter = ChannelGroupAdapter(
            onChannelClick = { channel -> openPlayer(channel) },
            onFavoriteClick = { channel -> viewModel.toggleFavorite(channel) }
        )
        binding.channelList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = channelAdapter
            setHasFixedSize(false)
        }
    }

    private fun setupSearch() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.search(newText ?: "")
                return true
            }
        })
    }

    private fun setupObservers() {
        viewModel.groups.observe(this) { groups ->
            channelAdapter.submitGroups(groups)
            val isEmpty = groups.isEmpty() && viewModel.loading.value == false
            binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            binding.channelList.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        viewModel.loading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.swipeRefresh.isRefreshing = isLoading
        }

        viewModel.error.observe(this) { error ->
            error?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.allChannels.observe(this) { channels ->
            if (channels.isNotEmpty()) {
                updateGroupChips()
            }
        }
    }

    private fun updateGroupChips() {
        val chipGroup = binding.groupChips
        chipGroup.removeAllViews()

        // All chip
        val allChip = Chip(this).apply {
            text = getString(R.string.all_groups)
            isCheckable = true
            isChecked = true
            setChipBackgroundColorResource(R.color.accent)
            setTextColor(getColor(R.color.white))
        }
        allChip.setOnClickListener {
            viewModel.filterByGroup("")
        }
        chipGroup.addView(allChip)

        // Group chips
        viewModel.getGroupNames().forEach { group ->
            val chip = Chip(this).apply {
                text = group
                isCheckable = true
                setTextColor(getColor(R.color.on_surface_variant))
            }
            chip.setOnClickListener {
                viewModel.filterByGroup(group)
            }
            chipGroup.addView(chip)
        }
    }

    private fun setupFab() {
        binding.fabPlaylists.setOnClickListener {
            startActivity(Intent(this, PlaylistsActivity::class.java))
        }
        binding.btnAddPlaylist.setOnClickListener {
            startActivity(Intent(this, PlaylistsActivity::class.java))
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.accent)
        binding.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.surface_variant)
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadPlaylists()
        }
    }

    private fun openPlayer(channel: Channel) {
        val allChannels = viewModel.allChannels.value ?: emptyList()
        val channelIndex = allChannels.indexOfFirst { it.id == channel.id }
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_CHANNEL_URL, channel.url)
            putExtra(PlayerActivity.EXTRA_CHANNEL_NAME, channel.name)
            putExtra(PlayerActivity.EXTRA_CHANNEL_LOGO, channel.logo)
            putExtra(PlayerActivity.EXTRA_CHANNEL_GROUP, channel.group)
            putExtra(PlayerActivity.EXTRA_CHANNEL_INDEX, channelIndex)
            val urls = allChannels.map { it.url }.toTypedArray()
            val names = allChannels.map { it.name }.toTypedArray()
            putExtra(PlayerActivity.EXTRA_ALL_URLS, urls)
            putExtra(PlayerActivity.EXTRA_ALL_NAMES, names)
        }
        startActivity(intent)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                viewModel.loadPlaylists()
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload in case playlists changed
        viewModel.loadPlaylists()
    }
}
