package com.indiawords.shabda.engine

import com.indiawords.shabda.engine.dictionary.WordValidator
import kotlin.random.Random

data class GridPosition(
    val row: Int,
    val col: Int,
)

data class WeightedLetter(
    val letter: Char,
    val weight: Int,
)

data class SelectionState(
    val positions: List<GridPosition>,
    val word: String,
)

data class WordValidationResult(
    val word: String,
    val positions: List<GridPosition>,
    val isValid: Boolean,
    val reason: String? = null,
)

data class TileFall(
    val letter: Char,
    val from: GridPosition,
    val to: GridPosition,
)

data class TileSpawn(
    val letter: Char,
    val to: GridPosition,
    val sourceRow: Int,
)

class LetterGrid(
    val rows: Int,
    val cols: Int,
    initialValues: List<List<Char?>>,
) {
    private val cells: MutableList<MutableList<Char?>> =
        initialValues.map { row -> row.toMutableList() }.toMutableList()

    init {
        require(rows > 0) { "rows must be greater than 0" }
        require(cols > 0) { "cols must be greater than 0" }
        require(initialValues.size == rows) { "initialValues row count must match rows" }
        require(initialValues.all { it.size == cols }) { "every row must contain $cols cells" }
    }

    operator fun get(position: GridPosition): Char? = cells[position.row][position.col]

    operator fun set(position: GridPosition, value: Char?) {
        cells[position.row][position.col] = value
    }

    fun snapshot(): List<List<Char?>> = cells.map { it.toList() }

    fun isInside(position: GridPosition): Boolean {
        return position.row in 0 until rows && position.col in 0 until cols
    }
}

