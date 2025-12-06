package com.sregfenterprises.corruptchairman.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object FixtureGenerator {

    private val dateFormatter = DateTimeFormatter.ofPattern("EEE dd.MM.yyyy HH:mm", Locale.ENGLISH)

    /**
     * Generate a round-robin fixture list where:
     * - Each club plays all others twice (home & away)
     * - Matches are on Sat/Sun only
     * - No more than 3 consecutive home OR away matches
     * - Each week has a balanced Sat/Sun distribution (~55/45 split)
     * - True randomness in Sat/Sun assignment and match time
     */
    fun generateLeagueFixtures(
        clubs: List<Club>,
        firstMatchWeekend: LocalDate = LocalDate.of(2025, 9, 6)
    ): MutableList<Match> {

        val fixtures = mutableListOf<Match>()
        if (clubs.size < 2) return fixtures

        // Randomize club order to prevent first team bias
        val clubList = clubs.shuffled().toMutableList()

        // If odd number → add placeholder
        if (clubList.size % 2 != 0) clubList.add(Club(name = "BYE", league = ""))

        val halfSize = clubList.size / 2

        // ---------------------------- ROUND ROBIN PAIRING ----------------------------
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
        val secondHalf = roundPairs.map { round -> round.map { (h, a) -> a to h } }
        roundPairs.addAll(secondHalf)

        // ---------------------------- STREAK TRACKING ----------------------------
        val homeStreak = mutableMapOf<String, Int>()
        val awayStreak = mutableMapOf<String, Int>()
        val MAX_STREAK = 3

        // ---------------------------- WEEK-BY-WEEK FIXTURE CREATION ----------------------------
        roundPairs.forEachIndexed { index, matches ->

            val weekNumber = index + 1
            val saturday = firstMatchWeekend.plusWeeks((weekNumber - 1).toLong())
            val sunday = saturday.plusDays(1)

            // ---------------------------- TIME SLOTS ----------------------------
            val saturdayTimes = mutableListOf("12:00", "14:00", "16:00", "18:00", "20:00")
            val sundayTimes = mutableListOf("12:00", "14:00", "16:00", "18:00")

            // Decide target split (approx 55% Saturday)
            val totalMatches = matches.size
            val saturdayTarget = (totalMatches * 0.55).toInt()
            val sundayTarget = totalMatches - saturdayTarget

            // Build pool of date+time slots
            val dateTimePool = mutableListOf<Pair<LocalDate, String>>()
            repeat(saturdayTarget) {
                if (saturdayTimes.isNotEmpty()) {
                    val time = saturdayTimes.removeAt(0)
                    dateTimePool.add(saturday to time)
                }
            }
            repeat(sundayTarget) {
                if (sundayTimes.isNotEmpty()) {
                    val time = sundayTimes.removeAt(0)
                    dateTimePool.add(sunday to time)
                }
            }
            dateTimePool.shuffle() // Randomize assignment

            // Randomize matches in this week
            val weekMatches = matches.shuffled()
            val usedClubs = mutableSetOf<String>()

            weekMatches.forEach { (home, away) ->

                if (home.name in usedClubs || away.name in usedClubs) return@forEach

                var finalHome = home
                var finalAway = away

                // ---------------------------- STREAK ENFORCEMENT ----------------------------
                val homeHomeStreak = homeStreak.getOrDefault(home.name, 0)
                val awayAwayStreak = awayStreak.getOrDefault(away.name, 0)

                if (homeHomeStreak >= MAX_STREAK || awayAwayStreak >= MAX_STREAK) {
                    finalHome = away
                    finalAway = home
                }

                homeStreak[finalHome.name] = homeStreak.getOrDefault(finalHome.name, 0) + 1
                awayStreak[finalHome.name] = 0
                awayStreak[finalAway.name] = awayStreak.getOrDefault(finalAway.name, 0) + 1
                homeStreak[finalAway.name] = 0

                // ---------------------------- DATE + TIME ASSIGNMENT ----------------------------
                val (matchDate, matchTime) =
                    if (dateTimePool.isNotEmpty()) dateTimePool.removeAt(0)
                    else saturday to "12:00" // fallback

                val matchDateStr = matchDate.format(DateTimeFormatter.ofPattern("EEE dd.MM.yyyy", Locale.ENGLISH)) +
                        " $matchTime"

                // ---------------------------- CREATE MATCH ----------------------------
                fixtures.add(
                    Match(
                        homeClubName = finalHome.name,
                        awayClubName = finalAway.name,
                        league = finalHome.league,
                        date = matchDateStr,
                        competitionType = CompetitionType.LEAGUE,
                        homeGoals = null,
                        awayGoals = null,
                        played = false,
                        week = weekNumber
                    )
                )

                usedClubs.add(finalHome.name)
                usedClubs.add(finalAway.name)
            }
        }

        return fixtures
    }

    /**
     * Mark matches as played.
     */
    fun simulateMatches(fixtures: List<Match>, maxGoals: Int = 5): MutableList<Match> {
        return fixtures.map { match ->
            if (!match.played) match.apply { played = true } else match
        }.toMutableList()
    }
}
