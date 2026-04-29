# India Words Dictionary and API Options

This project currently maps the listed Indian-language game support to a practical launch stack.

## Best production options

- `Shabdkosh API`: bilingual dictionary APIs for English plus 13 Indian languages including Bengali, Gujarati, Hindi, Kannada, Malayalam, Marathi, Oriya, Punjabi, Sanskrit, Tamil, and Telugu. Source: <https://www.shabdkosh.com/services/dictionary-apis>
- `IndoWordNet / IIT Bombay`: lexical database and linked wordnets for major Indian languages. Good for synonyms, semantic grouping, and level generation. Source: <https://rnd.iitb.ac.in/node/1153>
- `Hindi WordNet`: includes an API and downloadable lexicon under GNU licenses. Source: <https://www.cfilt.iitb.ac.in/wordnet/webhwn/>
- `Sanskrit WordNet`: downloadable lexicon and online search. Source: <https://www.cfilt.iitb.ac.in/wordnet/webswn/english_version.php>
- `WiktApi`: structured multilingual dictionary API built from Wiktionary-derived data. Good fallback for broader coverage. Source: <https://wiktapi.dev/>
- `Wiktionary / MediaWiki API`: useful for lookup and content access, but raw data often needs parsing or cleanup. Sources: <https://www.wiktionary.org/> and <https://en.wiktionary.org/wiki/api>
- `Digital Dictionaries of South Asia`: strong scholarly dictionary collection, especially useful as a reference source and for curated word lists. Source: <https://dsal.uchicago.edu/dictionaries/index2.html>
- `Free Dictionary API`: practical English-only support from English Wiktionary. Source: <https://freedictionaryapi.com/>
- `Kaikki.org`: downloadable Wiktionary-extracted JSON datasets that can back a custom ingestion pipeline. Source: <https://kaikki.org/>

## Language fit for this game

- `Ready now`: English, Hindi, Odia, Kannada, Malayalam, Punjabi, Bengali, Tamil, Telugu, Marathi, Gujarati, Sanskrit.
- `Partial coverage`: Assamese can be supported with IndoWordNet plus Wiktionary-derived fallback and curated level lists.
- `Limited coverage`: Tulu likely needs custom or community-maintained word lists for a polished launch.

## Recommended integration order

1. Start with local curated level word lists for fast gameplay.
2. Add `Shabdkosh API` for live validation where supported.
3. Use `IndoWordNet` for synonym clusters, hints, and difficulty balancing.
4. Add `WiktApi` or `Kaikki` ingestion as multilingual fallback.
5. Keep `DDSA` as a research source for enriching future levels and rare-language packs.
