package com.opentune.playback

import com.opentune.data.model.SearchFilter
import com.opentune.data.model.SearchResult
import com.opentune.i18n.Tr
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

/**
 * "Play … on NepTune" read from the words alone, in the language the app speaks.
 *
 * The words name one of three things: nothing ("play music", "joue de la musique"), a page
 * ("play the album …", "… playlist", "the artist …"), or a song, with its artist when the
 * request names one ("… by …"). Reading them is what stops a spoken song from playing whatever
 * the search puts first: another upload of it, a cover by a different act, or the album the words
 * happened to match. The Assistant and Android Auto both read requests here, so they answer the
 * same way.
 *
 * Each language brings its own words for asking to play ("joue", "spiele", "включи") and for
 * naming a page ("album", "playlist", "artiste") in [LANGUAGES]. A language without an entry
 * reads the English words only.
 */
sealed interface Spoken {
    /** "Play music": nothing named, so play what was played lately. */
    data object Anything : Spoken

    /** An album, an artist or a playlist, played as its own page. */
    data class Page(val filter: SearchFilter, val name: String) : Spoken

    /** A song: [words] as said, and the [title] and [artist] [match] reads from them. */
    data class Song(val words: String, val title: String, val artist: String) : Spoken

    companion object {
        /**
         * The words of one language: what a request says to ask for a song, the words it drops
         * before a name, the words that name a page, and the requests that name nothing at all.
         */
        private data class Words(
            val lead: List<String> = emptyList(),
            val articles: List<String> = emptyList(),
            val pages: Map<String, SearchFilter> = emptyMap(),
            val anything: List<String> = emptyList(),
        )

        /** The words of English, which every language also reads. */
        private val ENGLISH = Words(
            lead = listOf("play", "listen to", "put on", "start playing", "start"),
            articles = listOf("the", "some", "me", "my"),
            pages = mapOf(
                "album" to SearchFilter.ALBUMS,
                "playlist" to SearchFilter.PLAYLISTS,
                "artist" to SearchFilter.ARTISTS,
            ),
            anything = listOf("music", "any music", "some music", "anything", "something", "songs"),
        )

        /**
         * The words a spoken request uses in each language the app speaks, by the tag its
         * translations are kept under (see [Tr.resolve]). Verbs that come after the song, as
         * Hindi puts them, are read from the end of the sentence. A language is here only when
         * its words for a song, an album, a playlist and an artist are known for sure.
         */
        private val LANGUAGES: Map<String, Words> = mapOf(
            "fr" to Words(
                lead = listOf(
                    "joue", "jouez", "jouer", "mets", "mettez", "mettre", "écoute", "écoutez", "écouter",
                    "lance", "lancez", "lancer", "démarre", "démarrez", "démarrer",
                ),
                // "l" with the apostrophe after it, which the pattern takes as "l'album".
                articles = listOf("le", "la", "les", "l", "un", "une", "des", "du", "de la", "mon", "ma", "mes"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "albums" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "playlists" to SearchFilter.PLAYLISTS,
                    "artiste" to SearchFilter.ARTISTS,
                    "artistes" to SearchFilter.ARTISTS,
                ),
                anything = listOf("musique", "de la musique", "la musique", "quelque chose", "chansons", "titres"),
            ),
            "es" to Words(
                lead = listOf(
                    "pon", "poner", "reproduce", "reproducir", "toca", "tocar", "escucha", "escuchar",
                    "inicia", "iniciar",
                ),
                articles = listOf("el", "la", "los", "las", "un", "una", "mis", "mi", "del"),
                pages = mapOf(
                    "álbum" to SearchFilter.ALBUMS,
                    "albumes" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "artista" to SearchFilter.ARTISTS,
                ),
                anything = listOf("música", "algo", "canciones"),
            ),
            "de" to Words(
                lead = listOf("spiele", "spiel", "spielen", "höre", "hör", "anhören", "starte", "starten"),
                articles = listOf("das", "die", "der", "den", "dem", "ein", "eine", "einen", "mein", "meine"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "künstler" to SearchFilter.ARTISTS,
                    "interpret" to SearchFilter.ARTISTS,
                ),
                anything = listOf("musik", "etwas", "lieder"),
            ),
            "it" to Words(
                lead = listOf(
                    "riproduci", "riprodurre", "metti", "mettere", "ascolta", "ascoltare", "avvia", "avviare",
                    "fai partire",
                ),
                articles = listOf("il", "l", "lo", "la", "i", "gli", "le", "un", "uno", "una", "mio", "mia", "miei"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "artista" to SearchFilter.ARTISTS,
                ),
                anything = listOf("musica", "qualcosa", "canzoni"),
            ),
            "pt" to Words(
                lead = listOf(
                    "toca", "tocar", "reproduz", "reproduzir", "ouve", "ouvir", "escuta", "escutar", "inicia", "iniciar",
                ),
                articles = listOf("o", "a", "os", "as", "um", "uma", "meu", "minha", "meus", "minhas"),
                pages = mapOf(
                    "álbum" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "artista" to SearchFilter.ARTISTS,
                ),
                anything = listOf("música", "algo", "alguma coisa", "canções"),
            ),
            "nl" to Words(
                lead = listOf("speel", "spelen", "luister naar", "luister"),
                articles = listOf("de", "het", "een", "mijn"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "artiest" to SearchFilter.ARTISTS,
                ),
                anything = listOf("muziek", "iets"),
            ),
            "sv" to Words(
                lead = listOf("spela upp", "spela", "lyssna på", "lyssna", "sätt på"),
                articles = listOf("den", "det", "en", "ett", "min", "mina"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "albumet" to SearchFilter.ALBUMS,
                    "spellista" to SearchFilter.PLAYLISTS,
                    "spellistan" to SearchFilter.PLAYLISTS,
                    "artist" to SearchFilter.ARTISTS,
                    "artisten" to SearchFilter.ARTISTS,
                ),
                anything = listOf("musik", "något"),
            ),
            "pl" to Words(
                lead = listOf("zagraj", "graj", "odtwórz", "włącz", "posłuchaj", "puść"),
                articles = listOf("ten", "ta", "to", "moje", "mój", "moją"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "playlista" to SearchFilter.PLAYLISTS,
                    "playlistę" to SearchFilter.PLAYLISTS,
                    "wykonawca" to SearchFilter.ARTISTS,
                    "wykonawcę" to SearchFilter.ARTISTS,
                    "artysta" to SearchFilter.ARTISTS,
                ),
                anything = listOf("muzykę", "muzyka", "coś"),
            ),
            "cs" to Words(
                lead = listOf("přehraj", "zahraj", "pusť", "spusť", "hraj"),
                articles = listOf("ten", "ta", "to", "moje", "můj"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "interpret" to SearchFilter.ARTISTS,
                    "interpreta" to SearchFilter.ARTISTS,
                ),
                anything = listOf("hudbu", "něco"),
            ),
            "ro" to Words(
                lead = listOf("redă", "pune", "pornește", "ascultă", "cântă"),
                articles = listOf("un", "o"),
                pages = mapOf(
                    "album" to SearchFilter.ALBUMS,
                    "albumul" to SearchFilter.ALBUMS,
                    "playlist" to SearchFilter.PLAYLISTS,
                    "playlistul" to SearchFilter.PLAYLISTS,
                    "artist" to SearchFilter.ARTISTS,
                    "artistul" to SearchFilter.ARTISTS,
                ),
                anything = listOf("muzică", "ceva"),
            ),
            "ru" to Words(
                lead = listOf("включи", "включить", "поставь", "послушай", "сыграй", "запусти"),
                articles = listOf("мой", "мою", "мои", "этот", "эту"),
                pages = mapOf(
                    "альбом" to SearchFilter.ALBUMS,
                    "плейлист" to SearchFilter.PLAYLISTS,
                    "исполнитель" to SearchFilter.ARTISTS,
                    "исполнителя" to SearchFilter.ARTISTS,
                    "артист" to SearchFilter.ARTISTS,
                ),
                anything = listOf("музыку", "музыка", "что-нибудь"),
            ),
            "uk" to Words(
                lead = listOf("увімкни", "включи", "постав", "послухай", "запусти"),
                pages = mapOf(
                    "альбом" to SearchFilter.ALBUMS,
                    "плейлист" to SearchFilter.PLAYLISTS,
                    "виконавець" to SearchFilter.ARTISTS,
                    "виконавця" to SearchFilter.ARTISTS,
                ),
                anything = listOf("музику", "музика", "щось"),
            ),
            // The verb comes last: "… चलाओ".
            "hi" to Words(
                lead = listOf("चलाओ", "बजाओ", "चलाएं", "सुनाओ"),
                pages = mapOf(
                    "एल्बम" to SearchFilter.ALBUMS,
                    "प्लेलिस्ट" to SearchFilter.PLAYLISTS,
                    "कलाकार" to SearchFilter.ARTISTS,
                ),
                anything = listOf("संगीत", "कुछ", "गाने"),
            ),
        )

        /** The words of one language, ready to match with, kept for the next request. */
        private val RULES = ConcurrentHashMap<String, Rules>()

        private fun rules(language: String): Rules = RULES.computeIfAbsent(Tr.resolve(language)) { Rules(LANGUAGES[it] ?: Words()) }

        /** The alternatives of [list] for a pattern, the longest first so "listen to" is taken before "listen". */
        private fun alternation(list: List<String>): String =
            list.distinct().sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }

