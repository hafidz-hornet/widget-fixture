package com.example.widgetfixture.match

sealed interface MatchStatus {
    data object Loading : MatchStatus
    data class Live(
        val minute: Int,
        val opponent: String,
        val competition: String
    ) : MatchStatus

    data class Upcoming(
        val kickoffLabel: String,
        val opponent: String,
        val competition: String,
        val isToday: Boolean
    ) : MatchStatus

    data class Finished(
        val opponent: String,
        val competition: String
    ) : MatchStatus

    data class Error(val message: String? = null) : MatchStatus
}
