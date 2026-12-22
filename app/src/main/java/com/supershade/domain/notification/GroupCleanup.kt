package com.supershade.domain.notification

/** The parts of a posted notification that group cleanup needs. */
data class GroupMember(val key: String, val group: String, val isSummary: Boolean, val isClearable: Boolean)

/** Summaries in [groups] that have no child left and can be cancelled. */
fun orphanSummaryKeys(groups: Set<String>, members: List<GroupMember>): List<String> =
    members.filter { it.group in groups }
        .groupBy { it.group }
        .values
        .filter { group -> group.all { it.isSummary } }
        .flatten()
        .filter { it.isClearable }
        .map { it.key }
