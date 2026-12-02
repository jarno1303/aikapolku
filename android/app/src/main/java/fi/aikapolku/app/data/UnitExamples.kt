package fi.aikapolku.app.data

import android.content.Context
import fi.aikapolku.app.cards.CardArt
import java.util.UUID

/** A fresh example, never overwrites existing residents or groups. */
internal object UnitExamples {
    private fun id() = UUID.randomUUID().toString()
    private fun card(context: Context, key: String) =
        CardArt.templates.firstOrNull { it.id == key }?.let { context.getString(it.nameRes) } ?: key

    val sampleNames = listOf("Demo Aino", "Demo Eero", "Demo Liisa", "Demo Mikko", "Demo Sari",
        "Demo Oskari", "Demo Emma", "Demo Juhani", "Demo Veera", "Demo Kalle")

    fun create(context: Context, name: String, names: List<String>): List<String> {
        require(names.size == 10 && names.all { it.isNotBlank() && it.trim().length <= 30 })
        require(name.isNotBlank())
        val store = GroupStore(context)
        require(store.load().none { it.kind == GroupKind.UNIT && it.name.equals(name.trim(), true) })
        val ids = names.map { ProfileStore.add(context, it.trim()).id }
        val days = (1..5).toSet()
        fun meal(key: String, time: String, ds: Set<Int> = days) =
            MealSpec(key, card(context, key), time, null, days = ds)
        val a = listOf(ids[0], ids[1], ids[5], ids[6]).toSet()
        val b = ids.toSet() - a
        val activities = listOf(
            ActivitySpec("Päivätoiminta A", "builtin:schoolwork", (1..5).map {
                ActivitySession(it, if (it == 4) "09:30" else "09:00", "12:00")
            }, a),
            ActivitySpec("Päivätoiminta B", "builtin:crafts", (1..5).map {
                ActivitySession(it, if (it == 3) "13:30" else "13:00", "16:00")
            }, b)
        )
        val meals = listOf(meal("dress", "07:00"), meal("breakfast", "07:30"),
            meal("brush_teeth", "08:00"), meal("morning_meeting", "08:30"),
            meal("lunch_meal", "12:15"), meal("snack", "16:15"),
            meal("dinner", "17:00"), meal("evening_snack", "19:30"), meal("sleep", "21:00"))
        val rounds = listOf(
            RoundSpec(RoundTarget.SubUnit(0), listOf(meal("crafts", "18:00", setOf(1, 3)))),
            RoundSpec(RoundTarget.SubUnit(1), listOf(meal("music", "18:00", setOf(2, 4)))),
            RoundSpec(RoundTarget.Selected("Liikuntaryhmä", setOf(ids[0], ids[2], ids[4])),
                listOf(meal("exercise", "18:00", setOf(2)))),
            RoundSpec(RoundTarget.Selected("Lukuryhmä", setOf(ids[5], ids[7], ids[9])),
                listOf(meal("reading", "18:00", setOf(3))))
        )
        val spec = UnitSpec(name.trim(), listOf(SubUnitSpec("Koivu", ids.take(5)),
            SubUnitSpec("Mänty", ids.drop(5))), emptyList(), meals, activities, rounds)
        store.save(UnitOverrides.reconcile(store.load() + UnitSetup.build(spec, ::id)))
        val cards = listOf("music", "exercise", "reading", "crafts", "outdoors", "gaming")
        ids.forEachIndexed { index, resident ->
            val events = listOf(1 + index % 5, 1 + (index + 2) % 5).mapIndexed { offset, day ->
                val key = cards[(index + offset) % cards.size]
                WeekEvent(id(), day, WeekSchedule.WEEK_A, "18:45", EventKind.CARD,
                    cardName = card(context, key), cardPhoto = "builtin:" + key)
            }
            WeekStore(context, resident).save(WeekPlan(events))
        }
        return ids
    }

    /** Copies only reusable structure, built-in card events and shared activities.
     * No original profile identifiers, individual events, pictures, audio, links or notes. */
    /** Copy structure and reusable shared schedules only; residents are added explicitly later. */
    fun copyTemplate(context: Context, sourceId: String, name: String): List<String> {
        val store = GroupStore(context)
        val all = store.load()
        val root = all.first { it.id == sourceId && it.kind == GroupKind.UNIT }
        require(name.isNotBlank() && all.none { it.kind == GroupKind.UNIT && it.name.equals(name.trim(), true) })
        val copied = UnitTemplate.copy(all, root.id, name.trim(), emptyMap(), { key ->
            CardArt.templates.firstOrNull { it.id == key }?.let { context.getString(it.nameRes) }
        }, ::id)
        store.save(UnitOverrides.reconcile(all + copied))
        return emptyList()
    }
}

/** Pure template builder; never copies profile data or private media. */
internal object UnitTemplate {
    fun copy(all: List<Group>, sourceId: String, name: String, residents: Map<String, String>,
             builtinName: (String) -> String?, newId: () -> String): List<Group> {
        val source = all.first { it.id == sourceId && it.kind == GroupKind.UNIT }
        val tree = all.filter { it.kind == GroupKind.UNIT && (it.id == sourceId ||
            Units.ancestors(it, all).any { ancestor -> ancestor.id == sourceId }) }
        val oldResidents = Units.residents(source, all).toSet()
        require(residents.keys.all { it in oldResidents } && residents.values.toSet().size == residents.size)
        val unitIds = tree.associate { it.id to newId() }
        fun plan(p: WeekPlan) = p.copy(events = p.events.mapNotNull { event ->
            if (event.onceDate.isNotBlank() || event.kind != EventKind.CARD || !event.cardPhoto.startsWith("builtin:")) return@mapNotNull null
            val label = builtinName(event.cardPhoto.removePrefix("builtin:")) ?: return@mapNotNull null
            event.copy(id = newId(), cardName = label, programId = "", notify = false, notifyBefore = 0)
        })
        fun members(g: Group) = g.members.mapNotNull { residents[it] }
        val units = tree.map { g ->
            Group(unitIds.getValue(g.id), if (g.id == sourceId) name else g.name,
                members(g), plan(g.plan), kind = GroupKind.UNIT, parentId = unitIds[g.parentId].orEmpty())
        }
        val shared = all.filter { it.kind != GroupKind.UNIT && it.members.distinct().size >= 2 &&
            it.members.all { member -> member in oldResidents } }
        val extra = shared.mapIndexed { i, g ->
            Group(newId(), if (g.kind == GroupKind.ACTIVITY) "Toiminta " + (i + 1) else "Joukko " + (i + 1),
                members(g), plan(g.plan), kind = g.kind, sessions = g.sessions,
                cardPhoto = g.cardPhoto.takeIf { it.startsWith("builtin:") && builtinName(it.removePrefix("builtin:")) != null }.orEmpty(),
                overrides = g.overrides)
        }
        return UnitOverrides.reconcile(units + extra)
    }
}