class GameEngine(
    rows: Int = 6,
    cols: Int = 6,
    dictionary: Set<String> = emptySet(),
    private val wordValidator: WordValidator? = null,
    private val minWordLength: Int = 3,
    letterWeights: List<WeightedLetter> = defaultEnglishLetterWeights(),
    private val random: Random = Random.Default,
    initialGrid: List<List<Char?>>? = null,
) {
    private val normalizedDictionary = dictionary.map { it.trim().uppercase() }.toSet()
    private val validatedLetterWeights = letterWeights.also { weights ->
        require(weights.isNotEmpty()) { "letterWeights cannot be empty" }
        require(weights.all { it.weight > 0 }) { "all letter weights must be positive" }
    }
    private val totalWeight = validatedLetterWeights.sumOf { it.weight }
    private val selectionPath = mutableListOf<GridPosition>()

    private val grid = LetterGrid(
        rows = rows,
        cols = cols,
        initialValues = initialGrid ?: List(rows) {
            List(cols) { generateRandomLetter() }
        },
    )

    init {
        require(minWordLength > 0) { "minWordLength must be greater than 0" }
    }

    fun currentGrid(): List<List<Char?>> = grid.snapshot()

    fun currentSelection(): List<GridPosition> = selectionPath.toList()

    fun currentWord(): String = buildWord(selectionPath)

    fun isCurrentSelectionPrefix(): Boolean {
        val word = currentWord()
        return when {
            word.isBlank() -> false
            wordValidator != null -> wordValidator.hasPrefix(word)
            normalizedDictionary.isNotEmpty() -> normalizedDictionary.any { candidate -> candidate.startsWith(word) }
            else -> true
        }
    }

    fun resetSelection() {
        selectionPath.clear()
    }

    fun selectTile(position: GridPosition): SelectionState {
        if (!grid.isInside(position) || grid[position] == null) {
            return SelectionState(
                positions = selectionPath.toList(),
                word = currentWord(),
            )
        }

        if (selectionPath.isEmpty()) {
            selectionPath += position
            return SelectionState(selectionPath.toList(), currentWord())
        }

        val last = selectionPath.last()

        when {
            position == last -> Unit
            selectionPath.size > 1 && position == selectionPath[selectionPath.lastIndex - 1] -> {
                selectionPath.removeAt(selectionPath.lastIndex)
            }
            selectionPath.contains(position) -> Unit
            areAdjacent(last, position) -> selectionPath += position
        }

        return SelectionState(
            positions = selectionPath.toList(),
            word = currentWord(),
        )
    }

    fun validateWord(): WordValidationResult {
        val positions = selectionPath.toList()
        val word = buildWord(positions)

        if (positions.size < minWordLength) {
            return WordValidationResult(
                word = word,
                positions = positions,
                isValid = false,
                reason = "Word is shorter than $minWordLength letters",
            )
        }

        val wordExists = when {
            wordValidator != null -> wordValidator.contains(word)
            normalizedDictionary.isNotEmpty() -> word in normalizedDictionary
            else -> true
        }

        if (!wordExists) {
            return WordValidationResult(
                word = word,
                positions = positions,
                isValid = false,
                reason = "Word not found in dictionary",
            )
        }

        return WordValidationResult(
            word = word,
            positions = positions,
            isValid = true,
        )
    }

    fun clearTiles(positions: List<GridPosition> = selectionPath): List<GridPosition> {
        val cleared = mutableListOf<GridPosition>()

        positions.forEach { position ->
            if (grid.isInside(position) && grid[position] != null) {
                grid[position] = null
                cleared += position
            }
        }

        if (positions == selectionPath) {
            resetSelection()
        }

        return cleared
    }

    fun applyGravity(): List<TileFall> {
        val falls = mutableListOf<TileFall>()

        for (col in 0 until grid.cols) {
            val survivingLetters = mutableListOf<Pair<Int, Char>>()

            for (row in grid.rows - 1 downTo 0) {
                val position = GridPosition(row, col)
                val letter = grid[position]
                if (letter != null) {
                    survivingLetters += row to letter
                }
            }

            var writeRow = grid.rows - 1
            survivingLetters.forEach { (fromRow, letter) ->
                val from = GridPosition(fromRow, col)
                val to = GridPosition(writeRow, col)

                grid[to] = letter
                if (from != to) {
                    falls += TileFall(letter = letter, from = from, to = to)
                }
                writeRow -= 1
            }

            while (writeRow >= 0) {
                grid[GridPosition(writeRow, col)] = null
                writeRow -= 1
            }
        }

        return falls
    }

    fun refillGrid(): List<TileSpawn> {
        val spawns = mutableListOf<TileSpawn>()

        for (col in 0 until grid.cols) {
            var sourceRow = -1
            for (row in 0 until grid.rows) {
                val position = GridPosition(row, col)
                if (grid[position] == null) {
                    val letter = generateRandomLetter()
                    grid[position] = letter
                    spawns += TileSpawn(
                        letter = letter,
                        to = position,
                        sourceRow = sourceRow,
                    )
                    sourceRow -= 1
                }
            }
        }

        return spawns
    }

    private fun buildWord(path: List<GridPosition>): String {
        return path.mapNotNull { position -> grid[position] }
            .joinToString(separator = "") { letter -> letter.toString() }
            .uppercase()
    }

    private fun generateRandomLetter(): Char {
        val pick = random.nextInt(totalWeight)
        var cumulativeWeight = 0

        validatedLetterWeights.forEach { weightedLetter ->
            cumulativeWeight += weightedLetter.weight
            if (pick < cumulativeWeight) {
                return weightedLetter.letter
            }
        }

        return validatedLetterWeights.last().letter
    }

    private fun areAdjacent(first: GridPosition, second: GridPosition): Boolean {
        val rowDistance = kotlin.math.abs(first.row - second.row)
        val colDistance = kotlin.math.abs(first.col - second.col)
        return rowDistance <= 1 && colDistance <= 1
    }

    companion object {
        fun defaultEnglishLetterWeights(): List<WeightedLetter> {
            return listOf(
                WeightedLetter('E', 12),
                WeightedLetter('T', 9),
                WeightedLetter('A', 8),
                WeightedLetter('O', 8),
                WeightedLetter('I', 7),
                WeightedLetter('N', 7),
                WeightedLetter('S', 6),
                WeightedLetter('H', 6),
                WeightedLetter('R', 6),
                WeightedLetter('D', 4),
                WeightedLetter('L', 4),
                WeightedLetter('C', 3),
                WeightedLetter('U', 3),
                WeightedLetter('M', 2),
                WeightedLetter('W', 2),
                WeightedLetter('F', 2),
                WeightedLetter('G', 2),
                WeightedLetter('Y', 2),
                WeightedLetter('P', 2),
                WeightedLetter('B', 1),
                WeightedLetter('V', 1),
                WeightedLetter('K', 1),
                WeightedLetter('J', 1),
                WeightedLetter('X', 1),
                WeightedLetter('Q', 1),
                WeightedLetter('Z', 1),
            )
        }
    }
}
