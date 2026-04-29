package com.indiawords.shabda.engine.dictionary

import android.content.Context

object DictionaryRegistry {
    fun loadTrie(
        context: Context,
        language: SupportedLanguage,
    ): TrieDictionary {
        return context.assets.open(language.assetPath).use { inputStream ->
            TrieDictionary.fromInputStream(
                inputStream = inputStream,
                normalizer = language.normalizer,
            )
        }
    }
}
