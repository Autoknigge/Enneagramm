package de.autoknigge.enneagramm

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.viewpager2.widget.ViewPager2
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** Die Matrix des Lebendigen – Das Enneagramm: das Buch von Marc Krekler als Leseapp. */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val URL_HOME = "https://autoknigge.de"
        private const val URL_APPS = "https://autoknigge.de/apps/"
        private const val URL_IMPRINT = "https://autoknigge.de/impressum"
        private const val URL_PRIVACY = "https://autoknigge.de/enneagramm/datenschutz.html"
        private val GOLD = Color.parseColor("#D4AF37")
        private val INK = Color.parseColor("#F1EEDC")
        private val DIM = Color.parseColor("#B9C4BC")
        private val PANEL = Color.parseColor("#17301F")
        private val LINE = Color.parseColor("#2C4A38")
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

        /** Inhaltsverzeichnis des Buches: Ebene (0 = Teil, 1 = Abschnitt), Titel, Seite (gleich der PDF-Seite). */
        private val TOC = listOf(
            Triple(0, "Titel", 1), Triple(0, "Inhalt", 2),
            Triple(0, "Einleitung", 3),
            Triple(1, "Einstieg: Warum das Enneagramm? · Neun Vorteile, Typenüberblick", 3),
            Triple(1, "Männliche und weibliche Prinzipien, Blick hinter die Kulissen", 8),
            Triple(0, "Hauptteil · 1 Hinführung", 10),
            Triple(1, "Die drei Zentren, Fünf Fragen im Moment", 10),
            Triple(0, "2 Grundlagen", 14),
            Triple(1, "Flügel und energetische Ausstrahlung", 14),
            Triple(1, "Untertypen, Tierentsprechungen und Kontratypen", 25),
            Triple(1, "Ego-Sichtweise", 40),
            Triple(0, "3 Die Typen unterscheiden", 43),
            Triple(1, "Mangel, Verlangen, Strategie, Empfindsamkeit", 43),
            Triple(1, "Kindheit, Kernkompetenzen, Herausforderungen", 59),
            Triple(1, "Merkmale, Stress, Heilung und Berater", 65),
            Triple(1, "Typ erkennen: Innen- und Außenansicht, Prüffragen", 79),
            Triple(1, "Vertiefung: Triaden und Dreiecke", 85),
            Triple(0, "4 Blickqualität", 95),
            Triple(0, "5 Nutzen im Leben", 109),
            Triple(1, "Familie und Partnerschaft", 109),
            Triple(1, "Berufe und Tätigkeiten", 114),
            Triple(0, "6 Fallen und Entwicklung", 122),
            Triple(1, "Ego-Fixierung und Bewusstheit", 122),
            Triple(1, "Falle des Kenners, blinde Flecken, Fallen der Erfahrenen", 133),
            Triple(1, "Leistungsfallen und Methode im Alltag", 156),
            Triple(0, "Schluss und Ausblick", 164),
            Triple(1, "Der entscheidende Augenblick und Entwicklung", 164)
        )
    }

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var adManager: AdManager
    private lateinit var host: FrameLayout
    private val io = Executors.newSingleThreadExecutor()
    private var bookFile: File? = null
    private var adapter: PageAdapter? = null
    private var pager: ViewPager2? = null
    private var pageCount = 166
    private val back = ArrayList<() -> Unit>()
    private var texts: List<String>? = null
    private var inReader = false
    private var pagesSinceAd = 0

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    // ------------------------------------------------------------------ Aufbau

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        prefs = getSharedPreferences("enneagramm", MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_screen)
        }
        Ui.insets(root)
        host = FrameLayout(this)
        root.addView(host, LinearLayout.LayoutParams(MATCH, 0, 1f))
        val adSettings = link("Werbe-Einstellungen", null)
        val footer = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dp(4), 0, dp(4), 0) }
        footer.addView(link("Datenschutz", URL_PRIVACY))
        footer.addView(text("·", 12f, GOLD))
        footer.addView(link("Impressum", URL_IMPRINT))
        footer.addView(text("·", 12f, GOLD))
        footer.addView(adSettings)
        footer.addView(text("·", 12f, GOLD))
        footer.addView(link("Weitere Apps", URL_APPS))
        root.addView(footer, LinearLayout.LayoutParams(MATCH, WRAP))
        val adBox = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.bg_ad)
            minimumHeight = dp(60)
        }
        root.addView(adBox, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(root)
        adManager = AdManager(this, adBox, adSettings, true)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (back.isEmpty()) { isEnabled = false; onBackPressedDispatcher.onBackPressed() } else back.removeAt(back.size - 1)()
            }
        })
        showHome()
        showIntro { adManager.start() }
    }

    // ------------------------------------------------------------------ Bausteine

    private fun text(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun link(label: String, url: String?) = text(label, 12f, GOLD).apply {
        paintFlags = paintFlags or Paint.UNDERLINE_TEXT_FLAG
        setPadding(dp(6), dp(8), dp(6), dp(8))
        maxLines = 1
        if (url != null) setOnClickListener { Ui.openUrl(this@MainActivity, url) }
    }

    private fun card(bg: Int = PANEL, stroke: Int = LINE) = GradientDrawable().apply {
        setColor(bg)
        setStroke(dp(1), stroke)
        cornerRadius = dp(14).toFloat()
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    private fun bigButton(icon: String, title: String, sub: String, onClick: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = card()
        setPadding(dp(14), dp(12), dp(14), dp(12))
        isClickable = true
        setOnClickListener { onClick() }
        addView(text(icon, 26f, INK), LinearLayout.LayoutParams(dp(46), WRAP))
        val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
        col.addView(text(title, 17f, INK, true))
        if (sub.isNotEmpty()) col.addView(text(sub, 13f, DIM))
        addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
        addView(text("›", 24f, GOLD, true))
    }

    private fun leaveReader() {
        val p = pager
        if (p != null) prefs.edit().putInt("page", p.currentItem).apply()
        adapter?.shutdown()
        adapter = null
        pager = null
        inReader = false
    }

    private fun screen(title: String, backTo: (() -> Unit)?, content: (LinearLayout) -> Unit, scroll: Boolean = true): LinearLayout {
        leaveReader()
        host.removeAllViews()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(6), dp(4), dp(14), dp(4)) }
        if (backTo != null) {
            top.addView(text("‹", 32f, GOLD).apply {
                gravity = Gravity.CENTER
                contentDescription = "Zurück"
                setOnClickListener { backTo() }
            }, LinearLayout.LayoutParams(dp(46), dp(46)))
        } else top.setPadding(dp(16), dp(10), dp(14), dp(4))
        top.addView(text(title, 20f, GOLD, true).apply { maxLines = 1 })
        root.addView(top, LinearLayout.LayoutParams(MATCH, WRAP))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(6), dp(14), dp(14)) }
        content(col)
        if (scroll) root.addView(ScrollView(this).apply { addView(col, ViewGroup.LayoutParams(MATCH, WRAP)) }, LinearLayout.LayoutParams(MATCH, 0, 1f))
        else root.addView(col, LinearLayout.LayoutParams(MATCH, 0, 1f))
        host.addView(root, FrameLayout.LayoutParams(MATCH, MATCH))
        return root
    }

    private fun push(prev: () -> Unit) { back.add(prev) }
    private fun goBack() { if (back.isEmpty()) showHome() else back.removeAt(back.size - 1)() }

    // ------------------------------------------------------------------ Buchdatei

    /** Kopiert das Buch aus der App in den Speicher, damit der PDF-Betrachter es lesen kann (einmalig). */
    private fun withBook(then: (File) -> Unit) {
        bookFile?.let { then(it); return }
        val f = File(filesDir, "buch_v1.pdf")
        if (f.exists() && f.length() > 1_000_000) { bookFile = f; then(f); return }
        val dlg = AlertDialog.Builder(this).setMessage("Das Buch wird vorbereitet …").setCancelable(false).show()
        io.execute {
            val ok = runCatching {
                val tmp = File(filesDir, "buch_v1.tmp")
                assets.open("buch.pdf").use { i -> tmp.outputStream().use { o -> i.copyTo(o, 128 * 1024) } }
                tmp.renameTo(f)
            }.getOrDefault(false)
            runOnUiThread {
                dlg.dismiss()
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (ok) { bookFile = f; then(f) } else android.widget.Toast.makeText(this, "Das Buch konnte nicht geladen werden (zu wenig Speicher?).", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // ------------------------------------------------------------------ Start

    private fun showHome() {
        back.clear()
        screen("Die Matrix des Lebendigen", null, { c ->
            c.addView(android.widget.ImageView(this).apply {
                setImageResource(R.drawable.logo_enneagramm)
                adjustViewBounds = true
                contentDescription = "Enneagramm"
            }, LinearLayout.LayoutParams(MATCH, WRAP))
            c.addView(text("Das Enneagramm · von Marc Krekler", 14f, DIM).apply { gravity = Gravity.CENTER }, lp(8))
            val last = prefs.getInt("page", 0)
            if (last > 0) c.addView(bigButton("📖", "Weiterlesen", "Seite ${last + 1} von $pageCount") { push { showHome() }; openReader(last) }, lp(16))
            else c.addView(bigButton("📖", "Buch lesen", "Von Anfang an") { push { showHome() }; openReader(0) }, lp(16))
            c.addView(bigButton("📑", "Inhalt", "Kapitel und Abschnitte") { push { showHome() }; showToc() }, lp(10))
            c.addView(bigButton("🔎", "Suche", "Begriffe im ganzen Buch finden") { push { showHome() }; showSearch() }, lp(10))
            c.addView(bigButton("🔖", "Lesezeichen", "${bookmarks().size} gesetzt") { push { showHome() }; showBookmarks() }, lp(10))
            c.addView(bigButton("🔺", "Tritype", "Drei Zahlen nachschlagen oder im Test finden") { push { showHome() }; showTritypeHome() }, lp(10))
            c.addView(bigButton("ℹ️", "Info", "Hinweise zum Buch und zur App") { push { showHome() }; showInfo() }, lp(10))
        })
    }

    // ------------------------------------------------------------------ Tritype

    private fun triChip(label: String, on: Boolean, click: () -> Unit): TextView = text(label, 14f, INK).apply {
        setPadding(dp(8), dp(10), dp(8), dp(10)); gravity = Gravity.CENTER; isClickable = true
        background = if (on) card(Color.parseColor("#3C3A1F"), GOLD) else card()
        setOnClickListener { click() }
    }

    private fun showTritypeHome() {
        back.clear(); push { showHome() }
        screen("Tritype", { showHome() }, { c ->
            c.addView(text("Der Tritype besteht aus drei Zahlen, je eine aus Herz (2, 3, 4), Kopf (5, 6, 7) und Bauch (8, 9, 1). Die Reihenfolge zeigt, welches Zentrum zuerst reagiert. Das ist eine Orientierung und keine Diagnose.", 13f, DIM), lp(4))
            c.addView(bigButton("🔎", "Nachschlagen", "Du kennst deine drei Zahlen") { push { showTritypeHome() }; showTritypeLookup() }, lp(16))
            c.addView(bigButton("🧭", "Tritype-Test", "Etwa 5 Minuten, ich finde deine drei Zahlen") { push { showTritypeHome() }; triSel.clear(); showTritypeTest(0) }, lp(10))
            val last = prefs.getString("tri_last", "") ?: ""
            Tritype.parse(last)?.let { d -> c.addView(bigButton("💾", "Letztes Ergebnis", d.joinToString("")) { push { showTritypeHome() }; showTritypeResult(d) }, lp(10)) }
            c.addView(text("Konzept und Gruppennamen: Katherine Fauvre (Tritype ist eine eingetragene Marke von ihr). Diese App ist nicht mit ihr verbunden. Die Texte sind in eigenen Worten formuliert.", 11f, DIM), lp(22))
        })
    }

    private fun showTritypeLookup() {
        back.clear(); push { showTritypeHome() }
        val pick = intArrayOf(0, 0, 0)
        screen("Tritype nachschlagen", { showTritypeHome() }, { c ->
            c.addView(text("Wähle aus jedem Zentrum eine Zahl und dann die Reihenfolge.", 13f, DIM), lp(4))
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(box, lp(0))
            var order = ArrayList<Int>()
            fun render() {
                box.removeAllViews()
                for ((ci, center) in Tritype.CENTERS.withIndex()) {
                    box.addView(text("${center.name} · ${center.sub}", 13f, GOLD, true), lp(14))
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for ((k, t) in center.types.withIndex()) {
                        line.addView(triChip("$t\n${Tritype.NAMES[t]}", pick[ci] == t) {
                            pick[ci] = t; order = ArrayList(order.filter { o -> Tritype.centerIndex(o) != ci }); render()
                        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                    }
                    box.addView(line, lp(6))
                }
                if (pick.all { it > 0 }) {
                    box.addView(text("Reihenfolge: tippe die Zahlen nacheinander an, zuerst die wichtigste", 13f, GOLD, true), lp(18))
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for ((k, t) in pick.withIndex()) {
                        val pos = order.indexOf(t)
                        line.addView(triChip(if (pos >= 0) "${pos + 1}.  $t" else "$t", pos >= 0) {
                            if (pos >= 0) order.remove(t) else order.add(t)
                            render()
                        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                    }
                    box.addView(line, lp(6))
                    val ready = order.size == 3
                    box.addView(bigButton("📖", "Anzeigen", if (ready) order.joinToString("") else "Bitte alle drei Zahlen in eine Reihenfolge bringen") {
                        if (!ready) android.widget.Toast.makeText(this@MainActivity, "Bitte die Reihenfolge festlegen.", android.widget.Toast.LENGTH_SHORT).show()
                        else { push { showTritypeLookup() }; showTritypeResult(order.toList()) }
                    }, lp(20))
                }
            }
            render()
        })
    }

    /** Test: je Zentrum Aussagen ankreuzen; die Zahl mit den meisten Treffern gewinnt. Danach die Reihenfolge. */
    private val triSel = HashMap<Int, MutableSet<Int>>()      // Zahl -> angekreuzte Aussagen
    private val triPick = intArrayOf(0, 0, 0)                 // gewählte Zahl je Zentrum
    private val triOrder = ArrayList<Int>()                   // Reihenfolge nach Zentrum-Index

    private fun showTritypeTest(step: Int) {
        back.clear()
        if (step == 0) { triPick.fill(0); triOrder.clear() }
        if (step == 3) triOrder.clear()
        push { if (step == 0) showTritypeHome() else showTritypeTest(step - 1) }
        when {
            step in 0..2 -> showTritypeCenter(step)
            else -> showTritypeOrder(step - 3)
        }
    }

    private fun showTritypeCenter(ci: Int) {
        val center = Tritype.CENTERS[ci]
        val sel = HashMap<Int, MutableSet<Int>>()
        for (t in center.types) sel[t] = triSel.getOrPut(t) { mutableSetOf() }
        screen("${center.name} (${ci + 1} von 3)", { if (ci == 0) showTritypeHome() else showTritypeTest(ci - 1) }, { c ->
            c.addView(text("Tippe alles an, was auf dich zutrifft. Es gibt keine falschen Antworten. Denk an dich, wie du meistens bist, nicht an Ausnahmen.", 13f, DIM), lp(4))
            for (t in center.types) {
                c.addView(text("$t · ${Tritype.NAMES[t]}", 12f, GOLD, true), lp(16))
                val views = ArrayList<Pair<Int, TextView>>()
                fun restyle() { for ((i, v) in views) v.background = if (sel[t]!!.contains(i)) card(Color.parseColor("#3C3A1F"), GOLD) else card() }
                for ((i, s) in Tritype.STATEMENTS.getValue(t).withIndex()) {
                    val v = text(s, 15f, INK).apply {
                        setPadding(dp(14), dp(11), dp(14), dp(11)); isClickable = true
                        setOnClickListener { if (!sel[t]!!.add(i)) sel[t]!!.remove(i); restyle() }
                    }
                    views.add(i to v); c.addView(v, lp(8))
                }
                restyle()
            }
            c.addView(bigButton("➡️", "Weiter", "") {
                val score = center.types.associateWith { sel[it]!!.size }
                val best = score.values.maxOrNull() ?: 0
                val tied = score.filter { it.value == best }.keys.toList()
                if (tied.size == 1) { triPick[ci] = tied[0]; showTritypeTest(ci + 1) }
                else showTritypeTie(ci, tied)
            }, lp(22))
        })
    }

    private fun showTritypeTie(ci: Int, tied: List<Int>) {
        back.clear(); push { showTritypeCenter(ci) }
        screen("${Tritype.CENTERS[ci].name}: Entscheidung", { showTritypeCenter(ci) }, { c ->
            c.addView(text("Zwei oder mehr Gruppen passen gleich gut. Welche trifft dich im Kern am ehesten?", 14f, INK), lp(6))
            for (t in tied) {
                c.addView(bigButton("$t", Tritype.NAMES.getValue(t), Tritype.SHORT.getValue(t)) {
                    triPick[ci] = t; showTritypeTest(ci + 1)
                }, lp(10))
            }
        })
    }

    private fun showTritypeOrder(n: Int) {
        // n = 0: erste Reaktion, n = 1: zweite Reaktion (aus den zwei übrigen), danach Ergebnis
        val left = (0..2).filter { it !in triOrder }
        if (left.size == 1) {
            triOrder.add(left[0])
            val d = triOrder.map { triPick[it] }
            prefs.edit().putString("tri_last", d.joinToString("")).apply()
            showTritypeResult(d)
            return
        }
        screen(if (n == 0) "Reihenfolge (1 von 2)" else "Reihenfolge (2 von 2)", {
            if (triOrder.isNotEmpty()) { triOrder.removeAt(triOrder.size - 1) ; showTritypeOrder(0) } else showTritypeTest(2)
        }, { c ->
            c.addView(text(if (n == 0) "Wenn etwas Wichtiges schiefgeht: Was geschieht bei dir zuerst?" else "Und was kommt als Zweites?", 15f, INK, true), lp(6))
            for (ci in left) {
                c.addView(bigButton("${triPick[ci]}", Tritype.FIRST_REACTION[ci], "") {
                    triOrder.add(ci); showTritypeOrder(n + 1)
                }, lp(10))
            }
        })
    }

    private fun showTritypeResult(d: List<Int>) {
        back.clear(); push { showTritypeHome() }
        screen("Dein Tritype ${d.joinToString("")}", { showTritypeHome() }, { c ->
            val grp = Tritype.group(this, d)
            c.addView(text(d.joinToString(" – "), 34f, GOLD, true).apply { gravity = Gravity.CENTER }, lp(10))
            if (grp != null) c.addView(text(grp.name, 18f, INK, true).apply { gravity = Gravity.CENTER }, lp(2))
            for (t in d) {
                val ci = Tritype.centerIndex(t)
                c.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = card(); setPadding(dp(14), dp(10), dp(14), dp(10))
                    addView(text("$t · ${Tritype.NAMES[t]}  (${Tritype.CENTERS[ci].name})", 15f, INK, true))
                    addView(text(Tritype.SHORT.getValue(t), 13f, DIM))
                }, lp(8))
            }
            if (grp != null) {
                c.addView(text("Die Gruppe", 13f, GOLD, true), lp(18))
                c.addView(text(grp.text, 15f, INK), lp(4))
                val cmp = Tritype.field(this, d, "compare")
                if (cmp.isNotEmpty()) c.addView(text(cmp, 14f, DIM), lp(10))
                val basis = Tritype.field(this, d, "basis")
                if (basis.isNotEmpty()) {
                    c.addView(text("Grundcharakter", 13f, GOLD, true), lp(18))
                    c.addView(text(basis, 15f, INK), lp(4))
                }
            } else {
                c.addView(text("Zu dieser Gruppe (${Tritype.key(d)}) ist noch kein Text hinterlegt. Die drei Zahlen oben beschreiben ihre Bausteine.", 13f, DIM), lp(18))
            }
            val variant = Tritype.variant(this, d)
            if (variant != null) {
                c.addView(text("Deine Variante: ${variant.name}", 16f, GOLD, true), lp(18))
                if (variant.tag.isNotEmpty()) c.addView(text(variant.tag, 13f, DIM), lp(2))
                if (variant.summary.isNotEmpty()) c.addView(text(variant.summary, 14f, INK), lp(8))
                c.addView(text(variant.text, 15f, INK), lp(8))
                if (variant.nuance.isNotEmpty()) c.addView(text("Nuance: ${variant.nuance}", 14f, INK), lp(8))
                if (variant.strengths.isNotEmpty()) c.addView(text("Stärken: ${variant.strengths}", 14f, INK), lp(8))
                if (variant.shadow.isNotEmpty()) c.addView(text("Schattenseite: ${variant.shadow}", 14f, DIM), lp(8))
                if (variant.motto.isNotEmpty()) c.addView(text(variant.motto, 14f, INK), lp(8))
                if (variant.lead.isNotEmpty()) c.addView(text("Grundausrichtung: ${variant.lead}" + (if (variant.leadText.isNotEmpty()) ". ${variant.leadText}" else ""), 13f, DIM), lp(10))
                if (variant.second.isNotEmpty()) c.addView(text("Zweite Zahl (${d[1]}): ${variant.second}", 13f, DIM), lp(4))
                val on = Tritype.ordersNote(this, d)
                if (on.isNotEmpty()) c.addView(text(on, 11f, DIM), lp(8))
                val dist = Tritype.field(this, d, "distinction")
                if (dist.isNotEmpty()) {
                    c.addView(text("Die zentrale Unterscheidung", 13f, GOLD, true), lp(18))
                    c.addView(text(dist, 14f, INK), lp(4))
                }
                val dirs = Tritype.field(this, d, "directions")
                if (dirs.isNotEmpty()) {
                    c.addView(text("Die drei Ausrichtungen", 13f, GOLD, true), lp(18))
                    c.addView(text(dirs, 14f, INK), lp(4))
                }
                val closing = Tritype.field(this, d, "closing")
                if (closing.isNotEmpty()) {
                    c.addView(text("Zusammenfassende Charakterisierung", 13f, GOLD, true), lp(18))
                    c.addView(text(closing, 14f, INK), lp(4))
                }
            }
            val (flow, perPos) = Tritype.nuance(d)
            c.addView(text("Was deine Reihenfolge ändert", 13f, GOLD, true), lp(18))
            c.addView(text(flow, 14f, INK), lp(4))
            for ((i, line) in perPos.withIndex()) c.addView(text("${i + 1}. Zahl ${d[i]}: $line", 13f, DIM), lp(6))
            c.addView(text("Die erste Zahl prägt die Grundidentität und das bevorzugte Erleben, die zweite beeinflusst, wie du deine Bedürfnisse verfolgst, die dritte wirkt als ergänzende Strategie oder Hintergrundtendenz. Das ist eine allgemeine Deutung nach dem Muster Herz, Kopf, Bauch und gilt für jede Gruppe, keine offizielle Typenlehre.", 11f, DIM), lp(8))
            c.addView(text("Die sechs Reihenfolgen dieser Gruppe (antippen)", 13f, GOLD, true), lp(18))
            val os = Tritype.orders(d)
            for (rowStart in 0..3 step 3) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (k in 0..2) {
                    val o = os[rowStart + k]
                    row.addView(triChip(o, o == d.joinToString("")) {
                        showTritypeResult(o.map { it - '0' })
                    }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                }
                c.addView(row, lp(6))
            }
            c.addView(text("Orientierung, keine Diagnose. Der Haupttyp und der Untertyp bleiben in der Regel wichtiger als der Tritype.", 11f, DIM), lp(10))
        })
    }

    // ------------------------------------------------------------------ Lesen

    private fun openReader(page: Int) {
        withBook { file ->
            leaveReader()
            host.removeAllViews()
            inReader = true
            val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(6), dp(2), dp(8), dp(2)) }
            top.addView(text("‹", 32f, GOLD).apply {
                gravity = Gravity.CENTER
                contentDescription = "Zurück"
                setOnClickListener { goBack() }
            }, LinearLayout.LayoutParams(dp(42), dp(44)))
            val title = text("", 15f, INK, true).apply { maxLines = 1; gravity = Gravity.CENTER }
            title.setOnClickListener { gotoDialog() }
            top.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
            val star = text("☆", 26f, GOLD).apply { gravity = Gravity.CENTER; contentDescription = "Lesezeichen" }
            val menu = text("⋮", 26f, GOLD).apply { gravity = Gravity.CENTER; contentDescription = "Menü" }
            top.addView(star, LinearLayout.LayoutParams(dp(42), dp(44)))
            top.addView(menu, LinearLayout.LayoutParams(dp(42), dp(44)))
            root.addView(top, LinearLayout.LayoutParams(MATCH, WRAP))
            val pg = ViewPager2(this)
            val ad = PageAdapter(file, (resources.displayMetrics.widthPixels * 1.7f).toInt())
            pg.adapter = ad
            pg.offscreenPageLimit = 1
            pageCount = ad.itemCount
            pg.setBackgroundColor(Color.parseColor("#202824"))
            pg.setCurrentItem(page.coerceIn(0, pageCount - 1), false)
            fun refresh() {
                val cur = pg.currentItem
                title.text = "Seite ${cur + 1} von $pageCount"
                star.text = if (bookmarks().contains(cur)) "★" else "☆"
            }
            pg.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    prefs.edit().putInt("page", position).apply()
                    refresh()
                    // Vollbild-Anzeige nach jeweils 20 geblätterten Seiten, auch mitten in einem Teil
                    pagesSinceAd++
                    if (pagesSinceAd >= 20) {
                        if (adManager.showInterstitialIfDue()) pagesSinceAd = 0
                    }
                }
            })
            star.setOnClickListener { toggleBookmark(pg.currentItem); refresh() }
            menu.setOnClickListener { readerMenu(pg) }
            root.addView(pg, LinearLayout.LayoutParams(MATCH, 0, 1f))
            host.addView(root, FrameLayout.LayoutParams(MATCH, MATCH))
            adapter = ad
            pager = pg
            refresh()
        }
    }

    private fun readerMenu(pg: ViewPager2) {
        val items = arrayOf("📑  Inhalt", "🔎  Suche", "🔖  Lesezeichen", "↗️  Gehe zu Seite …")
        AlertDialog.Builder(this).setItems(items) { _, i ->
            val here = pg.currentItem
            when (i) {
                0 -> { push { openReader(here) }; showToc() }
                1 -> { push { openReader(here) }; showSearch() }
                2 -> { push { openReader(here) }; showBookmarks() }
                3 -> gotoDialog()
            }
        }.show()
    }

    private fun gotoDialog() {
        val p = pager ?: return
        val et = EditText(this).apply {
            hint = "Seite (1 bis $pageCount)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }
        val box = FrameLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(et) }
        AlertDialog.Builder(this).setTitle("Gehe zu Seite").setView(box)
            .setPositiveButton("Öffnen") { _, _ -> et.text.toString().toIntOrNull()?.let { if (it in 1..pageCount) p.setCurrentItem(it - 1, false) } }
            .setNegativeButton("Abbrechen", null).show()
    }

    // ------------------------------------------------------------------ Inhalt, Suche, Lesezeichen

    private fun showToc() {
        screen("Inhalt", { goBack() }, { c ->
            for ((lvl, title, page) in TOC) {
                val row = LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    background = if (lvl == 0) card() else null
                    setPadding(dp(if (lvl == 0) 12 else 24), dp(10), dp(12), dp(10))
                    isClickable = true
                    setOnClickListener { push { showToc() }; openReader(page - 1) }
                }
                row.addView(text(title, if (lvl == 0) 16f else 14.5f, if (lvl == 0) GOLD else INK, lvl == 0), LinearLayout.LayoutParams(0, WRAP, 1f))
                row.addView(text("$page", 14f, DIM))
                c.addView(row, lp(if (lvl == 0) 10 else 2))
            }
        })
    }

    /** Text je Seite (Originalschreibweise) und dazu eine "gefaltete" Fassung für die Suche. */
    private var folded: List<String>? = null

    /** Kleinbuchstaben ohne Umlaute und Weichtrennungen; gleiche Länge wie das Original, damit Textausschnitte passen. */
    private fun fold(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (val c = ch.lowercaseChar()) {
                'ä' -> sb.append('a'); 'ö' -> sb.append('o'); 'ü' -> sb.append('u'); 'ß' -> sb.append('s')
                'é', 'è', 'ê' -> sb.append('e'); 'á', 'à', 'â' -> sb.append('a'); 'ó', 'ô' -> sb.append('o'); 'ú', 'û' -> sb.append('u')
                '\u00AD' -> sb.append(' ')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Schreibweisen des Suchworts: mit Umlauten, mit ae/oe/ue und mit ss für ß. */
    private fun variants(word: String): List<String> {
        val base = fold(word)
        val v = linkedSetOf(base)
        v.add(base.replace("ae", "a").replace("oe", "o").replace("ue", "u"))
        v.add(base.replace("ss", "s"))
        v.add(base.replace("ae", "a").replace("oe", "o").replace("ue", "u").replace("ss", "s"))
        return v.toList()
    }

    private fun loadTexts(then: (List<String>) -> Unit) {
        texts?.let { then(it); return }
        io.execute {
            val list = runCatching {
                val a = JSONObject(assets.open("text.json").bufferedReader().use { it.readText() }).getJSONArray("pages")
                (0 until a.length()).map { a.getString(it).replace('\u00AD', ' ') }
            }.getOrDefault(emptyList())
            val f = list.map { fold(it) }
            runOnUiThread { texts = list; folded = f; if (!isFinishing && !isDestroyed) then(list) }
        }
    }

    private fun showSearch(initial: String = "") {
        screen("Suche", { goBack() }, { c ->
            val et = EditText(this).apply {
                hint = "Begriff suchen, zum Beispiel „Löwe“"
                setText(initial)
                setTextColor(INK)
                setHintTextColor(DIM)
                setSingleLine(true)
                imeOptions = EditorInfo.IME_ACTION_SEARCH
                backgroundTintList = android.content.res.ColorStateList.valueOf(GOLD)
            }
            c.addView(et, lp(0))
            val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(results, lp(8))
            fun run(q: String) {
                results.removeAllViews()
                val words = q.trim().split(Regex("\\s+")).filter { it.length >= 2 }
                if (words.isEmpty()) return
                val wordVariants = words.map { variants(it) }
                loadTexts { list ->
                    val fl = folded ?: return@loadTexts
                    val hits = ArrayList<Triple<Int, String, Int>>()
                    for ((i, low) in fl.withIndex()) {
                        // alle Wörter müssen auf der Seite vorkommen (in einer der Schreibweisen)
                        var first = -1
                        var count = 0
                        var ok = true
                        for ((wi, vs) in wordVariants.withIndex()) {
                            var best = -1
                            for (v in vs) {
                                val at = low.indexOf(v)
                                if (at >= 0 && (best < 0 || at < best)) best = at
                            }
                            if (best < 0) { ok = false; break }
                            if (wi == 0) {
                                first = best
                                for (v in vs) { var k = low.indexOf(v); while (k >= 0) { count++; k = low.indexOf(v, k + v.length) } }
                            }
                        }
                        if (!ok) continue
                        val t = list[i]
                        val from = (first - 40).coerceAtLeast(0)
                        val to = (first + words[0].length + 70).coerceAtMost(t.length)
                        hits.add(Triple(i, (if (from > 0) "… " else "") + t.substring(from, to) + (if (to < t.length) " …" else ""), count))
                    }
                    results.removeAllViews()
                    if (hits.isEmpty()) { results.addView(text("Keine Treffer.", 14f, DIM)); return@loadTexts }
                    results.addView(text("${hits.size} ${if (hits.size == 1) "Seite" else "Seiten"} mit „${q.trim()}“", 13f, DIM))
                    for ((page, snippet, n) in hits.take(150)) {
                        val row = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            background = card()
                            setPadding(dp(12), dp(8), dp(12), dp(10))
                            isClickable = true
                            setOnClickListener { push { showSearch(q) }; openReader(page) }
                        }
                        row.addView(text("Seite ${page + 1}" + if (n > 1) "  ·  $n Treffer" else "", 13f, GOLD, true))
                        row.addView(text(snippet, 14f, INK))
                        results.addView(row, lp(8))
                    }
                }
            }
            et.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
                override fun afterTextChanged(s: Editable?) { run(s?.toString() ?: "") }
            })
            if (initial.isNotEmpty()) run(initial)
            c.addView(text("Die Suche findet auch Wörter in den Grafiken und Bildseiten des Buches. Umlaute sind egal: „Löwe“, „Lowe“ und „Loewe“ führen zum selben Ergebnis.", 12f, DIM), lp(14))
        })
    }

    private fun bookmarks(): List<Int> = try {
        val a = JSONArray(prefs.getString("marks", "[]"))
        (0 until a.length()).map { a.getInt(it) }.sorted()
    } catch (e: Exception) { emptyList() }

    private fun toggleBookmark(page: Int) {
        val m = bookmarks().toMutableList()
        if (!m.remove(page)) m.add(page)
        prefs.edit().putString("marks", JSONArray(m.sorted()).toString()).apply()
    }

    private fun showBookmarks() {
        screen("Lesezeichen", { goBack() }, { c ->
            val m = bookmarks()
            if (m.isEmpty()) c.addView(text("Noch keine Lesezeichen. Tippe beim Lesen oben rechts auf ☆, um eine Seite zu merken.", 14.5f, DIM), lp(4))
            for (p in m) {
                val title = TOC.lastOrNull { it.third <= p + 1 }?.second ?: ""
                c.addView(bigButton("🔖", "Seite ${p + 1}", title) { push { showBookmarks() }; openReader(p) }, lp(8))
            }
        })
    }

    // ------------------------------------------------------------------ Info


    private fun showInfo() {
        screen("Info", { goBack() }, { c ->
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = card(); setPadding(dp(16), dp(14), dp(16), dp(16)) }
            box.addView(text("Das Buch", 17f, GOLD, true))
            box.addView(text("„Die Matrix des Lebendigen – Das Enneagramm“ von Marc Krekler. 166 Seiten, vollständig in der App, auch ohne Internet.", 14.5f, INK), lp(8))
            box.addView(text("Zur Nutzung", 17f, GOLD, true), lp(16))
            box.addView(text("Das Enneagramm ist ein Modell zur Selbstreflexion und Orientierung. Es ist kein Diagnoseverfahren und ersetzt weder ärztlichen noch psychologischen oder therapeutischen Rat.", 14.5f, INK), lp(8))
            box.addView(text("So liest du", 17f, GOLD, true), lp(16))
            box.addView(text("• Wische nach links und rechts, um zu blättern.\n• Doppeltippen oder zwei Finger zoomen die Seite.\n• ☆ merkt die Seite, ⋮ öffnet Inhalt, Suche, Lesezeichen und „Gehe zu Seite“.\n• Die App merkt sich, wo du aufgehört hast.", 14.5f, INK), lp(8))
            box.addView(text("©Marc Krekler · Eine Idee von autoknigge.de. Die App ist kostenlos und zeigt am unteren Rand Werbung. Deine Lesezeichen und die zuletzt gelesene Seite bleiben nur auf deinem Gerät.", 13f, DIM), lp(16))
            c.addView(box, lp(4))
        })
    }

    // ------------------------------------------------------------------ Werbehinweis

    private fun showIntro(then: () -> Unit) {
        if (prefs.getBoolean("intro_seen", false)) { then(); return }
        AlertDialog.Builder(this)
            .setTitle("Kostenlos dank Werbung")
            .setMessage(
                "Diese App ist kostenlos und finanziert sich durch Werbung: ein Banner am unteren Rand.\n\n" +
                    "Im nächsten Schritt kannst du der Nutzung deiner Daten für Werbezwecke zustimmen und damit die kostenlose App unterstützen. " +
                    "Deine Auswahl kannst du jederzeit unter „Werbe-Einstellungen“ ändern."
            )
            .setCancelable(false)
            .setPositiveButton("Weiter") { _, _ ->
                prefs.edit().putBoolean("intro_seen", true).apply()
                then()
            }
            .show()
    }

    override fun onPause() {
        pager?.let { prefs.edit().putInt("page", it.currentItem).apply() }
        if (::adManager.isInitialized) adManager.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::adManager.isInitialized) adManager.resume()
    }

    override fun onDestroy() {
        adapter?.shutdown()
        adapter = null
        io.shutdown()
        if (::adManager.isInitialized) adManager.destroy()
        super.onDestroy()
    }
}
