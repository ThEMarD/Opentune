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
