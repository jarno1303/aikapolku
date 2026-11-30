package fi.aikapolku.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Asukaskierros ja Oikeudet ja päätökset -kortti (B6), 30.11.2026.
 *
 * Tallennetaan profiilikohtaisesti ([ProfileScope.RESIDENT]): poistuu asukkaan mukana, kulkee
 * salattuun laitteen varmuuskopioon ja asukkaan vientiin, EI siirry asukkaan puhelimeen
 * (ResidentPackage.BASES). Ei diagnooseja, tuomioistuimen päätöksiä eikä perusteluja kyvyistä:
 * vain valinnat, päätös ja päättäjä sekä lyhyt tilannekuvaus ([stressNote]).
 */
internal enum class Stressor(val key: String) {
    SOUNDS("sounds"),
    TOO_MUCH("too_much"),
    WAITING("waiting"),
    CHANGES("changes"),
    HURRY("hurry");

    companion object {
        fun from(key: String?): Stressor? = entries.firstOrNull { it.key == key }
    }
}

/** Kuka päättää tietojen jakamisesta (tutkielma luku 12). */
internal enum class Decider(val key: String) {
    SELF("self"),
    SUPPORTED("supported"),
    GUARDIAN("guardian"),
    REPRESENTATIVE("representative");

    companion object {
        fun from(key: String?): Decider = entries.firstOrNull { it.key == key } ?: SELF
    }
}

internal enum class PhotoPreference(val key: String) {
    BUILTIN("builtin"),
    OWN("own");

    companion object {
        fun from(key: String?): PhotoPreference = entries.firstOrNull { it.key == key } ?: BUILTIN
    }
}

/** Mieluisa asia: kortin nimi ja kuva (valmis "builtin:x" tai oma tiedosto). */
internal data class Favorite(val name: String, val photo: String)

/** Oikeudet ja päätökset -kortin merkintä: milloin ja mitä muutettiin (kuka = ohjaajan nimikirjaimet). */
internal data class RightsLogEntry(val at: String, val by: String, val text: String)

internal data class RightsCard(
    val decider: Decider = Decider.SELF,
    /** Laillinen edustaja: ohjaaja on tarkistanut määräyksen (asiakirjaa ei tallenneta). */
    val representativeChecked: Boolean = false,
    val lastReview: LocalDate? = null,
    val reviewedBy: String = "",
    /** Tarkistusväli kuukausina: 3, 6 tai 12. */
    val reviewMonths: Int = 6,
    val log: List<RightsLogEntry> = emptyList()
)

internal data class ResidentInfo(
    val stressors: Set<Stressor> = emptySet(),
    /** Muu kuormittava tilanne vapaana tekstinä (enintään [NOTE_MAX] merkkiä); vain ohjaajille. */
    val stressNote: String = "",
    val favorites: List<Favorite> = emptyList(),
    val photos: PhotoPreference = PhotoPreference.BUILTIN,
    /** Asukaskierroksen vaihe: -1 = ei aloitettu, [ResidentRound.DONE] = valmis. */
    val roundStep: Int = -1,
    val rights: RightsCard = RightsCard()
) {
    val roundStarted: Boolean get() = roundStep >= 0
    val roundDone: Boolean get() = roundStep >= ResidentRound.DONE

    companion object {
        const val NOTE_MAX = 150
        const val FAVORITES_MAX = 8
        const val LOG_MAX = 50
    }
}

internal object ResidentRound {
    /** Kysymykset: omat menot, kuvat ja äänet, mieluisat, kuormitus, muutokset, oikeudet, yhteenveto. */
    const val STEPS = 7
    const val DONE = 100
    /** Oikeudet ja päätökset -kysymyksen indeksi (tarkistusmuistutus avaa suoraan). */
    const val RIGHTS_STEP = 5
    val REVIEW_CHOICES = listOf(3, 6, 12)

    /** Tarkistus myöhässä: ei koskaan tarkistettu tai väli kulunut. */
    fun reviewDue(card: RightsCard, today: LocalDate): Boolean {
        val last = card.lastReview ?: return true
        return !today.isBefore(last.plusMonths(card.reviewMonths.toLong()))
    }

