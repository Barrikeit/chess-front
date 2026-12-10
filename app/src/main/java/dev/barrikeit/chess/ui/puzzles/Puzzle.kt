package dev.barrikeit.chess.ui.puzzles

import dev.barrikeit.chess.domain.model.board.Board
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.King
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.states.GameSnapshotState

/** How many puzzle slots the puzzle grid shows, regardless of how many are actually authored. */
const val PUZZLE_COUNT = 50

/** A single move of a puzzle solution, expressed as the squares the player must play. */
data class PuzzleMove(val from: Position, val to: Position)

/**
 * A puzzle is a starting position plus the line of moves that solves it.
 * For now solutions are the player's moves only (single-side puzzles such as "mate in one").
 */
data class Puzzle(
    val id: Int,
    val description: String,
    val initialState: GameSnapshotState,
    val solution: List<PuzzleMove>,
    /**
     * The opponent's intro move, played automatically a moment after the puzzle is shown.
     * The [initialState] is therefore the position *before* this move (opponent to move),
     * and after it the player is to move and the [solution] begins.
     */
    val setupMove: PuzzleMove? = null,
)

/** Registry of the puzzles that have been authored. Only puzzle 1 exists so far. */
object Puzzles {

    // Puzzle 1 — back-rank mate in one: White plays Re1-e8#.
    // Intro: Black walks the king from h8 to g8, then it's White to mate.
    private val puzzleOne = Puzzle(
        id = 1,
        description = "White to move. Mate in one.",
        initialState = GameSnapshotState(
            board = Board(
                pieces = mapOf(
                    Position.H8 to King(Side.BLACK),
                    Position.F7 to Pawn(Side.BLACK),
                    Position.G7 to Pawn(Side.BLACK),
                    Position.H7 to Pawn(Side.BLACK),
                    Position.E1 to Rook(Side.WHITE),
                    Position.G1 to King(Side.WHITE),
                )
            ),
            turn = Side.BLACK,
        ),
        setupMove = PuzzleMove(Position.H8, Position.G8),
        solution = listOf(PuzzleMove(Position.E1, Position.E8)),
    )

    // Puzzle 2 — mate in two. White: 1.Qxf7+ Kh8 2.Qf8#.
    // The bishop on c4 defends f7 so the king cannot capture the queen, forcing 1...Kh8.
    private val puzzleTwo = Puzzle(
        id = 2,
        description = "White to move. Mate in two.",
        initialState = GameSnapshotState(
            board = Board(
                pieces = mapOf(
                    Position.H8 to King(Side.BLACK),
                    Position.F7 to Pawn(Side.BLACK),
                    Position.G7 to Pawn(Side.BLACK),
                    Position.H7 to Pawn(Side.BLACK),
                    Position.H5 to Queen(Side.WHITE),
                    Position.C4 to Bishop(Side.WHITE),
                    Position.G1 to King(Side.WHITE),
                )
            ),
            turn = Side.BLACK,
        ),
        setupMove = PuzzleMove(Position.H8, Position.G8),
        solution = listOf(
            PuzzleMove(Position.H5, Position.F7), // 1. Qxf7+
            PuzzleMove(Position.G8, Position.H8), // 1... Kh8 (forced, played automatically)
            PuzzleMove(Position.F7, Position.F8), // 2. Qf8#
        ),
    )

    // Puzzle 3 — Black to move, mate in two. Black: 1...Qxf2+ 2.Kh1 Qf1#.
    // The bishop on c5 defends f2 so the king cannot capture the queen, forcing 2.Kh1.
    // Intro: White (the only legal move) plays Kh1-g1, then it's Black to mate.
    private val puzzleThree = Puzzle(
        id = 3,
        description = "Black to move. Mate in two.",
        initialState = GameSnapshotState(
            board = Board(
                pieces = mapOf(
                    Position.H1 to King(Side.WHITE),
                    Position.F2 to Pawn(Side.WHITE),
                    Position.G2 to Pawn(Side.WHITE),
                    Position.H2 to Pawn(Side.WHITE),
                    Position.H4 to Queen(Side.BLACK),
                    Position.C5 to Bishop(Side.BLACK),
                    Position.G8 to King(Side.BLACK),
                )
            ),
            turn = Side.WHITE,
        ),
        setupMove = PuzzleMove(Position.H1, Position.G1),
        solution = listOf(
            PuzzleMove(Position.H4, Position.F2), // 1... Qxf2+
            PuzzleMove(Position.G1, Position.H1), // 2. Kh1 (forced, played automatically)
            PuzzleMove(Position.F2, Position.F1), // 2... Qf1#
        ),
    )

    private val byId: Map<Int, Puzzle> =
        listOf(puzzleOne, puzzleTwo, puzzleThree).associateBy { it.id }

    fun byId(id: Int): Puzzle? = byId[id]
}
