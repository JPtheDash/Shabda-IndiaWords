package com.indiawords.shabda.engine.dictionary

enum class SupportedLanguage(
    val assetPath: String,
    val normalizer: WordNormalizer,
    val sourceLabel: String,
) {
    ENGLISH(
        assetPath = "dictionaries/english.txt",
        normalizer = BasicLatinWordNormalizer,
        sourceLabel = "Wiktionary / Kaikki",
    ),
    HINDI(
        assetPath = "dictionaries/hindi.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Hindi WordNet / Kaikki",
    ),
    MARATHI(
        assetPath = "dictionaries/marathi.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Marathi WordNet / Kaikki",
    ),
    SANSKRIT(
        assetPath = "dictionaries/sanskrit.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Sanskrit WordNet",
    ),
    TAMIL(
        assetPath = "dictionaries/tamil.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Wiktionary / Kaikki",
    ),
    TELUGU(
        assetPath = "dictionaries/telugu.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Wiktionary / Kaikki",
    ),
    TULU(
        assetPath = "dictionaries/tulu.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Community Kannada-script lexicons / Wiktionary when available",
    ),
    ODIA(
        assetPath = "dictionaries/odia.txt",
        normalizer = IndicWordNormalizer,
        sourceLabel = "Curated starter Odia lexicon",
    ),
}
