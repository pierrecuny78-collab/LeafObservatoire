package com.leafvibe.leafobservatoire

import java.text.Normalizer

// ---------- Modèle commun Leaf (territoire défini dans AppConfig) ----------
data class LeafItem(
    val id: Long,
    val title: String,
    val category: String,
    val sub: String = "",
    val desc: String = "",
    val tags: List<String> = emptyList(),
    val status: String = "",
    val fav: Boolean = false,
    val on: Boolean = false,
    val value: Double = 0.0,
    val rating: Int = 0,
    val note: String = "",
    val extra: String = "",
    val updated: Long = 0L,
    val seed: Boolean = false
)

/** Ancien format 0.1.0 commun aux Leaf d'origine : id,title,category,sub,collection,done. */
data class LegacyEntry(val id: Long, val title: String, val category: String,
                       val sub: String, val collection: String, val done: Boolean)

fun migrateLegacy(e: LegacyEntry, doneStatus: String, todoStatus: String): LeafItem = LeafItem(
    id = if (e.id != 0L) e.id else (e.title.hashCode().toLong() and 0x7fffffffL) + 1,
    title = e.title, category = e.category.ifBlank { "Personnel" },
    sub = e.sub, desc = "",
    tags = listOfNotNull(e.collection.takeIf { it.isNotBlank() }),
    status = if (e.done) doneStatus else todoStatus,
    on = e.done, extra = e.collection, updated = e.id, seed = false
)

fun toLegacy(it: LeafItem, doneStatus: String): LegacyEntry = LegacyEntry(
    it.id, it.title, it.category, it.sub,
    it.extra.ifBlank { it.tags.firstOrNull() ?: "" },
    it.on || it.status == doneStatus
)

fun normalize(s: String): String =
    Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

fun matches(item: LeafItem, query: String): Boolean {
    val q = normalize(query.trim())
    if (q.isEmpty()) return true
    val hay = normalize(listOf(item.title, item.category, item.sub, item.desc,
        item.status, item.note, item.extra, item.tags.joinToString(" ")).joinToString(" "))
    return q.split(Regex("\\s+")).all { hay.contains(it) }
}

enum class QuickFilter { TOUS, FAVORIS, RECENTS, ACTIFS }
enum class SortMode { RECENT, AZ, NOTE, VALEUR }

fun filterItems(items: List<LeafItem>, query: String, category: String,
                status: String, quick: QuickFilter, sort: SortMode): List<LeafItem> {
    var out = items.filter {
        (category == "Tout" || it.category == category) &&
        (status == "Tous" || it.status == status) &&
        matches(it, query) &&
        when (quick) {
            QuickFilter.TOUS -> true
            QuickFilter.FAVORIS -> it.fav
            QuickFilter.RECENTS -> true
            QuickFilter.ACTIFS -> it.on
        }
    }
    out = when {
        quick == QuickFilter.RECENTS || sort == SortMode.RECENT -> out.sortedByDescending { it.updated }
        sort == SortMode.AZ -> out.sortedBy { normalize(it.title) }
        sort == SortMode.NOTE -> out.sortedWith(compareByDescending<LeafItem> { it.rating }.thenBy { normalize(it.title) })
        sort == SortMode.VALEUR -> out.sortedByDescending { it.value }
        else -> out
    }
    return out
}

data class LeafStats(val total: Int, val favorites: Int, val active: Int,
                     val categories: Int, val mine: Int, val avgRating: Double)

fun stats(items: List<LeafItem>): LeafStats = LeafStats(
    total = items.size,
    favorites = items.count { it.fav },
    active = items.count { it.on },
    categories = items.map { it.category }.distinct().size,
    mine = items.count { !it.seed },
    avgRating = items.filter { it.rating > 0 }.let {
        if (it.isEmpty()) 0.0 else it.sumOf { i -> i.rating }.toDouble() / it.size
    }
)

