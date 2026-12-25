package com.leafvibe.leafobservatoire

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(AppConfig.prefsName, MODE_PRIVATE)
        // --- Aucune perte de données : v2 si présente, sinon ancien format 0.1.0
        // relu exactement (même fichier de préférences, même clé "items"), sinon graines.
        val v2 = prefs.getString("items_v2", null)
        val legacyRaw = prefs.getString(AppConfig.legacyKey, null)
        val initial: List<LeafItem> = when {
            v2 != null -> {
                val existing = LeafJson.parseItems(v2)
                // Nouvelles fiches de départ ajoutées une seule fois par version
                // (0.3.0 puis 0.4.0) : fiches de Pierre intactes, anciennes
                // graines supprimées non ressuscitées, ancien format conservé.
                var merged = existing
                if (!prefs.getBoolean("seed_v3_done", false))
                    merged = merged + missingSeedsFrom(merged, AppConfig.seeds(), 100)
                        .filter { it.id % 1000 < 200 }
                if (!prefs.getBoolean("seed_v4_done", false))
                    merged = merged + missingSeedsFrom(merged, AppConfig.seeds(), 200)
                if (merged.size != existing.size)
                    prefs.edit().putBoolean("seed_v3_done", true).putBoolean("seed_v4_done", true)
                        .putString("items_v2", LeafJson.exportJson(AppConfig.name, AppConfig.version, merged))
                        .apply()
                merged
            }
            legacyRaw != null -> {
                val legacy = if (AppConfig.legacyKind == "simple") LeafJson.parseLegacySimple(legacyRaw)
                             else LeafJson.parseLegacy(legacyRaw)
                val migrated0 = when (AppConfig.legacyKind) {
                    "records" -> LeafJson.parseRecords(legacyRaw)
                    "observatoire" -> LeafJson.parseObservatoire(legacyRaw)
                    else -> emptyList()
                }
                val migrated = migrated0 + legacy.mapIndexed { idx, e ->
                    val base = migrateLegacy(e, AppConfig.statuses.first(),
                        AppConfig.statuses.getOrElse(1) { "" })
                    val withId = if (legacy.count { it.id == e.id } > 1 || e.id == 0L)
                        base.copy(id = base.id + idx * 1000003L) else base
                    if (AppConfig.legacyKind == "simple") withId.copy(desc = e.sub, sub = "") else withId
                }
                val titles = migrated.map { normalize(it.title) }.toSet()
                migrated + AppConfig.seeds().filter { normalize(it.title) !in titles }
            }
            else -> AppConfig.seeds()
        }
        if (!prefs.getBoolean("seed_v3_done", false) || !prefs.getBoolean("seed_v4_done", false))
            prefs.edit().putBoolean("seed_v3_done", true).putBoolean("seed_v4_done", true).apply()
        setContent { LeafApp(initial) }
    }
}

private data class Palette(val bg: Color, val panel: Color, val text: Color, val muted: Color, val dark: Boolean)

