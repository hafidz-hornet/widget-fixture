package com.example.widgetfixture.data

data class Team(
    val id: String,
    val name: String,
    val footballDataId: Int
)

object TopTeams {
    val all: List<Team> = listOf(
        Team("real_madrid", "Real Madrid", 86),
        Team("man_utd", "Manchester United", 66),
        Team("barcelona", "Barcelona", 81),
        Team("liverpool", "Liverpool", 64),
        Team("arsenal", "Arsenal", 57),
        Team("man_city", "Manchester City", 65),
        Team("bayern", "Bayern Munich", 5),
        Team("psg", "PSG", 524),
        Team("juventus", "Juventus", 109),
        Team("chelsea", "Chelsea", 61)
    )

    fun findById(id: String?): Team? = all.firstOrNull { it.id == id }
}
