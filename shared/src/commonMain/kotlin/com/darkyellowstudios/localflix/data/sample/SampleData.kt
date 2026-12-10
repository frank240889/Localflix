package com.darkyellowstudios.localflix.data.sample

import com.darkyellowstudios.localflix.model.AppError
import com.darkyellowstudios.localflix.model.Movie
import com.darkyellowstudios.localflix.model.UserProfile
import kotlinx.coroutines.delay

/**
 * Placeholder data behind the same suspend calls the real repositories will answer:
 * sign-in in Phase 2, profiles in Phase 2, movies in Phases 3–4. The short delay makes
 * the loading state visible.
 */
object SampleData {
    /** Also used directly by Compose previews. */
    val movieList = listOf(
        Movie("1", "Neon Horizon", 2024, "PG-13", "2h 10m", 8.4, "SCI-FI", "A journey into the neon future.", "", emptyList()),
        Movie("2", "Velocity", 2023, "R", "1h 45m", 7.9, "ACTION", "Fast cars and high stakes.", "", emptyList()),
        Movie("3", "The Corridor", 2024, "PG-13", "1h 55m", 8.1, "THRILLER", "An endless hallway of mystery.", "", emptyList()),
        Movie("4", "Shattered Glass", 2022, "PG-13", "2h 05m", 7.5, "MYSTERY", "Breaking the silence.", "", emptyList()),
        Movie("5", "Sentient", 2025, "R", "2h 15m", 9.0, "SCI-FI", "When machines wake up.", "", emptyList()),
        Movie("6", "Apex", 2023, "PG-13", "1h 50m", 8.2, "ACTION", "Survival of the fittest.", "", emptyList()),
    )

    val profileList = listOf(
        UserProfile("1", "Dad", ""),
        UserProfile("2", "Mom", ""),
        UserProfile("3", "Kids", ""),
        UserProfile("4", "Add Profile", "", isAddProfile = true),
    )

    private const val LATENCY_MS = 400L

    /** Any username with a password signs in; a blank one fails like a wrong password. */
    suspend fun signIn(username: String, password: String) {
        delay(LATENCY_MS)
        if (username.isBlank() || password.isBlank()) throw AppError.WrongCredentials()
    }

    suspend fun profiles(): List<UserProfile> = profileList.also { delay(LATENCY_MS) }

    suspend fun movies(): List<Movie> = movieList.also { delay(LATENCY_MS) }

    suspend fun movie(id: String): Movie {
        delay(LATENCY_MS)
        return movieList.firstOrNull { it.id == id } ?: throw AppError.ServerError(404)
    }
}
