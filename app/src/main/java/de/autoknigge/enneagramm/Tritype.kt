package de.autoknigge.enneagramm

import android.content.Context
import org.json.JSONObject

/**
 * Tritype: je eine Zahl aus Herz, Kopf und Bauch (z. B. 468). Die Reihenfolge zeigt, welches Zentrum zuerst reagiert.
 * Konzept und Gruppennamen: Katherine Fauvre (Tritype ist eine eingetragene Marke von ihr). Alle Texte sind in eigenen Worten
 * formuliert. Gruppentexte liegen in assets/tritype.json (Schlüssel = die drei Zahlen aufsteigend sortiert, z. B. "468").
 */
object Tritype {
    class Center(val name: String, val sub: String, val types: IntArray)
    class Group(val name: String, val text: String)

    val CENTERS = listOf(
        Center("Herz", "Gefühl und Wirkung auf andere", intArrayOf(2, 3, 4)),
        Center("Kopf", "Denken, Sicherheit und Vorsicht", intArrayOf(5, 6, 7)),
        Center("Bauch", "Instinkt, Kraft und Grenzen", intArrayOf(8, 9, 1))
    )

    val NAMES = mapOf(
        1 to "Perfektionist", 2 to "Helfer", 3 to "Macher", 4 to "Individualist", 5 to "Beobachter",
        6 to "Loyalist", 7 to "Enthusiast", 8 to "Herausforderer", 9 to "Friedensstifter"
    )

    /** Kurzbeschreibung je Zahl, in eigenen Worten. */
    val SHORT = mapOf(
        1 to "Genauigkeit, Anstand und der Wunsch, es richtig zu machen.",
        2 to "Zuwendung, Hilfsbereitschaft und der Wunsch, gebraucht zu werden.",
        3 to "Zielstrebigkeit, Wirkung und der Wunsch, etwas zu erreichen.",
        4 to "Echtheit, Tiefe und die Suche nach dem Eigenen.",
        5 to "Verstehen, Abstand und der Wunsch, unabhängig zu bleiben.",
        6 to "Vorsicht, Verlässlichkeit und der Wunsch nach Sicherheit.",
        7 to "Ideen, Freude und der Wunsch, alle Möglichkeiten offen zu halten.",
        8 to "Stärke, Schutz und der Wunsch, selbst zu bestimmen.",
        9 to "Ruhe, Ausgleich und der Wunsch nach Harmonie."
    )

    /** Aussagen für den Test, je Zahl vier, in eigenen Worten. */
    val STATEMENTS = mapOf(
        1 to listOf(
            "Ich habe hohe Maßstäbe und ärgere mich, wenn etwas nachlässig gemacht wird.",
            "Ich sehe sofort, was an einer Sache noch besser sein könnte.",
            "Ich fühle mich verantwortlich, das Richtige zu tun, auch wenn es unbequem ist.",
            "Ein innerer Kritiker treibt mich an, keine Fehler zu machen."
        ),
        2 to listOf(
            "Ich spüre schnell, was andere brauchen, und helfe gern.",
            "Ich fühle mich wertvoll, wenn ich für jemanden wichtig bin.",
            "Es fällt mir schwer, eigene Bedürfnisse zu zeigen oder Hilfe anzunehmen.",
            "Nähe und Dankbarkeit bedeuten mir viel."
        ),
        3 to listOf(
            "Ich setze mir Ziele und arbeite effizient darauf hin.",
            "Wie ich wirke und was ich erreicht habe, ist mir wichtig.",
            "Ich stelle mich darauf ein, was gerade gefragt ist, um erfolgreich zu sein.",
            "Stillstand oder Scheitern fühlt sich für mich unangenehm an."
        ),
        4 to listOf(
            "Ich fühle mich oft anders als die meisten.",
            "Echtheit und seelische Tiefe sind mir wichtiger als Äußeres.",
            "Ich sehne mich nach etwas, das mir fehlt.",
            "Meine Stimmungen sind intensiv und ich grüble über sie."
        ),
        5 to listOf(
            "Ich ziehe mich zurück, um Dinge in Ruhe zu durchdenken.",
            "Ich sammle gern Wissen, bevor ich handle.",
            "Meine Energie ist begrenzt; zu viele Anforderungen erschöpfen mich schnell.",
            "Gefühle teile ich erst, wenn ich sie verstanden habe."
        ),
        6 to listOf(
            "Ich denke schon vorher an mögliche Probleme.",
            "Ich brauche verlässliche Menschen und klare Absprachen.",
            "Ich hinterfrage Autoritäten und Versprechen, bevor ich vertraue.",
            "Zweifel und Sorgen laufen bei mir oft im Kreis."
        ),
        7 to listOf(
            "Ich habe viele Ideen und halte mir gern Möglichkeiten offen.",
            "Ich suche das Positive und lenke mich bei Unangenehmem ab.",
            "Festlegungen und Einschränkungen fühlen sich für mich eng an.",
            "Ich bin gern in Bewegung und plane schon das nächste Erlebnis."
        ),
        8 to listOf(
            "Ich sage klar, was ich will, und stehe für Schwächere ein.",
            "Ich übernehme schnell die Führung, wenn es nötig ist.",
            "Kontrolle zu verlieren oder abhängig zu sein, ist mir ein Gräuel.",
            "Ich reagiere deutlich, wenn jemand ungerecht ist."
        ),
        9 to listOf(
            "Mir ist Harmonie wichtiger, als mich durchzusetzen.",
            "Ich sehe viele Seiten und kann es allen recht machen.",
            "Ich schiebe unbequeme Entscheidungen auf und greife lieber zu Gewohntem.",
            "Es fällt mir schwer, meine eigene Meinung klar zu spüren."
        )
    )

