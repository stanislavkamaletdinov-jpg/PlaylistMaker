package com.example.playlistmaker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.Callback
import retrofit2.Response

class SearchActivity : AppCompatActivity() {
    var searchText: String = ""

    val tracks = arrayListOf<Track>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)

        val retrofit = Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val iTunesApi = retrofit.create(ITunesApi::class.java)

        val backButton = findViewById<MaterialButton>(R.id.backButton)

        backButton.setOnClickListener {
            finish()
        }

        val searchEditText = findViewById<EditText>(R.id.searchEditText)
        val clearButton = findViewById<ImageView>(R.id.clearButton)
        val navigationMedia = findViewById<LinearLayout>(R.id.navigationMedia)
        val navigationSettings = findViewById<LinearLayout>(R.id.navigationSettings)
        val emptyPlaceholder = findViewById<LinearLayout>(R.id.emptyPlaceholder)
        val errorPlaceholder = findViewById<LinearLayout>(R.id.errorPlaceholder)

        val sharedPrefs = getSharedPreferences(
            "playlist_maker_preferences",
            MODE_PRIVATE
        )

        val searchHistory = SearchHistory(sharedPrefs)

        fun onTrackSelected(track: Track) {
            searchHistory.addTrack(track)
            val track_json = Gson().toJson(track)
            val playerIntent = Intent(this, AudioPlayerActivity::class.java)
            playerIntent.putExtra("track_json", track_json)
            startActivity(playerIntent)
        }

        val tracksRecyclerView = findViewById<RecyclerView>(R.id.tracksRecyclerView)
        tracksRecyclerView.layoutManager = LinearLayoutManager(this)
        tracksRecyclerView.adapter = TrackAdapter(tracks) { track ->
            onTrackSelected(track)
        }

        val historyRecyclerView = findViewById<RecyclerView>(R.id.historyRecyclerView)
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        val historyTracks = arrayListOf<Track>()

        val historyContainer = findViewById<LinearLayout>(R.id.historyContainer)

        fun updateHistoryVisibility() {
            if (searchEditText.text.isEmpty() && searchEditText.hasFocus() && searchHistory.getHistory()
                    .isNotEmpty()
            ) {
                historyTracks.clear()
                historyTracks.addAll(searchHistory.getHistory())
                historyRecyclerView.adapter?.notifyDataSetChanged()
                historyContainer.visibility = View.VISIBLE
            } else {
                historyContainer.visibility = View.GONE
            }
        }

        historyRecyclerView.adapter = TrackAdapter(historyTracks) { track ->
            onTrackSelected(track)
            updateHistoryVisibility()
        }

        val clearHistoryButton = findViewById<MaterialButton>(R.id.clearHistoryButton)
        clearHistoryButton.setOnClickListener {
            searchHistory.clearHistory()
            updateHistoryVisibility()
        }

        var searchVersion = 0

        searchEditText.doOnTextChanged { s, start, before, count ->
            searchText = s?.toString() ?: ""
            if (s.isNullOrEmpty()) {
                clearButton.visibility = View.GONE
                searchVersion += 1
                tracks.clear()
                emptyPlaceholder.visibility = View.GONE
                errorPlaceholder.visibility = View.GONE
                tracksRecyclerView.visibility = View.GONE
                tracksRecyclerView.adapter?.notifyDataSetChanged()
            } else {
                clearButton.visibility = View.VISIBLE
            }
            updateHistoryVisibility()
        }

        searchEditText.setOnFocusChangeListener { _, _ ->
            updateHistoryVisibility()
        }

        updateHistoryVisibility()

        var lastFailedQuery = ""

        fun showError(query: String) {
            tracks.clear()
            emptyPlaceholder.visibility = View.GONE
            tracksRecyclerView.visibility = View.GONE
            errorPlaceholder.visibility = View.VISIBLE
            tracksRecyclerView.adapter?.notifyDataSetChanged()
            lastFailedQuery = query
        }

        fun searchTracks(query: String) {
            val call = iTunesApi.search(query)
            searchVersion += 1
            val requestVersion = searchVersion
            call.enqueue(object : Callback<TrackSearchResponse> {
                override fun onResponse(
                    call: Call<TrackSearchResponse?>,
                    response: Response<TrackSearchResponse?>
                ) {
                    if (requestVersion != searchVersion) {
                        return
                    }
                    if (response.isSuccessful) {
                        errorPlaceholder.visibility = View.GONE
                        val foundTracks = response.body()?.results
                        if (foundTracks.isNullOrEmpty()) {
                            tracks.clear()
                            emptyPlaceholder.visibility = View.VISIBLE
                            tracksRecyclerView.visibility = View.GONE
                            tracksRecyclerView.adapter?.notifyDataSetChanged()
                        } else {
                            tracks.clear()
                            emptyPlaceholder.visibility = View.GONE
                            tracksRecyclerView.visibility = View.VISIBLE
                            tracks.addAll(foundTracks)
                            tracksRecyclerView.adapter?.notifyDataSetChanged()
                        }
                    } else {
                        showError(query)
                    }
                }

                override fun onFailure(
                    call: Call<TrackSearchResponse?>,
                    t: Throwable
                ) {
                    if (requestVersion != searchVersion) {
                        return
                    }
                    showError(query)
                }

            })
        }

        val retryButton = findViewById<MaterialButton>(R.id.retryButton)
        retryButton.setOnClickListener {
            searchTracks(lastFailedQuery)
        }

        searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                if (searchText.isNotBlank()) {
                    searchTracks(searchText)
                }
                true
            } else {
                false
            }
        }

        clearButton.setOnClickListener {
            searchEditText.text.clear()
            WindowCompat.getInsetsController(
                window, searchEditText
            )
                .hide(WindowInsetsCompat.Type.ime())
        }

        navigationMedia.setOnClickListener {
            val intent = Intent(this, MediaLibraryActivity::class.java)
            startActivity(intent)
        }

        navigationSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, maxOf(systemBars.bottom, ime.bottom))
            insets
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("SEARCH_TEXT", searchText)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        searchText = savedInstanceState.getString("SEARCH_TEXT", "")
        val searchEditText = findViewById<EditText>(R.id.searchEditText)
        searchEditText.setText(searchText)
    }
}
