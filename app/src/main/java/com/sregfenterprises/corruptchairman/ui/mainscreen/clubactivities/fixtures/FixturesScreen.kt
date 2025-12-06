package com.sregfenterprises.corruptchairman.ui.mainscreen.clubactivities.fixtures

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sregfenterprises.corruptchairman.calendar.GameCalendarManager
import com.sregfenterprises.corruptchairman.data.ClubRepository
import com.sregfenterprises.corruptchairman.model.Club
import com.sregfenterprises.corruptchairman.viewmodel.FixturesViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FixturesScreen(
    repository: ClubRepository,
    myClub: Club,
    calendar: GameCalendarManager,
    onBack: () -> Unit
) {
    // ViewModel with calendar injected
    val fixturesViewModel: FixturesViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(FixturesViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return FixturesViewModel(repository, calendar) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    )

    val fixtures by fixturesViewModel.fixtures.collectAsState()

    // Load all fixtures for the user's club
    LaunchedEffect(myClub) {
        fixturesViewModel.loadFixtures(myClub)
    }

    val currentWeek = calendar.getCurrentWeek()

    // Formatter matching your FixtureGenerator format "Sat 06.09.2025 16:00"
    val formatter = DateTimeFormatter.ofPattern("EEE dd.MM.yyyy HH:mm", Locale.ENGLISH)

    // Sort fixtures chronologically by parsing the date/time
    val sortedFixtures = fixtures.sortedBy { LocalDateTime.parse(it.date, formatter) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        // Back button
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Current week display
        Text(
            "Current Week: $currentWeek",
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Show all fixtures for this club (no week filtering)
        if (sortedFixtures.isEmpty()) {
            Text(
                "No fixtures available.",
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn {
                itemsIndexed(sortedFixtures) { _, match ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${match.date} — ${match.homeClubName} vs ${match.awayClubName}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        val score = if (match.played) {
                            "${match.homeGoals} - ${match.awayGoals}"
                        } else {
                            "-  -"
                        }
                        Text(score, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
