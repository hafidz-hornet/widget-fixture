package com.example.widgetfixture.match

import com.example.widgetfixture.data.Team
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

class FootballDataOrgMatchRepository {
    private val baseUrl = "https://api.football-data.org/v4"
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ENGLISH)
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

    suspend fun getSpoilerFreeStatus(team: Team, apiKey: String): MatchStatus = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext MatchStatus.Error("Missing FOOTBALL_DATA_API_KEY")
        }

        try {
            val live = findFirstLiveMatch(team.footballDataId, apiKey)
            if (live != null) {
                return@withContext MatchStatus.Live(
                    minute = extractLiveMinute(live),
                    opponent = opponentName(team, live),
                    competition = competitionName(live)
                )
            }

            val next = findNextScheduledMatch(team.footballDataId, apiKey)
            if (next != null) {
                val kickoff = parseKickoff(next)
                val isToday = kickoff.toLocalDate() == ZonedDateTime.now(kickoff.zone).toLocalDate()
                val daysFromNow = ChronoUnit.DAYS.between(
                    ZonedDateTime.now(kickoff.zone).toLocalDate(),
                    kickoff.toLocalDate()
                )
                val headline = if (isToday) {
                    "Today ${kickoff.format(timeFormatter)} vs ${opponentName(team, next)}"
                } else if (daysFromNow > 6) {
                    "${kickoff.format(dateFormatter)} vs ${opponentName(team, next)}"
                } else {
                    "${kickoff.format(dayFormatter)} vs ${opponentName(team, next)}"
                }

                return@withContext MatchStatus.Upcoming(
                    kickoffLabel = headline,
                    opponent = opponentName(team, next),
                    competition = competitionName(next),
                    isToday = isToday
                )
            }

            val finished = findLatestFinishedMatch(team.footballDataId, apiKey)
            if (finished != null) {
                return@withContext MatchStatus.Finished(
                    opponent = opponentName(team, finished),
                    competition = competitionName(finished)
                )
            }

            MatchStatus.Error("No fixtures available")
        } catch (_: Exception) {
            MatchStatus.Error("Status unavailable")
        }
    }

    private fun findFirstLiveMatch(teamId: Int, apiKey: String): JSONObject? {
        val statuses = listOf("IN_PLAY", "PAUSED", "LIVE")
        for (status in statuses) {
            val matches = fetchMatches(teamId, status, apiKey) ?: continue
            if (matches.length() > 0) {
                return matches.getJSONObject(0)
            }
        }
        return null
    }

    private fun findNextScheduledMatch(teamId: Int, apiKey: String): JSONObject? {
        val statuses = listOf("SCHEDULED", "TIMED")
        var best: JSONObject? = null
        var bestKickoff: ZonedDateTime? = null

        for (status in statuses) {
            val matches = fetchMatches(teamId, status, apiKey) ?: continue
            for (index in 0 until matches.length()) {
                val candidate = matches.getJSONObject(index)
                val kickoff = parseKickoff(candidate)
                if (bestKickoff == null || kickoff.isBefore(bestKickoff)) {
                    best = candidate
                    bestKickoff = kickoff
                }
            }
        }

        return best
    }

    private fun findLatestFinishedMatch(teamId: Int, apiKey: String): JSONObject? {
        val matches = fetchMatches(teamId, "FINISHED", apiKey) ?: return null
        var best: JSONObject? = null
        var bestKickoff: ZonedDateTime? = null

        for (index in 0 until matches.length()) {
            val candidate = matches.getJSONObject(index)
            val kickoff = parseKickoff(candidate)
            if (bestKickoff == null || kickoff.isAfter(bestKickoff)) {
                best = candidate
                bestKickoff = kickoff
            }
        }

        return best
    }

    private fun fetchMatches(teamId: Int, status: String, apiKey: String): JSONArray? {
        val endpoint = "$baseUrl/teams/$teamId/matches?status=$status&limit=10"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("X-Auth-Token", apiKey)
            setRequestProperty("Accept", "application/json")
        }

        return try {
            if (connection.responseCode !in 200..299) {
                null
            } else {
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                JSONObject(payload).optJSONArray("matches")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseKickoff(match: JSONObject): ZonedDateTime {
        val utcDate = match.getString("utcDate")
        return OffsetDateTime.parse(utcDate).atZoneSameInstant(ZoneId.systemDefault())
    }

    private fun extractLiveMinute(match: JSONObject): Int {
        val apiMinute = match.optInt("minute", -1)
        if (apiMinute > 0) return apiMinute

        val kickoff = parseKickoff(match)
        val elapsed = java.time.Duration.between(kickoff, ZonedDateTime.now(kickoff.zone)).toMinutes()
        return elapsed.coerceIn(1, 130).toInt()
    }

    private fun opponentName(team: Team, match: JSONObject): String {
        val homeTeam = match.getJSONObject("homeTeam")
        val awayTeam = match.getJSONObject("awayTeam")
        val homeId = homeTeam.optInt("id", -1)
        return if (homeId == team.footballDataId) {
            awayTeam.optString("name", "Unknown")
        } else {
            homeTeam.optString("name", "Unknown")
        }
    }

    private fun competitionName(match: JSONObject): String {
        return match.optJSONObject("competition")?.optString("name", "Competition") ?: "Competition"
    }
}