fun categoryCounts(items: List<LeafItem>, order: List<String>): List<Pair<String, Int>> {
    val present = items.groupingBy { it.category }.eachCount()
    val ordered = order.filter { present.containsKey(it) } +
        present.keys.filter { it !in order }.sorted()
    return ordered.map { it to (present[it] ?: 0) }
}

fun mergeImport(existing: List<LeafItem>, imported: List<LeafItem>): Pair<List<LeafItem>, Int> {
    val seen = existing.map { it.id }.toMutableSet()
    val seenTitles = existing.map { normalize(it.title) + "|" + normalize(it.category) }.toMutableSet()
    val out = existing.toMutableList(); var added = 0
    for (it in imported) {
        val key = normalize(it.title) + "|" + normalize(it.category)
        if (it.title.isBlank() || key in seenTitles) continue
        var item = it
        if (item.id == 0L || item.id in seen) item = item.copy(id = System.nanoTime() + added)
        seen.add(item.id); seenTitles.add(key); out.add(item); added++
    }
    return out to added
}

fun formatValue(v: Double, unit: String): String {
    val s = if (v == v.toLong().toDouble()) v.toLong().toString()
            else String.format(java.util.Locale.FRANCE, "%.1f", v)
    return if (unit.isBlank()) s else "$s $unit"
}

