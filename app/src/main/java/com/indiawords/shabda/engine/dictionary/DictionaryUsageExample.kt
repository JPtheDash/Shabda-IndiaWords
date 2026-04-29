package com.indiawords.shabda.engine.dictionary

import android.content.Context
import com.indiawords.shabda.engine.GameEngine
import com.indiawords.shabda.engine.GridPosition

object DictionaryUsageExample {
    fun createTrie(
        context: Context,
        language: SupportedLanguage,
    ): TrieDictionary {
        return DictionaryRegistry.loadTrie(
            context = context,
            language = language,
        )
    }

    fun sampleEnglishEngineFlow(context: Context): Pair<Boolean, Boolean> {
        val trie = createTrie(context, SupportedLanguage.ENGLISH)
        val engine = GameEngine(
            wordValidator = trie,
            initialGrid = listOf(
                listOf('C', 'A', 'T', 'E', 'R', 'S'),
                listOf('D', 'O', 'G', 'N', 'E', 'S'),
                listOf('R', 'A', 'I', 'N', 'L', 'Y'),
                listOf('S', 'T', 'A', 'R', 'E', 'D'),
                listOf('P', 'L', 'A', 'Y', 'E', 'D'),
                listOf('W', 'O', 'R', 'D', 'S', 'X'),
            ),
        )

        engine.selectTile(GridPosition(0, 0))
        engine.selectTile(GridPosition(0, 1))
        engine.selectTile(GridPosition(0, 2))

        val prefixStillPossible = engine.isCurrentSelectionPrefix()
        val exactWordValid = engine.validateWord().isValid

        return prefixStillPossible to exactWordValid
    }

    fun sampleHindiValidator(context: Context): Pair<Boolean, Boolean> {
        val trie = createTrie(context, SupportedLanguage.HINDI)
        return trie.hasPrefix("भा") to trie.contains("भारत")
    }

    fun sampleTuluValidator(context: Context): Pair<Boolean, Boolean> {
        val trie = createTrie(context, SupportedLanguage.TULU)
        return trie.hasPrefix("ನೀ") to trie.contains("ನೀರ್")
    }
}
