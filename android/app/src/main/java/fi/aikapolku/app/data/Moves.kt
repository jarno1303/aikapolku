package fi.aikapolku.app.data

import java.time.LocalDate

/*
 * Kohdan siirto raahaamalla uuteen aikaan: tälle päivälle (päivän muutos) tai asiakkaan
 * viikko-ohjelmaan joka viikolle. Puhdas logiikka, testattavissa ilman laitetta.
 */
internal object Moves {

    /**
     * Vain tänään: päivän muutos uuteen aikaan. Jos kohta on tälle päivälle jo korvattu,
     * korvaus säilyy ja vain aika vaihtuu; muuten siirto (MOVE). Peruttua ei siirretä.
     */
    fun dayChange(
        changes: List<EventChange>,
        eventId: String,
        date: LocalDate,
        time: String,
        reveal: ChangeReveal,
        showOriginal: Boolean,
        newId: () -> String
    ): EventChange? {
        val existing = DayChanges.wholeChange(changes, date, eventId)
        return when (existing?.type) {
            ChangeType.CANCEL -> null
            ChangeType.REPLACE -> existing.copy(time = time)
            // Kertakohta siirtyy itse; uusi loppuaika säilyy siirrossa.
            ChangeType.ADD -> existing.copy(time = time)
            ChangeType.END -> existing.copy(type = ChangeType.MOVE, time = time)
            else -> EventChange(
                id = existing?.id ?: newId(),
                date = date,
                eventId = eventId,
                type = ChangeType.MOVE,
                time = time,
                reveal = reveal,
                showOriginal = showOriginal
            )
        }
    }

    /** Joka viikko: muuttuneet tallennettavat (asiakkaan oma viikko ja mahdollinen ryhmä). */
    data class Weekly(val own: WeekPlan, val group: Group?)

    /**
     * Joka viikko tälle asiakkaalle. Oma kohta saa uuden ajan. Ryhmän kohdalle tallennetaan
     * asukaskohtainen aikapoikkeus; alkuperäinen tunnus, sisältö ja muistutus säilyvät. [date] = päivä,
     * jolta siirto tehtiin (viikonpäivä ja oma A/B-viikko).
     */
    fun weekly(
        own: WeekPlan,
        groups: List<Group>,
        memberId: String,
        eventId: String,
        date: LocalDate,
        time: String,
        newId: () -> String
    ): Weekly? {
        if (own.event(eventId) != null) {
            val moved = WeekSchedule.retime(own.event(eventId) ?: return null, time) ?: return null
            return Weekly(own.copy(events = own.events.map { if (it.id == eventId) moved else it }), null)
        }
        val (groupId, rawId) = GroupSchedule.parse(eventId) ?: return null
        val group = groups.firstOrNull { it.id == groupId && (memberId in it.members ||
            (it.kind == GroupKind.UNIT && memberId in Units.residents(it, groups))) } ?: return null
        val raw = group.plan.event(rawId) ?: return null
        GroupSchedule.forMember(group, memberId, raw) ?: return null
        WeekSchedule.retime(raw, time) ?: return null
        val keep = group.eventTimes.filterNot { it.eventId == rawId && it.memberId == memberId }
        val override = if (raw.time == time) emptyList() else listOf(MemberEventTime(rawId, memberId, time))
        return Weekly(own, group.copy(eventTimes = keep + override))
    }
}
