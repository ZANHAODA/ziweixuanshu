package com.example

import com.example.data.model.Gender
import com.example.engine.BaZiCalculator
import com.example.engine.EarthlyBranch
import com.example.engine.HeavenlyStem
import com.example.engine.LunarCalendarConverter
import com.example.engine.SiHuaType
import com.example.engine.ZiWeiCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AstroEngineUnitTest {

    @Test
    fun lunarConverter_handlesKnownSolarDatesAccurately() {
        // 1995-01-31 is Lunar 1995-01-01 (乙亥年正月初一)
        val cny1995 = LunarCalendarConverter.solarToLunar(1995, 1, 31, 10)
        assertEquals(1995, cny1995.lunarYear)
        assertEquals(1, cny1995.lunarMonth)
        assertEquals(1, cny1995.lunarDay)
        assertEquals(HeavenlyStem.YI, cny1995.yearStem)
        assertEquals(EarthlyBranch.HAI, cny1995.yearBranch)

        // 2026-02-17 is Lunar 2026-01-01 (丙午年正月初一)
        val cny2026 = LunarCalendarConverter.solarToLunar(2026, 2, 17, 12)
        assertEquals(2026, cny2026.lunarYear)
        assertEquals(1, cny2026.lunarMonth)
        assertEquals(1, cny2026.lunarDay)
        assertEquals(HeavenlyStem.BING, cny2026.yearStem)
        assertEquals(EarthlyBranch.WU, cny2026.yearBranch)
    }

    @Test
    fun baziCalculator_computesPillarsAndElementsCleanly() {
        val chart = BaZiCalculator.calculate(1995, 8, 18, 10, Gender.MALE)
        assertEquals(4, chart.pillars.size)
        assertEquals(HeavenlyStem.YI, chart.yearPillar.stem)
        assertEquals(EarthlyBranch.HAI, chart.yearPillar.branch)
        assertEquals("日主", chart.dayPillar.stemTenGod)
        assertEquals(8, chart.daYunList.size)
        val totalPct = chart.elementScores.values.sum()
        assertTrue("Element percentages should sum near 100, got $totalPct", totalPct in 99.5f..100.5f)
        assertTrue(chart.favorableElements.isNotEmpty())
    }

    @Test
    fun ziWeiCalculator_placesAll14MainStarsAndAllFlyingSiHuaArrows() {
        val chart = ZiWeiCalculator.calculate(1995, 8, 18, 10, Gender.MALE, targetYear = 2026)
        assertEquals(12, chart.palacesByBranch.size)

        val allMainStars = chart.palacesByBranch.values.flatMap { it.mainStars }.map { it.name }.toSet()
        val expected14 = setOf(
            "紫微", "天机", "太阳", "武曲", "天同", "廉贞",
            "天府", "太阴", "贪狼", "巨门", "天相", "天梁", "七杀", "破军"
        )
        assertEquals(expected14, allMainStars)

        // Every palace must emit all 4 Flying Star Four Transformations (禄权科忌)
        chart.palacesByBranch.values.forEach { palace ->
            assertEquals(4, palace.flyingArrows.size)
            val types = palace.flyingArrows.map { it.siHuaType }.toSet()
            assertEquals(SiHuaType.entries.toSet(), types)
            palace.flyingArrows.forEach { arrow ->
                assertNotNull(chart.palacesByBranch[arrow.targetBranchIndex])
            }
        }
    }

    @Test
    fun lateZiHour_andEdgeDates_doNotCrash() {
        val lateZi = ZiWeiCalculator.calculate(2000, 12, 31, 23, Gender.FEMALE, targetYear = 2026)
        assertEquals(12, lateZi.palacesByBranch.size)
        val leapYearFeb = BaZiCalculator.calculate(2024, 2, 29, 0, Gender.MALE)
        assertEquals(4, leapYearFeb.pillars.size)
    }
}
