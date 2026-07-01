package dev.barrikeit.chess.ui.games

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import javax.inject.Inject

/**
 * Owns the game state so it survives configuration changes and process death.
 * The screen observes [state] and drives the game through [gameController].
 */
@HiltViewModel
class GameScreenViewModel @Inject constructor() : ViewModel() {

    private val _state = mutableStateOf(GameScreenState())
    val state: State<GameScreenState> = _state

    val gameController = GameController(
        getGameScreenState = { _state.value },
        setGameScreenState = { _state.value = it },
    )
}
