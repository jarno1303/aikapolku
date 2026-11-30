package fi.aikapolku.app.data

/**
 * Yksikön poisto (30.11.2026): mitä poistetaan, kun ohjaaja poistaa yksikön.
 * Puhdas funktio; tallennus ja asukkaiden poisto tehdään kutsujassa.
 *
 * - [subUnits]: yksikön kaikki alayksiköt (myös alempien tasojen); tyhjä, jos ne säilytetään.
 * - [ownGroups]: toiminnat ja ryhmät, joiden kaikki jäsenet ovat poistettavien yksiköiden asukkaita.
 * - [sharedGroups]: toiminnat ja ryhmät, joissa on myös muiden asukkaita (säilyvät aina).
 * - [residents]: poistettavien yksiköiden asukkaat (alayksiköiden vain, jos nekin poistetaan),
 *   paitsi ne, jotka kuuluvat myös säilyvään yksikköön ([keptResidents]).
 */
internal data class UnitDeletionPlan(
    val unit: Group,
    val subUnits: List<Group>,
    val ownGroups: List<Group>,
    val sharedGroups: List<Group>,
    val residents: List<String>,
    val keptResidents: List<String> = emptyList()
)

/** Ohjaajan valinnat. Yksikkö itse poistetaan aina. */
internal data class UnitDeletionChoice(
    val subUnits: Boolean = true,
    val ownGroups: Boolean = true,
    val residents: Boolean = false
)

/** Poiston tulos: tallennettavat ryhmät, poistettujen ryhmien tunnukset ja poistettavat asukkaat. */
internal data class UnitDeletionResult(
    val groups: List<Group>,
    val removedGroupIds: Set<String>,
    val residents: List<String>
)

internal object UnitDeletion {
    /** [withSubUnits] = false: alayksiköt säilyvät, joten vain yksikön suorat asukkaat ja heidän ryhmänsä. */
    fun plan(unit: Group, all: List<Group>, withSubUnits: Boolean = true): UnitDeletionPlan {
        val subs = mutableListOf<Group>()
        fun walk(g: Group, seen: Set<String>) {
            Units.children(g, all).forEach { c ->
                if (c.id in seen || c.id == unit.id || subs.any { it.id == c.id }) return@forEach
                subs += c
                walk(c, seen + c.id)
            }
        }
        if (withSubUnits) walk(unit, setOf(unit.id))
        val removedUnits = setOf(unit.id) + subs.map { it.id }
        val candidates = (unit.members + subs.flatMap { it.members }).distinct()
        // Jäsenyys ei ole yksinomainen: säilyvään yksikköön kuuluvaa asukasta ei koskaan poisteta.
        val (kept, residents) = candidates.partition { r ->
            all.any { it.kind == GroupKind.UNIT && it.id !in removedUnits && r in it.members }
        }
        val others = all.filter { it.kind != GroupKind.UNIT && it.members.any { m -> m in candidates } }
        val (own, shared) = others.partition { g -> g.members.all { it in candidates } }
        return UnitDeletionPlan(unit, subs, own, shared, residents, kept)
    }

    /**
     * Soveltaa valinnat. Jos alayksiköitä ei poisteta, suorat alayksiköt siirtyvät poistetun
     * yksikön yläyksikön alle (tai omiksi yksiköikseen). Jaettuihin ryhmiin ei kosketa; poistettavat
     * asukkaat poistuvat niistä asukkaan poiston yhteydessä.
     */
    fun apply(all: List<Group>, unit: Group, choice: UnitDeletionChoice): UnitDeletionResult {
        val plan = plan(unit, all, choice.subUnits)
        val removed = buildSet {
            add(plan.unit.id)
            plan.subUnits.forEach { add(it.id) }
            if (choice.ownGroups) plan.ownGroups.forEach { add(it.id) }
        }
        val kept = all.filterNot { it.id in removed }.map { g ->
            if (g.kind == GroupKind.UNIT && g.parentId == plan.unit.id) {
                val p = plan.unit.parentId
                g.copy(parentId = if (p == g.id || p in removed) "" else p)
            } else g
        }
        val residents = if (choice.residents) plan.residents else emptyList()
        return UnitDeletionResult(UnitOverrides.reconcile(kept), removed, residents)
    }
}
