package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.GenreChoice
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.RatingChoice
import com.ipvio.stream.DiscoverLogic.TimeSlot
import com.ipvio.stream.DiscoverLogic.YearChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverScreenLogic as L

/** T-659: the rating and year questions of Discover. */
class DiscoverRatingYearTest {
    private fun cand(id: String, rating: Double?, votes: Int, year: Int?) =
        Candidate(id, "m:" + id, false, listOf(35), rating = rating, votes = votes, year = year)

    private fun ranked(all: List<Candidate>, rating: RatingChoice, year: YearChoice) = DiscoverLogic.rank(
        all, DiscoverLogic.Request(Mood.FUNNY, TimeSlot.ANY, ContentType.BOTH, rating = rating, year = year, nowYear = 2026),
        DiscoverLogic.Taste(), DiscoverLogic.Exclusions()
    ).map { it.candidate.itemId }.toSet()

    private val all = listOf(
        cand("new", 7.5, 100, 2025), cand("old", 8.5, 100, 1994), cand("few", 10.0, 3, 2026), cand("unknown", null, 0, null)
    )

    @Test fun anyKeepsEverything() = assertEquals(setOf("new", "old", "few", "unknown"), ranked(all, RatingChoice.ANY, YearChoice.ANY))

    @Test fun ratingNeedsEnoughVotes() {
        assertEquals(setOf("new", "old"), ranked(all, RatingChoice.FROM_7, YearChoice.ANY))
        assertEquals(setOf("old"), ranked(all, RatingChoice.FROM_8, YearChoice.ANY))
        assertTrue(RatingChoice.FROM_6.accepts(6.0, DiscoverLogic.MIN_VOTES))
        assertFalse(RatingChoice.FROM_6.accepts(6.0, DiscoverLogic.MIN_VOTES - 1))
    }

    @Test fun yearRanges() {
        assertEquals(setOf("new", "few"), ranked(all, RatingChoice.ANY, YearChoice.RECENT))
        assertEquals(setOf("old"), ranked(all, RatingChoice.ANY, YearChoice.BEFORE_2000))
        assertTrue(YearChoice.Y2010S.accepts(2019, 2026))
        assertFalse(YearChoice.Y2010S.accepts(2020, 2026))
        assertTrue(YearChoice.Y2000S.accepts(2000, 2026))
        assertFalse(YearChoice.RECENT.accepts(2024, 2026))
    }

    @Test fun storedChoiceKeepsRatingAndYear() {
        val c = L.Choice(Mood.FUNNY, TimeSlot.ANY, ContentType.BOTH, GenreChoice.COMEDY, RatingChoice.FROM_7, YearChoice.Y2010S)
        assertEquals("funny,any,both,comedy,r7,y2010", L.encodeChoice(c))
        assertEquals(c, L.decodeChoice(L.encodeChoice(c)))
        val noGenre = c.copy(genre = null)
        assertEquals(noGenre, L.decodeChoice(L.encodeChoice(noGenre)))
        assertNull(L.decodeChoice("funny,any,both,r7,r8"))
    }

    @Test fun widenDropsYearThenRating() {
        val c = L.Choice(Mood.FUNNY, TimeSlot.ANY, ContentType.BOTH, null, RatingChoice.FROM_8, YearChoice.RECENT)
        val first = L.widen(c)!!
        assertEquals(L.WIDEN_YEAR, first.second)
        val second = L.widen(first.first)!!
        assertEquals(L.WIDEN_RATING, second.second)
        assertNull(L.widen(second.first))
    }

    @Test fun poolFileKeepsTheYear() {
        val pool = listOf(
            DiscoverPoolLogic.candidate("1", 603, false, listOf(28), 136, 8.2, 900, "G", "T", 1999)!!,
            DiscoverPoolLogic.candidate("2", 604, false, listOf(28), null, null, 0, "G", "U")!!
        )
        val lines = DiscoverPoolLogic.encode(DiscoverPoolLogic.Stamp("s", "f", 2), pool).trimEnd('\n').split('\n')
        assertEquals(pool, DiscoverPoolLogic.decodeLines(lines.drop(1).asSequence()))
    }
}
