package fi.aikapolku.app.profiles

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import fi.aikapolku.app.data.ProfileStore
import fi.aikapolku.app.timer.BackgroundTimer
import fi.aikapolku.app.week.EventReminders

/**
 * Profiilien muutokset käyttöliittymälle. [revision] kasvaa jokaisesta muutoksesta, jolloin
 * näkymät lukevat profiilit uudelleen; profiilin vaihtuessa koko sovelluksen tila luodaan
 * uudelleen (MainActivity: key(profiili)).
 */
internal object ProfileSession {
    private val revisionState = mutableIntStateOf(0)
    val revision: Int get() = revisionState.intValue

    fun changed() {
        revisionState.intValue++
    }

    // Asetuksista vaihdettaessa sovellus palaa vaihdon jälkeen Asetuksiin (ei etusivulle).
    @Volatile private var reopenSettings = false

    /** Kertakäyttöinen: true, jos edellinen vaihto tehtiin Asetuksista. */
    fun takeReopenSettings(): Boolean = reopenSettings.also { reopenSettings = false }

    /** Vaihto Asetukset-näkymästä: näkymä avautuu uudelleen uudelle asiakkaalle. */
    fun switchFromSettings(context: Context, id: String) {
        if (id == ProfileStore.currentId(context)) return
        reopenSettings = true
        switchTo(context, id)
    }

    /** Poisto Asetuksista: jos valittu asiakas poistetaan, Asetukset avautuu seuraavalle. */
    fun deleteFromSettings(context: Context, id: String): Boolean {
        if (id == ProfileStore.currentId(context)) reopenSettings = true
        return delete(context, id).also { if (!it) reopenSettings = false }
    }

    fun switchTo(context: Context, id: String) {
        if (id == ProfileStore.currentId(context)) return
        stopTimers(context)
        ProfileStore.switchTo(context, id)
        changed()
    }

    fun delete(context: Context, id: String): Boolean {
        stopTimersIfCurrent(context, setOf(id))
        val deleted = deleteData(context, id)
        // Poistetun profiilin ilmoitukset eivät saa enää tulla.
        EventReminders.reschedule(context.applicationContext)
        changed()
        return deleted
    }

    /** Ajastimet pois, jos valittu asiakas on poistettavien joukossa (pääsäikeessä ennen poistoa). */
    fun stopTimersIfCurrent(context: Context, ids: Set<String>) {
        if (ProfileStore.currentId(context) in ids) stopTimers(context)
    }

    /**
     * Profiilin tiedot ja laiteliitos pois (taustasäikeessä kelpaa). Kutsujan vastuulla:
     * [stopTimersIfCurrent] ennen, [EventReminders.reschedule] ja [changed] jälkeen.
     */
    fun deleteData(context: Context, id: String): Boolean {
        val deleted = ProfileStore.delete(context, id)
        // Paikan laitteella: poistetun asukkaan puhelimen liitos pois, ettei se enää hae tietoja.
        if (deleted) runCatching {
            val links = fi.aikapolku.app.link.LinkStore(context.applicationContext)
            links.peers().filter { it.resident == id }.forEach { links.removePeer(it.id, it.receiver) }
        }
        return deleted
    }

    /** Käynnissä olevat ajastimet pysäytetään, jotta edellisen profiilin hälytys ei soi uudessa. */
    private fun stopTimers(context: Context) {
        listOf("timer", "program").forEach { owner ->
            if (BackgroundTimer.running(context, owner)) {
                BackgroundTimer.stop(context, owner, BackgroundTimer.remaining(context, owner, 0L))
            }
        }
    }
}
