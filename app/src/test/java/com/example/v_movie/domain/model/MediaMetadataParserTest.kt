package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaMetadataParserTest {

    private val mixedDescription = """
        نام اصلی: Mr Irrelevant
        نام پارسی: آقای بی‌اهمیت
        امتیاز IMDb: 6.8
        ژانر: کمدی
        سال تولید: 2026
        محصول: امریکا
        زبان: انگلیسی
        رده سنی: PG-13
        فرمت: MKV
        کیفیت: 1080p
        حجم: 1.2GB
        ستارگان: بازیگر اول، بازیگر دوم
        کارگردان: کارگردان اول
        یک خلاصه کاملاً تمیز از داستان فیلم.
    """.trimIndent()

    @Test
    fun `mixed metadata labels are removed and only the clean synopsis remains`() {
        val metadata = MediaMetadataParser.parse(title = "Mr Irrelevant", description = mixedDescription)

        assertEquals("یک خلاصه کاملاً تمیز از داستان فیلم.", metadata.synopsis)
        assertEquals(metadata.synopsis, MediaMetadataParser.cleanSynopsis(mixedDescription))
    }

    @Test
    fun `label fields are extracted for the header and cast sections`() {
        val metadata = MediaMetadataParser.parse(
            title = "Mr Irrelevant",
            description = mixedDescription,
            countries = emptyList(),
        )

        assertEquals("Mr Irrelevant", metadata.originalTitle)
        assertEquals("آقای بی‌اهمیت", metadata.persianTitle)
        assertEquals("PG-13", metadata.ageRating)
        assertEquals("امریکا", metadata.country)
        assertEquals(listOf("بازیگر اول", "بازیگر دوم"), metadata.cast)
        assertEquals(listOf("کارگردان اول"), metadata.directors)
        assertEquals(true, metadata.hasCastAndCrew)
    }

    @Test
    fun `dto country list takes precedence over the parsed country field`() {
        val metadata = MediaMetadataParser.parse(
            title = "Mr Irrelevant",
            description = mixedDescription,
            countries = listOf("فرانسه", "آلمان"),
        )

        assertEquals("فرانسه، آلمان", metadata.country)
    }

    @Test
    fun `persian title and original title are extracted from the title when fields are missing`() {
        val metadata = MediaMetadataParser.parse(
            title = "Mr Irrelevant (آقای بی‌اهمیت)",
            description = "خلاصه داستان.",
        )

        assertEquals("Mr Irrelevant", metadata.originalTitle)
        assertEquals("آقای بی‌اهمیت", metadata.persianTitle)
        assertNull(metadata.ageRating)
        assertEquals("خلاصه داستان.", metadata.synopsis)
    }

    @Test
    fun `every removed label variant never leaks into the synopsis`() {
        val description = listOf(
            "نام اصلی: Original",
            "نام پارسی: پارسی",
            "امتیاز imdb: 7.1",
            "ژانر: درام",
            "سال تولید: 2025",
            "محصول: ژاپن",
            "زبان: ژاپنی",
            "رده‌بندی سنی: +18",
            "فرمت: MP4",
            "کیفیت: 720p",
            "حجم: 800MB",
            "متن واقعی داستان.",
        ).joinToString("\n")

        val synopsis = MediaMetadataParser.cleanSynopsis(description)

        assertEquals("متن واقعی داستان.", synopsis)
        assertEquals("+18", MediaMetadataParser.ageRating(description))
        assertEquals("پارسی", MediaMetadataParser.persianTitle("Original", description))
    }

    @Test
    fun `description with only metadata labels has no synopsis section`() {
        val labelsOnly = "نام اصلی: Mr Irrelevant\nامتیاز فیلم: 6.0/10\nرده سنی: PG-13"

        assertNull(MediaMetadataParser.cleanSynopsis(labelsOnly))
        assertEquals("PG-13", MediaMetadataParser.ageRating(labelsOnly))
    }

    @Test
    fun `raw series metadata labels and duplicate synopsis headings are removed`() {
        val raw = """
            خلاصه داستان
            تاریخ انتشار: 2008
            نام اصلی سریال : Breaking Bad
            امتیاز سریال : 9.5
            نام پارسی سریال : بریکینگ بد
            محصول کشور: آمریکا
            کیفیت: 1080p
            وضعیت سریال: پایان یافته
            زیرنویس چسبیده پارسی
            خلاصه سریال : والتر وایت یک معلم شیمی است.
            خلاصه داستان: والتر وایت یک معلم شیمی است.
        """.trimIndent()

        val metadata = MediaMetadataParser.parse(title = "Breaking Bad", description = raw)

        assertEquals("Breaking Bad", metadata.originalTitle)
        assertEquals("بریکینگ بد", metadata.persianTitle)
        assertEquals("آمریکا", metadata.country)
        assertEquals("والتر وایت یک معلم شیمی است.", metadata.synopsis)
        assertEquals("والتر وایت یک معلم شیمی است.", MediaMetadataParser.cleanSynopsis(raw))
    }

    @Test
    fun `removed labels never leak into synopsis even with media suffixes`() {
        val raw = listOf(
            "خلاصه داستان",
            "تاریخ انتشار: 2020",
            "نام اصلی سریال : Original Series",
            "امتیاز سریال : 8.2",
            "نام پارسی سریال : سریال اصلی",
            "نام فارسی فیلم : فیلم اصلی",
            "محصول کشور: کره جنوبی",
            "کیفیت",
            "وضعیت سریال: در حال پخش",
            "زیرنویس چسبیده پارسی",
            "داستان واقعی سریال.",
        ).joinToString("\n")

        val metadata = MediaMetadataParser.parse(title = "Original Series", description = raw)

        assertEquals("داستان واقعی سریال.", metadata.synopsis)
        assertEquals("Original Series", metadata.originalTitle)
        assertEquals("سریال اصلی", metadata.persianTitle)
        assertEquals("کره جنوبی", metadata.country)
        assertEquals("سریال اصلی", MediaMetadataParser.persianTitle("Original Series", raw))
    }

    @Test
    fun `blank or null description produces no synopsis and no age rating`() {
        assertNull(MediaMetadataParser.cleanSynopsis(null))
        assertNull(MediaMetadataParser.cleanSynopsis("   "))
        assertNull(MediaMetadataParser.ageRating(null))
        assertNull(MediaMetadataParser.ageRating(""))
    }

    @Test
    fun `toMetadata uses the parser and keeps the detail title`() {
        val detail = MediaDetail(
            id = 7,
            type = CatalogType.MOVIE,
            title = "Mr Irrelevant",
            description = mixedDescription,
            year = 2026,
            imdb = 6.8,
            posterUrl = null,
            coverUrl = null,
            genres = listOf("کمدی"),
            sources = emptyList(),
            countries = listOf("امریکا"),
        )

        val metadata = detail.toMetadata()

        assertEquals("Mr Irrelevant", metadata.originalTitle)
        assertEquals("یک خلاصه کاملاً تمیز از داستان فیلم.", metadata.synopsis)
        assertEquals("امریکا", metadata.country)
    }
}
