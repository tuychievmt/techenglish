package com.techenglish.app.feature.academic

import com.techenglish.app.core.designsystem.TactileDarkPalette
import com.techenglish.app.core.designsystem.TactileLightPalette
import com.techenglish.domain.algorithm.Sm2Engine
import com.techenglish.domain.model.ReviewQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class SrsV4RatingAndLabelsTest {

    @Test
    fun `four sm2 buttons use short labels and distinct semantic colors`() {
        assertEquals(
            listOf("Снова", "Сложно", "Хорошо", "Легко"),
            ReviewQuality.entries.map(::srsRatingLabel)
        )
        listOf(TactileDarkPalette, TactileLightPalette).forEach { palette ->
            val styles = ReviewQuality.entries.associateWith { srsRatingStyle(it, palette) }
            assertEquals(palette.dangerRed, styles.getValue(ReviewQuality.FORGOT).container)
            assertEquals(palette.dangerRedLip, styles.getValue(ReviewQuality.FORGOT).lip)
            assertEquals(palette.warningOrange, styles.getValue(ReviewQuality.HARD).container)
            assertEquals(palette.warningOrangeLip, styles.getValue(ReviewQuality.HARD).lip)
            assertEquals(palette.accentBlue, styles.getValue(ReviewQuality.GOOD).container)
            assertEquals(palette.accentBlueLip, styles.getValue(ReviewQuality.GOOD).lip)
            assertEquals(palette.primaryGreen, styles.getValue(ReviewQuality.EASY).container)
            assertEquals(palette.primaryGreenLip, styles.getValue(ReviewQuality.EASY).lip)
            assertEquals(4, styles.values.map { it.container }.toSet().size)
        }
    }

    @Test
    fun `new card previews read as under 10 min, 1, 3 and 6 days`() {
        val preview = Sm2Engine().previewIntervals(0, Sm2Engine.INITIAL_EASE_FACTOR, 0, nowMillis = 0L)
        assertEquals(
            listOf("< 10 мин", "1 дн.", "3 дн.", "6 дн."),
            ReviewQuality.entries.map { srsIntervalLabel(preview.getValue(it)) }
        )
    }

    @Test
    fun `academic srs button and verification status labels`() {
        assertEquals("Учить SRS", academicSrsButtonLabel(0))
        assertEquals("SRS (7)", academicSrsButtonLabel(7))
        assertEquals("подтверждён", verificationStatusRu("verified"))
        assertEquals("custom", verificationStatusRu("custom"))
    }
}
