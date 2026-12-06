package com.volgatrail.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DestinationGuideTest {
    @Test fun bundledDestinationIdsAreUnique() {
        val ids = DestinationGuides.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun bundledGuidesContainRussianAndEnglishContent() {
        assertTrue(DestinationGuides.all.isNotEmpty())
        DestinationGuides.all.forEach { guide ->
            assertFalse(guide.nameRu.isBlank())
            assertFalse(guide.nameEn.isBlank())
            assertFalse(guide.summaryRu.isBlank())
            assertFalse(guide.summaryEn.isBlank())
            assertTrue(guide.highlightsRu.isNotEmpty())
            assertTrue(guide.highlightsEn.isNotEmpty())
            assertFalse(guide.tipsRu.isBlank())
            assertFalse(guide.tipsEn.isBlank())
        }
    }

    @Test fun initialGuideCollectionIncludesSevenDestinations() {
        assertEquals(7, DestinationGuides.all.size)
    }

    @Test fun blankSearchReturnsEveryGuide() {
        assertEquals(DestinationGuides.all.size, DestinationGuides.all.count { it.matches("") })
        assertEquals(DestinationGuides.all.size, DestinationGuides.all.count { it.matches("   ") })
    }

    @Test fun russianCityAndRegionSearchIsCaseInsensitive() {
        assertTrue(DestinationGuides.all.first { it.id == "kazan" }.matches("КАЗАНЬ"))
        assertTrue(DestinationGuides.all.first { it.id == "kazan" }.matches("татарстан"))
    }

    @Test fun englishCityAndRegionSearchIsCaseInsensitive() {
        assertTrue(DestinationGuides.all.first { it.id == "kaliningrad" }.matches("KALININGRAD"))
        assertTrue(DestinationGuides.all.first { it.id == "kaliningrad" }.matches("oblast"))
    }

    @Test fun unrelatedSearchDoesNotMatchAnyGuide() {
        assertTrue(DestinationGuides.all.none { it.matches("Atlantis") })
    }
}