@Composable
private fun LeafApp(initial: List<LeafItem>) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(AppConfig.prefsName, Context.MODE_PRIVATE) }
    val items = remember { mutableStateListOf<LeafItem>().apply { addAll(initial) } }
    var theme by remember { mutableStateOf(prefs.getString("ui_theme", "Sombre") ?: "Sombre") }
    var accentIdx by remember { mutableIntStateOf(prefs.getInt("ui_accent", 0)) }
    var grid by remember { mutableStateOf(prefs.getBoolean("ui_grid", false)) }
    var safeMode by remember { mutableStateOf(prefs.getBoolean("ui_safe", false)) }
    val accent = AppConfig.accents[accentIdx.coerceIn(0, AppConfig.accents.lastIndex)]
    val pal = when (theme) {
        "Clair" -> Palette(Color(0xFFF6F7F9), Color.White, Color(0xFF16202B), Color(0xFF5B6B7A), false)
        AppConfig.thirdTheme -> Palette(Color(0xFF0A0505), Color(0xFF1D0D0D), Color(0xFFFFD9D0), Color(0xFFC08A80), true)
        else -> Palette(AppConfig.darkBg, AppConfig.darkPanel, Color.White, Color(0xFFB9C6D4), true)
    }
    // Sauvegarde hors fil d'affichage, coalescée : pendant un geste ou une rafale
    // de toucher, seule la dernière version est sérialisée, en arrière-plan.
    val saveExecutor = remember { Executors.newSingleThreadExecutor() }
    val savePending = remember { AtomicBoolean(false) }
    val saveLatest = remember { arrayOfNulls<List<LeafItem>>(1) }
    fun save() {
        synchronized(saveLatest) { saveLatest[0] = items.toList() }
        if (!savePending.compareAndSet(false, true)) return
        saveExecutor.execute {
            while (true) {
                val snapshot = synchronized(saveLatest) { val v = saveLatest[0]; saveLatest[0] = null; v }
                if (snapshot == null) { savePending.set(false); break }
                // v2 complète + ancien format tenu à jour (retour arrière possible).
                prefs.edit()
                    .putString("items_v2", LeafJson.exportJson(AppConfig.name, AppConfig.version, snapshot))
                    .putString(AppConfig.legacyKey,
                        when (AppConfig.legacyKind) {
                            "simple" -> LeafJson.legacySimpleToJson(snapshot)
                            "records" -> LeafJson.recordsToJson(snapshot)
                            "observatoire" -> LeafJson.observatoireToJson(snapshot)
                            else -> LeafJson.legacyToJson(snapshot.map { toLegacy(it, AppConfig.statuses.first()) })
                        })
                    .apply()
            }
        }
    }
    fun saveUi() {
        prefs.edit().putString("ui_theme", theme).putInt("ui_accent", accentIdx)
            .putBoolean("ui_grid", grid).putBoolean("ui_safe", safeMode).apply()
    }
    fun update(item: LeafItem) {
        val i = items.indexOfFirst { it.id == item.id }
        if (i >= 0) { items[i] = item.copy(updated = System.currentTimeMillis()); save() }
    }
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tout") }
    var status by remember { mutableStateOf("Tous") }
    var quick by remember { mutableStateOf(QuickFilter.TOUS) }
    var sort by remember { mutableStateOf(SortMode.RECENT) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var adding by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var effectiveQuery by remember { mutableStateOf("") }
    LaunchedEffect(query) { delay(150); effectiveQuery = query }
    var visibleCount by remember { mutableIntStateOf(60) }
    LaunchedEffect(effectiveQuery, category, status, quick, sort) { visibleCount = 60 }
    val shown by remember(effectiveQuery, category, status, quick, sort) {
        derivedStateOf { filterItems(items.toList(), effectiveQuery, category, status, quick, sort) }
    }
    val st by remember { derivedStateOf { stats(items.toList()) } }
    val counts by remember { derivedStateOf { categoryCounts(items.toList(), AppConfig.categories) } }
    val tagsCloud by remember { derivedStateOf { topTags(items.toList()) } }

    MaterialTheme(colorScheme = if (pal.dark) darkColorScheme(primary = accent, background = pal.bg, surface = pal.panel, onSurface = pal.text)
                               else lightColorScheme(primary = accent, background = pal.bg, surface = pal.panel, onSurface = pal.text)) {
        Scaffold(containerColor = pal.bg,
            bottomBar = {
                NavigationBar(containerColor = pal.panel) {
                    listOf("Accueil" to "⌂", "Explorer" to "🔭", "Réglages" to "⚙").forEachIndexed { idx, (label, icon) ->
                        NavigationBarItem(selected = tab == idx, onClick = { tab = idx },
                            icon = { Text(icon, fontSize = 19.sp) }, label = { Text(label, fontSize = 11.sp) })
                    }
                }
            },
            floatingActionButton = {
                if (tab == 0) FloatingActionButton(onClick = { adding = true }, containerColor = accent) {
                    Text("+", fontSize = 26.sp, color = Color.White)
                }
            }) { pad ->
            when (tab) {
                1 -> Box(Modifier.padding(pad)) {
                    ExplorerScreen(pal.text, pal.muted, accent, pal.panel, safeMode,
                        onAddFiche = { title, cat, sub, desc ->
                            if (items.none { normalize(it.title) == normalize(title) }) {
                                items.add(0, LeafItem(id = System.currentTimeMillis(), title = title,
                                    category = cat, sub = sub, desc = desc,
                                    status = "À observer", on = true,
                                    updated = System.currentTimeMillis()))
                                save(); message = "« $title » ajouté à tes fiches."
                            } else message = "« $title » est déjà dans tes fiches."
                            tab = 0
                        })
                }
                2 -> Box(Modifier.padding(pad)) { SettingsScreen(pal, accent, theme, { theme = it; saveUi() },
                    accentIdx, { accentIdx = it; saveUi() }, grid, { grid = it; saveUi() },
                    safeMode, { safeMode = it; saveUi() }, items.toList(), st,
                    onImport = { imported ->
                        val (merged, added) = mergeImport(items.toList(), imported)
                        items.clear(); items.addAll(merged); save()
                        message = "$added élément(s) importé(s), ${imported.size - added} doublon(s) ignoré(s)."
                    },
                    onRestoreSeeds = {
                        val titles = items.map { normalize(it.title) }.toSet()
                        val missing = AppConfig.seeds().filter { normalize(it.title) !in titles }
                        items.addAll(missing); save()
                        message = "${missing.size} contenu(s) de départ restauré(s)."
                    },
                    onMessage = { message = it }) }
                else -> {
                    val cols = if (grid && !safeMode) 2 else 1
                    LazyVerticalGrid(columns = GridCells.Fixed(cols),
                        modifier = Modifier.fillMaxSize().padding(pad),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(span = { GridItemSpan(cols) }) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(44.dp).clip(CircleShape).background(accent),
                                        contentAlignment = Alignment.Center) {
                                        Text(AppConfig.glyph, fontSize = 22.sp, color = Color.White)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(AppConfig.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = pal.text)
                                        Text(AppConfig.tagline, color = accent, fontSize = 13.sp)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("${st.total} éléments · ${st.categories} catégories · ★ ${st.favorites} favoris · ${st.active} ${AppConfig.activeLabel} · ${st.mine} à toi",
                                    color = pal.muted, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                                    placeholder = { Text(AppConfig.searchHint) }, leadingIcon = { Text("⌕", fontSize = 20.sp) },
                                    trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("×") } })
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(quick == QuickFilter.TOUS, { quick = QuickFilter.TOUS }, label = { Text("Tout") })
                                    FilterChip(quick == QuickFilter.FAVORIS, { quick = QuickFilter.FAVORIS }, label = { Text("★ Favoris") })
                                    FilterChip(quick == QuickFilter.RECENTS, { quick = QuickFilter.RECENTS }, label = { Text("Récents") })
                                    FilterChip(quick == QuickFilter.ACTIFS, { quick = QuickFilter.ACTIFS }, label = { Text(AppConfig.activeLabel.replaceFirstChar { it.uppercase() }) })
                                    FilterChip(quick == QuickFilter.MINE, { quick = QuickFilter.MINE }, label = { Text("À moi") })
                                    FilterChip(quick == QuickFilter.NOTED, { quick = QuickFilter.NOTED }, label = { Text("Notés ★") })
                                    AssistChip(onClick = {
                                        val pool = shown.ifEmpty { items.toList() }
                                        if (pool.isNotEmpty()) detailId = pool[Random.nextInt(pool.size)].id
                                    }, label = { Text("⚄ Aléatoire") })
                                }
                                if (tagsCloud.isNotEmpty() && !safeMode) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        tagsCloud.forEach { (tag, n) ->
                                            AssistChip(onClick = { query = tag },
                                                label = { Text("#$tag ($n)", fontSize = 11.sp) })
                                        }
                                    }
                                }
                                if (message.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(message, color = accent, fontSize = 12.sp)
                                }
                            }
                        }
                        if (!safeMode) item(span = { GridItemSpan(cols) }) {
                            Card(colors = CardDefaults.cardColors(containerColor = pal.panel), shape = RoundedCornerShape(18.dp)) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(AppConfig.extraTitle, color = accent, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    ExtraPanel(items.toList(), pal.text, pal.muted, accent,
                                        update = { update(it) }, open = { detailId = it.id })
                                }
                            }
                        }
                        item(span = { GridItemSpan(cols) }) {
                            Column {
                                Text("CATÉGORIES", color = accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(category == "Tout", { category = "Tout" }, label = { Text("Tout (${items.size})") })
                                    counts.forEach { (c, n) ->
                                        FilterChip(category == c, { category = c }, label = { Text("$c ($n)") })
                                    }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(status == "Tous", { status = "Tous" }, label = { Text("Tous statuts") })
                                    AppConfig.statuses.forEach { s ->
                                        FilterChip(status == s, { status = s }, label = { Text(s) })
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    listOf(SortMode.RECENT to "Tri : récent", SortMode.AZ to "Tri : A-Z",
                                           SortMode.NOTE to "Tri : note", SortMode.FAVORIS to "Tri : favoris d'abord",
                                           SortMode.VALEUR to "Tri : ${AppConfig.valueLabel.lowercase()} ↓",
                                           SortMode.VALEUR_ASC to "Tri : ${AppConfig.valueLabel.lowercase()} ↑")
                                        .forEach { (m, label) ->
                                            FilterChip(sort == m, { sort = m }, label = { Text(label, fontSize = 11.sp) })
                                        }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${shown.size} résultat(s)", color = pal.muted, fontSize = 12.sp,
                                        modifier = Modifier.weight(1f))
                                    if (query.isNotBlank() || category != "Tout" || status != "Tous" || quick != QuickFilter.TOUS)
                                        TextButton(onClick = { query = ""; category = "Tout"; status = "Tous"; quick = QuickFilter.TOUS }) {
                                            Text("Tout réafficher", fontSize = 12.sp)
                                        }
                                }
                            }
                        }
                        if (shown.isEmpty()) item(span = { GridItemSpan(cols) }) {
                            Text("Rien ici pour l'instant. Change de recherche ou appuie sur + pour ajouter.",
                                color = pal.muted)
                        }
                        items(shown.take(visibleCount), key = { it.id }) { item ->
                            Box(if (safeMode) Modifier else Modifier.animateItem()) {
                                ItemCard(item, pal, accent, compact = cols == 2,
                                    onOpen = { detailId = item.id },
                                    onFav = { update(item.copy(fav = !item.fav)) },
                                    onToggle = { update(item.copy(on = !item.on)) })
                            }
                        }
                        if (shown.size > visibleCount) item(span = { GridItemSpan(cols) }) {
                            OutlinedButton(onClick = { visibleCount += 60 },
                                modifier = Modifier.fillMaxWidth()) {
                                Text("Afficher plus (${shown.size - visibleCount} restants)")
                            }
                        }
                    }
                }
            }
        }
        // Détail
        detailId?.let { id ->
            items.firstOrNull { it.id == id }?.let { item ->
                DetailDialog(item, pal, accent,
                    onDismiss = { detailId = null },
                    onUpdate = { update(it) },
                    onEdit = { editId = id; detailId = null },
                    onDelete = { items.removeAll { it.id == id }; save(); detailId = null; message = "« ${item.title} » supprimé." },
                    onDuplicate = {
                        items.add(0, item.copy(id = System.currentTimeMillis(), title = item.title + " (copie)",
                            seed = false, updated = System.currentTimeMillis())); save(); detailId = null
                        message = "Copie créée."
                    })
            }
        }
        if (adding) ItemFormDialog(null, pal, accent, onDismiss = { adding = false },
            onSave = { item -> items.add(0, item); save(); adding = false; message = "« ${item.title} » ajouté." })
        editId?.let { id ->
            items.firstOrNull { it.id == id }?.let { item ->
                ItemFormDialog(item, pal, accent, onDismiss = { editId = null },
                    onSave = { edited -> update(edited); editId = null; message = "Modifications enregistrées." })
            }
        }
    }
}

