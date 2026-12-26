package dev.barrikeit.chess.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.game.OnlineGameRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Whether the signed-in player is in the middle of an online game. The server allows one at a
 * time, so while there is one Home offers "Resume game" instead of starting anything else.
 */
@HiltViewModel
class ActiveGameViewModel @Inject constructor(
    private val repository: OnlineGameRepository,
) : ViewModel() {

    var hasActiveGame by mutableStateOf(false)
        private set

    /** Asks the server; called whenever Home comes back to the front. A guest has no game. */
    fun refresh() {
        if (repository.username == null) {
            hasActiveGame = false
            return
        }
        viewModelScope.launch { hasActiveGame = repository.activeGameId() != null }
    }
}
