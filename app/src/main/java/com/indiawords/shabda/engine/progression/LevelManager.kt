package com.indiawords.shabda.engine.progression

enum class BadgeId {
    FUTURE_PRODIGY,
    MASTER_OF_WORDS,
}

data class BadgeDefinition(
    val id: BadgeId,
    val title: String,
    val unlockLevel: Int,
    val description: String,
)

data class LevelConfig(
    val id: String,
    val index: Int,
    val name: String,
    val difficulty: LevelDifficulty,
    val targetScore: Int,
    val minWordLength: Int,
    val moveLimit: Int,
    val rareLetterWeightBoost: Int = 0,
)

enum class LevelDifficulty {
    BEGINNER,
    EASY,
    MEDIUM,
    ADVANCED,
    EXPERT,
}

data class LevelResult(
    val levelIndex: Int,
    val score: Int,
    val wordsCleared: Int,
    val completed: Boolean,
)

data class PlayerProgress(
    val highestUnlockedLevel: Int = 1,
    val highestCompletedLevel: Int = 0,
    val bestScores: Map<Int, Int> = emptyMap(),
    val earnedBadges: Set<BadgeId> = emptySet(),
)

data class LevelCompletionSummary(
    val passed: Boolean,
    val updatedProgress: PlayerProgress,
    val unlockedBadges: List<BadgeDefinition>,
    val nextUnlockedLevel: Int,
)

