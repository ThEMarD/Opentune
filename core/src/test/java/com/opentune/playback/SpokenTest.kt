package com.opentune.playback

import androidx.media3.common.Player
import com.opentune.data.model.SearchFilter
import com.opentune.data.model.SearchResult
import com.opentune.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenTest {
    private fun track(id: String, title: String, artist: String) = SearchResult.Track(Song(id, title, artist, null))

    @Test
    fun nothingNamedIsAnything() {
        assertEquals(Spoken.Anything, Spoken.read(""))
        assertEquals(Spoken.Anything, Spoken.read("play music"))
        assertEquals(Spoken.Anything, Spoken.read("play some music"))
        assertEquals(Spoken.Anything, Spoken.read("play"))
    }

    @Test
    fun aSongWithItsArtist() {
        val request = Spoken.read("play Bohemian Rhapsody by Queen")
        assertEquals("Bohemian Rhapsody", (request as Spoken.Song).title)
        assertEquals("Queen", request.artist)
        assertEquals("Bohemian Rhapsody by Queen", request.words)
    }

    @Test
    fun frenchWordsNameThesameSong() {
        // The app in French, and the Assistant saying "joue": the verb is not part of the title.
        val request = Spoken.read("joue Bohemian Rhapsody", "fr") as Spoken.Song
        assertEquals("Bohemian Rhapsody", request.words)
        assertEquals("Bohemian Rhapsody", request.title)
        val found = listOf(
            track("other", "Bohemian Like You", "The Dandy Warhols"),
            track("real", "Bohemian Rhapsody", "Queen"),
        )
        assertEquals("real", Spoken.match(found, request.words)?.videoId)
    }

    @Test
    fun frenchWordsNameAPageAndAskForAnything() {
        val album = Spoken.read("joue l'album Abbey Road", "fr") as Spoken.Page
        assertEquals(SearchFilter.ALBUMS, album.filter)
        assertEquals("Abbey Road", album.name)

        assertEquals(Spoken.Anything, Spoken.read("joue de la musique", "fr"))
    }

    /** One language of the table, as a person says it: a song, then an album, a playlist and an artist. */
    private data class Said(
        val tag: String,
        val song: String,
        val album: String,
        val playlist: String,
        val artist: String,
    )

    /** Every language in Spoken's table, in its own words. */
    private val SAID = listOf(
        Said("fr", "joue Bohemian Rhapsody", "joue l'album Abbey Road", "joue la playlist Chill", "joue l'artiste Queen"),
        Said("es", "pon Bohemian Rhapsody", "pon el álbum Abbey Road", "pon la playlist Chill", "pon el artista Queen"),
        Said("de", "spiele Bohemian Rhapsody", "spiele das Album Abbey Road", "spiele die Playlist Chill", "spiele den Künstler Queen"),
        Said("it", "riproduci Bohemian Rhapsody", "riproduci l'album Abbey Road", "riproduci la playlist Chill", "riproduci l'artista Queen"),
        Said("pt", "toca Bohemian Rhapsody", "toca o álbum Abbey Road", "toca a playlist Chill", "toca o artista Queen"),
        Said("nl", "speel Bohemian Rhapsody", "speel het album Abbey Road", "speel de playlist Chill", "speel de artiest Queen"),
        Said("sv", "spela Bohemian Rhapsody", "spela albumet Abbey Road", "spela spellistan Chill", "spela artisten Queen"),
        Said("pl", "zagraj Bohemian Rhapsody", "zagraj album Abbey Road", "zagraj playlistę Chill", "zagraj wykonawcę Queen"),
        Said("cs", "přehraj Bohemian Rhapsody", "přehraj album Abbey Road", "přehraj playlist Chill", "přehraj interpreta Queen"),
        Said("ro", "redă Bohemian Rhapsody", "redă albumul Abbey Road", "redă playlistul Chill", "redă artistul Queen"),
        Said("ru", "включи Bohemian Rhapsody", "включи альбом Abbey Road", "включи плейлист Chill", "включи исполнителя Queen"),
        Said("uk", "увімкни Bohemian Rhapsody", "увімкни альбом Abbey Road", "увімкни плейлист Chill", "увімкни виконавця Queen"),
        // The verb last, as Hindi says it.
        Said("hi", "Bohemian Rhapsody चलाओ", "एल्बम Abbey Road चलाओ", "प्लेलिस्ट Chill चलाओ", "कलाकार Queen चलाओ"),
    )

    @Test
    fun everyLanguageInTheTableReadsItsOwnWords() {
        for (said in SAID) {
            val song = Spoken.read(said.song, said.tag)
            assertTrue(said.tag + ": " + said.song + " read as " + song, song is Spoken.Song)
            assertEquals(said.tag, "Bohemian Rhapsody", (song as Spoken.Song).title)
            // An album, a playlist and an artist each name their own page.
            val pages = listOf(
                Triple(said.album, SearchFilter.ALBUMS, "Abbey Road"),
                Triple(said.playlist, SearchFilter.PLAYLISTS, "Chill"),
                Triple(said.artist, SearchFilter.ARTISTS, "Queen"),
            )
            for ((words, filter, name) in pages) {
                val page = Spoken.read(words, said.tag)
                assertTrue(said.tag + ": " + words + " read as " + page, page is Spoken.Page)
                assertEquals(said.tag + ": " + words, name, (page as Spoken.Page).name)
                assertEquals(said.tag + ": " + words, filter, page.filter)
            }
        }
    }

    @Test
    fun aLanguageWithNoWordsReadsEnglish() {
        val request = Spoken.read("joue Bohemian Rhapsody", "ja") as Spoken.Song
        assertEquals("joue Bohemian Rhapsody", request.title)
        assertEquals(Spoken.Anything, Spoken.read("play music", "ja"))
    }

    @Test
    fun oneWordTitlesAreNotSplitAtBy() {
        // "Stand by Me" is a title, not a song by "Me".
        val request = Spoken.read("play Stand by Me") as Spoken.Song
        assertEquals("Stand by Me", request.title)
        assertEquals("", request.artist)
    }

    @Test
    fun anAlbumArtistOrPlaylistIsAPage() {
        val album = Spoken.read("play the album Abbey Road") as Spoken.Page
        assertEquals(SearchFilter.ALBUMS, album.filter)
        assertEquals("Abbey Road", album.name)

        val after = Spoken.read("play Abbey Road album") as Spoken.Page
        assertEquals(SearchFilter.ALBUMS, after.filter)
        assertEquals("Abbey Road", after.name)

        val artist = Spoken.read("play the artist Queen") as Spoken.Page
        assertEquals(SearchFilter.ARTISTS, artist.filter)
        assertEquals("Queen", artist.name)

        val playlist = Spoken.read("play my Chill playlist") as Spoken.Page
        assertEquals(SearchFilter.PLAYLISTS, playlist.filter)
        assertEquals("Chill", playlist.name)
    }

    @Test
    fun theArtistOfAnAlbumIsNotPartOfItsName() {
        val album = Spoken.read("play the album Abbey Road by the Beatles") as Spoken.Page
        assertEquals("Abbey Road", album.name)
    }

    @Test
    fun aPageWithNoNameIsJustAWord() {
        assertTrue(Spoken.read("play album") is Spoken.Song)
    }

    @Test
    fun theSongsArtistWins() {
        val found = listOf(
            track("cover", "Bohemian Rhapsody", "Karaoke Kings"),
            track("real", "Bohemian Rhapsody", "Queen"),
            track("other", "Bohemian Like You", "The Dandy Warhols"),
        )
        assertEquals("real", Spoken.match(found, "Bohemian Rhapsody by Queen")?.videoId)
    }

    @Test
    fun aDifferentActIsTurnedAway() {
        val covers = listOf(
            track("cover", "Bohemian Rhapsody", "Karaoke Kings"),
            track("tribute", "Bohemian Rhapsody", "The Queen Experience"),
        )
        assertNull(Spoken.match(covers, "Bohemian Rhapsody by Queen"))
    }

    @Test
    fun noSongNamedAtAllFindsNothing() {
        assertNull(Spoken.match(emptyList(), "Bohemian Rhapsody by Queen"))
    }

    @Test
    fun withNoArtistTheClosestTitlePlays() {
        val found = listOf(
            track("first", "Something Else", "Another Act"),
            track("hit", "Something", "The Beatles"),
        )
        assertEquals("hit", Spoken.match(found, "Something")?.videoId)
    }

    @Test
    fun marksOnLettersAreFolded() {
        val found = listOf(track("bey", "Crazy in Love", "Beyoncé"))
        assertEquals("bey", Spoken.match(found, "Crazy in Love by Beyonce")?.videoId)
    }

    @Test
    fun repeatMovesOffAllOneOff() {
        assertEquals(Player.REPEAT_MODE_ALL, RepeatOrder.next(Player.REPEAT_MODE_OFF))
        assertEquals(Player.REPEAT_MODE_ONE, RepeatOrder.next(Player.REPEAT_MODE_ALL))
        assertEquals(Player.REPEAT_MODE_OFF, RepeatOrder.next(Player.REPEAT_MODE_ONE))
    }
}
