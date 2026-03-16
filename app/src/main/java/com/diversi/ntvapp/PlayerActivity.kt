package com.diversi.ntvapp

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.bumptech.glide.Glide
import com.diversi.ntvapp.databinding.ActivityPlayerBinding
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

@UnstableApi
class PlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerBinding
    private var player: ExoPlayer? = null

    private var channelUrl = ""
    private var channelName = ""
    private var channelLogo = ""
    private var channelGroup = ""
    private var currentIndex = 0
    private var allUrls = emptyArray<String>()
    private var allNames = emptyArray<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        hideSystemUI()
        readIntentExtras()
        setupPlayer()
        setupControls()
        showChannelInfo()
    }

    private fun readIntentExtras() {
        channelUrl = intent.getStringExtra(EXTRA_CHANNEL_URL) ?: ""
        channelName = intent.getStringExtra(EXTRA_CHANNEL_NAME) ?: ""
        channelLogo = intent.getStringExtra(EXTRA_CHANNEL_LOGO) ?: ""
        channelGroup = intent.getStringExtra(EXTRA_CHANNEL_GROUP) ?: ""
        currentIndex = intent.getIntExtra(EXTRA_CHANNEL_INDEX, 0)
        allUrls = intent.getStringArrayExtra(EXTRA_ALL_URLS) ?: emptyArray()
        allNames = intent.getStringArrayExtra(EXTRA_ALL_NAMES) ?: emptyArray()
    }

    private fun setupPlayer() {
        val httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        player = ExoPlayer.Builder(this).build().also { exo ->
            binding.playerView.player = exo
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        Player.STATE_BUFFERING -> {
                            binding.bufferingIndicator.visibility = View.VISIBLE
                            binding.errorState.visibility = View.GONE
                        }
                        Player.STATE_READY -> {
                            binding.bufferingIndicator.visibility = View.GONE
                            binding.errorState.visibility = View.GONE
                        }
                        Player.STATE_ENDED -> {
                            binding.bufferingIndicator.visibility = View.GONE
                        }
                        Player.STATE_IDLE -> {
                            binding.bufferingIndicator.visibility = View.GONE
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    binding.bufferingIndicator.visibility = View.GONE
                    binding.errorState.visibility = View.VISIBLE
                    binding.tvError.text = "No se pudo reproducir el canal.\n${error.message}"
                }
            })
        }

        playUrl(channelUrl)
    }

    private fun playUrl(url: String) {
        player?.let { exo ->
            val httpClient = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()

            val dataSourceFactory = OkHttpDataSource.Factory(httpClient)
            val defaultDataSourceFactory = DefaultDataSource.Factory(this, dataSourceFactory)

            val mediaItem = MediaItem.fromUri(url)
            val mediaSource: MediaSource = when {
                url.contains(".m3u8", ignoreCase = true) ||
                        url.contains("hls", ignoreCase = true) -> {
                    HlsMediaSource.Factory(defaultDataSourceFactory)
                        .createMediaSource(mediaItem)
                }
                else -> {
                    ProgressiveMediaSource.Factory(defaultDataSourceFactory)
                        .createMediaSource(mediaItem)
                }
            }

            exo.setMediaSource(mediaSource)
            exo.prepare()
            exo.playWhenReady = true
            binding.errorState.visibility = View.GONE
        }
    }

    private fun setupControls() {
        // Retry button
        binding.btnRetry.setOnClickListener {
            binding.errorState.visibility = View.GONE
            playUrl(channelUrl)
        }

        // PiP button in custom controls
        binding.playerView.setCustomErrorMessage(null)
        binding.playerView.setControllerVisibilityListener(
            androidx.media3.ui.PlayerView.ControllerVisibilityListener { visibility ->
                if (visibility == View.VISIBLE) {
                    binding.channelInfoBar.visibility = View.VISIBLE
                } else {
                    binding.channelInfoBar.visibility = View.GONE
                }
            }
        )

        // Find prev/next buttons in PlayerView
        binding.playerView.findViewById<View?>(R.id.btnPrevChannel)?.setOnClickListener {
            navigateChannel(-1)
        }
        binding.playerView.findViewById<View?>(R.id.btnNextChannel)?.setOnClickListener {
            navigateChannel(1)
        }
        binding.playerView.findViewById<View?>(R.id.btnPip)?.setOnClickListener {
            enterPipMode()
        }
        binding.playerView.findViewById<View?>(R.id.btnChannelList)?.setOnClickListener {
            finish() // Go back to channel list
        }
    }

    private fun showChannelInfo() {
        binding.tvChannelName.text = channelName
        binding.tvChannelGroup.text = channelGroup
        if (channelLogo.isNotEmpty()) {
            Glide.with(this)
                .load(channelLogo)
                .placeholder(android.R.drawable.ic_media_play)
                .error(android.R.drawable.ic_media_play)
                .into(binding.ivChannelLogo)
        }
    }

    private fun navigateChannel(direction: Int) {
        if (allUrls.isEmpty()) return
        currentIndex = (currentIndex + direction + allUrls.size) % allUrls.size
        channelUrl = allUrls[currentIndex]
        channelName = allNames.getOrElse(currentIndex) { "" }
        binding.tvChannelName.text = channelName
        playUrl(channelUrl)
        Toast.makeText(this, channelName, Toast.LENGTH_SHORT).show()
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.apply {
                hide(WindowInsets.Type.systemBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isInPictureInPictureMode) {
            player?.pause()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        if (!isInPictureInPictureMode) {
            player?.play()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            binding.playerView.hideController()
            binding.channelInfoBar.visibility = View.GONE
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }

    companion object {
        const val EXTRA_CHANNEL_URL = "channel_url"
        const val EXTRA_CHANNEL_NAME = "channel_name"
        const val EXTRA_CHANNEL_LOGO = "channel_logo"
        const val EXTRA_CHANNEL_GROUP = "channel_group"
        const val EXTRA_CHANNEL_INDEX = "channel_index"
        const val EXTRA_ALL_URLS = "all_urls"
        const val EXTRA_ALL_NAMES = "all_names"
    }
}
