package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistLearningTest {
    private fun fix(artist: String, genre: String, title: String = "Song ${artist.hashCode()}$genre${counter++}") =
        GenreCorrection(title.lowercase(), artist.lowercase(), title, artist, genre, 0L)

    private var counter = 0

    @Test fun oneFixLearnsNothing() {
        assertNull(ArtistLearning.genreFor("Coldplay", listOf(fix("Coldplay", "Rock"))))
    }

    @Test fun twoAgreeingFixesLearnTheGenre() {
        val fixes = listOf(fix("Coldplay", "Rock"), fix("Coldplay", "Rock"))
        assertEquals("Rock", ArtistLearning.genreFor("Coldplay", fixes))
    }

    @Test fun majorityWinsButTiesAndSplitsDoNot() {
        assertEquals("Rock", ArtistLearning.genreFor("A", listOf(fix("A", "Rock"), fix("A", "Rock"), fix("A", "Pop"))))
        assertNull(ArtistLearning.genreFor("A", listOf(fix("A", "Rock"), fix("A", "Pop"))))
        assertNull(ArtistLearning.genreFor("A", listOf(fix("A", "Rock"), fix("A", "Rock"), fix("A", "Pop"), fix("A", "Pop"))))
    }

    @Test fun blankArtistLearnsNothing() {
        val fixes = listOf(fix("", "Rock"), fix("", "Rock"))
        assertNull(ArtistLearning.genreFor("", fixes))
        assertNull(ArtistLearning.genreFor("   ", fixes))
    }

    @Test fun albumSuffixAndCaseDoNotChangeTheKey() {
        assertEquals(ArtistLearning.artistKey("Coldplay • Parachutes"), ArtistLearning.artistKey("  coldplay "))
        assertEquals(ArtistLearning.artistKey("Coldplay · X&Y"), ArtistLearning.artistKey("COLDPLAY"))
    }

    @Test fun fixesWithDifferentAlbumSuffixesCountTogether() {
        val fixes = listOf(fix("Coldplay • Parachutes", "Rock"), fix("Coldplay • X&Y", "Rock"))
        assertEquals("Rock", ArtistLearning.genreFor("Coldplay", fixes))
    }

    @Test fun aPresetReferenceIsLearnedLikeAGenre() {
        val mine = GenreChoice.preset("Mine")
        val fixes = listOf(fix("Adele", mine), fix("Adele", mine))
        assertEquals(mine, ArtistLearning.genreFor("Adele", fixes))
    }

    @Test fun anotherArtistsFixesDoNotCount() {
        val fixes = listOf(fix("Adele", "Soul"), fix("Adele", "Soul"))
        assertNull(ArtistLearning.genreFor("Sia", fixes))
    }

    @Test fun collaborationsAreNotSplit() {
        val fixes = listOf(fix("A, B", "Rock"), fix("A, B", "Rock"))
        assertNull(ArtistLearning.genreFor("A", fixes))
        assertEquals("Rock", ArtistLearning.genreFor("a, b", fixes))
    }
}
