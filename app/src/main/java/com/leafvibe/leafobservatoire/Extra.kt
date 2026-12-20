package com.leafvibe.leafobservatoire

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos

const val SYNODIC_DAYS = 29.530588853
/** Nouvelle lune de référence : 6 janvier 2000, 18 h 14 UTC. */
const val NEW_MOON_REF_MS = 947182440000L

/** Âge de la Lune en jours (0 = nouvelle lune, ~14,8 = pleine lune). */
fun moonAgeDays(epochMs: Long): Double {
    val days = (epochMs - NEW_MOON_REF_MS) / 86400000.0
    val age = days % SYNODIC_DAYS
    return if (age < 0) age + SYNODIC_DAYS else age
}

/** Fraction éclairée du disque lunaire, 0..1. */
fun moonIllumination(ageDays: Double): Double =
    (1.0 - cos(2.0 * PI * ageDays / SYNODIC_DAYS)) / 2.0

fun moonPhaseName(ageDays: Double): String = when {
    ageDays < 1.8 -> "Nouvelle lune"
    ageDays < 6.4 -> "Premier croissant"
    ageDays < 8.4 -> "Premier quartier"
    ageDays < 13.8 -> "Gibbeuse croissante"
    ageDays < 16.7 -> "Pleine lune"
    ageDays < 21.1 -> "Gibbeuse décroissante"
    ageDays < 23.1 -> "Dernier quartier"
    ageDays < 27.7 -> "Dernier croissant"
    else -> "Nouvelle lune"
}

fun moonAdvice(ageDays: Double): String = when {
    ageDays < 3.0 || ageDays > 26.5 ->
        "Ciel noir : parfait pour les galaxies, nébuleuses et la Voie lactée."
    ageDays in 5.5..9.5 || ageDays in 20.5..24.0 ->
        "Quartier de Lune : le terminateur montre cratères et montagnes en relief."
    ageDays in 13.0..17.0 ->
        "Pleine lune : ciel lavé, vise la Lune elle-même, les planètes et les étoiles doubles."
    else -> "Lune présente : objets brillants et amas d'étoiles restent au programme."
}

fun seasonName(month: Int): String = when (month) {
    12, 1, 2 -> "hiver"; 3, 4, 5 -> "printemps"; 6, 7, 8 -> "été"; else -> "automne"
}

@Composable
fun ExtraPanel(items: List<LeafItem>, text: Color, muted: Color, accent: Color,
               update: (LeafItem) -> Unit, open: (LeafItem) -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val age = moonAgeDays(now)
    val illum = (moonIllumination(age) * 100).toInt()
    val daysToFull = ((SYNODIC_DAYS / 2 - age) + SYNODIC_DAYS) % SYNODIC_DAYS
    val daysToNew = (SYNODIC_DAYS - age) % SYNODIC_DAYS
    val month = Calendar.getInstance().get(Calendar.MONTH) + 1
    val season = seasonName(month)
    val seasonItems = items.filter { it.desc.contains(season, true) || it.sub.contains(season, true) ||
        it.tags.any { t -> t.contains(season, true) } }
    val observed = items.count { it.status == "Observé" }
    val tonight = items.filter { it.on }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("🌙 ${moonPhaseName(age)} · éclairée à $illum % · âge " +
            String.format(java.util.Locale.FRANCE, "%.1f", age) + " jours",
            color = text, fontSize = 15.sp)
        LinearProgressIndicator(progress = { illum / 100f }, color = accent,
            modifier = Modifier.fillMaxWidth())
        Text(moonAdvice(age), color = muted, fontSize = 12.sp)
        Text("Pleine lune dans ≈ ${daysToFull.toInt()} jour(s) · nouvelle lune dans ≈ ${daysToNew.toInt()} jour(s)",
            color = muted, fontSize = 12.sp)
        Text("Saison : $season · ${seasonItems.size} fiche(s) de saison · $observed observé(s) · ${tonight.size} en liste de nuit",
            color = text, fontSize = 12.sp)
        if (tonight.isNotEmpty()) {
            Text("Ma liste de la nuit :", color = muted, fontSize = 12.sp)
            tonight.take(6).forEach { item ->
                TextButton(onClick = { open(item) }) {
                    Text("${AppConfig.categoryGlyph(item.category)} ${item.title}" +
                        if (item.status == "Observé") "  ✓" else "  →", fontSize = 13.sp)
                }
            }
        }
        Text("Astuce terrain : thème « Nuit rouge » dans les Réglages pour protéger ta vision nocturne.",
            color = muted, fontSize = 11.sp)
        ExtraMore(items, text, muted, accent, update, open)
    }
}

