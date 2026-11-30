package com.example.playlistmaker

import android.os.Bundle
import android.view.View
import android.view.View.GONE
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson

class AudioPlayerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_audio_player)

        val playerBackButton = findViewById<MaterialButton>(R.id.playerBackButton)

        playerBackButton.setOnClickListener {
            finish()
        }

        val trackJson = intent.getStringExtra("track_json")
        if (!trackJson.isNullOrBlank()) {
            val track = Gson().fromJson(trackJson, Track::class.java)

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
                val totalSeconds = track.trackTimeMillis/1000
                val minutes = totalSeconds/60
                val seconds = totalSeconds%60
                playerDuration.text = minutes.toString().padStart(2, '0') + ":" + seconds.toString().padStart(2, '0')
            }

            val playerAlbumName = findViewById<TextView>(R.id.playerAlbumName)
            if (track.collectionName.isNullOrBlank()) {
                findViewById<View>(R.id.playerAlbumRow).visibility = GONE
            } else {
            playerAlbumName.text = track.collectionName }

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
    }
}