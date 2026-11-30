package com.darkyellowstudios.localflix.ui.components

import com.darkyellowstudios.localflix.model.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class StateViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsAtOnceAndShowsLoadingFirst() = runTest(dispatcher) {
        val vm = StateViewModel { "movies" }
        assertNull(vm.state.value)

        dispatcher.scheduler.runCurrent()
        assertEquals(UiState.Content("movies"), vm.state.value)
    }

    @Test
    fun errorThenRetryLoadsAgain() = runTest(dispatcher) {
        var calls = 0
        val vm = StateViewModel { if (++calls == 1) throw AppError.Timeout() else "movies" }
        advanceUntilIdle()
        assertIs<AppError.Timeout>(assertIs<UiState.Error>(vm.state.value).error)

        vm.retry()
        advanceUntilIdle()
        assertEquals(UiState.Content("movies"), vm.state.value)
    }

    @Test
    fun withoutLoadStaysIdleUntilRunAndRetryRepeatsTheLastRun() = runTest(dispatcher) {
        val vm = StateViewModel<Int>()
        vm.retry()
        advanceUntilIdle()
        assertNull(vm.state.value)

        var calls = 0
        vm.run { ++calls }
        advanceUntilIdle()
        vm.retry()
        advanceUntilIdle()
        assertEquals(UiState.Content(2), vm.state.value)
    }

    @Test
    fun unexpectedExceptionsBecomeUnknown() = runTest(dispatcher) {
        val vm = StateViewModel<Int> { error("boom") }
        advanceUntilIdle()
        assertIs<AppError.Unknown>(assertIs<UiState.Error>(vm.state.value).error)
    }
}
