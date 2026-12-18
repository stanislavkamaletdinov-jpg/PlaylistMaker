package com.example.playlistmaker

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.View.GONE
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.google.android.material.button.MaterialButton
import java.io.IOException
import java.lang.IllegalArgumentException
import java.lang.IllegalStateException

class AudioPlayerActivity : AppCompatActivity() {
    companion object {
        private const val STATE_DEFAULT = 0
        private const val STATE_PREPARED = 1
        private const val STATE_PLAYING = 2
        private const val STATE_PAUSED = 3
        private const val PROGRESS_UPDATE_DELAY = 300L
    }

    private var playerState = STATE_DEFAULT
    private lateinit var play: MaterialButton
    private lateinit var playerProgress: TextView

    private val mainThreadHandler = Handler(Looper.getMainLooper())

    private var mediaPlayer = MediaPlayer()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_audio_player)

        play = findViewById(R.id.playerPlayButton)
        playerProgress = findViewById(R.id.playerProgress)

        val playerBackButton = findViewById<MaterialButton>(R.id.playerBackButton)

        playerBackButton.setOnClickListener {
            finish()
        }

        val track = IntentCompat.getParcelableExtra(intent, "track", Track::class.java)

        if (track != null) {
            if (!track.previewUrl.isNullOrBlank()) {
                preparePlayer(track.previewUrl)
            } else {
                showPreviewUnavailable()
            }
            val playerCover = findViewById<ImageView>(R.id.playerCover)
            val cornerRadius = resources.getDimensionPixelSize(R.dimen.corner_radius)
            Glide.with(playerCover)
                .load(track.getCoverArtwork())
                .placeholder(R.drawable.ic_player_placeholder_312x312)
                .error(R.drawable.ic_player_placeholder_312x312)
                .transform(CenterCrop(), RoundedCorners(cornerRadius))
                .into(playerCover)

            val playerTrackName = findViewById<TextView>(R.id.playerTrackName)
            playerTrackName.text = track.trackName

            val playerArtistName = findViewById<TextView>(R.id.playerArtistName)
            playerArtistName.text = track.artistName

            val playerDuration = findViewById<TextView>(R.id.playerDuration)
            if (track.trackTimeMillis == null) {
                findViewById<View>(R.id.playerDurationRow).visibility = GONE
            } else {
                val totalSeconds = track.trackTimeMillis / 1000
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                playerDuration.text =
                    minutes.toString().padStart(2, '0') + ":" + seconds.toString().padStart(2, '0')
            }

            val playerAlbumName = findViewById<TextView>(R.id.playerAlbumName)
            if (track.collectionName.isNullOrBlank()) {
                findViewById<View>(R.id.playerAlbumRow).visibility = GONE
            } else {
                playerAlbumName.text = track.collectionName
            }

            val playerReleaseYear = findViewById<TextView>(R.id.playerReleaseYear)
            if (track.releaseDate.isNullOrBlank()) {
                findViewById<View>(R.id.playerYearRow).visibility = GONE
            } else {
                playerReleaseYear.text = track.releaseDate.take(4)
            }

            val playerGenre = findViewById<TextView>(R.id.playerGenre)
            if (track.primaryGenreName.isNullOrBlank()) {
                findViewById<View>(R.id.playerGenreRow).visibility = GONE
            } else {
                playerGenre.text = track.primaryGenreName
            }

            val playerCountry = findViewById<TextView>(R.id.playerCountry)
            if (track.country.isNullOrBlank()) {
                findViewById<View>(R.id.playerCountryRow).visibility = GONE
            } else {
                playerCountry.text = track.country
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        play.setOnClickListener {
            playbackControl()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mainThreadHandler.removeCallbacks(progressRunnable)
        mediaPlayer.release()
    }

    override fun onPause() {
        super.onPause()
        if (playerState == STATE_PLAYING) pausePlayer()
    }

    private fun playbackControl() {
        when (playerState) {
            STATE_PLAYING -> {
                pausePlayer()
            }

            STATE_PREPARED, STATE_PAUSED -> {
                startPlayer()
            }
        }
    }

    fun preparePlayer(previewUrl: String) {
        try {
            mediaPlayer.setDataSource(previewUrl)
        } catch (e: IOException) {
            showPreviewUnavailable()
            return
        } catch (e: IllegalArgumentException) {
            showPreviewUnavailable()
            return
        } catch (e: IllegalStateException) {
            showPreviewUnavailable()
            return
        } catch (e: SecurityException) {
            showPreviewUnavailable()
            return
        }
        mediaPlayer.setOnPreparedListener {
            play.isEnabled = true
            playerState = STATE_PREPARED
        }
        mediaPlayer.setOnCompletionListener {
            play.setIconResource(R.drawable.ic_play_arrow_84x84)
            playerState = STATE_PREPARED
            mainThreadHandler.removeCallbacks(progressRunnable)
            playerProgress.setText(R.string.player_initial_progress)
        }
        mediaPlayer.setOnErrorListener { _, _, _ ->
            showPreviewUnavailable()
            mainThreadHandler.removeCallbacks(progressRunnable)
            playerState = STATE_DEFAULT
            play.isEnabled = false
            play.setIconResource(R.drawable.ic_play_arrow_84x84)
            true
        }
        mediaPlayer.prepareAsync()
    }

    private fun startPlayer() {
        mediaPlayer.start()
        play.setIconResource(R.drawable.ic_pause_button_84x84)
        playerState = STATE_PLAYING
        mainThreadHandler.post(progressRunnable)
    }

    private fun pausePlayer() {
        mediaPlayer.pause()
        play.setIconResource(R.drawable.ic_play_arrow_84x84)
        playerState = STATE_PAUSED
        mainThreadHandler.removeCallbacks(progressRunnable)
    }

    private fun updateProgress() {
        val currentPosition = mediaPlayer.currentPosition
        val totalSeconds = currentPosition / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        playerProgress.text =
            minutes.toString().padStart(2, '0') + ":" + seconds.toString().padStart(2, '0')
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            if (playerState == STATE_PLAYING) {
                updateProgress()
                mainThreadHandler.postDelayed(this, PROGRESS_UPDATE_DELAY)
            }
        }
    }

    private fun showPreviewUnavailable() {
        Toast.makeText(this, R.string.preview_unavailable, Toast.LENGTH_SHORT).show()
    }
}