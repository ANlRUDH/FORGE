package com.attan.forge

import com.attan.forge.core.util.FormatUtils
import com.attan.forge.data.model.AgentExportSnapshot
import com.attan.forge.data.model.AgentGamificationSummary
import com.attan.forge.data.model.AgentKpiSummary
import com.attan.forge.data.model.AgentPlanSummary
import com.attan.forge.data.model.PlanOverridePayload
import com.attan.forge.data.seed.WorkoutPlanSeed
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ForgeEngineTest {

    @Test
    fun planSeedMatchesExactGoogleSheetStructure() {
        val daysDefault = WorkoutPlanSeed.buildDays(day5OhpFirst = false)
        assertEquals(7, daysDefault.size)
        // Day 4 Arm Priority puts Bicep Curls & Hammer Curls FIRST!
        val day4 = daysDefault.first { it.dayNumber == 4 }
        assertTrue(day4.isArmPriority)
        assertEquals("bicep_curl", day4.exercises[0].exerciseId)
        assertEquals("hammer_curl", day4.exercises[1].exerciseId)
        assertEquals("pullup_or_heavy_lat", day4.exercises[2].exerciseId)

        // Day 5 toggle switches between Bench-first and OHP-first while keeping OH Tricep 2nd!
        val day5Bench = daysDefault.first { it.dayNumber == 5 }
        assertEquals("flat_bench_press", day5Bench.exercises[0].exerciseId)
        assertEquals("overhead_tricep_ext", day5Bench.exercises[1].exerciseId)

        val day5Ohp = WorkoutPlanSeed.buildDays(day5OhpFirst = true).first { it.dayNumber == 5 }
        assertEquals("overhead_press", day5Ohp.exercises[0].exerciseId)
        assertEquals("overhead_tricep_ext", day5Ohp.exercises[1].exerciseId)

        // Day 1 Deadlift has warmup 1a (30), 1b (47.5), working 1c (60)
        val day1 = daysDefault.first { it.dayNumber == 1 }
        assertEquals(30f, day1.exercises[0].defaultWeightKg)
        assertTrue(day1.exercises[0].isWarmupSet)
        assertEquals(60f, day1.exercises[2].defaultWeightKg)
        assertFalse(day1.exercises[2].isWarmupSet)

        // All referenced exercise IDs exist in EXERCISE_GUIDES
        daysDefault.forEach { d ->
            d.exercises.forEach { slot ->
                assertNotNull("Missing guide for ${slot.exerciseId}", WorkoutPlanSeed.EXERCISE_GUIDES[slot.exerciseId])
            }
        }
    }

    @Test
    fun dateAndCardioProgressionCalculations() {
        val start = LocalDate.of(2026, 12, 23) // Wed
        assertEquals(1, FormatUtils.planDayNumberForDate(start, start))
        assertEquals(2, FormatUtils.planDayNumberForDate(start.plusDays(1), start))
        assertEquals(7, FormatUtils.planDayNumberForDate(start.plusDays(6), start))
        assertEquals(1, FormatUtils.planDayNumberForDate(start.plusDays(7), start))

        // Photo due every 3 days starting Day 1
        assertTrue(FormatUtils.isPhotoDueDate(start, start))
        assertFalse(FormatUtils.isPhotoDueDate(start.plusDays(1), start))
        assertTrue(FormatUtils.isPhotoDueDate(start.plusDays(3), start))
        assertTrue(FormatUtils.isPhotoDueDate(start.plusDays(6), start))

        // Cardio weeks progression
        assertEquals("Week 1–2", WorkoutPlanSeed.cardioForWeek(1).weekRangeLabel)
        assertEquals("Week 3–4", WorkoutPlanSeed.cardioForWeek(3).weekRangeLabel)
        assertEquals("Week 5–6", WorkoutPlanSeed.cardioForWeek(6).weekRangeLabel)
        assertEquals("Week 7–8", WorkoutPlanSeed.cardioForWeek(7).weekRangeLabel)
        assertEquals("Week 9–10", WorkoutPlanSeed.cardioForWeek(10).weekRangeLabel)
        assertEquals(6, WorkoutPlanSeed.cardioForWeek(3).jogRounds)
    }

    @Test
    fun plateCalculatorComputesPerSideLoads() {
        val load60 = FormatUtils.calculatePlates(60f, 20f)
        assertEquals(listOf(20f), load60.perSidePlates)
        assertEquals(60f, load60.achievedTotalKg, 0.01f)

        val load47_5 = FormatUtils.calculatePlates(47.5f, 20f)
        assertEquals(listOf(10f, 2.5f, 1.25f), load47_5.perSidePlates)
        assertEquals(47.5f, load47_5.achievedTotalKg, 0.01f)

        val empty = FormatUtils.calculatePlates(20f, 20f)
        assertTrue(empty.perSidePlates.isEmpty())
    }

    @Test
    fun rolling7DayAverageHandlesGaps() {
        val d0 = LocalDate.of(2026, 12, 23)
        val data = listOf(
            d0 to 80f,
            d0.plusDays(1) to null,
            d0.plusDays(2) to 78f,
        )
        val map = FormatUtils.rolling7DayAverage(data)
        assertEquals(80f, map[d0]!!, 0.01f)
        assertEquals(80f, map[d0.plusDays(1)]!!, 0.01f)
        assertEquals(79f, map[d0.plusDays(2)]!!, 0.01f)
    }

    @Test
    fun agentJsonAndPatchRoundTrip() {
        val json = Json { prettyPrint = true; encodeDefaults = true }
        val snap = AgentExportSnapshot(
            exportedAtIso = "2026-12-23T08:00:00Z",
            plan = AgentPlanSummary("2026-12-23", 1, "Week 1–2", false, 2200, 140, 9000, listOf("Wed: Day 1 — Pull")),
            profileAndGamification = AgentGamificationSummary(150, 1, "Gym Rookie", 1, 2, 1, 1800f),
            kpis = AgentKpiSummary("2026-12-23", 80f, 80f, 80f, null, null, null, null, null, null, null, null, null, null, null, 1, 0, 0),
            progressionAlerts = emptyList(),
            elbowHealthFlag = "HEALTHY (9/10)",
            workoutSessions = emptyList(),
            dailyLogs = emptyList(),
            weeklyMeasurements = emptyList(),
            progressPhotos = emptyList(),
            activeOverrides = emptyList(),
            achievementsUnlocked = listOf("first_workout"),
        )
        val encoded = json.encodeToString(snap)
        assertTrue(encoded.contains("\"schemaVersion\": \"1.0\""))
        val decoded = json.decodeFromString<AgentExportSnapshot>(encoded)
        assertEquals("FORGE", decoded.appName)

        val patch = json.decodeFromString<PlanOverridePayload>(
            """{"noteFromAgent":"Bump bench!","day5OhpFirst":true,"exerciseUpdates":[{"exerciseId":"flat_bench_press","customWeightKg":42.5}]}"""
        )
        assertEquals(true, patch.day5OhpFirst)
        assertEquals(42.5f, patch.exerciseUpdates.first().customWeightKg)
    }

    @Test
    fun csvEscapeQuotesCommasAndQuotes() {
        assertEquals("simple", FormatUtils.csvEscape("simple"))
        assertEquals("\"a,b\"", FormatUtils.csvEscape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", FormatUtils.csvEscape("say \"hi\""))
    }
}
