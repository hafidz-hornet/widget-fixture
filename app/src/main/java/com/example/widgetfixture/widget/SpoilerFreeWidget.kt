package com.example.widgetfixture.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceId
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.widgetfixture.MainActivity
import com.example.widgetfixture.data.TeamSelectionRepository
import com.example.widgetfixture.match.FootballDataOrgMatchRepository
import kotlinx.coroutines.flow.first

class SpoilerFreeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val teamRepository = TeamSelectionRepository(context)
        val selectedTeam = teamRepository.selectedTeam.first()
        val apiKey = teamRepository.apiKey.first().orEmpty()
        val status = selectedTeam?.let { FootballDataOrgMatchRepository().getSpoilerFreeStatus(it, apiKey) }
        val uiState = WidgetUiStateMapper.map(selectedTeam, status)

        provideContent {
            WidgetContent(context = context, uiState = uiState)
        }
    }
}

@Composable
private fun WidgetContent(context: Context, uiState: WidgetUiState) {
    val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val background = ColorProvider(if (isNight) Color(0xFF1A1D21) else Color(0xFFF4F6F8))
    val primaryText = ColorProvider(if (isNight) Color(0xFFE9EEF5) else Color(0xFF111418))
    val secondaryText = ColorProvider(if (isNight) Color(0xFFA9B2BF) else Color(0xFF4C5563))
    val liveColor = ColorProvider(if (isNight) Color(0xFF5EDC8A) else Color(0xFF138A36))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(background)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            .padding(12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when (uiState) {
            WidgetUiState.NoTeam -> {
                Column {
                    Text(
                        text = "Select a team",
                        style = TextStyle(
                            color = primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Tap to choose your club",
                        style = TextStyle(color = secondaryText)
                    )
                }
            }

            is WidgetUiState.TeamLive -> {
                Column {
                    Text(
                        text = uiState.team.name,
                        style = TextStyle(color = primaryText, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "\uD83D\uDFE2 ${uiState.liveLabel}",
                        style = TextStyle(color = liveColor, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = uiState.subtitle,
                        style = TextStyle(color = secondaryText)
                    )
                }
            }

            is WidgetUiState.TeamNoLive -> {
                Column {
                    Text(
                        text = uiState.team.name,
                        style = TextStyle(color = primaryText, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = uiState.headline,
                        style = TextStyle(color = primaryText, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = uiState.subtitle,
                        style = TextStyle(color = secondaryText)
                    )
                }
            }

            is WidgetUiState.TeamLoading -> {
                Column {
                    Text(
                        text = uiState.team.name,
                        style = TextStyle(color = primaryText, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Loading status...",
                        style = TextStyle(color = secondaryText)
                    )
                }
            }

            is WidgetUiState.TeamError -> {
                Column {
                    Text(
                        text = uiState.team.name,
                        style = TextStyle(color = primaryText, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = "Status unavailable",
                        style = TextStyle(color = secondaryText)
                    )
                }
            }
        }
    }
}