class LevelManager(
    private val levelConfigs: List<LevelConfig> = sampleLevelConfigs(),
    private val badgeDefinitions: List<BadgeDefinition> = defaultBadges(),
) {
    private val levelsByIndex = levelConfigs.associateBy { it.index }

    init {
        require(levelConfigs.isNotEmpty()) { "levelConfigs cannot be empty" }
        require(levelConfigs.first().index == 1) { "level indexing must start at 1" }
        require(levelConfigs.zipWithNext().all { (left, right) -> right.index == left.index + 1 }) {
            "level indexes must be consecutive"
        }
    }

    fun allLevels(): List<LevelConfig> = levelConfigs

    fun getLevel(levelIndex: Int): LevelConfig {
        return levelsByIndex[levelIndex]
            ?: throw IllegalArgumentException("Level $levelIndex does not exist")
    }

    fun isLevelUnlocked(levelIndex: Int, progress: PlayerProgress): Boolean {
        return levelIndex in 1..progress.highestUnlockedLevel
    }

    fun nextLevel(currentLevelIndex: Int): LevelConfig? {
        return levelsByIndex[currentLevelIndex + 1]
    }

    fun evaluateLevelResult(
        result: LevelResult,
        currentProgress: PlayerProgress,
    ): LevelCompletionSummary {
        val level = getLevel(result.levelIndex)
        val passed = result.completed && result.score >= level.targetScore
        val previousBest = currentProgress.bestScores[result.levelIndex] ?: 0
        val updatedBestScores = currentProgress.bestScores + (result.levelIndex to maxOf(previousBest, result.score))

        if (!passed) {
            return LevelCompletionSummary(
                passed = false,
                updatedProgress = currentProgress.copy(bestScores = updatedBestScores),
                unlockedBadges = emptyList(),
                nextUnlockedLevel = currentProgress.highestUnlockedLevel,
            )
        }

        val newHighestCompleted = maxOf(currentProgress.highestCompletedLevel, result.levelIndex)
        val newHighestUnlocked = minOf(levelConfigs.size, maxOf(currentProgress.highestUnlockedLevel, result.levelIndex + 1))
        val newlyUnlockedBadges = badgeDefinitions
            .filter { it.unlockLevel <= newHighestCompleted }
            .filterNot { currentProgress.earnedBadges.contains(it.id) }

        val updatedProgress = currentProgress.copy(
            highestUnlockedLevel = newHighestUnlocked,
            highestCompletedLevel = newHighestCompleted,
            bestScores = updatedBestScores,
            earnedBadges = currentProgress.earnedBadges + newlyUnlockedBadges.map { it.id },
        )

        return LevelCompletionSummary(
            passed = true,
            updatedProgress = updatedProgress,
            unlockedBadges = newlyUnlockedBadges,
            nextUnlockedLevel = newHighestUnlocked,
        )
    }

    companion object {
        fun defaultBadges(): List<BadgeDefinition> {
            return listOf(
                BadgeDefinition(
                    id = BadgeId.FUTURE_PRODIGY,
                    title = "Future Prodigy",
                    unlockLevel = 3,
                    description = "Awarded after clearing level 3.",
                ),
                BadgeDefinition(
                    id = BadgeId.MASTER_OF_WORDS,
                    title = "Master of Words",
                    unlockLevel = 7,
                    description = "Awarded after clearing level 7.",
                ),
            )
        }

        fun sampleLevelConfigs(): List<LevelConfig> {
            return listOf(
                LevelConfig(
                    id = "level_1",
                    index = 1,
                    name = "First Sparks",
                    difficulty = LevelDifficulty.BEGINNER,
                    targetScore = 120,
                    minWordLength = 3,
                    moveLimit = 18,
                ),
                LevelConfig(
                    id = "level_2",
                    index = 2,
                    name = "Letter Stream",
                    difficulty = LevelDifficulty.EASY,
                    targetScore = 180,
                    minWordLength = 3,
                    moveLimit = 16,
                ),
                LevelConfig(
                    id = "level_3",
                    index = 3,
                    name = "Rising Rhythm",
                    difficulty = LevelDifficulty.EASY,
                    targetScore = 260,
                    minWordLength = 3,
                    moveLimit = 15,
                ),
                LevelConfig(
                    id = "level_4",
                    index = 4,
                    name = "Word Forge",
                    difficulty = LevelDifficulty.MEDIUM,
                    targetScore = 360,
                    minWordLength = 4,
                    moveLimit = 14,
                    rareLetterWeightBoost = 1,
                ),
                LevelConfig(
                    id = "level_5",
                    index = 5,
                    name = "Thinking Grid",
                    difficulty = LevelDifficulty.MEDIUM,
                    targetScore = 480,
                    minWordLength = 4,
                    moveLimit = 13,
                    rareLetterWeightBoost = 1,
                ),
                LevelConfig(
                    id = "level_6",
                    index = 6,
                    name = "Cascade Trial",
                    difficulty = LevelDifficulty.ADVANCED,
                    targetScore = 620,
                    minWordLength = 4,
                    moveLimit = 12,
                    rareLetterWeightBoost = 2,
                ),
                LevelConfig(
                    id = "level_7",
                    index = 7,
                    name = "Master Ladder",
                    difficulty = LevelDifficulty.ADVANCED,
                    targetScore = 780,
                    minWordLength = 5,
                    moveLimit = 12,
                    rareLetterWeightBoost = 2,
                ),
                LevelConfig(
                    id = "level_8",
                    index = 8,
                    name = "Sharp Minds",
                    difficulty = LevelDifficulty.EXPERT,
                    targetScore = 960,
                    minWordLength = 5,
                    moveLimit = 11,
                    rareLetterWeightBoost = 3,
                ),
                LevelConfig(
                    id = "level_9",
                    index = 9,
                    name = "Rare Echoes",
                    difficulty = LevelDifficulty.EXPERT,
                    targetScore = 1150,
                    minWordLength = 5,
                    moveLimit = 10,
                    rareLetterWeightBoost = 3,
                ),
                LevelConfig(
                    id = "level_10",
                    index = 10,
                    name = "ShAbDa Crown",
                    difficulty = LevelDifficulty.EXPERT,
                    targetScore = 1350,
                    minWordLength = 5,
                    moveLimit = 10,
                    rareLetterWeightBoost = 4,
                ),
            )
        }
    }
}
