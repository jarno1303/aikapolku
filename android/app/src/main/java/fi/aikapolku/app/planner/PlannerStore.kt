package fi.aikapolku.app.planner

import android.content.Context
import fi.aikapolku.app.data.EventKind
import fi.aikapolku.app.data.Group
import fi.aikapolku.app.data.GroupStore
import fi.aikapolku.app.data.Leave
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.data.ProgramStore
import fi.aikapolku.app.data.WeekEvent
import fi.aikapolku.app.data.WeekPlan
import fi.aikapolku.app.data.WeekStore
import fi.aikapolku.app.week.EventReminders

/** Asukas suunnittelutilassa: tunnus ja nimi (ei muita tietoja). */
internal data class ResidentRef(val id: String, val name: String)

/**
 * Suunnittelutilan tallennus rajapinnan takana (30.11.2026): tabletti käyttää laitteen omaa
 * tallennusta ([AndroidPlannerStore]); tietokone- tai selainversio voi myöhemmin hakea samat
 * tiedot paikan laitteelta lähiverkon kautta toteuttamalla tämän rajapinnan.
 */
internal interface PlannerStore {
    fun residents(): List<ResidentRef>
    fun groups(): List<Group>
    fun ownPlans(ids: Collection<String>): Map<String, WeekPlan>
    fun saveOwnPlan(id: String, plan: WeekPlan) { error("Own plan editing unavailable") }
    fun programs(id: String): List<fi.aikapolku.app.data.DayProgram> = emptyList()
    fun leaves(): List<Leave>
    /** Näytettävä nimi kohdalle (päiväohjelman nimi, kortin nimi). */
    fun nameOf(residentId: String, event: WeekEvent): String
    /** Lomakortin teksti ("Lomalla – takaisin …"). */
    fun leaveTitle(leave: Leave): String
    /** Ryhmät tallennetaan kokonaisuutena; muistutukset ajastetaan uudelleen. */
    fun saveGroups(groups: List<Group>)
}

/** Laitteen oma tallennus (tabletti, puhelin). */
internal class AndroidPlannerStore(context: Context) : PlannerStore {
    private val app = context.applicationContext
    private val programNames = mutableMapOf<String, Map<String, String>>()

    override fun residents(): List<ResidentRef> = ProfileStore.list(app).map { ResidentRef(it.id, it.name) }

    override fun groups(): List<Group> = GroupStore(app).load()

    override fun ownPlans(ids: Collection<String>): Map<String, WeekPlan> = ids.associateWith { WeekStore(app, it).load() }

    override fun saveOwnPlan(id: String, plan: WeekPlan) {
        require(ProfileStore.list(app).any { it.id == id })
        WeekStore(app, id).save(plan)
        fi.aikapolku.app.data.ChangeStore(app, id).clean(java.time.LocalDate.now(),
            fi.aikapolku.app.data.ClientWeek.load(app, id, own = plan).eventIds())
        EventReminders.reschedule(app)
    }

    override fun programs(id: String) = ProgramStore(app, id).load()

    override fun leaves(): List<Leave> = GroupStore(app).leaves()

    override fun nameOf(residentId: String, event: WeekEvent): String {
        if (event.kind != EventKind.PROGRAM || event.programId.isBlank()) return event.cardName
        val names = programNames.getOrPut(residentId) { ProgramStore(app, residentId).load().associate { it.id to it.name } }
        return names[event.programId] ?: event.cardName
    }

    override fun leaveTitle(leave: Leave): String = fi.aikapolku.app.data.ClientWeek.leaveTitle(app, leave)

    override fun saveGroups(groups: List<Group>) {
        GroupStore(app).save(groups)
        EventReminders.reschedule(app)
    }
}
