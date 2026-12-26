package dev.barrikeit.chess.ui.games.controller

import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.board.Square
import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.domain.model.moves.Promotion
import dev.barrikeit.chess.domain.model.moves.targetPositions
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.PromotionState
import timber.log.Timber

class GameController(
    val getGameScreenState: () -> GameScreenState,
    val setGameScreenState: ((GameScreenState) -> Unit)? = null,
) {
    private val gameScreenState: GameScreenState
        get() = getGameScreenState()

    private val gameSnapshotState: GameSnapshotState
        get() = gameScreenState.gameState.currentSnapshotState

    /**
     * Online play: when set, only this side can be moved from this device. The other side's moves
     * arrive through [applyRemoteMove]. Null (the default) lets whoever is to move play.
     */
    var playerSide: Side? = null

    /** Called with every move made on the board by the user (not with [applyRemoteMove]'s). */
    var onMoveMade: ((BoardMove) -> Unit)? = null

    private var applyingRemoteMove = false

    private fun isPlayersTurn() = playerSide == null || playerSide == gameSnapshotState.turn

    val toMove: Side
        get() = gameSnapshotState.turn

    fun reset(
        gameSnapshotState: GameSnapshotState = GameSnapshotState(),
        gameMetaData: GameMetaData = GameMetaData.createWithDefaults()
    ) {
        setGameScreenState?.invoke(
            GameScreenEventHandler(
                gameScreenState,
                GameScreenEvent.ResetTo(gameSnapshotState, gameMetaData)
            )
        )
    }

    private fun square(position: Position): Square =
        gameSnapshotState.board[position]

    private fun Position.hasOwnPiece() =
        square(this).hasPiece(gameSnapshotState.turn)

    fun onClick(position: Position) {
        if (gameSnapshotState.gameStatus != GameStatus.IN_PROGRESS || !isPlayersTurn())
            return
        // While browsing history (not at the latest move) the board is read-only.
        if (gameScreenState.gameState.hasNextIndex)
            return
        if (position.hasOwnPiece()) {
            toggleSelectPosition(position)
        } else if (canMoveTo(position)) {
            val selectedPosition = gameScreenState.gameUiState.selectedPosition
            requireNotNull(selectedPosition)
            applyMove(selectedPosition, position)
        }
    }

    /** Whether the piece on [position] can be picked up: it's yours, it's your turn, game live. */
    fun canDrag(position: Position): Boolean =
        gameSnapshotState.gameStatus == GameStatus.IN_PROGRESS &&
                isPlayersTurn() &&
                !gameScreenState.gameState.hasNextIndex &&
                position.hasOwnPiece()

    /**
     * A dragged piece was dropped on [to]. Returns whether it was a legal move (a promotion
     * counts: the piece choice is asked for next).
     */
    fun onDrop(from: Position, to: Position): Boolean {
        if (!canDrag(from)) return false
        if (gameSnapshotState.legalMovesFrom(from).none { it.to == to }) return false
        applyMove(from, to)
        return true
    }

    private fun toggleSelectPosition(position: Position) {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.ToggleSelectPosition(position))
        )
    }

    private fun canMoveTo(position: Position) =
        position in gameScreenState.gameUiState.possibleMoves().targetPositions()

    fun applyMove(from: Position, to: Position) {
        val boardMove = findBoardMove(from, to) ?: return
        applyMove(boardMove)
    }

    private fun applyMove(boardMove: BoardMove) {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.ApplyMove(boardMove))
        )
        if (!applyingRemoteMove) onMoveMade?.invoke(boardMove)
    }

    /**
     * Plays a move that happened elsewhere (the opponent's, as the server reports it), jumping to
     * the latest position first if the user was browsing the history. [promotion] is the piece a
     * pawn turns into. Returns false if the move isn't legal here, i.e. we are out of sync.
     */
    fun applyRemoteMove(from: Position, to: Position, promotion: Piece? = null): Boolean {
        if (gameScreenState.gameState.hasNextIndex) {
            goToMove(gameScreenState.gameState.states.lastIndex - 1)
        }
        val candidates = gameSnapshotState.legalMovesFrom(from).filter { it.to == to }
        val move = when {
            promotion == null -> candidates.singleOrNull()
            else -> candidates.find { (it.consequence as? Promotion)?.piece?.let { p -> p::class == promotion::class } == true }
        } ?: return false
        applyingRemoteMove = true
        try {
            applyMove(move)
        } finally {
            applyingRemoteMove = false
        }
        return true
    }

    fun moves(): List<BoardMove> {
        return gameSnapshotState.board.pieces.values.flatMap { piece ->
            piece.pseudoLegalMoves(gameSnapshotState, false)
        }
    }

    fun moves(side: Side): List<BoardMove> {
        return moves().filter { it.piece.side == side }
    }

    private fun findBoardMove(from: Position, to: Position): BoardMove? {
        val legalMoves = gameSnapshotState
            .legalMovesFrom(from)
            .filter { it.to == to }

        return when {
            legalMoves.isEmpty() -> {
                Timber.tag("Chess").w("No legal move exists between %s -> %s", from, to)
                null
            }

            legalMoves.size == 1 -> {
                legalMoves.first()
            }

            legalMoves.all { it.consequence is Promotion } -> {
                handlePromotion(to, legalMoves)
            }

            else -> {
                Timber.tag("Chess")
                    .w("Ambiguous legal moves for %s -> %s: %s", from, to, legalMoves)
                null
            }
        }
    }

    private fun handlePromotion(at: Position, legalMoves: List<BoardMove>): BoardMove? {
        var promotionState = gameScreenState.promotionState
        if (setGameScreenState == null && promotionState == PromotionState.None) {
            promotionState = PromotionState.ContinueWith(Queen(gameSnapshotState.turn))
        }

        when (val promotion = promotionState) {
            is PromotionState.None -> {
                setGameScreenState?.invoke(
                    GameScreenEventHandler(gameScreenState, GameScreenEvent.RequestPromotion(at))
                )
            }

            is PromotionState.Await -> {
                throw IllegalStateException()
            }

            is PromotionState.ContinueWith -> {
                return legalMoves.find { move ->
                    (move.consequence as Promotion).let {
                        it.piece::class == promotion.piece::class
                    }
                }
            }
        }
        return null
    }

    fun onPromotionPieceSelected(piece: Piece) {
        val state = gameScreenState.promotionState
        if (state !is PromotionState.Await) error("Not in expected state: $state")
        val position = state.position
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.PromoteTo(piece))
        )
        onClick(position)
    }

    fun onPromotionCancelled() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.CancelPromotion)
        )
    }

    /** Ends the live game with [status] (resignation, agreed draw...) and keeps the board. */
    fun endGame(status: GameStatus) {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.EndGame(status))
        )
    }

    fun undoMove() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.UndoMove)
        )
    }

    fun stepForward() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.StepForward)
        )
    }

    fun stepBackward() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.StepBackward)
        )
    }

    fun goToMove(index: Int) {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.GoToMove(index))
        )
    }

    fun openGameDialog() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.OpenGameDialog)
        )
    }

    fun closeGameDialog() {
        setGameScreenState?.invoke(
            GameScreenEventHandler(gameScreenState, GameScreenEvent.CloseGameDialog)
        )
    }
}
