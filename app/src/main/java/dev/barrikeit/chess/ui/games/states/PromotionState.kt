package dev.barrikeit.chess.ui.games.states

import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Piece

sealed class PromotionState {
    object None : PromotionState()
    data class Await(val position: Position) : PromotionState()
    data class ContinueWith(val piece: Piece) : PromotionState()
}
