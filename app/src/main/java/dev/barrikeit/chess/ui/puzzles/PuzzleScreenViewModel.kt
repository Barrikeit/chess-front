package dev.barrikeit.chess.ui.puzzles

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import javax.inject.Inject

enum class PuzzleStatus {
    /** Puzzle loaded, waiting for the player's move. */
    IN_PROGRESS,

    /** The player played a legal but incorrect move. */
    WRONG,

    /** The whole solution line has been played. */
    SOLVED,

    /** No puzzle is authored for the requested number yet. */
    UNAVAILABLE,
}

/**
 * Drives a single puzzle. Seeds the board with the puzzle's position and validates each
 * player move against the puzzle's solution line.
 */
@HiltViewModel
class PuzzleScreenViewModel @Inject constructor() : ViewModel() {

    private val _state = mutableStateOf(GameScreenState())
    val state: State<GameScreenState> = _state

    private val _status = mutableStateOf(PuzzleStatus.IN_PROGRESS)
    val status: State<PuzzleStatus> = _status

    // Snapshot-backed so the UI recomposes when the loaded puzzle changes.
    private val _puzzle = mutableStateOf<Puzzle?>(null)

    /**
     * Index into the puzzle's solution line, which is a full sequence of plies:
     * even indices (0, 2, …) are the player's moves, odd indices are the opponent's
     * scripted replies that the app plays automatically.
     */
    private var plyIndex = 0

    /** True while the app is auto-playing an opponent reply, so we don't re-validate it. */
    private var autoPlaying = false

    /** Whether the opponent's intro move has already been played for the current puzzle. */
    private var setupPlayed = false

    val currentPuzzle: Puzzle? get() = _puzzle.value

    val gameController = GameController(
        getGameScreenState = { _state.value },
        setGameScreenState = { onStateChanged(it) },
    )

    /** Loads (or reloads) the puzzle, showing the position with the opponent still to move. */
    fun load(puzzleId: Int) {
        val loaded = Puzzles.byId(puzzleId)
        _puzzle.value = loaded
        plyIndex = 0
        autoPlaying = false
        setupPlayed = false
        if (loaded == null) {
            _status.value = PuzzleStatus.UNAVAILABLE
            return
        }
        _status.value = PuzzleStatus.IN_PROGRESS
        gameController.reset(loaded.initialState)
    }

    /**
     * Plays the opponent's scripted intro move. The UI calls this shortly after [load] so the
     * player first sees the position and then the enemy move. Idempotent per load.
     */
    fun playSetup() {
        if (setupPlayed) return
        val setup = _puzzle.value?.setupMove ?: return
        setupPlayed = true
        autoPlaying = true
        gameController.applyMove(setup.from, setup.to)
        autoPlaying = false
    }

    /**
     * Reverts only the last (wrong) move so the player can retry that move from where they
     * were — rather than restarting the whole (possibly multi-move) puzzle.
     */
    fun retryWrongMove() {
        if (_status.value != PuzzleStatus.WRONG) return
        gameController.undoMove()
        _status.value = PuzzleStatus.IN_PROGRESS
    }

    private fun onStateChanged(newState: GameScreenState) {
        val previous = _state.value
        _state.value = newState

        if (autoPlaying) return
        val activePuzzle = _puzzle.value ?: return
        if (_status.value != PuzzleStatus.IN_PROGRESS) return

        // Only evaluate a genuinely new move (a state was appended). Stepping back/forward
        // through history changes the index but not the number of states, so it's ignored.
        val newMovePlayed = newState.gameState.states.size > previous.gameState.states.size
        if (newMovePlayed) {
            evaluatePlayerMove(activePuzzle, newState)
        }
    }

    private fun evaluatePlayerMove(activePuzzle: Puzzle, newState: GameScreenState) {
        val lastMove = newState.gameState.currentSnapshotState.lastMove?.boardMove ?: return
        val expected = activePuzzle.solution.getOrNull(plyIndex) ?: return

        val isCorrect = lastMove.from == expected.from && lastMove.to == expected.to
        if (!isCorrect) {
            _status.value = PuzzleStatus.WRONG
            return
        }

        plyIndex++
        if (plyIndex >= activePuzzle.solution.size) {
            _status.value = PuzzleStatus.SOLVED
            return
        }

        // The next ply is the opponent's scripted reply: play it for the user.
        playOpponentReply(activePuzzle)

        if (plyIndex >= activePuzzle.solution.size) {
            _status.value = PuzzleStatus.SOLVED
        }
    }

    private fun playOpponentReply(activePuzzle: Puzzle) {
        val reply = activePuzzle.solution.getOrNull(plyIndex) ?: return
        autoPlaying = true
        gameController.applyMove(reply.from, reply.to)
        autoPlaying = false
        plyIndex++
    }
}
