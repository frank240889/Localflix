package com.darkyellowstudios.localflix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darkyellowstudios.localflix.model.AppError
import com.darkyellowstudios.localflix.ui.theme.IndustrialBlack
import com.darkyellowstudios.localflix.ui.theme.IndustrialLead
import com.darkyellowstudios.localflix.ui.theme.IndustrialObsidian
import com.darkyellowstudios.localflix.ui.theme.IndustrialSlate
import com.darkyellowstudios.localflix.ui.theme.IndustrialWhite
import com.darkyellowstudios.localflix.ui.theme.IndustrialYellow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import com.darkyellowstudios.localflix.ui.theme.IndustrialCinemaTheme

/** What a screen that loads data is showing. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val error: AppError) : UiState<Nothing>
}

/** Runs [block] and wraps the outcome as [UiState.Content] or [UiState.Error]. */
suspend fun <T> loadState(block: suspend () -> T): UiState<T> = try {
    UiState.Content(block())
} catch (e: CancellationException) {
    throw e
} catch (e: AppError) {
    UiState.Error(e)
} catch (e: Exception) {
    UiState.Error(AppError.Unknown(e))
}

/**
 * Holds one screen's [UiState] across recomposition and rotation. With [load] it starts
 * loading at once (Home, Details); without it the state stays null until [run] (Login).
 */
class StateViewModel<T>(load: (suspend () -> T)? = null) : ViewModel() {
    private val mutableState = MutableStateFlow<UiState<T>?>(null)
    val state: StateFlow<UiState<T>?> = mutableState.asStateFlow()
    private var last = load
    private var job: Job? = null

    init {
        retry()
    }

    /** Runs [block], replacing one still running, and keeps it for [retry]. */
    fun run(block: suspend () -> T) {
        last = block
        retry()
    }

    fun retry() {
        val block = last ?: return
        job?.cancel()
        job = viewModelScope.launch {
            mutableState.value = UiState.Loading
            mutableState.value = loadState(block)
        }
    }
}

/**
 * Shows a spinner (also before anything started), the error screen with Retry and an
 * optional second way out, or [content], depending on [state].
 */
@Composable
fun <T> StateContent(
    state: UiState<T>?,
    onRetry: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    content: @Composable (T) -> Unit,
) {
    when (state) {
        null, UiState.Loading -> Box(Modifier.fillMaxSize().background(IndustrialObsidian), Alignment.Center) {
            CircularProgressIndicator(color = IndustrialYellow)
        }
        is UiState.Error -> ErrorScreen(state.error, onRetry, secondaryLabel, onSecondary)
        is UiState.Content -> content(state.data)
    }
}

/** Full-screen error: what happened, a Retry button and an optional second way out. */
@Composable
fun ErrorScreen(
    error: AppError,
    onRetry: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    val (title, message) = error.userMessage()
    Column(
        modifier = Modifier.fillMaxSize().background(IndustrialObsidian).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = IndustrialWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(message, color = IndustrialSlate, fontSize = 15.sp, textAlign = TextAlign.Center)
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = IndustrialYellow, contentColor = IndustrialBlack),
        ) { Text("Retry", fontWeight = FontWeight.Bold) }
        if (secondaryLabel != null) {
            TextButton(onClick = onSecondary) { Text(secondaryLabel, color = IndustrialWhite) }
        }
    }
}

/** Thin banner over content that stays on screen, e.g. "Reconnecting…". */
@Composable
fun RetryBanner(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().background(IndustrialLead).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, color = IndustrialWhite, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text("Retry", color = IndustrialYellow, fontWeight = FontWeight.Bold) }
        }
    }
}

/** Title and explanation shown to the user; every message says what to do next. */
fun AppError.userMessage(): Pair<String, String> = when (this) {
    is AppError.NoNetwork -> "No network" to "Connect to your home Wi-Fi, then try again."
    is AppError.ServerUnreachable -> "Can't reach the server" to "Check that your Jellyfin server is on and on the same network."
    is AppError.Timeout -> "The server is taking too long" to "It may be busy. Try again in a moment."
    is AppError.Unauthorized -> "Signed out" to "Your session ended. Choose your profile to sign in again."
    is AppError.WrongCredentials -> "Wrong password" to "Check the password and try again."
    is AppError.ServerError -> "Server problem" to "The server returned an error ($status). Try again later."
    is AppError.PlaybackFailed -> "Can't play this title" to "Try again, or pick something else."
    is AppError.Unknown -> "Something went wrong" to "Try again. If it keeps happening, restart the app."
}

@Preview
@Composable
private fun StateContentLoadingPreview() = IndustrialCinemaTheme { StateContent<Unit>(UiState.Loading, onRetry = {}) {} }

@Preview
@Composable
private fun ErrorScreenPreview() = IndustrialCinemaTheme {
    ErrorScreen(AppError.ServerUnreachable(), onRetry = {}, secondaryLabel = "Back")
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0D0D)
@Composable
private fun RetryBannerPreview() = IndustrialCinemaTheme {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RetryBanner("No network. Reconnecting…")
        RetryBanner("Couldn't load this row.", onRetry = {})
    }
}
