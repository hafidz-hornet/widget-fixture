package com.example.widgetfixture.widget

import com.example.widgetfixture.data.Team
import com.example.widgetfixture.match.MatchStatus

sealed interface WidgetUiState {
    data object NoTeam : WidgetUiState
    data class TeamNoLive(
        val team: Team,
        val headline: String,
        val subtitle: String
    ) : WidgetUiState

    data class TeamLive(
        val team: Team,
        val liveLabel: String,
        val subtitle: String
    ) : WidgetUiState

    data class TeamLoading(val team: Team) : WidgetUiState
    data class TeamError(val team: Team, val message: String) : WidgetUiState
}

object WidgetUiStateMapper {
    fun map(team: Team?, matchStatus: MatchStatus?): WidgetUiState {
        if (team == null) return WidgetUiState.NoTeam
        if (matchStatus == null) return WidgetUiState.TeamLoading(team)

        return when (matchStatus) {
            MatchStatus.Loading -> WidgetUiState.TeamLoading(team)
            is MatchStatus.Live -> WidgetUiState.TeamLive(
                team = team,
                liveLabel = "LIVE ${matchStatus.minute}'",
                subtitle = "${matchStatus.competition} vs ${matchStatus.opponent}"
            )

            is MatchStatus.Upcoming -> WidgetUiState.TeamNoLive(
                team = team,
                headline = matchStatus.kickoffLabel,
                subtitle = matchStatus.competition
            )

            is MatchStatus.Finished -> WidgetUiState.TeamNoLive(
                team = team,
                headline = "FT",
                subtitle = "${matchStatus.competition} vs ${matchStatus.opponent}"
            )

            is MatchStatus.Error -> WidgetUiState.TeamError(
                team = team,
                message = "Unable to load match status"
            )
        }
    }
}