    /** Erste Reaktion bei Stress: je Zentrum eine Aussage (für die Reihenfolge). */
    val FIRST_REACTION = listOf(
        "Ich frage mich zuerst, wie ich dastehe und was die anderen fühlen.",
        "Ich überlege zuerst, was dahintersteckt und was noch passieren könnte.",
        "Ich spüre zuerst den Impuls zu handeln oder mich abzugrenzen."
    )

    fun centerIndex(type: Int): Int = CENTERS.indexOfFirst { type in it.types }

    /** "468" -> [4, 6, 8], wenn je eine Zahl aus Herz, Kopf und Bauch vorkommt; sonst null. */
    fun parse(s: String): List<Int>? {
        val d = s.filter { it.isDigit() }.map { it - '0' }
        if (d.size != 3) return null
        if (d.map { centerIndex(it) }.toSet() != setOf(0, 1, 2)) return null
        return d
    }

    fun key(d: List<Int>): String = d.sorted().joinToString("")

    private var cache: JSONObject? = null

    private fun loadAll(ctx: Context): JSONObject = try {
        JSONObject(ctx.assets.open("tritype.json").bufferedReader().use { it.readText() })
    } catch (e: Exception) {
        JSONObject()
    }

    fun group(ctx: Context, d: List<Int>): Group? {
        val all: JSONObject = cache ?: loadAll(ctx).also { cache = it }
        val o = all.optJSONObject(key(d)) ?: return null
        return Group(o.optString("name"), o.optString("text"))
    }

    class Variant(
        val name: String, val tag: String, val lead: String, val leadText: String, val motto: String, val second: String,
        val summary: String, val text: String, val nuance: String, val shadow: String, val strengths: String = ""
    )

    /** Ausformulierte Variante einer Reihenfolge, falls für die Gruppe vorhanden (zurzeit 479 und 478). */
    fun variant(ctx: Context, d: List<Int>): Variant? {
        val all: JSONObject = cache ?: loadAll(ctx).also { cache = it }
        val v = all.optJSONObject(key(d))?.optJSONObject("orders")?.optJSONObject(d.joinToString("")) ?: return null
        return Variant(
            v.optString("name"), v.optString("tag"), v.optString("lead"), v.optString("lead_text"), v.optString("motto"), v.optString("second"),
            v.optString("summary"), v.optString("text"), v.optString("nuance"), v.optString("shadow"), v.optString("strengths")
        )
    }

    /** Zusatztexte zur Gruppe: "compare", "basis", "distinction", "orders_note". */
    fun field(ctx: Context, d: List<Int>, name: String): String {
        val all: JSONObject = cache ?: loadAll(ctx).also { cache = it }
        return all.optJSONObject(key(d))?.optString(name) ?: ""
    }

    fun ordersNote(ctx: Context, d: List<Int>): String = field(ctx, d, "orders_note")

    /** Alle sechs Reihenfolgen einer Gruppe, z. B. 468, 486, 648, 684, 846, 864. */
    fun orders(d: List<Int>): List<String> {
        val s = d.sorted()
        val out = ArrayList<String>()
        for (a in 0..2) for (b in 0..2) for (c in 0..2) {
            if (a != b && b != c && a != c) out.add("" + s[a] + s[b] + s[c])
        }
        val own = d.joinToString("")
        return out.sortedBy { if (it == own) "" else it }
    }

