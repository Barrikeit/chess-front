package dev.barrikeit.chess.domain.model.pieces

import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.ui.games.states.GameSnapshotState

interface Piece {
    val side: Side
    val value: Int
    val asset: Int
    val symbol: String
    val textSymbol: String

    /**
     * List of all possible moves for this piece without applying pin / check constraints
     */
    fun pseudoLegalMoves(gameSnapshotState: GameSnapshotState, check: Boolean): List<BoardMove> =
        emptyList()
}