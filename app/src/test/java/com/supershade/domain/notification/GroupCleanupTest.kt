package com.supershade.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupCleanupTest {
    private fun member(key: String, summary: Boolean = false, clearable: Boolean = true, group: String = "g") =
        GroupMember(key, group, summary, clearable)

    @Test fun summaryWithoutChildrenIsCancelled() {
        assertEquals(listOf("s"), orphanSummaryKeys(setOf("g"), listOf(member("s", summary = true))))
    }

    @Test fun summaryWithAChildStays() {
        val members = listOf(member("s", summary = true), member("c"))
        assertEquals(emptyList<String>(), orphanSummaryKeys(setOf("g"), members))
    }

    @Test fun otherGroupsAndOngoingSummariesAreLeftAlone() {
        val members = listOf(member("o", summary = true, group = "other"), member("s", summary = true, clearable = false))
        assertEquals(emptyList<String>(), orphanSummaryKeys(setOf("g"), members))
    }
}