// ---------- JSON pur (aucune dépendance, testable en unitaire) ----------
object LeafJson {
    fun esc(s: String): String = buildString {
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\")
            '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c.code < 0x20) append(String.format("\\u%04x", c.code)) else append(c)
        }
    }
    fun itemToJson(it: LeafItem): String = buildString {
        append("{\"id\":").append(it.id)
        append(",\"title\":\"").append(esc(it.title)).append('"')
        append(",\"category\":\"").append(esc(it.category)).append('"')
        append(",\"sub\":\"").append(esc(it.sub)).append('"')
        append(",\"desc\":\"").append(esc(it.desc)).append('"')
        append(",\"tags\":[").append(it.tags.joinToString(",") { "\"" + esc(it) + "\"" }).append(']')
        append(",\"status\":\"").append(esc(it.status)).append('"')
        append(",\"fav\":").append(it.fav)
        append(",\"on\":").append(it.on)
        append(",\"value\":").append(it.value)
        append(",\"rating\":").append(it.rating)
        append(",\"note\":\"").append(esc(it.note)).append('"')
        append(",\"extra\":\"").append(esc(it.extra)).append('"')
        append(",\"updated\":").append(it.updated)
        append(",\"seed\":").append(it.seed)
        append('}')
    }
    fun exportJson(app: String, version: String, items: List<LeafItem>): String =
        "{\"app\":\"" + esc(app) + "\",\"version\":\"" + esc(version) +
        "\",\"exportedAt\":" + System.currentTimeMillis() + ",\"items\":[" +
        items.joinToString(",") { itemToJson(it) } + "]}"

    fun legacyToJson(entries: List<LegacyEntry>): String =
        "[" + entries.joinToString(",") {
            "{\"id\":${it.id},\"title\":\"${esc(it.title)}\",\"category\":\"${esc(it.category)}\"," +
            "\"sub\":\"${esc(it.sub)}\",\"collection\":\"${esc(it.collection)}\",\"done\":${it.done}}"
        } + "]"

    /** Parse tolérant : tableau direct, ou objet {items:[...]}, champs v2 ou anciens. */
    fun parseItems(text: String): List<LeafItem> {
        val root = Parser(text).parseValue() ?: return emptyList()
        val arr: List<*> = when (root) {
            is List<*> -> root
            is Map<*, *> -> (root["items"] as? List<*>) ?: (root["entries"] as? List<*>) ?: emptyList<Any>()
            else -> emptyList<Any>()
        }
        return arr.mapNotNull { node ->
            val m = node as? Map<*, *> ?: return@mapNotNull null
            fun s(vararg keys: String): String =
                keys.firstNotNullOfOrNull { (m[it] as? String)?.takeIf { v -> v.isNotBlank() } } ?: ""
            fun b(key: String): Boolean = m[key] as? Boolean ?: false
            fun d(key: String): Double = (m[key] as? Number)?.toDouble() ?: 0.0
            val title = s("title", "name", "nom")
            if (title.isBlank()) return@mapNotNull null
            val tagsRaw = m["tags"]
            val tags = when (tagsRaw) {
                is List<*> -> tagsRaw.filterIsInstance<String>()
                is String -> tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                else -> listOfNotNull(s("collection").takeIf { it.isNotBlank() })
            }
            LeafItem(
                id = d("id").toLong(), title = title,
                category = s("category", "cat", "categorie").ifBlank { "Personnel" },
                sub = s("sub", "subtitle", "sousTitre"),
                desc = s("desc", "description", "details"),
                tags = tags,
                status = s("status", "statut"),
                fav = b("fav") || b("favorite") || b("favori"),
                on = b("on") || b("done") || b("actif"),
                value = d("value"), rating = d("rating").toInt().coerceIn(0, 5),
                note = s("note", "notes"), extra = s("extra", "collection", "lien", "link"),
                updated = d("updated").toLong(), seed = b("seed")
            )
        }
    }

    /** Ancien format simple (LeafConference 0.1.0) : category,title,detail. */
    fun parseLegacySimple(text: String): List<LegacyEntry> {
        val root = Parser(text).parseValue() as? List<*> ?: return emptyList()
        return root.mapNotNull { node ->
            val m = node as? Map<*, *> ?: return@mapNotNull null
            val title = m["title"] as? String ?: return@mapNotNull null
            LegacyEntry(id = 0L, title = title,
                category = m["category"] as? String ?: "",
                sub = "", collection = "", done = false)
                .copy(sub = m["detail"] as? String ?: "")
        }
    }
    fun legacySimpleToJson(items: List<LeafItem>): String =
        "[" + items.joinToString(",") {
            "{\"category\":\"${esc(it.category)}\",\"title\":\"${esc(it.title)}\"," +
            "\"detail\":\"${esc(listOf(it.sub, it.desc, it.note).filter { s -> s.isNotBlank() }.joinToString(" — "))}\"}"
        } + "]"

    /** Ancien format LeafMédia 0.1.0 : tableau de chaînes JSON
     *  {title,source,claim,category,state,notes}. */
    fun parseRecords(text: String): List<LeafItem> {
        val root = Parser(text).parseValue() as? List<*> ?: return emptyList()
        return root.mapIndexedNotNull { idx, node ->
            val m = when (node) {
                is String -> Parser(node).parseValue() as? Map<*, *>
                is Map<*, *> -> node
                else -> null
            } ?: return@mapIndexedNotNull null
            val title = m["title"] as? String ?: return@mapIndexedNotNull null
            LeafItem(id = 500000L + idx, title = title,
                category = (m["category"] as? String)?.ifBlank { "Actualité" } ?: "Actualité",
                sub = m["source"] as? String ?: "",
                desc = m["claim"] as? String ?: "",
                status = (m["state"] as? String)?.ifBlank { "À vérifier" } ?: "À vérifier",
                note = m["notes"] as? String ?: "", updated = idx.toLong())
        }
    }
    fun recordsToJson(items: List<LeafItem>): String =
        "[" + items.joinToString(",") {
            val inner = "{\"title\":\"${esc(it.title)}\",\"source\":\"${esc(it.sub)}\"," +
                "\"claim\":\"${esc(it.desc)}\",\"category\":\"${esc(it.category)}\"," +
                "\"state\":\"${esc(it.status)}\",\"notes\":\"${esc(it.note)}\"}"
            "\"" + esc(inner) + "\""
        } + "]"

    /** Ancien format LeafObservatoire 0.1.0 : tableau de chaînes JSON
     *  {name,type,place,positive,negative,source,rating}. */
    fun parseObservatoire(text: String): List<LeafItem> {
        val root = Parser(text).parseValue() as? List<*> ?: return emptyList()
        return root.mapIndexedNotNull { idx, node ->
            val m = when (node) {
                is String -> Parser(node).parseValue() as? Map<*, *>
                is Map<*, *> -> node
                else -> null
            } ?: return@mapIndexedNotNull null
            val name = m["name"] as? String ?: return@mapIndexedNotNull null
            LeafItem(id = 600000L + idx, title = name,
                category = (m["type"] as? String)?.ifBlank { "Organisation" } ?: "Organisation",
                sub = m["place"] as? String ?: "",
                desc = m["positive"] as? String ?: "",
                note = (m["negative"] as? String ?: "").let {
                    if (it.isBlank()) "" else "À améliorer : $it" },
                extra = m["source"] as? String ?: "",
                rating = ((m["rating"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                status = "En cours de suivi", updated = idx.toLong())
        }
    }
    fun observatoireToJson(items: List<LeafItem>): String =
        "[" + items.joinToString(",") {
            val inner = "{\"name\":\"${esc(it.title)}\",\"type\":\"${esc(it.category)}\"," +
                "\"place\":\"${esc(it.sub)}\",\"positive\":\"${esc(it.desc)}\"," +
                "\"negative\":\"${esc(it.note.removePrefix("À améliorer : "))}\"," +
                "\"source\":\"${esc(it.extra)}\",\"rating\":${it.rating}}"
            "\"" + esc(inner) + "\""
        } + "]"

    fun parseLegacy(text: String): List<LegacyEntry> {
        val root = Parser(text).parseValue() as? List<*> ?: return emptyList()
        return root.mapNotNull { node ->
            val m = node as? Map<*, *> ?: return@mapNotNull null
            val title = m["title"] as? String ?: return@mapNotNull null
            LegacyEntry(
                id = (m["id"] as? Number)?.toLong() ?: 0L, title = title,
                category = m["category"] as? String ?: "",
                sub = m["sub"] as? String ?: "",
                collection = m["collection"] as? String ?: "",
                done = m["done"] as? Boolean ?: false
            )
        }
    }

    class Parser(private val text: String) {
        private var i = 0
        fun parseValue(): Any? { skip(); return value() }
        private fun skip() { while (i < text.length && text[i].isWhitespace()) i++ }
        private fun value(): Any? {
            if (i >= text.length) return null
            return when (text[i]) {
                '{' -> obj(); '[' -> arr(); '"' -> str()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                else -> num()
            }
        }
        private fun expect(w: String) { if (text.startsWith(w, i)) i += w.length else i++ }
        private fun obj(): Map<String, Any?> {
            val m = LinkedHashMap<String, Any?>(); i++; skip()
            if (i < text.length && text[i] == '}') { i++; return m }
            while (i < text.length) {
                skip(); val k = str(); skip()
                if (i < text.length && text[i] == ':') i++
                skip(); m[k] = value(); skip()
                if (i < text.length && text[i] == ',') { i++; continue }
                if (i < text.length && text[i] == '}') i++
                break
            }
            return m
        }
        private fun arr(): List<Any?> {
            val l = mutableListOf<Any?>(); i++; skip()
            if (i < text.length && text[i] == ']') { i++; return l }
            while (i < text.length) {
                skip(); l.add(value()); skip()
                if (i < text.length && text[i] == ',') { i++; continue }
                if (i < text.length && text[i] == ']') i++
                break
            }
            return l
        }
        private fun str(): String {
            if (i >= text.length || text[i] != '"') return ""
            i++; val sb = StringBuilder()
            while (i < text.length) {
                val c = text[i++]
                when {
                    c == '"' -> break
                    c == '\\' && i < text.length -> when (val e = text[i++]) {
                        'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                        'u' -> if (i + 4 <= text.length) {
                            sb.append(text.substring(i, i + 4).toIntOrNull(16)?.toChar() ?: '?'); i += 4
                        }
                        else -> sb.append(e)
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }
        private fun num(): Double {
            val start = i
            while (i < text.length && (text[i].isDigit() || text[i] in "-+.eE")) i++
            return text.substring(start, i).toDoubleOrNull() ?: 0.0
        }
    }
}
