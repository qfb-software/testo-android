package com.example.tablet_app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class ShiftRulesTest {
    private val day = "1. Vardiya"
    private val night = "2. Vardiya"
    private val branch = Branch(
        id = 1,
        name = "Test",
        timezone = "Europe/Istanbul",
        shiftSchedule = mapOf(night to ShiftHours("22:00", "02:00"), day to ShiftHours("08:00", "17:00")),
    )

    private fun time(value: String): Long = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone(branch.timezone)
        isLenient = false
    }.parse("2026-12-14 $value")!!.time

    @Test fun nightWindowIncludesStartAndExcludesEndAcrossMidnight() {
        assertTrue(branch.isShiftOpen(night, time("23:59")))
        assertTrue(branch.isShiftOpen(night, time("22:00")))
        assertTrue(branch.isShiftOpen(night, time("00:00")))
        assertTrue(branch.isShiftOpen(night, time("00:30")))
        assertFalse(branch.isShiftOpen(night, time("02:00")))
    }

    @Test fun daytimeAndDefaultSelectionUseBranchSchedule() {
        assertTrue(branch.isShiftOpen(day, time("12:00")))
        assertEquals(day, branch.defaultShift(setOf(day, night), night, time("12:00")))
        assertEquals(night, branch.defaultShift(setOf(day, night), day, time("23:59")))
        assertEquals(night, branch.defaultShift(setOf(day, night), null, time("00:30")))
        assertEquals(night, branch.defaultShift(setOf(day, night), night, time("00:30")))
        assertEquals(day, branch.defaultShift(setOf(day, night), null, time("02:00")))
    }

    @Test fun priorNormalDraftAppearsOnlyWhileFollowingNightShiftIsOpenAfterMidnight() {
        val draft = FormDraft("draft", night, "2026-12-13", false, "0")
        assertTrue(draft.isVisibleFor("2026-12-14", branch, time("00:30")))
        assertFalse(draft.isVisibleFor("2026-12-14", branch, time("23:59")))
        assertFalse(draft.isVisibleFor("2026-12-14", branch, time("02:00")))
        val olderDraft = draft.copy(date = "2026-12-12")
        assertFalse(olderDraft.isVisibleFor("2026-12-14", branch, time("00:30")))
        val differentShift = draft.copy(shift = day)
        assertFalse(differentShift.isVisibleFor("2026-12-14", branch, time("00:30")))
    }

    @Test fun carryDraftRetainsExistingVisibilityAcrossDates() {
        val carryDraft = FormDraft("carry", day, "2026-12-10", false, "0", sourceSubmissionId = 4)
        assertTrue(carryDraft.isVisibleFor("2026-12-14", branch, time("12:00")))
    }
}