    /** Lisää merkinnän lokiin (uusin ensin, enintään [ResidentInfo.LOG_MAX]). */
    fun withLog(card: RightsCard, entry: RightsLogEntry): RightsCard =
        card.copy(log = (listOf(entry) + card.log).take(ResidentInfo.LOG_MAX))

    /** Lyhyt kuvaus kortin muutoksista lokiin; tyhjä = ei muutosta. Tekstit kutsujalta (kieli). */
    fun diff(old: RightsCard, new: RightsCard, describe: (RightsCard) -> List<String>): List<String> {
        val a = describe(old)
        val b = describe(new)
        return b.filter { it !in a }
    }

    fun note(text: String): String = text.replace(Regex("\\s+"), " ").trim().take(ResidentInfo.NOTE_MAX)
}

/** Asetus, jota kuormitusehdotus muuttaa. Arvot ovat asetusten omia avaimia. */
internal enum class SuggestedSetting {
    END_SOUND, SOON_AUDIO, TIMELINE, SHOW_TIMES, TIME_MODE, GAP_CARD, CHANGE_REVEAL, WARN_MIN, MORE_TIME
}

internal data class Suggestion(val setting: SuggestedSetting, val value: String, val from: Stressor)

/**
 * Kuormittavista tekijöistä ehdotetut asetukset (yleinen tieto autismikirjon ja
 * toiminnanohjauksen tuesta, ei yksilön tuntemus): ohjaaja vahvistaa tai poistaa.
 * Sama asetus vain kerran; ensimmäinen [Stressor]-järjestyksessä voittaa.
 */
internal object StressSuggestions {
    private fun of(s: Stressor): List<Pair<SuggestedSetting, String>> = when (s) {
        Stressor.SOUNDS -> listOf(
            SuggestedSetting.END_SOUND to TimeDisplayPrefs.SOUND_OFF,
            SuggestedSetting.SOON_AUDIO to RunPreferences.AUDIO_SILENT
        )
        Stressor.TOO_MUCH -> listOf(
            SuggestedSetting.TIMELINE to TimelineMode.NEXT.key,
            SuggestedSetting.SHOW_TIMES to "false",
            SuggestedSetting.TIME_MODE to TimeDisplayPrefs.CALM
        )
        Stressor.WAITING -> listOf(
            SuggestedSetting.GAP_CARD to ClientViewPrefs.GAP_FREE,
            SuggestedSetting.TIME_MODE to TimeDisplayPrefs.RING
        )
        Stressor.CHANGES -> listOf(
            SuggestedSetting.CHANGE_REVEAL to ChangeReveal.EVENING.key,
            SuggestedSetting.WARN_MIN to "5"
        )
        Stressor.HURRY -> listOf(
            SuggestedSetting.WARN_MIN to "5",
            SuggestedSetting.MORE_TIME to "3",
            SuggestedSetting.TIME_MODE to TimeDisplayPrefs.CALM
        )
    }

    fun forStressors(stressors: Set<Stressor>): List<Suggestion> {
        val out = mutableListOf<Suggestion>()
        Stressor.entries.filter { it in stressors }.forEach { s ->
            of(s).forEach { (setting, value) ->
                if (out.none { it.setting == setting }) out += Suggestion(setting, value, s)
            }
        }
        return out
    }

