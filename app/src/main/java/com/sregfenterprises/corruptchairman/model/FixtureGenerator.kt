package com.sregfenterprises.corruptchairman.model

import java.time.LocalDate

object FixtureGenerator {

    /**
     * Generate a round-robin league fixture list for a list of clubs.
     * Each club plays every other club twice (home & away).
     * Matches occur on weekends (Sat/Sun), starting from firstMatchWeekend.
     */
    fun generateLeagueFixtures(
        clubs: List<Club>,
        firstMatchWeekend: LocalDate = LocalDate.of(2025, 9, 6)
    ): MutableList<Match> {
        val fixtures = mutableListOf<Match>()
        if (clubs.size < 2) return fixtures

        // Handle odd number of clubs by adding a placeholder
        val clubList = clubs.toMutableList()
        if (clubList.size % 2 != 0) clubList.add(Club(name = "BYE", league = ""))

        val totalRounds = (clubList.size - 1) * 2
        val halfSize = clubList.size / 2

        // Rotate helper for round-robin
        fun rotate(list: MutableList<Club>) {
            val first = list.removeAt(0)
            val last = list.removeAt(list.size - 1)
            list.add(0, first)
            list.add(1, last)
        }

        val roundPairs = mutableListOf<List<Pair<Club, Club>>>()

        // First half
        for (round in 1 until clubList.size) {
            val pairs = mutableListOf<Pair<Club, Club>>()
            for (i in 0 until halfSize) {
                val home = clubList[i]
                val away = clubList[clubList.size - 1 - i]
                if (home.name != "BYE" && away.name != "BYE") pairs.add(home to away)
            }
            roundPairs.add(pairs)
            rotate(clubList)
        }

        // Second half (reverse fixtures)
        val secondHalf = roundPairs.map { pairs -> pairs.map { (h, a) -> a to h } }
        roundPairs.addAll(secondHalf)

        // Assign weekends (Sat/Sun), no club plays twice per week
        roundPairs.forEachIndexed { index, matches ->
            val weekNumber = index + 1
            val weekStartSat = firstMatchWeekend.plusWeeks((weekNumber - 1).toLong())
            val weekendDates = listOf(weekStartSat, weekStartSat.plusDays(1))
            val usedClubs = mutableSetOf<String>() // clubs already scheduled this week

            matches.forEach { (home, away) ->
                if (home.name !in usedClubs && away.name !in usedClubs) {
                    // Alternate Sat/Sun per match
                    val matchDate = if (usedClubs.size % 2 == 0) weekendDates[0] else weekendDates[1]

                    fixtures.add(
                        Match(
                            homeClubName = home.name,
                            awayClubName = away.name,
                            league = home.league,
                            date = matchDate.toString(),
                            competitionType = CompetitionType.LEAGUE,
                            homeGoals = null,
                            awayGoals = null,
                            played = false,
                            week = weekNumber
                        )
                    )

                    usedClubs.add(home.name)
                    usedClubs.add(away.name)
                }
            }
        }

        return fixtures
    }

    /**
     * Simulate match results for a list of matches
     * Assigns played = true
     */
    fun simulateMatches(fixtures: List<Match>, maxGoals: Int = 5): MutableList<Match> {
        return fixtures.map { match ->
            if (!match.played) match.apply { played = true } else match
        }.toMutableList()
    }
}
