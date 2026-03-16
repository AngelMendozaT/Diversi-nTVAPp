package com.diversi.ntvapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.diversi.ntvapp.adapter.PlaylistAdapter
import com.diversi.ntvapp.databinding.ActivityPlaylistsBinding
import com.diversi.ntvapp.databinding.DialogAddPlaylistBinding
import com.diversi.ntvapp.model.Playlist
import com.diversi.ntvapp.repository.PlaylistRepository

class PlaylistsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlaylistsBinding
    private lateinit var repository: PlaylistRepository
    private lateinit var adapter: PlaylistAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlaylistsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        repository = PlaylistRepository(this)

        setupRecyclerView()
        loadPlaylists()

        binding.fabAdd.setOnClickListener { showAddDialog() }
    }

    private fun setupRecyclerView() {
        adapter = PlaylistAdapter(
            onDeleteClick = { playlist ->
                showDeleteConfirm(playlist)
            },
            onToggleActive = { playlist, isActive ->
                repository.updatePlaylist(playlist.copy(isActive = isActive))
            }
        )
        binding.playlistList.apply {
            layoutManager = LinearLayoutManager(this@PlaylistsActivity)
            adapter = this@PlaylistsActivity.adapter
        }
    }

    private fun loadPlaylists() {
        val playlists = repository.getPlaylists()
        adapter.submitList(playlists)
        binding.emptyState.visibility = if (playlists.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddDialog() {
        val dialogBinding = DialogAddPlaylistBinding.inflate(LayoutInflater.from(this))

        AlertDialog.Builder(this)
            .setTitle(R.string.add_playlist)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = dialogBinding.etName.text?.toString()?.trim() ?: ""
                val url = dialogBinding.etUrl.text?.toString()?.trim() ?: ""
                if (name.isNotEmpty() && url.isNotEmpty()) {
                    repository.addPlaylist(Playlist(name = name, url = url))
                    loadPlaylists()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDeleteConfirm(playlist: Playlist) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar lista")
            .setMessage("¿Eliminar '${playlist.name}'?")
            .setPositiveButton(R.string.delete) { _, _ ->
                repository.removePlaylist(playlist.id)
                loadPlaylists()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
