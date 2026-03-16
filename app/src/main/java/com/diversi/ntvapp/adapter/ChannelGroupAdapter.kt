package com.diversi.ntvapp.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.diversi.ntvapp.R
import com.diversi.ntvapp.databinding.ItemChannelBinding
import com.diversi.ntvapp.databinding.ItemGroupHeaderBinding
import com.diversi.ntvapp.model.Channel
import com.diversi.ntvapp.model.Group

class ChannelGroupAdapter(
    private val onChannelClick: (Channel) -> Unit,
    private val onFavoriteClick: (Channel) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<Any>() // Group or Channel

    companion object {
        private const val TYPE_GROUP = 0
        private const val TYPE_CHANNEL = 1
    }

    fun submitGroups(groups: List<Group>) {
        items.clear()
        groups.forEach { group ->
            items.add(group)
            if (group.isExpanded) {
                items.addAll(group.channels)
            }
        }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int) =
        if (items[position] is Group) TYPE_GROUP else TYPE_CHANNEL

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_GROUP) {
            GroupViewHolder(ItemGroupHeaderBinding.inflate(inflater, parent, false))
        } else {
            ChannelViewHolder(ItemChannelBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is GroupViewHolder -> holder.bind(items[position] as Group)
            is ChannelViewHolder -> holder.bind(items[position] as Channel)
        }
    }

    override fun getItemCount() = items.size

    inner class GroupViewHolder(private val binding: ItemGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(group: Group) {
            binding.tvGroupName.text = group.name
            binding.tvChannelCount.text = "${group.channels.size}"
            updateExpandIcon(group.isExpanded)

            binding.root.setOnClickListener {
                group.isExpanded = !group.isExpanded
                updateExpandIcon(group.isExpanded)
                rebuildList()
            }
        }

        private fun updateExpandIcon(expanded: Boolean) {
            binding.ivExpand.rotation = if (expanded) 0f else -90f
        }
    }

    inner class ChannelViewHolder(private val binding: ItemChannelBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(channel: Channel) {
            binding.tvName.text = channel.name
            binding.tvGroup.text = channel.group

            // Load logo
            if (channel.logo.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(channel.logo)
                    .placeholder(android.R.drawable.ic_media_play)
                    .error(android.R.drawable.ic_media_play)
                    .into(binding.ivLogo)
            } else {
                binding.ivLogo.setImageResource(android.R.drawable.ic_media_play)
            }

            // Favorite icon
            val favIcon = if (channel.isFavorite)
                android.R.drawable.btn_star_big_on
            else
                android.R.drawable.btn_star_big_off
            binding.btnFavorite.setImageResource(favIcon)

            binding.root.setOnClickListener { onChannelClick(channel) }
            binding.btnFavorite.setOnClickListener { onFavoriteClick(channel) }
        }
    }

    private fun rebuildList() {
        val groups = items.filterIsInstance<Group>()
        submitGroups(groups)
    }
}