@Composable
private fun ItemCard(item: LeafItem, pal: Palette, accent: Color, compact: Boolean,
                     onOpen: () -> Unit, onFav: () -> Unit, onToggle: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = pal.panel), shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable { onOpen() }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(AppConfig.categoryGlyph(item.category), fontSize = 18.sp, color = accent)
                Spacer(Modifier.width(6.dp))
                Text(item.title, color = pal.text, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(if (item.fav) "★" else "☆", fontSize = 20.sp,
                    color = if (item.fav) Color(0xFFF5B301) else pal.muted,
                    modifier = Modifier.clickable { onFav() }.padding(4.dp))
            }
            Text(item.category + if (item.sub.isNotBlank()) " › ${item.sub}" else "",
                color = accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.desc.isNotBlank() && !compact)
                Text(item.desc, color = pal.muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.status.isNotBlank())
                    AssistChip(onClick = onOpen, label = { Text(item.status, fontSize = 10.sp) })
                if (item.rating > 0) Text("★".repeat(item.rating), color = Color(0xFFF5B301), fontSize = 11.sp)
                if (item.value != 0.0) Text(formatValue(item.value, AppConfig.valueUnit), color = pal.muted, fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                if (AppConfig.hasToggle) Switch(checked = item.on, onCheckedChange = { onToggle() })
            }
            if (item.tags.isNotEmpty() && !compact)
                Text(item.tags.joinToString(" · ") { "#$it" }, color = pal.muted, fontSize = 10.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DetailDialog(item: LeafItem, pal: Palette, accent: Color, onDismiss: () -> Unit,
                         onUpdate: (LeafItem) -> Unit, onEdit: () -> Unit,
                         onDelete: () -> Unit, onDuplicate: () -> Unit) {
    val context = LocalContext.current
    var note by remember(item.id) { mutableStateOf(item.note) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("${AppConfig.categoryGlyph(item.category)}  ${item.title}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.category + if (item.sub.isNotBlank()) " › ${item.sub}" else "", color = accent, fontSize = 12.sp)
                if (item.desc.isNotBlank()) Text(item.desc, color = pal.text)
                if (item.extra.isNotBlank()) Text("${AppConfig.extraLabel} : ${item.extra}", color = pal.muted, fontSize = 12.sp)
                if (item.tags.isNotEmpty()) Text(item.tags.joinToString(" · ") { "#$it" }, color = pal.muted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppConfig.statuses.forEach { s ->
                        FilterChip(item.status == s, { onUpdate(item.copy(status = s)) }, label = { Text(s, fontSize = 11.sp) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ma note : ", color = pal.muted, fontSize = 12.sp)
                    (1..5).forEach { r ->
                        Text(if (r <= item.rating) "★" else "☆", fontSize = 22.sp,
                            color = if (r <= item.rating) Color(0xFFF5B301) else pal.muted,
                            modifier = Modifier.clickable { onUpdate(item.copy(rating = if (item.rating == r) 0 else r)) }.padding(2.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(if (item.fav) "★ Favori" else "☆ Favori", color = accent,
                        modifier = Modifier.clickable { onUpdate(item.copy(fav = !item.fav)) }.padding(4.dp))
                }
                if (AppConfig.hasToggle) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(AppConfig.toggleLabel, color = pal.text, modifier = Modifier.weight(1f))
                    Switch(checked = item.on, onCheckedChange = { onUpdate(item.copy(on = it)) })
                }
                if (AppConfig.hasValue) Column {
                    var sliderValue by remember(item.id) { mutableFloatStateOf(item.value.toFloat()) }
                    Text("${AppConfig.valueLabel} : ${formatValue(sliderValue.toDouble(), AppConfig.valueUnit)}",
                        color = pal.text, fontSize = 12.sp)
                    Slider(value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = { onUpdate(item.copy(value = sliderValue.toDouble())) },
                        valueRange = AppConfig.valueMin.toFloat()..AppConfig.valueMax.toFloat())
                }
                OutlinedTextField(note, { note = it }, label = { Text("Mes notes personnelles") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onUpdate(item.copy(note = note)) }) { Text("Enregistrer la note") }
                    TextButton(onClick = {
                        val text = "${item.title} (${item.category})\n${item.desc}\n${item.extra}".trim()
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                            "Partager"))
                    }) { Text("Partager") }
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText(item.title,
                            "${item.title} (${item.category})\n${item.desc}\n${item.note}".trim()))
                    }) { Text("Copier") }
                    if (item.extra.startsWith("http")) TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.extra))) }
                    }) { Text("Ouvrir le lien") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onEdit) { Text("Modifier") }
                    TextButton(onClick = onDuplicate) { Text("Dupliquer") }
                    TextButton(onClick = { confirmDelete = true }) { Text("Supprimer", color = Color(0xFFE5484D)) }
                }
                if (confirmDelete) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Supprimer définitivement ?", color = Color(0xFFE5484D), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDelete) { Text("Oui, supprimer") }
                    TextButton(onClick = { confirmDelete = false }) { Text("Non") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } })
}