        private class Rules(words: Words) {
            /** Said at the start to ask for a song: "joue", "spiele", "play". */
            private val opening = Regex(
                "^(?:${alternation(words.lead + ENGLISH.lead)})(?:['’]?\\s+|['’]|$)",
                RegexOption.IGNORE_CASE,
            )

            /** Said at the end instead, in the languages that put the verb last: "… चलाओ". */
            private val closing = Regex(
                "(?:^|\\s)(?:${alternation(words.lead + ENGLISH.lead)})\\s*$",
                RegexOption.IGNORE_CASE,
            )

            /** Dropped before a name: "the", "le", "my". */
            private val article = Regex(
                "^(?:${alternation(words.articles + ENGLISH.articles)})(?:['’]?\\s+|['’])",
                RegexOption.IGNORE_CASE,
            )

            /** The words that name a page, as they are compared. */
            val pages = (ENGLISH.pages + words.pages).mapKeys { fold(it.key) }

            /** The requests that name nothing, as they are compared. */
            val anything = (words.anything + ENGLISH.anything).mapTo(HashSet()) { fold(it) }

            /** [text] without the words that only ask to play it, at either end. */
            fun withoutLead(text: String): String {
                val opened = text.replaceFirst(opening, "").trim()
                return if (opened != text) opened else text.replaceFirst(closing, "").trim()
            }

