package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.domain.model.board.Coordinate
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.GameUiState

data class BoardProperties(
    val fromState: GameSnapshotState,
    val toState: GameSnapshotState,
    val gameUiState: GameUiState,
    val isFlipped: Boolean,
    /** A tap on [Position] (select a piece, or move the selected piece there). */
    val onClick: (Position) -> Unit,
    /** Whether the piece on [Position] may be picked up right now. */
    val canDrag: (Position) -> Boolean,
    /** A piece was dropped on another square. Returns false when the drop isn't a legal move. */
    val onDrop: (from: Position, to: Position) -> Boolean,
    val squareSize: Dp = 0.dp,
)

/**
 * The piece currently held by the finger. All offsets are in dp (the same unit the pieces'
 * animated offsets use), measured from the board's top-left corner to the piece's top-left.
 */
@Stable
class PieceDrag {
    var piece: Piece? by mutableStateOf(null)
    var offset: Offset by mutableStateOf(Offset.Zero)

    /** The legal square the piece would land on if released now (null = back where it started). */
    var hover: Position? by mutableStateOf(null)

    /** Finger velocity (dp/s) at release; consumed by the piece's settle spring. */
    var releaseVelocity: Offset = Offset.Zero
}

data class SquareProperties(
    val position: Position,
    val isHighlighted: Boolean,
    val isCheck: Boolean,
    val isPossibleMove: Boolean,
    val isPossibleCapture: Boolean,
    val boardProperties: BoardProperties
) {
    val coordinate: Coordinate =
        position.toCoordinate(boardProperties.isFlipped)

    val sizeModifier: Modifier
        get() = Modifier.size(boardProperties.squareSize)
}
