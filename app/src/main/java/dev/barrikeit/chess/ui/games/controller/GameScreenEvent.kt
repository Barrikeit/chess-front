package dev.barrikeit.chess.ui.games.controller

import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameSnapshotState

sealed interface GameScreenEvent {
    object StepForward : GameScreenEvent
    object StepBackward : GameScreenEvent
    class GoToMove(val moveIndex: Int) : GameScreenEvent
    class ResetTo(val gameSnapshotState: GameSnapshotState, val gameMetaData: GameMetaData) :
        GameScreenEvent

    class ToggleSelectPosition(val position: Position) : GameScreenEvent
    class ApplyMove(val boardMove: BoardMove) : GameScreenEvent
    object UndoMove : GameScreenEvent
    object OpenGameDialog : GameScreenEvent
    object CloseGameDialog : GameScreenEvent
    class RequestPromotion(val at: Position) : GameScreenEvent
    class PromoteTo(val piece: Piece) : GameScreenEvent
    object CancelPromotion : GameScreenEvent
    class EndGame(val status: GameStatus) : GameScreenEvent
}