            /** [text] without the word before its name ("the", "l'"). */
            fun withoutArticle(text: String): String = text.replaceFirst(article, "").trim()
        }

        private val SPACES = Regex("\\s+")
        private val PUNCTUATION = Regex("[^\\p{L}\\p{N} ]+")
        private val BRACKETS = Regex("""[(\[][^)\]]*[)\]]""")

        /** The request [query] makes, read in [language] (the app's own by default). */
        fun read(query: String, language: String = Tr.language): Spoken {
            val rules = rules(language)
            var text = query.trim().replace(SPACES, " ")
            if (text.isEmpty()) return Anything
            text = rules.withoutArticle(rules.withoutLead(text))
            if (text.isEmpty() || fold(text) in rules.anything) return Anything
            val words = text.split(' ')
            val page = rules.pages[fold(words.first())]?.let { it to words.drop(1).joinToString(" ") }
                ?: rules.pages[fold(words.last())]?.let { it to words.dropLast(1).joinToString(" ") }
            if (page != null) {
                // "the album abbey road by the beatles" names the album, not the artist, as the page.
                val name = page.second.substringBefore(" by ").trim()
                if (name.isNotEmpty()) return Page(page.first, name)
            }
            val (title, artist) = titleAndArtist(text)
            return Song(text, title, artist)
        }

        /**
         * The song among [results] that [words] names. Null when the request named an artist and
         * no song there is that artist's, so what is playing stays rather than a stranger's cover.
         * With no artist named, the closest title, and the first song when no title is close.
         */
        fun match(results: List<SearchResult>, words: String): com.opentune.data.model.Song? {
            val songs = results.mapNotNull { result ->
                when (result) {
                    is SearchResult.TopTrack -> result.song
                    is SearchResult.Track -> result.song
                    is SearchResult.Browse -> null
                }
            }
            if (songs.isEmpty()) return null
            val (title, artist) = titleAndArtist(words.trim())
            val best = songs.maxByOrNull { score(it, fold(title), fold(artist)) } ?: return null
            return if (artist.isNotEmpty() && score(best, fold(title), fold(artist)) < 0) null else best
        }

        /**
         * A title and the artist said after " by ", when the words read that way. "Stand by Me"
         * is a title, not a song by "Me", so a one-word title is not split.
         */
        private fun titleAndArtist(words: String): Pair<String, String> {
            // The last one: "a song by an act called by name" ends in the artist.
            val at = words.lastIndexOf(" by ", ignoreCase = true)
            if (at > 0) {
                val title = words.substring(0, at).trim()
                val artist = words.substring(at + 4).trim()
                if (title.split(' ').size >= 2 && artist.isNotEmpty() && artist.split(' ').size <= 4) {
                    return title to artist
                }
            }
            return words to ""
        }

        /**
         * How well [song] answers to a spoken [title] and [artist]: the title closest, and a
         * different act enough to leave it out. Only the same name counts as the same act, so a
         * tribute or a karaoke upload of the right title is turned away.
         */
        private fun score(song: com.opentune.data.model.Song, title: String, artist: String): Int {
            val songTitle = fold(song.title)
            val titleScore = when {
                songTitle == title -> 6
                songTitle.startsWith(title) || title.startsWith(songTitle) -> 4
                title.isNotEmpty() && songTitle.contains(title) -> 2
                else -> 0
            }
            if (artist.isEmpty()) return titleScore
            return if (act(song.artist) == act(artist)) titleScore + 6 else titleScore - 10
        }

        /**
         * An act's name as it is compared: [fold], "&" read as "and", punctuation gone, and no
         * leading "the", so "The Beatles" and "Beatles" are the one act.
         */
        private fun act(name: String): String = fold(name)
            .replace("&", " and ")
            .replace(PUNCTUATION, " ")
            .replace(SPACES, " ")
            .trim()
            .removePrefix("the ")
            .trim()

        /** A name as it is compared: lower case, no marks on letters, no bracketed asides. */
        internal fun fold(name: String): String {
            val plain = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
            return plain.replace(BRACKETS, " ").replace(SPACES, " ").trim()
        }
    }
}
