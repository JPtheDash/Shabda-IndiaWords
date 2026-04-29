package com.indiawords.shabda.engine.dictionary

import java.io.InputStream

interface WordValidator {
    fun contains(word: String): Boolean

    fun hasPrefix(prefix: String): Boolean
}

fun interface WordNormalizer {
    fun normalize(value: String): String
}

object BasicLatinWordNormalizer : WordNormalizer {
    override fun normalize(value: String): String {
        return value.trim()
            .uppercase()
            .filter { char -> char in 'A'..'Z' }
    }
}

object IndicWordNormalizer : WordNormalizer {
    override fun normalize(value: String): String {
        return buildString {
            value.trim().forEach { char ->
                if (char.isIndicWordCharacter()) {
                    append(char)
                }
            }
        }
    }
}

class TrieDictionary(
    private val normalizer: WordNormalizer = BasicLatinWordNormalizer,
) : WordValidator {
    private val root = TrieNode()
    private var wordCount: Int = 0

    fun insert(word: String) {
        val normalizedWord = normalize(word)
        if (normalizedWord.isEmpty()) {
            return
        }

        var current = root
        normalizedWord.forEach { char ->
            current = current.children.getOrPut(char) { TrieNode() }
        }

        if (!current.isWordEnd) {
            current.isWordEnd = true
            wordCount += 1
        }
    }

    override fun contains(word: String): Boolean {
        val node = findNode(normalize(word)) ?: return false
        return node.isWordEnd
    }

    override fun hasPrefix(prefix: String): Boolean {
        if (prefix.isBlank()) {
            return false
        }
        return findNode(normalize(prefix)) != null
    }

    fun size(): Int = wordCount

    private fun findNode(value: String): TrieNode? {
        if (value.isEmpty()) {
            return null
        }

        var current = root
        value.forEach { char ->
            current = current.children[char] ?: return null
        }

        return current
    }

    private fun normalize(value: String): String {
        return normalizer.normalize(value)
    }

    private class TrieNode(
        val children: MutableMap<Char, TrieNode> = mutableMapOf(),
        var isWordEnd: Boolean = false,
    )

    companion object {
        fun fromWords(
            words: Iterable<String>,
            normalizer: WordNormalizer = BasicLatinWordNormalizer,
        ): TrieDictionary {
            return TrieDictionary(normalizer).apply {
                words.forEach(::insert)
            }
        }

        fun fromInputStream(
            inputStream: InputStream,
            normalizer: WordNormalizer = BasicLatinWordNormalizer,
        ): TrieDictionary {
            return inputStream.bufferedReader().useLines { lines ->
                fromWords(lines.asIterable(), normalizer)
            }
        }
    }
}

private fun Char.isIndicWordCharacter(): Boolean {
    return when (Character.getType(this)) {
        Character.UPPERCASE_LETTER.toInt(),
        Character.LOWERCASE_LETTER.toInt(),
        Character.TITLECASE_LETTER.toInt(),
        Character.OTHER_LETTER.toInt(),
        Character.MODIFIER_LETTER.toInt(),
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }
}
