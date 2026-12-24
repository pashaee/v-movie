package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgeRatingFormatterTest {

    @Test
    fun `numeric values map to the compact global badges`() {
        assertEquals("+18", AgeRatingFormatter.format("18"))
        assertEquals("+18", AgeRatingFormatter.format("21"))
        assertEquals("+16", AgeRatingFormatter.format("16"))
        assertEquals("+16", AgeRatingFormatter.format("17"))
        assertEquals("PG-13", AgeRatingFormatter.format("13"))
        assertEquals("PG-13", AgeRatingFormatter.format("15"))
        assertEquals("PG", AgeRatingFormatter.format("7"))
        assertEquals("PG", AgeRatingFormatter.format("12"))
        assertEquals("G", AgeRatingFormatter.format("6"))
        assertEquals("G", AgeRatingFormatter.format("0"))
    }

    @Test
    fun `standard labels are preserved as they are`() {
        assertEquals("PG-13", AgeRatingFormatter.format("PG-13"))
        assertEquals("R", AgeRatingFormatter.format("R"))
        assertEquals("NC-17", AgeRatingFormatter.format("nc-17"))
        assertEquals("TV-14", AgeRatingFormatter.format("TV-14"))
        assertEquals("TV-MA", AgeRatingFormatter.format("tv-ma"))
        assertEquals("G", AgeRatingFormatter.format("G"))
        assertEquals("PG", AgeRatingFormatter.format("pg"))
    }

    @Test
    fun `plus notation and Persian digits are normalised`() {
        assertEquals("+18", AgeRatingFormatter.format("18+"))
        assertEquals("+16", AgeRatingFormatter.format("+16"))
        assertEquals("+18", AgeRatingFormatter.format("رده سنی بالای ۱۸ سال"))
        assertEquals("PG-13", AgeRatingFormatter.format("۱۳"))
    }

    @Test
    fun `empty or unreadable values are hidden`() {
        assertNull(AgeRatingFormatter.format(null))
        assertNull(AgeRatingFormatter.format(""))
        assertNull(AgeRatingFormatter.format("   "))
        assertNull(AgeRatingFormatter.format("نامعتبر"))
    }

    @Test
    fun `formatted badge is idempotent`() {
        listOf("+18", "+16", "PG-13", "PG", "G", "TV-MA").forEach { badge ->
            assertEquals(badge, AgeRatingFormatter.format(AgeRatingFormatter.format(badge)))
        }
    }
}