@Composable
private fun ItemFormDialog(existing: LeafItem?, pal: Palette, accent: Color,
                           onDismiss: () -> Unit, onSave: (LeafItem) -> Unit) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: AppConfig.categories.first()) }
    var sub by remember { mutableStateOf(existing?.sub ?: "") }
    var desc by remember { mutableStateOf(existing?.desc ?: "") }
    var tags by remember { mutableStateOf(existing?.tags?.joinToString(", ") ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: AppConfig.statuses.last()) }
    var extra by remember { mutableStateOf(existing?.extra ?: "") }
    var value by remember { mutableStateOf(if (existing != null && existing.value != 0.0) existing.value.toString() else "") }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(if (existing == null) AppConfig.addTitle else "Modifier") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing == null && AppConfig.quickAdds.isNotEmpty()) {
                    Text("Modèles rapides — un toucher remplit la fiche :", color = pal.muted, fontSize = 12.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppConfig.quickAdds.forEach { (t, c, subT) ->
                            AssistChip(onClick = { title = t; category = c; sub = subT },
                                label = { Text(t, fontSize = 11.sp) })
                        }
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Nom *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Catégorie", color = pal.muted, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppConfig.categories.forEach { c ->
                        FilterChip(category == c, { category = c }, label = { Text(c, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(category, { category = it }, label = { Text("Catégorie (modifiable, la tienne si tu veux)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sub, { sub = it }, label = { Text(AppConfig.subLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tags, { tags = it }, label = { Text("Étiquettes (séparées par des virgules)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppConfig.statuses.forEach { s ->
                        FilterChip(status == s, { status = s }, label = { Text(s, fontSize = 11.sp) })
                    }
                }
                if (AppConfig.hasValue) OutlinedTextField(value, { value = it },
                    label = { Text("${AppConfig.valueLabel} (${AppConfig.valueUnit})") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(extra, { extra = it }, label = { Text(AppConfig.extraLabel) },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(
                    (existing ?: LeafItem(id = System.currentTimeMillis(), title = "", category = ""))
                        .copy(title = title.trim(), category = category.trim().ifBlank { "Personnel" },
                            sub = sub.trim(), desc = desc.trim(),
                            tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            status = status, extra = extra.trim(),
                            value = value.replace(',', '.').toDoubleOrNull() ?: (existing?.value ?: 0.0),
                            seed = existing?.seed ?: false, updated = System.currentTimeMillis()))
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
}

@Composable
private fun SettingsScreen(pal: Palette, accent: Color, theme: String, onTheme: (String) -> Unit,
                           accentIdx: Int, onAccent: (Int) -> Unit, grid: Boolean, onGrid: (Boolean) -> Unit,
                           safeMode: Boolean, onSafe: (Boolean) -> Unit,
                           items: List<LeafItem>, st: LeafStats,
                           onImport: (List<LeafItem>) -> Unit, onRestoreSeeds: () -> Unit,
                           onMessage: (String) -> Unit) {
    val context = LocalContext.current
    var crashText by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) Thread {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(LeafJson.exportJson(AppConfig.name, AppConfig.version, items).toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            mainHandler.post { onMessage(if (ok) "Export JSON enregistré (${items.size} éléments)." else "Export impossible.") }
        }.start()
    }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) Thread {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(csvExport(items).toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            mainHandler.post { onMessage(if (ok) "Export CSV enregistré (${items.size} lignes)." else "Export CSV impossible.") }
        }.start()
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Thread {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
            }.getOrElse { "" }
            val parsed = LeafJson.parseItems(text)
            mainHandler.post {
                if (parsed.isEmpty()) onMessage("Aucun élément lisible dans ce fichier JSON.")
                else onImport(parsed)
            }
        }.start()
    }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Réglages", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = pal.text)
        Text("${AppConfig.name} ${AppConfig.version} · ${st.total} éléments · ${st.mine} à toi · ${st.favorites} favoris",
            color = pal.muted, fontSize = 12.sp)
        Text("Apparence", color = accent, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Sombre", "Clair", AppConfig.thirdTheme).forEach { t ->
                FilterChip(theme == t, { onTheme(t) }, label = { Text(t) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppConfig.accents.forEachIndexed { idx, c ->
                Box(Modifier.size(36.dp).clip(CircleShape).background(c)
                    .clickable { onAccent(idx) }, contentAlignment = Alignment.Center) {
                    if (idx == accentIdx) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Grille dense (2 colonnes)", color = pal.text, modifier = Modifier.weight(1f))
            Switch(grid, onGrid)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mode calme et sûr", color = pal.text)
                Text("Sans animations ni panneau spécial, liste simple et légère.", color = pal.muted, fontSize = 11.sp)
            }
            Switch(safeMode, onSafe)
        }
        HorizontalDivider()
        Text("Mes données (JSON)", color = accent, fontWeight = FontWeight.Bold)
        Text("Exporte toute ta bibliothèque en un fichier JSON, réimporte-la ici ou dans un autre Leaf. L'import fusionne sans écraser : les doublons sont ignorés.",
            color = pal.muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportLauncher.launch("${AppConfig.name}-export.json") },
                colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("Exporter JSON") }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                Text("Importer JSON")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { csvLauncher.launch("${AppConfig.name}-export.csv") }) {
                Text("Exporter CSV")
            }
            OutlinedButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(AppConfig.name, textList(AppConfig.name, items)))
                onMessage("Liste copiée (${items.size} éléments).")
            }) { Text("Copier la liste") }
        }
        OutlinedButton(onClick = onRestoreSeeds) { Text("Restaurer le contenu de départ manquant") }
        val dups = duplicateTitles(items)
        if (dups.isNotEmpty())
            Text("⚠ ${dups.size} titre(s) en double : ${dups.take(5).joinToString(", ")}",
                color = Color(0xFFF59E0B), fontSize = 12.sp)
        HorizontalDivider()
        Text("Répartition par catégorie", color = accent, fontWeight = FontWeight.Bold)
        val catCounts = categoryCounts(items, AppConfig.categories)
        val maxCat = (catCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
        catCounts.take(10).forEach { (c, n) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$c ($n)", color = pal.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                LinearProgressIndicator(progress = { n.toFloat() / maxCat }, color = accent,
                    modifier = Modifier.width(120.dp))
            }
        }
        HorizontalDivider()
        Text("Journal de crash", color = accent, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                crashText = runCatching { File(context.filesDir, "crash.txt").readText() }
                    .getOrElse { "Aucun crash enregistré. Tout va bien." }
            }) { Text("Voir le journal") }
            OutlinedButton(onClick = {
                runCatching { File(context.filesDir, "crash.txt").delete() }
                crashText = null; onMessage("Journal de crash effacé.")
            }) { Text("Effacer") }
        }
        crashText?.let { text ->
            Text(text.take(3000), color = pal.muted, fontSize = 11.sp)
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("${AppConfig.name} crash", text))
                onMessage("Journal copié.")
            }) { Text("Copier le journal") }
        }
        HorizontalDivider()
        Text("Territoire de ${AppConfig.name}", color = accent, fontWeight = FontWeight.Bold)
        Text(AppConfig.territory, color = pal.muted, fontSize = 12.sp)
        Text(AppConfig.limits, color = pal.muted, fontSize = 12.sp)
        Text("Installe toujours par-dessus l'ancienne version, sans désinstaller : tes données restent. Si Android refuse à cause de la signature, arrête-toi et signale-le.",
            color = pal.muted, fontSize = 12.sp)
    }
}