    /** Ablauf je Reihenfolge der Zentren (0 = Herz, 1 = Kopf, 2 = Bauch). Allgemeine Deutung, nicht je Gruppe. */
    private val FLOW = mapOf(
        "012" to "Du spürst zuerst, was die Lage für dich und andere bedeutet, prüfst sie dann gedanklich und handelst oder grenzt dich erst zuletzt ab. Das wirkt einfühlsam und überlegt, beim Handeln kannst du zögern.",
        "021" to "Zuerst kommen Gefühl und Wirkung, dann schnell der Impuls, etwas zu tun, und erst danach das gründliche Durchdenken. Das wirkt warm und tatkräftig, Planung und Vorsicht kommen manchmal zu kurz.",
        "102" to "Du ordnest die Lage zuerst gedanklich, gibst ihr dann einen gefühlsmäßigen Wert und handelst zuletzt. Das wirkt besonnen und fein abgestimmt, Entscheidungen brauchen oft Zeit.",
        "120" to "Erst verstehen, dann konsequent handeln, und zuletzt kommen Gefühle und die Rücksicht auf die Wirkung. Das wirkt klar und entschlossen, manchmal sachlich-nüchtern.",
        "201" to "Der erste Impuls ist Handeln oder Abgrenzen, danach kommt die Rücksicht auf Beziehung und Wirkung, zuletzt das Abwägen. Das wirkt direkt und warm, Vorsicht kommt spät.",
        "210" to "Zuerst Instinkt und Haltung, dann der prüfende Verstand, erst am Ende die Gefühle. Das wirkt stark und kontrolliert, Gefühle zeigst du eher spät."
    )

    /** Je Zahl: wie sie als erste, zweite und dritte Zahl wirkt. */
    private val POS = mapOf(
        1 to listOf("Du gehst mit Anspruch in die Situation und klärst zuerst, was richtig ist.", "Die 1 gibt deinem Vorgehen Maßstäbe und einen inneren Prüfstand.", "Die 1 meldet sich eher leise als innere Kritik oder Pflichtgefühl."),
        2 to listOf("Du gehst über Zuwendung und Beziehung in die Situation.", "Die 2 färbt dein Vorgehen mit Hilfsbereitschaft.", "Die 2 wirkt eher im Hintergrund als Fürsorge, die du nicht gleich zugibst."),
        3 to listOf("Du gehst über Ziel, Wirkung und Tempo in die Situation.", "Die 3 liefert Antrieb und den Blick auf das Ergebnis.", "Die 3 bleibt im Hintergrund als stiller Leistungsdruck."),
        4 to listOf("Du gehst über das eigene Erleben und die Echtheit in die Situation.", "Die 4 gibt deinem Vorgehen Tiefe und Eigenart.", "Die 4 zeigt sich leise als Sehnsucht oder Stimmung."),
        5 to listOf("Du gehst über Beobachten und Verstehen in die Situation.", "Die 5 liefert Abstand und Sachkenntnis.", "Die 5 meldet sich als Wunsch nach Rückzug, wenn es zu viel wird."),
        6 to listOf("Du gehst über Prüfen, Vorsicht und Verlässlichkeit in die Situation.", "Die 6 liefert Wachsamkeit und Absicherung.", "Die 6 zeigt sich im Hintergrund als Zweifel oder Sorge."),
        7 to listOf("Du gehst über Ideen, Möglichkeiten und Leichtigkeit in die Situation.", "Die 7 bringt Schwung und Alternativen ein.", "Die 7 zeigt sich im Hintergrund als Wunsch nach Abwechslung."),
        8 to listOf("Du gehst über Kraft, Klarheit und Kontrolle in die Situation.", "Die 8 gibt deinem Vorgehen Nachdruck und Schutz.", "Die 8 bleibt im Hintergrund, bis jemand deine Grenzen überschreitet."),
        9 to listOf("Du gehst über Ruhe, Ausgleich und Anpassung in die Situation.", "Die 9 mildert und vermittelt.", "Die 9 zeigt sich im Hintergrund als Neigung, Dinge laufen zu lassen.")
    )

    /** Ablauftext der Reihenfolge und je Position ein Satz. Allgemeine Deutung, nicht aus den Gruppentexten. */
    fun nuance(d: List<Int>): Pair<String, List<String>> {
        val flow = FLOW.getValue(d.joinToString("") { centerIndex(it).toString() })
        return flow to d.mapIndexed { i, t -> POS.getValue(t)[i] }
    }

    fun orderNote(d: List<Int>): String {
        val names = listOf("das Herz", "der Kopf", "der Bauch")
        val lead = names[centerIndex(d[0])]
        val mid = names[centerIndex(d[1])]
        val last = names[centerIndex(d[2])]
        return "Bei deiner Reihenfolge reagiert zuerst $lead, dann $mid und zuletzt $last. Die erste Zahl prägt meist am stärksten, wie du Situationen anpackst."
    }
}