    /** Asetuksen nykyinen arvo asukkaalla (samassa muodossa kuin [Suggestion.value]). */
    fun current(context: Context, profileId: String, setting: SuggestedSetting): String {
        val timer = ProfileScope.prefs(context, ProfileScope.TIMER_PREFS, profileId)
        val run = ProfileScope.prefs(context, ProfileScope.RUN_PREFS, profileId)
        return when (setting) {
            SuggestedSetting.END_SOUND -> timer.getString(TimeDisplayPrefs.END_SOUND_KEY, TimeDisplayPrefs.SOUND_OFF) ?: TimeDisplayPrefs.SOUND_OFF
            SuggestedSetting.SOON_AUDIO -> run.getString("audio_" + RunPreferences.SOON, RunPreferences.AUDIO_SILENT) ?: RunPreferences.AUDIO_SILENT
            SuggestedSetting.TIMELINE -> run.getString("client_timeline", TimelineMode.FULL.key) ?: TimelineMode.FULL.key
            SuggestedSetting.SHOW_TIMES -> run.getBoolean("client_times", true).toString()
            SuggestedSetting.TIME_MODE -> timer.getString(TimeDisplayPrefs.KEY, TimeDisplayPrefs.NUMBERS) ?: TimeDisplayPrefs.NUMBERS
            SuggestedSetting.GAP_CARD -> run.getString("client_gap_card", ClientViewPrefs.GAP_FREE) ?: ClientViewPrefs.GAP_FREE
            SuggestedSetting.CHANGE_REVEAL -> ChangeStore(context, profileId).lastReveal.key
            SuggestedSetting.WARN_MIN -> timer.getInt(TimeDisplayPrefs.WARN_KEY, TimeDisplayPrefs.WARN_DEFAULT).toString()
            SuggestedSetting.MORE_TIME -> timer.getInt(MoreTime.MINUTES_KEY, MoreTime.MINUTES_DEFAULT).toString()
        }
    }

    /** Ottaa ehdotuksen käyttöön asukkaalle [profileId] (ohjaaja on vahvistanut). */
    fun apply(context: Context, profileId: String, s: Suggestion) {
        val app = context.applicationContext
        val timer = ProfileScope.prefs(app, ProfileScope.TIMER_PREFS, profileId).edit()
        val run = ProfileScope.prefs(app, ProfileScope.RUN_PREFS, profileId).edit()
        when (s.setting) {
            SuggestedSetting.END_SOUND -> timer.putString(TimeDisplayPrefs.END_SOUND_KEY, s.value)
            SuggestedSetting.SOON_AUDIO -> run.putString("audio_" + RunPreferences.SOON, s.value)
            SuggestedSetting.TIMELINE -> run.putString("client_timeline", s.value)
            SuggestedSetting.SHOW_TIMES -> run.putBoolean("client_times", s.value.toBoolean())
            SuggestedSetting.TIME_MODE -> timer.putString(TimeDisplayPrefs.KEY, s.value)
            SuggestedSetting.GAP_CARD -> run.putString("client_gap_card", s.value)
            SuggestedSetting.CHANGE_REVEAL -> ChangeStore(app, profileId).setDefaultReveal(ChangeReveal.from(s.value))
            SuggestedSetting.WARN_MIN -> timer.putInt(TimeDisplayPrefs.WARN_KEY, s.value.toInt())
            SuggestedSetting.MORE_TIME -> timer.putInt(MoreTime.MINUTES_KEY, s.value.toInt())
                .putInt(MoreTime.COUNT_KEY, maxOf(1, ProfileScope.prefs(app, ProfileScope.TIMER_PREFS, profileId).getInt(MoreTime.COUNT_KEY, MoreTime.COUNT_DEFAULT)))
        }
        timer.commit()
        run.commit()
    }
}

/**
 * Mitä asukas saa tehdä itse (B6): nykyiset asetukset koottuna. Muokataan puskurissa ja
 * tallennetaan kortin kanssa, jotta muutos kirjautuu lokiin ja Peruuta perii sen.
 */
internal data class SelfSettings(val doneMode: String, val moreMinutes: Int, val ownState: Boolean) {
    val moreAllowed: Boolean get() = moreMinutes > 0

