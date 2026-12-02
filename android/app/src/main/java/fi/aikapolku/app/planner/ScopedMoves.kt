package fi.aikapolku.app.planner

import fi.aikapolku.app.data.*
import java.time.LocalDate

/** The group card keeps its ID, membership, content and notification settings. */
internal object ScopedMoves {
    fun participants(groups: List<Group>, group: Group, eventId: String): List<String> {
        val raw = group.plan.event(eventId) ?: return emptyList()
        if (group.kind == GroupKind.ACTIVITY) return emptyList()
        val ids = if (group.kind == GroupKind.UNIT) Units.residents(group, groups) else group.members.distinct()
        return ids.filter { GroupSchedule.forMember(group, it, raw) != null }
    }

    /** A local override never mutates the shared plan. Whole-group is deliberately separate. */
    fun weekly(groups: List<Group>, groupId: String, eventId: String, ids: Set<String>,
               time: String, wholeGroup: Boolean): List<Group>? {
        val g = groups.firstOrNull { it.id == groupId } ?: return null
        val raw = g.plan.event(eventId) ?: return null
        val allowed = participants(groups, g, eventId).toSet()
        if (allowed.isEmpty() || ids.isEmpty() || !allowed.containsAll(ids)) return null
        if (raw.onceDate.isNotBlank()) return null
        val moved = WeekSchedule.retime(raw, time) ?: return null
        val next = if (wholeGroup) {
            if (ids != allowed) return null
            g.copy(plan = g.plan.copy(events = g.plan.events.map { if (it.id == eventId) moved else it }),
                eventTimes = g.eventTimes.filterNot { it.eventId == eventId })
        } else {
            val keep = g.eventTimes.filterNot { it.eventId == eventId && it.memberId in ids }
            val overrides = if (time == raw.time) emptyList() else ids.map { MemberEventTime(eventId, it, time) }
            g.copy(eventTimes = keep + overrides)
        }
        return groups.map { if (it.id == groupId) next else it }
    }

    /** Store only personal dated exceptions, even when every current participant is selected.
     * Group-day replacements are preserved, and canceled events cannot accidentally be revived. */
    fun dated(ownChanges: Map<String, List<EventChange>>, effectiveChanges: Map<String, List<EventChange>>,
              events: Map<String, WeekEvent>, date: LocalDate, time: String,
              reveal: (String) -> ChangeReveal, newId: () -> String): Map<String, List<EventChange>>? {
        if (events.isEmpty() || !WeekSchedule.validTime(time)) return null
        val result = linkedMapOf<String, List<EventChange>>()
        for ((id, event) in events) {
            if (WeekSchedule.retime(event, time) == null) return null
            val own = ownChanges[id].orEmpty()
            val existing = DayChanges.wholeChange(effectiveChanges[id].orEmpty(), date, event.id)
            if (existing?.type == ChangeType.CANCEL) return null
            val ownExisting = DayChanges.wholeChange(own, date, event.id)
            val change = if (existing != null) existing.copy(id = ownExisting?.id ?: newId(), time = time,
                type = if (existing.type == ChangeType.END) ChangeType.MOVE else existing.type)
                else Moves.dayChange(own, event.id, date, time, reveal(id), true, newId) ?: return null
            result[id] = DayChanges.upsert(own, change)
        }
        return result
    }
}
