package com.sregfenterprises.corruptchairman.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sregfenterprises.corruptchairman.data.ClubRepository
import com.sregfenterprises.corruptchairman.model.Club
import com.sregfenterprises.corruptchairman.model.FixtureGenerator
import com.sregfenterprises.corruptchairman.model.Match
import com.sregfenterprises.corruptchairman.model.CompetitionType
import com.sregfenterprises.corruptchairman.calendar.GameCalendarManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

class FixturesViewModel(
    private val repository: ClubRepository,
    private val calendar: GameCalendarManager
) : ViewModel() {

    private val _fixtures = MutableStateFlow<List<Match>>(emptyList())
    val fixtures: StateFlow<List<Match>> = _fixtures

    private var userClub: Club? = null

    /**
     * Loads ALL fixtures for the user's league.
     * Dates and weeks are assigned if new fixtures are generated.
     */
    fun loadFixtures(myClub: Club) {
        viewModelScope.launch {
            userClub = myClub

            val existing = repository.getFixturesForLeague(myClub.league)

            if (existing.isNotEmpty()) {
                // Return all fixtures for this club, sorted by date
                _fixtures.value = existing
                    .filter { it.homeClubName == myClub.name || it.awayClubName == myClub.name }
                    .sortedBy { LocalDate.parse(it.date) }
                return@launch
            }

            // No fixtures → generate fresh
            val allClubs = repository.getAllClubs().first()
            val leagueClubs = allClubs.filter { it.league == myClub.league }

            if (leagueClubs.size < 2) return@launch

            val rawFixtures = FixtureGenerator.generateLeagueFixtures(leagueClubs)
            val matchesPerWeek = leagueClubs.size / 2

            val generated = rawFixtures.mapIndexed { index, f ->
                val week = (index / matchesPerWeek) + 1
                Match(
                    homeClubName = f.homeClubName,
                    awayClubName = f.awayClubName,
                    league = f.league,
                    date = generateDateForWeek(week),
                    competitionType = CompetitionType.LEAGUE,
                    homeGoals = null,
                    awayGoals = null,
                    played = false,
                    week = week // keep for internal reference only
                )
            }

            repository.insertFixtures(generated)

            _fixtures.value = generated
                .filter { it.homeClubName == myClub.name || it.awayClubName == myClub.name }
                .sortedBy { LocalDate.parse(it.date) }
        }
    }

    /**
     * Plays matches for the current calendar week.
     * Does NOT filter displayed fixtures by week — all upcoming are visible.
     */
    fun advanceWeek() {
        viewModelScope.launch {
            val club = userClub ?: return@launch

            val currentWeek = calendar.getCurrentWeek()

            val allFixtures = repository.getFixturesForLeague(club.league)

            // Simulate only matches of the current week
            val matchesThisWeek = allFixtures.filter { it.week == currentWeek && !it.played }
            if (matchesThisWeek.isNotEmpty()) {
                val simulated = FixtureGenerator.simulateMatches(matchesThisWeek)
                simulated.forEach { repository.updateMatch(it) }
            }

            // Update state: show all fixtures for this club, sorted by date
            val updated = repository.getFixturesForLeague(club.league)
            _fixtures.value = updated
                .filter { it.homeClubName == club.name || it.awayClubName == club.name }
                .sortedBy { LocalDate.parse(it.date) }

            calendar.advanceWeek() // advance the calendar
        }
    }

    /** Pure deterministic date generator for fixture creation */
    private fun generateDateForWeek(week: Int): String {
        val start = LocalDate.parse("2025-09-06")
        return start.plusWeeks((week - 1).toLong()).toString()
    }

    fun getPlayerWeek(): Int = calendar.getCurrentWeek()
}