    companion object {
        fun load(context: Context, profileId: String): SelfSettings {
            val run = ProfileScope.prefs(context, ProfileScope.RUN_PREFS, profileId)
            val timer = ProfileScope.prefs(context, ProfileScope.TIMER_PREFS, profileId)
            return SelfSettings(
                run.getString("done_mode", RunPreferences.DONE_CONFIRM) ?: RunPreferences.DONE_CONFIRM,
                timer.getInt(MoreTime.MINUTES_KEY, MoreTime.MINUTES_DEFAULT),
                run.getBoolean(OwnState.KEY_ENABLED, false)
            )
        }

        /** Kirjoittaa vain muuttuneet kentät (ei kumoa välissä vahvistettuja ehdotuksia). */
        fun save(context: Context, profileId: String, old: SelfSettings, s: SelfSettings) {
            val run = ProfileScope.prefs(context, ProfileScope.RUN_PREFS, profileId).edit()
            if (s.doneMode != old.doneMode) run.putString("done_mode", s.doneMode)
            if (s.ownState != old.ownState) run.putBoolean(OwnState.KEY_ENABLED, s.ownState)
            run.commit()
            if (s.moreAllowed != old.moreAllowed) {
                ProfileScope.prefs(context, ProfileScope.TIMER_PREFS, profileId).edit().putInt(MoreTime.MINUTES_KEY, s.moreMinutes).commit()
            }
        }
    }
}

/** Asukkaan tiedot profiilikohtaisesti. */
internal class ResidentInfoStore(context: Context, private val profileId: String = ProfileStore.currentId(context)) {
    private val prefs = ProfileScope.prefs(context, ProfileScope.RESIDENT, profileId)

    fun load(): ResidentInfo = decode(prefs.getString(KEY, null))

    fun save(info: ResidentInfo) {
        prefs.edit().putString(KEY, encode(info)).commit()
    }

    fun update(change: (ResidentInfo) -> ResidentInfo) = save(change(load()))

    companion object {
        private const val KEY = "info"

        fun encode(i: ResidentInfo): String {
            val r = i.rights
            return JSONObject()
                .put("stressors", JSONArray(i.stressors.map { it.key }))
                .put("note", i.stressNote)
                .put("favorites", JSONArray(i.favorites.map { JSONObject().put("name", it.name).put("photo", it.photo) }))
                .put("photos", i.photos.key)
                .put("round", i.roundStep)
                .put(
                    "rights", JSONObject()
                        .put("decider", r.decider.key)
                        .put("repChecked", r.representativeChecked)
                        .put("lastReview", r.lastReview?.toString() ?: "")
                        .put("reviewedBy", r.reviewedBy)
                        .put("reviewMonths", r.reviewMonths)
                        .put("log", JSONArray(r.log.map { JSONObject().put("at", it.at).put("by", it.by).put("text", it.text) }))
                )
                .toString()
        }

        fun decode(text: String?): ResidentInfo {
            if (text.isNullOrBlank()) return ResidentInfo()
            val o = runCatching { JSONObject(text) }.getOrElse { return ResidentInfo() }
            fun strings(name: String): List<String> {
                val a = o.optJSONArray(name) ?: return emptyList()
                return (0 until a.length()).map { a.optString(it) }
            }
            val favs = o.optJSONArray("favorites")
            val r = o.optJSONObject("rights") ?: JSONObject()
            val log = r.optJSONArray("log")
            return ResidentInfo(
                stressors = strings("stressors").mapNotNull { Stressor.from(it) }.toSet(),
                stressNote = o.optString("note").take(ResidentInfo.NOTE_MAX),
                favorites = if (favs == null) emptyList() else (0 until favs.length()).mapNotNull { idx ->
                    favs.optJSONObject(idx)?.let { Favorite(it.optString("name"), it.optString("photo")) }
                }.filter { it.name.isNotBlank() },
                photos = PhotoPreference.from(o.optString("photos")),
                roundStep = o.optInt("round", -1),
                rights = RightsCard(
                    decider = Decider.from(r.optString("decider")),
                    representativeChecked = r.optBoolean("repChecked", false),
                    lastReview = r.optString("lastReview").takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    reviewedBy = r.optString("reviewedBy"),
                    reviewMonths = r.optInt("reviewMonths", 6).takeIf { it in ResidentRound.REVIEW_CHOICES } ?: 6,
                    log = if (log == null) emptyList() else (0 until log.length()).mapNotNull { idx ->
                        log.optJSONObject(idx)?.let { RightsLogEntry(it.optString("at"), it.optString("by"), it.optString("text")) }
                    }
                )
            )
        }

        fun now(): String = LocalDateTime.now().withSecond(0).withNano(0).toString()
    }
}
