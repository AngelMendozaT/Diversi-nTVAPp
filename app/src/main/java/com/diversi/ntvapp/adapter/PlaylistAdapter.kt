package com.diversi.ntvapp.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.diversi.ntvapp.databinding.ItemPlaylistBinding
import com.diversi.ntvapp.model.Playlist
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PlaylistAdapter(
    private val onDeleteClick: (Playlist) -> Unit,
    private val onToggleActive: (Playlist, Boolean) -> Unit
) : RecyclerView.Adapter<PlaylistAdapter.ViewHolder>() {

    private val playlists = mutableListOf<Playlist>()

    fun submitList(list: List<Playlist>) {
        playlists.clear()
        playlists.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPlaylistBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(playlists[position])
    }

    override fun getItemCount() = playlists.size

    inner class ViewHolder(private val binding: ItemPlaylistBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(playlist: Playlist) {
            binding.tvPlaylistName.text = playlist.name
            binding.tvPlaylistUrl.text = playlist.url

            if (playlist.lastUpdated > 0) {
                val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                binding.tvLastUpdated.text = "Actualizado: ${sdf.format(Date(playlist.lastUpdated))}"
            } else {
                binding.tvLastUpdated.text = "Sin actualizar"
            }

            binding.switchActive.isChecked = playlist.isActive
            binding.switchActive.setOnCheckedChangeListener { _, isChecked ->
                onToggleActive(playlist, isChecked)
            }

            binding.btnDelete.setOnClickListener { onDeleteClick(playlist) }
        }
    }
}