/** Grossissement = focale du télescope / focale de l'oculaire. */
fun magnification(scopeFocalMm: Double, eyepieceMm: Double): Double =
    if (eyepieceMm <= 0.0) 0.0 else scopeFocalMm / eyepieceMm

/** Champ réel approché (degrés) pour un oculaire courant de 50° de champ apparent. */
fun trueFieldDegrees(magnification: Double, apparentField: Double = 50.0): Double =
    if (magnification <= 0.0) 0.0 else apparentField / magnification

fun bortleLabel(level: Int): String = when (level) {
    1 -> "Ciel exceptionnel : Voie lactée éclatante, ombres portées"
    2 -> "Ciel très noir : Voie lactée très structurée"
    3 -> "Ciel de campagne : Voie lactée bien visible"
    4 -> "Transition rural/urbain : Voie lactée visible au zénith"
    5 -> "Ciel périurbain : Voie lactée faible, horizons lavés"
    6 -> "Ciel de banlieue claire : Voie lactée à peine devinée"
    7 -> "Ciel urbain : Lune, planètes et étoiles brillantes"
    8 -> "Ciel de centre-ville : constellations principales seulement"
    else -> "Ciel très pollué : Lune et planètes surtout"
}

@Composable
fun ExtraMore(items: List<LeafItem>, text: Color, muted: Color, accent: Color,
              update: (LeafItem) -> Unit, open: (LeafItem) -> Unit) {
    var scope by remember { mutableStateOf("750") }
    var eyepiece by remember { mutableStateOf("10") }
    var bortle by remember { mutableIntStateOf(5) }
    val mag = magnification(scope.replace(',', '.').toDoubleOrNull() ?: 0.0,
        eyepiece.replace(',', '.').toDoubleOrNull() ?: 0.0)
    HorizontalDivider()
    Text("Calculateur de grossissement :", color = text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(scope, { scope = it }, label = { Text("Focale télescope (mm)") },
            singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(eyepiece, { eyepiece = it }, label = { Text("Oculaire (mm)") },
            singleLine = true, modifier = Modifier.weight(1f))
    }
    if (mag > 0) Text("Grossissement ≈ ×${mag.toInt()} · champ réel ≈ " +
        String.format(java.util.Locale.FRANCE, "%.2f", trueFieldDegrees(mag)) +
        "° (la pleine Lune fait 0,5°)", color = muted, fontSize = 12.sp)
    Text("Pollution lumineuse de ton lieu (échelle de Bortle) : $bortle/9",
        color = text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Slider(value = bortle.toFloat(), onValueChange = { bortle = it.toInt().coerceIn(1, 9) },
        valueRange = 1f..9f, steps = 7)
    Text(bortleLabel(bortle), color = muted, fontSize = 12.sp)
    val checklist = listOf("Lampe rouge", "Piles de rechange", "Cartes du ciel",
        "Carnet et crayon", "Vêtements chauds", "Thermos", "Chaise")
    val checked = remember { mutableStateListOf<Boolean>().apply { addAll(List(checklist.size) { false }) } }
    Text("Checklist de sortie (${checked.count { it }}/${checklist.size}) :",
        color = text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    checklist.forEachIndexed { idx, label ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked[idx], onCheckedChange = { checked[idx] = it },
                colors = CheckboxDefaults.colors(checkedColor = accent))
            Text(label, color = text, fontSize = 13.sp)
        }
    }
}
