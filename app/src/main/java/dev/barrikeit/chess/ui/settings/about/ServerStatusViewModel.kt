package dev.barrikeit.chess.ui.settings.about

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.info.ServerStatus
import dev.barrikeit.chess.api.info.ServerStatusRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerStatusUiState(
    val loading: Boolean = false,
    val servers: List<ServerStatus> = emptyList(),
)

@HiltViewModel
class ServerStatusViewModel @Inject constructor(
    private val repository: ServerStatusRepository,
) : ViewModel() {

    var uiState by mutableStateOf(ServerStatusUiState())
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = uiState.copy(loading = true)
        viewModelScope.launch {
            // Query both servers concurrently.
            val rest = async { repository.restStatus() }
            val ws = async { repository.wsStatus() }
            uiState =
                ServerStatusUiState(loading = false, servers = listOf(rest.await(), ws.await()))
        }
    }
}
