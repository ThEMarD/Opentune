package com.opentune.playback

import com.opentune.data.model.SearchFilter
import com.opentune.data.model.SearchResult
import java.text.Normalizer

/**
 * "Play … on OpenTune" read from the words alone.
 *
 * The words name one of three things: nothing ("play music"), a page ("play the album …",
 * "… playlist", "the artist …"), or a song, with its artist when the request names one
 * ("… by …"). Reading them is what stops a spoken song from playing whatever the search puts
 * first: another upload of it, a cover by a different act, or the album the words happened to
 * match. The Assistant and Android Auto both read requests here, so they answer the same way.
 */
sealed interface Spoken {
    /** "Play music": nothing named, so play what was played lately. */
    data object Anything : Spoken

    /** An album, an artist or a playlist, played as its own page. */
    data class Page(val filter: SearchFilter, val name: String) : Spoken

    /** A song: [words] as said, and the [title] and [artist] [match] reads from them. */
    data class Song(val words: String, val title: String, val artist: String) : Spoken

    companion object {
        /** What playing "music" or "something" asks for: anything. */
        private val ANYTHING = setOf("music", "any music", "some music", "anything", "something", "songs")

        /** The words that name a page rather than a song. */
        private val PAGES = mapOf(
            "album" to SearchFilter.ALBUMS,
            "playlist" to SearchFilter.PLAYLISTS,
            "artist" to SearchFilter.ARTISTS,
        )

        // "play" on its own is the whole request, so the space after it is optional.
        private val LEAD = Regex("^(play|listen to|put on|start playing|start)\\b\\s*", RegexOption.IGNORE_CASE)
        private val ARTICLE = Regex("^(the|some|me|my)\\s+", RegexOption.IGNORE_CASE)
        private val PUNCTUATION = Regex("[^\\p{L}\\p{N} ]+")
        private val BRACKETS = Regex("""[(\[][^)\]]*[)\]]""")
        private val SPACES = Regex("\\s+")

        /** The request [query] makes. */
        fun read(query: String): Spoken {
            var text = query.trim().replace(SPACES, " ")
            if (text.isEmpty()) return Anything
            text = text.replaceFirst(LEAD, "").replaceFirst(ARTICLE, "").trim()
            if (text.isEmpty() || text.lowercase() in ANYTHING) return Anything
            val words = text.split(' ')
            val page = PAGES[words.first().lowercase()]?.let { it to words.drop(1).joinToString(" ") }
                ?: PAGES[words.last().lowercase()]?.let { it to words.dropLast(1).joinToString(" ") }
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
