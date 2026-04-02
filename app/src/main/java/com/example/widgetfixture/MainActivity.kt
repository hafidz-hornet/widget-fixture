package com.example.widgetfixture

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.example.widgetfixture.data.TeamSelectionRepository
import com.example.widgetfixture.data.Team
import com.example.widgetfixture.data.TopTeams
import com.example.widgetfixture.match.MatchStatus
import com.example.widgetfixture.match.FootballDataOrgMatchRepository
import com.example.widgetfixture.widget.SpoilerFreeWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    companion object {
        private const val TEAM_CHANGE_REQUEST_THROTTLE_MS = 60_000L
    }

    private lateinit var teamRepository: TeamSelectionRepository
    private val matchRepository = FootballDataOrgMatchRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        teamRepository = TeamSelectionRepository(this)
        val teamListView = findViewById<ListView>(R.id.teamListView)
        val selectedTeamText = findViewById<TextView>(R.id.selectedTeamText)
        val statusText = findViewById<TextView>(R.id.statusText)
        val apiKeyInput = findViewById<EditText>(R.id.apiKeyInput)
        val saveApiKeyButton = findViewById<Button>(R.id.saveApiKeyButton)
        val saveButton = findViewById<Button>(R.id.saveTeamButton)

        val teamNames = TopTeams.all.map { it.name }
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_single_choice,
            teamNames
        )
        teamListView.adapter = adapter

        lifecycleScope.launch {
            val selectedTeam = teamRepository.selectedTeam.first()
            val savedApiKey = teamRepository.apiKey.first().orEmpty()
            apiKeyInput.setText(savedApiKey)

            if (selectedTeam != null) {
                val index = TopTeams.all.indexOfFirst { it.id == selectedTeam.id }
                if (index >= 0) {
                    teamListView.setItemChecked(index, true)
                }
                selectedTeamText.text = selectedTeam.name
                statusText.text = if (savedApiKey.isBlank()) {
                    getString(R.string.api_key_required)
                } else {
                    statusTextForTeam(selectedTeam, savedApiKey)
                }
            } else {
                selectedTeamText.text = getString(R.string.select_team)
                statusText.text = ""
            }

        }

        saveApiKeyButton.setOnClickListener {
            val key = apiKeyInput.text.toString().trim()
            if (key.isEmpty()) {
                Toast.makeText(this, getString(R.string.api_key_empty_prompt), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                teamRepository.saveApiKey(key)
                Toast.makeText(this@MainActivity, getString(R.string.api_key_saved), Toast.LENGTH_SHORT).show()

                val selectedTeam = teamRepository.selectedTeam.first()
                if (selectedTeam != null) {
                    performRequestAndRefresh(selectedTeam, key, statusText, applyThrottle = false)
                }
            }
        }

        saveButton.setOnClickListener {
            val selectedPosition = teamListView.checkedItemPosition
            if (selectedPosition == ListView.INVALID_POSITION) {
                Toast.makeText(this, getString(R.string.choose_team_prompt), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedTeam = TopTeams.all[selectedPosition]
            lifecycleScope.launch {
                val previousTeamId = teamRepository.selectedTeamId.first()
                teamRepository.saveSelectedTeam(selectedTeam.id)
                selectedTeamText.text = selectedTeam.name
                Toast.makeText(this@MainActivity, getString(R.string.team_saved), Toast.LENGTH_SHORT).show()

                if (previousTeamId != selectedTeam.id) {
                    val savedApiKey = teamRepository.apiKey.first().orEmpty()
                    if (savedApiKey.isBlank()) {
                        statusText.text = getString(R.string.api_key_required)
                    } else {
                        performRequestAndRefresh(selectedTeam, savedApiKey, statusText, applyThrottle = true)
                    }
                }
            }
        }
    }

    private suspend fun performRequestAndRefresh(
        team: Team,
        apiKey: String,
        statusText: TextView,
        applyThrottle: Boolean
    ) {
        if (applyThrottle) {
            val lastRequestAt = teamRepository.lastTeamSelectionRequestAt.first() ?: 0L
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestAt
            if (elapsed < TEAM_CHANGE_REQUEST_THROTTLE_MS) {
                val waitMs = TEAM_CHANGE_REQUEST_THROTTLE_MS - elapsed
                val waitSec = ((waitMs + 999) / 1000).toInt()
                statusText.text = getString(R.string.throttled_refresh_wait, waitSec)
                delay(waitMs)
            }
        }

        teamRepository.saveLastTeamSelectionRequestAt(System.currentTimeMillis())
        statusText.text = statusTextForTeam(team, apiKey)
        SpoilerFreeWidget().updateAll(this@MainActivity)
    }

    private suspend fun statusTextForTeam(team: Team, apiKey: String): String {
        return when (val status = matchRepository.getSpoilerFreeStatus(team, apiKey)) {
            MatchStatus.Loading -> "Loading status..."
            is MatchStatus.Live -> "\uD83D\uDFE2 LIVE ${status.minute}'"
            is MatchStatus.Upcoming -> status.kickoffLabel
            is MatchStatus.Finished -> "FT"
            is MatchStatus.Error -> "Status unavailable"
        }
    }
}
