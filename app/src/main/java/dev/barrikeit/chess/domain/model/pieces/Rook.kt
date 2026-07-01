package dev.barrikeit.chess.domain.model.pieces

import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.domain.model.moves.lineMoves
import dev.barrikeit.chess.ui.games.states.GameSnapshotState

class Rook(
    override val side: Side,
) : Piece {
    override val value: Int = 5
    override val asset: Int =
        when (side) {
            Side.WHITE -> dev.barrikeit.chess.R.drawable.ic_rook_white
            Side.BLACK -> dev.barrikeit.chess.R.drawable.ic_rook_black
        }
    override val textSymbol: String =
        when (side) {
            Side.WHITE -> Symbols.WHITE_ROOK.fenSymbol
            Side.BLACK -> Symbols.BLACK_ROOK.fenSymbol
        }
    override val symbol: String =
        when (side) {
            Side.WHITE -> Symbols.WHITE_ROOK.fanSymbol
            Side.BLACK -> Symbols.BLACK_ROOK.fanSymbol
        }

    override fun pseudoLegalMoves(
        gameSnapshotState: GameSnapshotState,
        check: Boolean
    ): List<BoardMove> = lineMoves(gameSnapshotState, offsets)

    companion object {
        val offsets = listOf(
            Offset.UP,
            Offset.DOWN,
            Offset.LEFT,
            Offset.RIGHT
        )
    }
}