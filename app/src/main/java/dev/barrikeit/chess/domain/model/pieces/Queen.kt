package dev.barrikeit.chess.domain.model.pieces

import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.domain.model.moves.lineMoves
import dev.barrikeit.chess.ui.games.states.GameSnapshotState

class Queen(
    override val side: Side,
) : Piece {
    override val value: Int = 9
    override val asset: Int =
        when (side) {
            Side.WHITE -> dev.barrikeit.chess.R.drawable.ic_queen_white
            Side.BLACK -> dev.barrikeit.chess.R.drawable.ic_queen_black
        }
    override val textSymbol: String =
        when (side) {
            Side.WHITE -> Symbols.WHITE_QUEEN.fenSymbol
            Side.BLACK -> Symbols.BLACK_QUEEN.fenSymbol
        }
    override val symbol: String =
        when (side) {
            Side.WHITE -> Symbols.WHITE_QUEEN.fanSymbol
            Side.BLACK -> Symbols.BLACK_QUEEN.fanSymbol
        }

    override fun pseudoLegalMoves(
        gameSnapshotState: GameSnapshotState,
        check: Boolean
    ): List<BoardMove> = lineMoves(gameSnapshotState, directions)

    companion object {
        val directions = Bishop.offsets + Rook.offsets
    }
}
