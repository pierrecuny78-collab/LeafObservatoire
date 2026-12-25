package com.leafvibe.leafobservatoire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- Données d'exploration (schémas originaux dessinés dans l'app,
// aucun modèle 3D, aucune image ni contenu copié d'une autre application) ----------

data class StarPt(val x: Float, val y: Float, val mag: Float = 2f, val name: String = "")
data class Constellation(
    val name: String, val season: String, val cx: Float, val cy: Float,
    val stars: List<StarPt>, val lines: List<Pair<Int, Int>>,
    val mainStar: String, val story: String, val toSee: String
)

private fun st(x: Float, y: Float, m: Float = 2f, n: String = "") = StarPt(x, y, m, n)

/** Positions schématiques (carte d'apprentissage, pas un planétarium temps réel). */
val CONSTELLATIONS: List<Constellation> = listOf(
    Constellation("Grande Ourse", "Toute l'année · nord", 0.30f, 0.18f,
        listOf(st(-.09f,-.02f,2f,"Dubhe"), st(-.05f,.03f,2f,"Merak"), st(0f,.04f,2.5f,"Phecda"),
               st(.02f,-.01f,3f,"Megrez"), st(.06f,-.03f,2f,"Alioth"), st(.10f,-.05f,2f,"Mizar"),
               st(.14f,-.04f,2f,"Alkaïd")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0, 3 to 4, 4 to 5, 5 to 6),
        "Dubhe et Merak pointent vers l'étoile Polaire",
        "La casserole qui ne se couche jamais sous nos latitudes : elle tourne autour du pôle nord céleste.",
        "Mizar et Alcor dans le manche, galaxies M81/M82 près de la tête."),
    Constellation("Petite Ourse", "Toute l'année · nord", 0.52f, 0.12f,
        listOf(st(0f,0f,2f,"Polaire"), st(.03f,.04f,4f), st(.05f,.08f,4f),
               st(.08f,.10f,3f), st(.11f,.08f,2f,"Kochab"), st(.10f,.04f,3f,"Pherkad")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 3),
        "L'étoile Polaire, presque fixe au nord",
        "La petite casserole dont le bout du manche est l'étoile Polaire : tout le ciel semble tourner autour d'elle.",
        "Repérer le nord sans boussole, mettre un télescope en station."),
    Constellation("Cassiopée", "Automne · nord", 0.74f, 0.16f,
        listOf(st(-.08f,.02f,2f,"Caph"), st(-.04f,-.03f,2f,"Schedar"), st(0f,.01f,2f,"Gamma"),
               st(.04f,-.04f,3f,"Ruchbah"), st(.08f,.0f,3f,"Segin")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4),
        "Schedar, l'étoile la plus brillante du W",
        "Le W facile à repérer, en pleine Voie lactée : une reine vaniteuse de la mythologie, condamnée à tourner autour du pôle.",
        "Amas ouverts aux jumelles tout le long du W."),
    Constellation("Orion", "Hiver · sud", 0.28f, 0.62f,
        listOf(st(-.05f,-.09f,0.5f,"Bételgeuse"), st(.05f,-.08f,1.5f,"Bellatrix"),
               st(-.02f,-.01f,2f,"Alnitak"), st(0f,0f,2f,"Alnilam"), st(.02f,.01f,2f,"Mintaka"),
               st(-.04f,.09f,2f,"Saïph"), st(.05f,.10f,0f,"Rigel")),
        listOf(0 to 1, 0 to 2, 1 to 4, 2 to 3, 3 to 4, 2 to 5, 4 to 6, 5 to 6),
        "Bételgeuse (orange) et Rigel (bleue)",
        "Le chasseur d'hiver : trois étoiles alignées pour la ceinture, une épaule orange, un pied bleu éclatant.",
        "La nébuleuse M42 sous la ceinture, visible aux jumelles."),
    Constellation("Taureau", "Hiver · sud-ouest", 0.44f, 0.55f,
        listOf(st(-.07f,-.05f,3f), st(-.03f,-.02f,3f), st(.01f,.01f,1f,"Aldébaran"),
               st(.05f,-.01f,3f), st(.08f,-.05f,3f), st(-.09f,.05f,3f,"Pléiades")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4),
        "Aldébaran, l'œil rouge du Taureau",
        "Le V des Hyades forme la tête du Taureau ; les Pléiades brillent sur son dos.",
        "Les Pléiades (M45) et l'amas des Hyades aux jumelles."),
    Constellation("Gémeaux", "Hiver · sud", 0.14f, 0.48f,
        listOf(st(-.03f,-.08f,1.5f,"Castor"), st(.03f,-.07f,1f,"Pollux"),
               st(-.04f,.0f,3f), st(.02f,.01f,3f), st(-.05f,.08f,3f), st(.0f,.09f,3f)),
        listOf(0 to 2, 2 to 4, 1 to 3, 3 to 5, 0 to 1),
        "Castor et Pollux, les deux têtes",
        "Deux frères jumeaux côte à côte ; Pollux, la plus brillante, a une planète connue.",
        "L'amas ouvert M35 au pied de Castor."),
    Constellation("Lion", "Printemps · sud", 0.62f, 0.58f,
        listOf(st(-.07f,.06f,1.5f,"Régulus"), st(-.05f,0f,3f), st(-.03f,-.05f,3f),
               st(.01f,-.08f,2f,"Algénubi"), st(.05f,-.03f,3f), st(.10f,.02f,2f,"Denebola")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 0),
        "Régulus, au cœur du Lion",
        "Le point d'interrogation inversé marque la tête et la crinière ; le triangle arrière finit par Denebola.",
        "Les galaxies M65/M66 sous le ventre du Lion."),
    Constellation("Bouvier", "Printemps · sud", 0.80f, 0.52f,
        listOf(st(0f,.09f,0f,"Arcturus"), st(-.04f,.02f,3f), st(-.03f,-.05f,3f),
               st(.02f,-.08f,3f), st(.05f,-.03f,3f), st(.04f,.03f,3f)),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 0),
        "Arcturus, orange et très brillante",
        "Le cerf-volant du gardien de l'Ourse ; on le trouve en prolongeant la courbe du manche de la Grande Ourse.",
        "Arcturus à l'œil nu, étoiles doubles au télescope."),
    Constellation("Lyre", "Été · au zénith", 0.38f, 0.34f,
        listOf(st(0f,-.06f,0f,"Véga"), st(-.02f,-.01f,3f), st(.03f,-.01f,3f),
               st(-.02f,.05f,3f), st(.03f,.05f,3f)),
        listOf(0 to 1, 0 to 2, 1 to 3, 2 to 4, 3 to 4),
        "Véga, une des plus brillantes du ciel",
        "Une petite lyre à côté de Véga, l'étoile qui servait de référence de magnitude zéro.",
        "La nébuleuse annulaire M57 entre les deux étoiles du bas."),
    Constellation("Cygne", "Été · au zénith", 0.56f, 0.32f,
        listOf(st(0f,-.09f,1.5f,"Deneb"), st(0f,-.03f,3f), st(0f,.02f,2.5f,"Sadr"),
               st(0f,.09f,3f,"Albireo"), st(-.07f,.0f,3f), st(.07f,.0f,3f)),
        listOf(0 to 1, 1 to 2, 2 to 3, 4 to 2, 2 to 5),
        "Deneb à la queue, Albireo au bec",
        "La grande croix qui vole le long de la Voie lactée, ailes déployées.",
        "Albireo, double dorée et bleue ; amas et nébuleuses partout."),
    Constellation("Aigle", "Été · sud", 0.48f, 0.46f,
        listOf(st(0f,-.04f,1f,"Altaïr"), st(-.04f,-.06f,3f), st(.04f,-.02f,3f),
               st(-.02f,.03f,3f), st(-.05f,.09f,3f)),
        listOf(1 to 0, 0 to 2, 0 to 3, 3 to 4),
        "Altaïr, encadrée par deux petites étoiles",
        "L'aigle de Zeus ; avec Véga et Deneb, Altaïr forme le Triangle d'été.",
        "Le Triangle d'été à l'œil nu, amas aux jumelles."),
    Constellation("Scorpion", "Été · bas au sud", 0.30f, 0.82f,
        listOf(st(-.09f,-.05f,3f), st(-.06f,-.02f,3f), st(-.03f,.01f,1f,"Antarès"),
               st(.01f,.04f,3f), st(.05f,.05f,3f), st(.08f,.02f,3f), st(.09f,-.03f,3f,"Shaula")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6),
        "Antarès, le cœur rouge du Scorpion",
        "La queue recourbée se termine par le dard ; il faut un horizon sud dégagé et sombre.",
        "Amas M6 et M7 près du dard, aux jumelles."),
    Constellation("Sagittaire", "Été · bas au sud", 0.50f, 0.84f,
        listOf(st(-.06f,.03f,3f), st(-.03f,-.02f,3f), st(.0f,-.05f,3f),
               st(.04f,-.03f,3f), st(.06f,.02f,3f), st(.02f,.05f,3f)),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 0, 1 to 5),
        "La Théière, vers le centre de la Galaxie",
        "La petite théière pointe vers le centre de la Voie lactée : la région la plus riche du ciel d'été.",
        "Nébuleuses de la Lagune (M8) et Trifide (M20)."),
    Constellation("Persée", "Automne · nord-est", 0.88f, 0.30f,
        listOf(st(-.05f,.06f,3f), st(-.02f,.02f,2f,"Mirphak"), st(.01f,-.03f,2f,"Algol"),
               st(.05f,-.07f,3f), st(.03f,.05f,3f)),
        listOf(0 to 1, 1 to 2, 2 to 3, 1 to 4),
        "Algol, l'étoile qui cligne",
        "Le héros qui tient la tête de Méduse : Algol s'éclipse tous les 2,87 jours et baisse visiblement.",
        "Le double amas de Persée aux jumelles."),
    Constellation("Andromède", "Automne · sud", 0.72f, 0.68f,
        listOf(st(-.09f,.03f,2f,"Alphératz"), st(-.03f,.01f,2f,"Mirach"),
               st(.03f,-.01f,2f,"Almach"), st(-.01f,-.05f,3f)),
        listOf(0 to 1, 1 to 2, 1 to 3),
        "Mirach, qui guide vers la galaxie M31",
        "La princesse enchaînée ; au-dessus de Mirach se cache la grande galaxie d'Andromède.",
        "M31 à l'œil nu sous ciel noir, Almach double colorée."),
    Constellation("Pégase", "Automne · sud", 0.88f, 0.66f,
        listOf(st(-.06f,-.06f,2f,"Markab"), st(.05f,-.06f,2f,"Schéat"),
               st(.05f,.05f,2f,"Algenib"), st(-.06f,.05f,2f,"Alphératz")),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0),
        "Le grand carré de Pégase",
        "Le cheval ailé : son grand carré, presque vide, marque le ciel d'automne.",
        "L'amas globulaire M15 près de la tête du cheval.")
)

fun constellationByName(name: String): Constellation? =
    CONSTELLATIONS.firstOrNull { it.name == name }

data class Planet(
    val name: String, val color: Long, val orbit: Float, val radius: Float,
    val periodDays: Double, val phase0: Double,
    val diameter: String, val distance: String, val year: String,
    val moons: String, val desc: String
)

/** Angle moyen approché (degrés) — étiqueté approximatif dans l'interface. */
fun planetAngleDeg(epochMs: Long, periodDays: Double, phase0: Double): Double {
    if (periodDays <= 0.0) return phase0
    val days = epochMs / 86400000.0
    val a = (phase0 + 360.0 * days / periodDays) % 360.0
    return if (a < 0) a + 360.0 else a
}

val PLANETS: List<Planet> = listOf(
    Planet("Mercure", 0xFFB8A89A, 0.16f, 5f, 88.0, 40.0, "4 879 km", "58 M km du Soleil",
        "88 jours", "0", "La plus petite et la plus rapide ; elle ne s'éloigne jamais loin du Soleil dans le ciel."),
    Planet("Vénus", 0xFFE8C87A, 0.24f, 8f, 224.7, 140.0, "12 104 km", "108 M km",
        "225 jours", "0", "L'étoile du berger, si brillante qu'on la voit parfois de jour. Elle tourne à l'envers, très lentement."),
    Planet("Terre", 0xFF4A90D9, 0.32f, 8.5f, 365.25, 250.0, "12 742 km", "150 M km",
        "365,25 jours", "1 (la Lune)", "Notre maison : la seule planète connue avec de l'eau liquide en surface et de la vie."),
    Planet("Mars", 0xFFD96C47, 0.40f, 7f, 687.0, 320.0, "6 779 km", "228 M km",
        "687 jours", "2", "La planète rouge, avec le plus grand volcan du système solaire, Olympus Mons."),
    Planet("Jupiter", 0xFFD9B48A, 0.54f, 16f, 4333.0, 80.0, "139 820 km", "779 M km",
        "11,9 ans", "95 connues", "La géante : 1 300 Terres tiendraient dedans. Sa Grande Tache rouge est une tempête plus grande que la Terre."),
    Planet("Saturne", 0xFFE3CF9E, 0.68f, 14f, 10759.0, 200.0, "116 460 km", "1,43 Md km",
        "29,4 ans", "146 connues", "Ses anneaux de glace font 280 000 km de large pour parfois 10 mètres d'épaisseur seulement."),
    Planet("Uranus", 0xFF9AD9D9, 0.81f, 11f, 30687.0, 20.0, "50 724 km", "2,87 Md km",
        "84 ans", "28 connues", "Elle roule sur le côté : son axe est incliné à 98°, comme si elle avait été couchée par un choc ancien."),
    Planet("Neptune", 0xFF5A7AD9, 0.93f, 11f, 60190.0, 300.0, "49 244 km", "4,50 Md km",
        "165 ans", "16 connues", "La plus lointaine : des vents à 2 100 km/h, les plus rapides du système solaire.")
)

data class BodyPart(val name: String, val role: String, val detail: String, val fact: String)
data class BodySystem(val name: String, val glyph: String, val intro: String, val parts: List<BodyPart>)

val BODY_SYSTEMS: List<BodySystem> = listOf(
    BodySystem("L'œil", "👁", "Une caméra vivante : la lumière entre, se focalise, et devient signal électrique pour le cerveau.", listOf(
        BodyPart("Cornée", "Fenêtre transparente", "Première lentille : elle fait l'essentiel de la mise au point, sans aucun vaisseau sanguin.", "Elle se nourrit directement de l'oxygène de l'air."),
        BodyPart("Iris et pupille", "Diaphragme", "L'iris colore l'œil et règle l'ouverture de la pupille selon la lumière.", "La pupille passe de 2 à 8 mm entre plein soleil et nuit."),
        BodyPart("Cristallin", "Lentille réglable", "Il change de forme pour accommoder, de près comme de loin.", "Avec l'âge il durcit : c'est la presbytie."),
        BodyPart("Rétine", "Capteur", "120 millions de bâtonnets (nuit) et 6 millions de cônes (couleurs) transforment la lumière en signaux.", "L'image y est projetée à l'envers ; le cerveau la retourne."),
        BodyPart("Nerf optique", "Câble vers le cerveau", "Un million de fibres envoient l'image au cortex visuel.", "Son point de départ crée le point aveugle, comblé par le cerveau."))),
    BodySystem("L'oreille", "👂", "Elle capte le son, l'amplifie, le traduit en signaux — et gère aussi l'équilibre.", listOf(
        BodyPart("Pavillon", "Antenne", "Sa forme guide les sons vers le conduit et aide à localiser leur direction.", "Sa forme est unique, comme une empreinte."),
        BodyPart("Tympan", "Membrane vibrante", "Fine comme un film, il vibre au rythme des sons reçus.", "Il vibre pour des déplacements plus petits qu'un atome d'hydrogène."),
        BodyPart("Marteau, enclume, étrier", "Amplificateur mécanique", "Les trois plus petits os du corps multiplient la pression sonore par environ 20.", "L'étrier, 3 mm, est le plus petit os du corps."),
        BodyPart("Cochlée", "Traducteur en signaux", "Un escargot rempli de liquide ; 15 000 cellules ciliées trient les fréquences, des graves aux aigus.", "Les cellules ciliées détruites par le bruit ne repoussent pas."),
        BodyPart("Canaux semi-circulaires", "Gyroscope", "Trois boucles de liquide détectent les rotations de la tête : c'est le sens de l'équilibre.", "Le mal des transports vient d'un désaccord entre yeux et oreille interne."))),
    BodySystem("Le cerveau", "🧠", "86 milliards de neurones qui perçoivent, décident, mémorisent et rêvent.", listOf(
        BodyPart("Cortex", "Surface plissée", "La couche externe, repliée pour tenir dans le crâne : langage, vision, réflexion.", "Déplié, il ferait la taille d'une serviette de table."),
        BodyPart("Cervelet", "Coordination", "Il ajuste les mouvements fins et l'équilibre en temps réel.", "Il contient plus de la moitié des neurones du cerveau."),
        BodyPart("Hippocampe", "Mémoire", "Il transforme les souvenirs récents en souvenirs durables pendant le sommeil.", "Sans lui, impossible de créer de nouveaux souvenirs."),
        BodyPart("Tronc cérébral", "Pilote automatique", "Respiration, rythme cardiaque, vigilance : il ne s'arrête jamais.", "Il fonctionne même pendant le sommeil profond."))),
    BodySystem("Le cœur", "❤", "Une pompe double qui bat environ 100 000 fois par jour, toute la vie.", listOf(
        BodyPart("Oreillettes", "Réception", "Elles reçoivent le sang et le poussent vers les ventricules.", "Le cœur droit et le cœur gauche travaillent en parallèle."),
        BodyPart("Ventricules", "Éjection", "Le ventricule gauche, très musclé, envoie le sang dans tout le corps.", "Il propulse environ 70 ml à chaque battement."),
        BodyPart("Valves", "Clapets anti-retour", "Elles s'ouvrent et se ferment pour que le sang avance toujours dans le même sens.", "Leur claquement produit le « boum-boum » du stéthoscope."),
        BodyPart("Aorte", "Autoroute principale", "La plus grosse artère du corps, du diamètre d'un tuyau d'arrosage.", "Mises bout à bout, les artères et veines feraient 2,5 fois le tour de la Terre."))),
    BodySystem("Les poumons", "🫁", "Ils échangent l'oxygène et le gaz carbonique à chaque respiration, sans y penser.", listOf(
        BodyPart("Trachée et bronches", "Arbre respiratoire", "L'air descend par la trachée puis se ramifie en bronches de plus en plus fines.", "Les bronches se divisent environ 23 fois."),
        BodyPart("Alvéoles", "Surface d'échange", "300 millions de minuscules sacs où l'oxygène passe dans le sang.", "Dépliées, elles couvriraient un terrain de tennis."),
        BodyPart("Diaphragme", "Moteur de la respiration", "Ce muscle sous les poumons se contracte pour inspirer, se relâche pour expirer.", "Le hoquet est une contraction surprise du diaphragme."))),
    BodySystem("Squelette et muscles", "🦴", "206 os et plus de 600 muscles : la charpente et les moteurs du corps.", listOf(
        BodyPart("Os", "Charpente vivante", "Ils soutiennent, protègent les organes et fabriquent les cellules du sang dans la moelle.", "On naît avec environ 300 os, certains fusionnent en grandissant."),
        BodyPart("Articulations", "Charnières", "Genou, épaule, coude : le cartilage et le liquide synovial font glisser les os sans frottement.", "L'émail des dents est la substance la plus dure du corps, mais ce n'est pas un os."),
        BodyPart("Muscles", "Moteurs", "Ils ne savent que se contracter ; ils travaillent donc par paires opposées (biceps/triceps).", "Le muscle le plus fort pour sa taille est celui de la mâchoire."))),
    BodySystem("La peau et les sens", "✋", "Le plus grand organe du corps : protection, toucher, température.", listOf(
        BodyPart("Épiderme", "Bouclier", "Il se renouvelle entièrement en environ un mois et bloque microbes et rayons UV.", "On perd environ 500 millions de cellules de peau par jour."),
        BodyPart("Récepteurs du toucher", "Capteurs", "Pression, vibration, chaud, froid, douleur : chaque sensation a ses capteurs.", "Les doigts et les lèvres sont les zones les plus sensibles."),
        BodyPart("Goût et odorat", "Chimistes", "La langue distingue 5 goûts ; le nez reconnaît des milliers d'odeurs, liées à la mémoire.", "Le goût vient en grande partie de l'odorat : nez bouché, tout semble fade.")))
)

data class MachinePart(val name: String, val role: String, val detail: String)
data class Machine(val name: String, val glyph: String, val intro: String, val parts: List<MachinePart>)

val MACHINES: List<Machine> = listOf(
    Machine("Moteur à explosion", "⚙", "Quatre temps qui se répètent des milliers de fois par minute : admission, compression, explosion, échappement.", listOf(
        MachinePart("Piston", "Va-et-vient", "Il monte et descend dans le cylindre ; c'est lui qui reçoit la poussée de l'explosion."),
        MachinePart("Bielle et vilebrequin", "Conversion en rotation", "La bielle transforme le va-et-vient du piston en rotation du vilebrequin, qui entraîne les roues."),
        MachinePart("Soupapes", "Portes du cylindre", "L'une laisse entrer le mélange air-essence, l'autre laisse sortir les gaz brûlés, au bon moment."),
        MachinePart("Bougie", "Étincelle", "Elle enflamme le mélange comprimé : c'est le temps moteur, le seul qui pousse vraiment."),
        MachinePart("Cylindre", "Chambre de combustion", "Le tube où tout se joue ; plusieurs cylindres se relaient pour un moteur souple."))),
    Machine("Avion", "✈", "Une aile qui crée de la portance, un moteur qui pousse, des gouvernes qui dirigent.", listOf(
        MachinePart("Aile", "Portance", "Sa forme fait aller l'air plus vite dessus que dessous : l'avion est aspiré vers le haut."),
        MachinePart("Fuselage", "Corps", "Il porte passagers, fret et carburant ; pressurisé pour respirer en altitude."),
        MachinePart("Moteur / hélice", "Poussée", "Il pousse l'air vers l'arrière ; en réaction, l'avion avance, ce qui fait travailler l'aile."),
        MachinePart("Empennage", "Stabilité et direction", "La queue stabilise l'avion ; sa gouverne de direction le fait tourner à plat."),
        MachinePart("Ailerons", "Roulis", "Aux bouts des ailes, ils se lèvent d'un côté et baissent de l'autre pour incliner l'avion."),
        MachinePart("Train d'atterrissage", "Roues", "Il se replie en vol pour ne pas freiner l'avion dans l'air."))),
    Machine("Engrenages et leviers", "🔩", "Les machines simples : échanger de la vitesse contre de la force, ou l'inverse.", listOf(
        MachinePart("Engrenage", "Transmettre et transformer", "Petite roue dentée sur grande roue : on gagne en force, on perd en vitesse — les vitesses du vélo."),
        MachinePart("Levier", "Multiplier la force", "Un point d'appui bien placé et un enfant soulève une voiture : c'est le cric, la brouette, les ciseaux."),
        MachinePart("Poulie", "Changer la direction", "Une corde sur une poulie permet de tirer vers le bas pour soulever vers le haut."),
        MachinePart("Vis", "Force énorme, lentement", "Un plan incliné enroulé : l'étau et le tire-bouchon transforment la rotation en poussée.")))
)

data class QuizQ(val question: String, val choices: List<String>, val answer: Int, val why: String)

val QUIZ: List<QuizQ> = listOf(
    QuizQ("Quelle étoile marque presque le nord ?", listOf("Sirius", "L'étoile Polaire", "Véga"), 1,
        "Elle est dans l'axe de rotation de la Terre : tout le ciel semble tourner autour d'elle."),
    QuizQ("Combien de temps la lumière du Soleil met-elle pour nous arriver ?", listOf("8 secondes", "8 minutes", "8 heures"), 1,
        "Environ 8 minutes 20 secondes pour parcourir 150 millions de kilomètres."),
    QuizQ("Quelle planète a les anneaux les plus spectaculaires ?", listOf("Jupiter", "Mars", "Saturne"), 2,
        "Ses anneaux de glace font 280 000 km de large."),
    QuizQ("Où se trouvent les cellules qui détectent les couleurs ?", listOf("Dans la rétine", "Dans le cristallin", "Dans l'iris"), 0,
        "Les cônes de la rétine distinguent les couleurs ; les bâtonnets voient la nuit."),
    QuizQ("Quel est le plus petit os du corps ?", listOf("Le marteau", "L'étrier", "Une phalange"), 1,
        "L'étrier, dans l'oreille, mesure environ 3 mm."),
    QuizQ("Que fait l'aile d'un avion ?", listOf("Elle pousse l'air vers le bas seulement", "Elle crée une portance qui soulève l'avion", "Elle sert de réservoir uniquement"), 1,
        "L'air va plus vite au-dessus de l'aile : la pression y baisse et l'avion est soulevé."),
    QuizQ("Dans un moteur 4 temps, quel temps pousse le piston ?", listOf("L'admission", "La compression", "L'explosion"), 2,
        "Seule l'explosion fournit l'énergie ; les trois autres temps sont entraînés par l'élan."),
    QuizQ("Quelle galaxie voit-on à l'œil nu sous un ciel noir ?", listOf("Andromède (M31)", "Le Sombrero", "La galaxie du Triangle seulement au télescope"), 0,
        "À 2,5 millions d'années-lumière, c'est l'objet le plus lointain visible sans instrument."),
    QuizQ("Combien de lunes la Terre possède-t-elle ?", listOf("Aucune", "Une", "Deux"), 1,
        "Une seule : la Lune, qui s'éloigne de nous de 3,8 cm par an."),
    QuizQ("Quel organe fabrique les cellules du sang ?", listOf("Le foie", "La moelle des os", "La rate"), 1,
        "La moelle osseuse produit globules rouges, blancs et plaquettes."),
    QuizQ("Pourquoi la Lune change-t-elle de forme dans le ciel ?", listOf("L'ombre de la Terre", "On voit sa face éclairée sous des angles différents", "Elle tourne sur elle-même en une semaine"), 1,
        "Le Soleil éclaire toujours la moitié de la Lune ; notre angle de vue change au fil du mois."),
    QuizQ("Quelle est la planète la plus chaude ?", listOf("Mercure", "Vénus", "Mars"), 1,
        "Vénus, à cause de son effet de serre extrême : environ 465 °C en surface."),
    QuizQ("À quoi sert le diaphragme ?", listOf("À digérer", "À respirer", "À entendre"), 1,
        "C'est le muscle principal de la respiration, sous les poumons."),
    QuizQ("Le Triangle d'été relie quelles étoiles ?", listOf("Véga, Deneb, Altaïr", "Sirius, Bételgeuse, Procyon", "Arcturus, Spica, Denebola"), 0,
        "Véga (Lyre), Deneb (Cygne) et Altaïr (Aigle) dominent les nuits d'été."),
    QuizQ("Que se passe-t-il quand on passe à une petite vitesse de vélo en montée ?", listOf("On gagne en force, on perd en vitesse", "On gagne en force et en vitesse", "Rien, c'est décoratif"), 0,
        "Les engrenages échangent toujours force contre vitesse."),
    QuizQ("Combien de battements le cœur fait-il par jour, environ ?", listOf("10 000", "100 000", "1 million"), 1,
        "Environ 100 000 battements, soit 7 500 litres de sang pompés chaque jour.")
)

fun quizScore(answers: List<Int?>): Int =
    answers.withIndex().count { (i, a) -> a != null && i < QUIZ.size && a == QUIZ[i].answer }

// ---------- Interface Explorer ----------

@Composable
fun ExplorerScreen(text: Color, muted: Color, accent: Color, panel: Color,
                   safeMode: Boolean, onAddFiche: (String, String, String, String) -> Unit) {
    var section by remember { mutableStateOf("Carte du ciel") }
    val sections = listOf("Carte du ciel", "Système solaire", "Corps & sens", "Machines", "Quiz")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("🔭 Explorer", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = text)
        Text("Observer et comprendre : ciel, corps, machines. Schémas interactifs dessinés dans l'application (pas de vrai modèle 3D, aucun contenu copié), tout fonctionne hors ligne.",
            color = muted, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sections.forEach { s ->
                FilterChip(section == s, { section = s }, label = { Text(s) })
            }
        }
        when (section) {
            "Carte du ciel" -> SkyMap(text, muted, accent, panel, onAddFiche)
            "Système solaire" -> SolarSystem(text, muted, accent, panel, safeMode, onAddFiche)
            "Corps & sens" -> BodyExplorer(text, muted, accent, panel, onAddFiche)
            "Machines" -> MachineExplorer(text, muted, accent, panel, safeMode, onAddFiche)
            else -> QuizExplorer(text, muted, accent, panel)
        }
        Spacer(Modifier.height(70.dp))
    }
}

@Composable
private fun InfoCard(panel: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
    }
}

@Composable
private fun SkyMap(text: Color, muted: Color, accent: Color, panel: Color,
                   onAddFiche: (String, String, String, String) -> Unit) {
    var selected by remember { mutableStateOf(CONSTELLATIONS[3]) } // Orion
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Text("Carte du ciel schématique : pince pour zoomer, glisse pour déplacer, touche une constellation. Positions d'apprentissage, pas la position réelle ce soir (pas de planétarium temps réel).",
        color = muted, fontSize = 12.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { scale = (scale * 1.35f).coerceAtMost(6f) }) { Text("Zoom +") }
        OutlinedButton(onClick = { scale = (scale / 1.35f).coerceAtLeast(0.7f) }) { Text("Zoom −") }
        OutlinedButton(onClick = { scale = 1f; offset = Offset.Zero }) { Text("Recentrer") }
    }
    Canvas(Modifier.fillMaxWidth().height(400.dp).clip(RoundedCornerShape(16.dp))
        .background(Color(0xFF070D1D))
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                scale = (scale * zoom).coerceIn(0.7f, 6f)
                offset += pan
            }
        }
        .pointerInput(scale, offset) {
            detectTapGestures { tap ->
                val base = minOf(size.width, size.height).toFloat()
                val wx = ((tap.x - size.width / 2f - offset.x) / (base * scale)) + 0.5f
                val wy = ((tap.y - size.height / 2f - offset.y) / (base * scale)) + 0.5f
                val nearest = CONSTELLATIONS.minByOrNull {
                    val dx = it.cx - wx; val dy = it.cy - wy; dx * dx + dy * dy
                }
                if (nearest != null) {
                    val dx = nearest.cx - wx; val dy = nearest.cy - wy
                    if (sqrt(dx * dx + dy * dy) < 0.22f) selected = nearest
                }
            }
        }) {
        val base = minOf(size.width, size.height)
        fun proj(wx: Float, wy: Float) = Offset(
            size.width / 2f + offset.x + (wx - 0.5f) * base * scale,
            size.height / 2f + offset.y + (wy - 0.5f) * base * scale)
        // étoiles de fond déterministes (bornées)
        for (i in 0 until 220) {
            val rx = ((i * 7919) % 1000) / 1000f
            val ry = ((i * 104729) % 1000) / 1000f
            val p = proj(rx, ry)
            if (p.x in -10f..size.width + 10f && p.y in -10f..size.height + 10f)
                drawCircle(Color.White.copy(alpha = 0.25f + (i % 5) * 0.12f),
                    radius = 1f + (i % 3) * 0.7f, center = p)
        }
        // Voie lactée schématique
        for (i in 0 until 60) {
            val t = i / 59f
            val p = proj(0.15f + t * 0.75f, 0.85f - t * 0.65f + sin(t * 9f) * 0.02f)
            drawCircle(Color(0xFFBFD7FF).copy(alpha = 0.05f), radius = base * 0.055f * scale, center = p)
        }
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER
        }
        CONSTELLATIONS.forEach { c ->
            val isSel = c.name == selected.name
            val lineColor = if (isSel) accent else Color(0xFF7FA8D9).copy(alpha = 0.55f)
            c.lines.forEach { (a, b) ->
                drawLine(lineColor,
                    proj(c.cx + c.stars[a].x, c.cy + c.stars[a].y),
                    proj(c.cx + c.stars[b].x, c.cy + c.stars[b].y),
                    strokeWidth = if (isSel) 2.4f else 1.2f)
            }
            c.stars.forEach { s ->
                val p = proj(c.cx + s.x, c.cy + s.y)
                val r = (4.5f - s.mag).coerceAtLeast(1.4f) * (0.8f + scale * 0.25f)
                drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 2.1f, center = p)
                drawCircle(if (isSel) Color(0xFFFFE9A8) else Color.White, radius = r, center = p)
                if (isSel && s.name.isNotEmpty() && scale > 1.15f) {
                    paint.color = android.graphics.Color.rgb(255, 233, 168)
                    paint.textSize = 26f
                    drawContext.canvas.nativeCanvas.drawText(s.name, p.x, p.y - r - 6f, paint)
                }
            }
            val labelP = proj(c.cx, c.cy + 0.115f)
            paint.color = if (isSel) android.graphics.Color.rgb(255, 233, 168)
                          else android.graphics.Color.argb(200, 190, 210, 240)
            paint.textSize = (if (isSel) 34f else 27f)
            paint.isFakeBoldText = isSel
            drawContext.canvas.nativeCanvas.drawText(c.name, labelP.x, labelP.y, paint)
            paint.isFakeBoldText = false
        }
        paint.color = android.graphics.Color.argb(160, 190, 210, 240); paint.textSize = 24f
        paint.textAlign = android.graphics.Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText("N ↑ (schéma)", 18f, 36f, paint)
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CONSTELLATIONS.forEach { c ->
            FilterChip(selected.name == c.name, { selected = c }, label = { Text(c.name, fontSize = 11.sp) })
        }
    }
    InfoCard(panel) {
        Text("✨ ${selected.name} — ${selected.season}", color = text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text("Étoile repère : ${selected.mainStar}", color = accent, fontSize = 12.sp)
        Text(selected.story, color = text, fontSize = 13.sp)
        Text("À voir : ${selected.toSee}", color = muted, fontSize = 12.sp)
        Text("${selected.stars.size} étoiles principales dessinées · zoome pour voir leurs noms.",
            color = muted, fontSize = 11.sp)
        OutlinedButton(onClick = {
            onAddFiche(selected.name, "Constellations", selected.season,
                selected.story + " À voir : " + selected.toSee)
        }) { Text("Ajouter à mes fiches d'observation") }
    }
}

@Composable
private fun SolarSystem(text: Color, muted: Color, accent: Color, panel: Color, safeMode: Boolean,
                        onAddFiche: (String, String, String, String) -> Unit) {
    var selected by remember { mutableStateOf(PLANETS[2]) } // Terre
    var playing by remember { mutableStateOf(!safeMode) }
    var speed by remember { mutableFloatStateOf(30f) } // jours simulés par seconde
    var simDays by remember { mutableDoubleStateOf(0.0) }
    val startMs = remember { System.currentTimeMillis() }
    LaunchedEffect(playing, speed) {
        var last = System.nanoTime()
        while (playing) {
            delay(50)
            val now = System.nanoTime()
            simDays += (now - last) / 1e9 * speed
            last = now
        }
    }
    Text("Modèle interactif du système solaire (distances et tailles non à l'échelle, positions moyennes approximatives calculées sur l'appareil). Touche une planète ou son nom.",
        color = muted, fontSize = 12.sp)
    Canvas(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(16.dp))
        .background(Color(0xFF070D1D))
        .pointerInput(simDays, selected) {
            detectTapGestures { tap ->
                val cx = size.width / 2f; val cy = size.height / 2f
                val maxR = minOf(size.width, size.height) / 2f - 14f
                val epoch = startMs + (simDays * 86400000.0).toLong()
                val nearest = PLANETS.minByOrNull { p ->
                    val a = planetAngleDeg(epoch, p.periodDays, p.phase0) * PI / 180.0
                    val px = cx + (cos(a) * p.orbit * maxR).toFloat()
                    val py = cy + (sin(a) * p.orbit * maxR).toFloat()
                    val dx = px - tap.x; val dy = py - tap.y; dx * dx + dy * dy
                }
                if (nearest != null) selected = nearest
            }
        }) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val maxR = minOf(size.width, size.height) / 2f - 14f
        for (i in 0 until 140) {
            val rx = ((i * 6271) % 1000) / 1000f * size.width
            val ry = ((i * 8191) % 1000) / 1000f * size.height
            drawCircle(Color.White.copy(alpha = 0.3f), radius = 1.2f, center = Offset(rx, ry))
        }
        // Soleil
        drawCircle(Color(0xFFFFD54F).copy(alpha = 0.30f), radius = 30f, center = Offset(cx, cy))
        drawCircle(Color(0xFFFFC107), radius = 19f, center = Offset(cx, cy))
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = 25f
        }
        paint.color = android.graphics.Color.rgb(255, 213, 79)
        drawContext.canvas.nativeCanvas.drawText("Soleil", cx, cy + 48f, paint)
        val epoch = startMs + (simDays * 86400000.0).toLong()
        PLANETS.forEach { p ->
            val isSel = p.name == selected.name
            drawCircle(if (isSel) accent.copy(alpha = 0.8f) else Color(0xFF5A7BA6).copy(alpha = 0.45f),
                radius = p.orbit * maxR, center = Offset(cx, cy), style = Stroke(width = if (isSel) 2.4f else 1.1f))
            val a = planetAngleDeg(epoch, p.periodDays, p.phase0) * PI / 180.0
            val pos = Offset(cx + (cos(a) * p.orbit * maxR).toFloat(),
                             cy + (sin(a) * p.orbit * maxR).toFloat())
            if (p.name == "Saturne") {
                drawOval(Color(0xFFE3CF9E).copy(alpha = 0.85f),
                    topLeft = Offset(pos.x - p.radius * 1.9f, pos.y - p.radius * 0.55f),
                    size = Size(p.radius * 3.8f, p.radius * 1.1f), style = Stroke(width = 3.5f))
            }
            drawCircle(Color(p.color), radius = p.radius, center = pos)
            if (isSel) drawCircle(Color.White, radius = p.radius + 5f, center = pos, style = Stroke(width = 2f))
            paint.color = if (isSel) android.graphics.Color.WHITE
                          else android.graphics.Color.argb(190, 200, 215, 240)
            paint.isFakeBoldText = isSel
            drawContext.canvas.nativeCanvas.drawText(p.name, pos.x, pos.y - p.radius - 8f, paint)
            paint.isFakeBoldText = false
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onClick = { playing = !playing },
            colors = ButtonDefaults.buttonColors(containerColor = accent)) {
            Text(if (playing) "⏸ Pause" else "▶ Animer")
        }
        OutlinedButton(onClick = { simDays = 0.0 }) { Text("Aujourd'hui (≈)") }
        Text("+${simDays.toInt()} jours simulés", color = muted, fontSize = 12.sp)
    }
    Text("Vitesse : ${speed.toInt()} jours/seconde", color = muted, fontSize = 12.sp)
    Slider(value = speed, onValueChange = { speed = it }, valueRange = 1f..365f)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PLANETS.forEach { p ->
            FilterChip(selected.name == p.name, { selected = p }, label = { Text(p.name, fontSize = 11.sp) })
        }
    }
    InfoCard(panel) {
        Text("🪐 ${selected.name}", color = text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text("Diamètre : ${selected.diameter} · Distance au Soleil : ${selected.distance}",
            color = accent, fontSize = 12.sp)
        Text("Année : ${selected.year} · Lunes : ${selected.moons}", color = muted, fontSize = 12.sp)
        Text(selected.desc, color = text, fontSize = 13.sp)
        OutlinedButton(onClick = {
            onAddFiche(selected.name, "Lune & planètes", "Système solaire",
                selected.desc + " Diamètre ${selected.diameter}, année ${selected.year}.")
        }) { Text("Ajouter à mes fiches d'observation") }
    }
}

@Composable
private fun BodyExplorer(text: Color, muted: Color, accent: Color, panel: Color,
                         onAddFiche: (String, String, String, String) -> Unit) {
    var system by remember { mutableStateOf(BODY_SYSTEMS[0]) }
    var partIdx by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    Text("Schémas du corps humain dessinés dans l'application (pas un modèle 3D médical) : choisis un système, touche ses parties, zoome et tourne le schéma.",
        color = muted, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BODY_SYSTEMS.forEach { s ->
            FilterChip(system.name == s.name, { system = s; partIdx = 0 },
                label = { Text("${s.glyph} ${s.name}", fontSize = 11.sp) })
        }
    }
    Canvas(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(16.dp))
        .background(panel)
        .pointerInput(system) {
            detectTapGestures { tap ->
                // sélection approximative par zones horizontales = parties du schéma
                val n = system.parts.size
                partIdx = ((tap.x / size.width) * n).toInt().coerceIn(0, n - 1)
            }
        }) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val u = minOf(size.width, size.height) / 2f
        scale(zoom, zoom, pivot = Offset(cx, cy)) {
            rotate(rotation, pivot = Offset(cx, cy)) {
                drawBodyDiagram(system.name, cx, cy, u, accent, muted, partIdx)
            }
        }
    }
    Text("Zoom du schéma", color = muted, fontSize = 12.sp)
    Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.6f..2.2f)
    Text("Rotation du schéma : ${rotation.toInt()}°", color = muted, fontSize = 12.sp)
    Slider(value = rotation, onValueChange = { rotation = it }, valueRange = -60f..60f)
    InfoCard(panel) {
        Text("${system.glyph} ${system.name}", color = text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(system.intro, color = muted, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            system.parts.forEachIndexed { i, p ->
                FilterChip(partIdx == i, { partIdx = i }, label = { Text(p.name, fontSize = 11.sp) })
            }
        }
        val part = system.parts[partIdx.coerceIn(0, system.parts.lastIndex)]
        Text("${part.name} — ${part.role}", color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(part.detail, color = text, fontSize = 13.sp)
        Text("💡 ${part.fact}", color = muted, fontSize = 12.sp)
        OutlinedButton(onClick = {
            onAddFiche("${system.name} : ${part.name}", "Corps humain", part.role,
                part.detail + " " + part.fact)
        }) { Text("Ajouter à mes fiches") }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBodyDiagram(
    name: String, cx: Float, cy: Float, u: Float, accent: Color, muted: Color, sel: Int) {
    fun hl(i: Int) = if (i == sel) accent else muted.copy(alpha = 0.65f)
    when (name) {
        "L'œil" -> {
            drawCircle(Color.White, u * 0.78f, Offset(cx, cy))
            drawCircle(hl(3), u * 0.78f, Offset(cx, cy), style = Stroke(u * 0.07f)) // rétine
            drawCircle(hl(0), u * 0.34f, Offset(cx - u * 0.62f, cy), style = Stroke(u * 0.05f)) // cornée
            drawCircle(Color(0xFF7A4A21), u * 0.30f, Offset(cx - u * 0.55f, cy)) // iris
            drawCircle(hl(1), u * 0.30f, Offset(cx - u * 0.55f, cy), style = Stroke(u * 0.045f))
            drawCircle(Color.Black, u * 0.14f, Offset(cx - u * 0.55f, cy)) // pupille
            drawOval(hl(2), Offset(cx - u * 0.42f, cy - u * 0.30f), Size(u * 0.20f, u * 0.60f)) // cristallin
            drawLine(hl(4), Offset(cx + u * 0.72f, cy), Offset(cx + u * 1.05f, cy), u * 0.12f) // nerf
            drawLine(Color(0xFFFFD54F).copy(alpha = 0.8f), Offset(cx - u * 1.15f, cy - u * 0.25f),
                Offset(cx - u * 0.68f, cy - u * 0.05f), 3f)
            drawLine(Color(0xFFFFD54F).copy(alpha = 0.8f), Offset(cx - u * 1.15f, cy + u * 0.25f),
                Offset(cx - u * 0.68f, cy + u * 0.05f), 3f)
        }
        "L'oreille" -> {
            // pavillon
            drawArc(hl(0), -80f, 300f, false, Offset(cx - u * 0.95f, cy - u * 0.62f),
                Size(u * 0.85f, u * 1.24f), style = Stroke(u * 0.09f))
            drawArc(hl(0), -60f, 260f, false, Offset(cx - u * 0.78f, cy - u * 0.40f),
                Size(u * 0.55f, u * 0.80f), style = Stroke(u * 0.06f))
            // conduit + tympan
            drawLine(muted, Offset(cx - u * 0.45f, cy), Offset(cx - u * 0.05f, cy), u * 0.16f)
            drawLine(hl(1), Offset(cx - u * 0.02f, cy - u * 0.22f), Offset(cx - u * 0.02f, cy + u * 0.22f), u * 0.05f)
            // osselets
            drawCircle(hl(2), u * 0.09f, Offset(cx + u * 0.12f, cy - u * 0.10f))
            drawCircle(hl(2), u * 0.08f, Offset(cx + u * 0.26f, cy - u * 0.02f))
            drawCircle(hl(2), u * 0.06f, Offset(cx + u * 0.38f, cy + u * 0.06f))
            // cochlée en spirale
            var prev: Offset? = null
            for (i in 0..60) {
                val t = i / 60f; val a = t * 4.2f * PI.toFloat()
                val r = u * (0.34f - t * 0.26f)
                val p = Offset(cx + u * 0.62f + cos(a) * r, cy + u * 0.18f + sin(a) * r)
                prev?.let { drawLine(hl(3), it, p, u * 0.055f) }
                prev = p
            }
            // canaux semi-circulaires
            for (k in 0..2) {
                drawArc(hl(4), -90f, 240f, false,
                    Offset(cx + u * (0.28f + k * 0.10f), cy - u * (0.72f - k * 0.08f)),
                    Size(u * (0.55f - k * 0.14f), u * (0.55f - k * 0.14f)), style = Stroke(u * 0.045f))
            }
        }
        "Le cerveau" -> {
            drawOval(hl(0), Offset(cx - u * 0.85f, cy - u * 0.62f), Size(u * 1.7f, u * 1.05f),
                style = Stroke(u * 0.10f))
            for (i in 0..5) {
                val x = cx - u * 0.65f + i * u * 0.26f
                drawArc(hl(0), 0f, 300f, false, Offset(x, cy - u * 0.48f + (i % 2) * u * 0.18f),
                    Size(u * 0.34f, u * 0.34f), style = Stroke(u * 0.045f))
            }
            drawOval(hl(1), Offset(cx + u * 0.25f, cy + u * 0.28f), Size(u * 0.62f, u * 0.34f)) // cervelet
            drawCircle(hl(2), u * 0.13f, Offset(cx - u * 0.05f, cy + u * 0.12f)) // hippocampe
            drawLine(hl(3), Offset(cx + u * 0.05f, cy + u * 0.35f), Offset(cx + u * 0.05f, cy + u * 0.95f), u * 0.14f)
        }
        "Le cœur" -> {
            val path = Path().apply {
                moveTo(cx, cy + u * 0.75f)
                cubicTo(cx - u * 1.05f, cy + u * 0.05f, cx - u * 0.72f, cy - u * 0.78f, cx - u * 0.30f, cy - u * 0.62f)
                cubicTo(cx - u * 0.08f, cy - u * 0.52f, cx + u * 0.08f, cy - u * 0.52f, cx + u * 0.30f, cy - u * 0.62f)
                cubicTo(cx + u * 0.72f, cy - u * 0.78f, cx + u * 1.05f, cy + u * 0.05f, cx, cy + u * 0.75f)
                close()
            }
            drawPath(path, Color(0xFFD6455A))
            drawLine(hl(1), Offset(cx, cy - u * 0.45f), Offset(cx, cy + u * 0.70f), u * 0.05f)
            drawCircle(hl(0), u * 0.16f, Offset(cx - u * 0.34f, cy - u * 0.38f))
            drawCircle(hl(0), u * 0.16f, Offset(cx + u * 0.34f, cy - u * 0.38f))
            drawCircle(hl(2), u * 0.09f, Offset(cx - u * 0.20f, cy - u * 0.05f))
            drawCircle(hl(2), u * 0.09f, Offset(cx + u * 0.20f, cy - u * 0.05f))
            drawArc(hl(3), 180f, 180f, false, Offset(cx - u * 0.05f, cy - u * 1.0f),
                Size(u * 0.55f, u * 0.55f), style = Stroke(u * 0.13f))
        }
        "Les poumons" -> {
            drawLine(hl(0), Offset(cx, cy - u * 0.95f), Offset(cx, cy - u * 0.25f), u * 0.14f)
            drawLine(hl(0), Offset(cx, cy - u * 0.25f), Offset(cx - u * 0.42f, cy + u * 0.05f), u * 0.09f)
            drawLine(hl(0), Offset(cx, cy - u * 0.25f), Offset(cx + u * 0.42f, cy + u * 0.05f), u * 0.09f)
            drawOval(Color(0xFFF2A7B8), Offset(cx - u * 0.95f, cy - u * 0.35f), Size(u * 0.78f, u * 1.05f))
            drawOval(Color(0xFFF2A7B8), Offset(cx + u * 0.17f, cy - u * 0.35f), Size(u * 0.78f, u * 1.05f))
            for (i in 0 until 26) {
                val lx = cx - u * 0.85f + ((i * 37) % 60) / 100f * u
                val ly = cy - u * 0.2f + ((i * 53) % 75) / 100f * u
                drawCircle(hl(1), u * 0.045f, Offset(lx, ly))
                drawCircle(hl(1), u * 0.045f, Offset(cx + (cx - lx), ly))
            }
            drawArc(hl(2), 15f, 150f, false, Offset(cx - u * 0.95f, cy + u * 0.45f),
                Size(u * 1.9f, u * 0.75f), style = Stroke(u * 0.09f))
        }
        "Squelette et muscles" -> {
            drawCircle(hl(0), u * 0.26f, Offset(cx, cy - u * 0.72f), style = Stroke(u * 0.07f)) // crâne
            drawLine(hl(0), Offset(cx, cy - u * 0.45f), Offset(cx, cy + u * 0.25f), u * 0.09f) // colonne
            for (i in 0..3) {
                drawArc(hl(0), 20f, 140f, false,
                    Offset(cx - u * (0.42f - i * 0.04f), cy - u * (0.42f - i * 0.16f)),
                    Size(u * (0.84f - i * 0.08f), u * 0.5f), style = Stroke(u * 0.045f))
            }
            drawLine(hl(2), Offset(cx - u * 0.12f, cy - u * 0.35f), Offset(cx - u * 0.72f, cy + u * 0.15f), u * 0.13f)
            drawLine(hl(2), Offset(cx + u * 0.12f, cy - u * 0.35f), Offset(cx + u * 0.72f, cy + u * 0.15f), u * 0.13f)
            drawLine(hl(0), Offset(cx - u * 0.15f, cy + u * 0.25f), Offset(cx - u * 0.35f, cy + u * 0.95f), u * 0.10f)
            drawLine(hl(0), Offset(cx + u * 0.15f, cy + u * 0.25f), Offset(cx + u * 0.35f, cy + u * 0.95f), u * 0.10f)
            drawCircle(hl(1), u * 0.10f, Offset(cx - u * 0.72f, cy + u * 0.15f))
            drawCircle(hl(1), u * 0.10f, Offset(cx + u * 0.72f, cy + u * 0.15f))
            drawCircle(hl(1), u * 0.10f, Offset(cx - u * 0.26f, cy + u * 0.62f))
            drawCircle(hl(1), u * 0.10f, Offset(cx + u * 0.26f, cy + u * 0.62f))
        }
        else -> { // peau et sens : main schématique + couches
            drawOval(Color(0xFFF2C49B), Offset(cx - u * 0.45f, cy - u * 0.1f), Size(u * 0.9f, u * 1.0f))
            for (i in 0..3) {
                val x = cx - u * 0.36f + i * u * 0.24f
                drawLine(Color(0xFFF2C49B), Offset(x, cy - u * 0.05f),
                    Offset(x, cy - u * (0.62f + (if (i == 1 || i == 2) 0.18f else 0f))), u * 0.17f)
            }
            drawLine(Color(0xFFF2C49B), Offset(cx + u * 0.42f, cy + u * 0.25f),
                Offset(cx + u * 0.78f, cy - u * 0.05f), u * 0.17f)
            drawArc(hl(0), 0f, 360f, false, Offset(cx - u * 0.95f, cy - u * 0.95f),
                Size(u * 1.9f, u * 1.9f), style = Stroke(u * 0.04f))
            for (i in 0 until 14) {
                val a = i * 2.4f
                drawCircle(hl(1), u * 0.05f,
                    Offset(cx + cos(a) * u * 0.55f, cy + u * 0.3f + sin(a) * u * 0.45f))
            }
            drawCircle(hl(2), u * 0.14f, Offset(cx, cy + u * 0.35f))
        }
    }
}

@Composable
private fun MachineExplorer(text: Color, muted: Color, accent: Color, panel: Color, safeMode: Boolean,
                            onAddFiche: (String, String, String, String) -> Unit) {
    var machine by remember { mutableStateOf(MACHINES[0]) }
    var partIdx by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(!safeMode) }
    var phase by remember { mutableFloatStateOf(0f) }
    var viewAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, machine) {
        var last = System.nanoTime()
        while (playing) {
            delay(40)
            val now = System.nanoTime()
            phase = (phase + (now - last) / 1e9f * 1.6f) % 4f
            last = now
        }
    }
    Text("Schémas animés dessinés dans l'application (vue schématique tournante, pas un vrai modèle 3D) : moteur 4 temps, avion, engrenages.",
        color = muted, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MACHINES.forEach { m ->
            FilterChip(machine.name == m.name, { machine = m; partIdx = 0 },
                label = { Text("${m.glyph} ${m.name}", fontSize = 11.sp) })
        }
    }
    Canvas(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(16.dp)).background(panel)) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val u = minOf(size.width, size.height) / 2f
        val squash = cos(viewAngle * PI.toFloat() / 180f).coerceIn(0.25f, 1f)
        scale(squash, 1f, pivot = Offset(cx, cy)) {
            when (machine.name) {
                "Moteur à explosion" -> drawEngine(cx, cy, u, accent, muted, phase, partIdx)
                "Avion" -> drawPlane(cx, cy, u, accent, muted, phase, partIdx)
                else -> drawGears(cx, cy, u, accent, muted, phase, partIdx)
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onClick = { playing = !playing },
            colors = ButtonDefaults.buttonColors(containerColor = accent)) {
            Text(if (playing) "⏸ Pause" else "▶ Animer")
        }
        if (machine.name == "Moteur à explosion") {
            val temps = listOf("1 · Admission", "2 · Compression", "3 · Explosion 💥", "4 · Échappement")
            Text(temps[phase.toInt().coerceIn(0, 3)], color = accent, fontWeight = FontWeight.Bold)
        }
    }
    Text("Angle de vue (schématique) : ${viewAngle.toInt()}°", color = muted, fontSize = 12.sp)
    Slider(value = viewAngle, onValueChange = { viewAngle = it }, valueRange = -70f..70f)
    InfoCard(panel) {
        Text("${machine.glyph} ${machine.name}", color = text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(machine.intro, color = muted, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            machine.parts.forEachIndexed { i, p ->
                FilterChip(partIdx == i, { partIdx = i }, label = { Text(p.name, fontSize = 11.sp) })
            }
        }
        val part = machine.parts[partIdx.coerceIn(0, machine.parts.lastIndex)]
        Text("${part.name} — ${part.role}", color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(part.detail, color = text, fontSize = 13.sp)
        OutlinedButton(onClick = {
            onAddFiche("${machine.name} : ${part.name}", "Machines", part.role, part.detail)
        }) { Text("Ajouter à mes fiches") }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEngine(
    cx: Float, cy: Float, u: Float, accent: Color, muted: Color, phase: Float, sel: Int) {
    fun hl(i: Int) = if (i == sel) accent else muted.copy(alpha = 0.7f)
    val stroke = phase % 1f
    val down = phase.toInt() % 2 == 0 // admission + explosion : piston descend
    val pistonY = cy - u * 0.55f + (if (down) stroke else 1f - stroke) * u * 0.55f
    // cylindre
    drawRect(hl(4), Offset(cx - u * 0.42f, cy - u * 0.85f), Size(u * 0.84f, u * 1.05f),
        style = Stroke(u * 0.06f))
    // gaz coloré selon le temps
    val gasColor = when (phase.toInt()) {
        0 -> Color(0xFF7FD4FF); 1 -> Color(0xFF4A90D9)
        2 -> Color(0xFFFF8A3D); else -> Color(0xFF9AA5B1)
    }
    drawRect(gasColor.copy(alpha = 0.55f), Offset(cx - u * 0.38f, cy - u * 0.81f),
        Size(u * 0.76f, (pistonY - (cy - u * 0.81f)).coerceAtLeast(4f)))
    // soupapes
    val intakeOpen = phase.toInt() == 0; val exhaustOpen = phase.toInt() == 3
    drawLine(hl(2), Offset(cx - u * 0.22f, cy - u * 1.0f),
        Offset(cx - u * 0.22f, cy - u * 0.82f + if (intakeOpen) u * 0.12f else 0f), u * 0.07f)
    drawLine(hl(2), Offset(cx + u * 0.22f, cy - u * 1.0f),
        Offset(cx + u * 0.22f, cy - u * 0.82f + if (exhaustOpen) u * 0.12f else 0f), u * 0.07f)
    // bougie + étincelle
    drawLine(hl(3), Offset(cx, cy - u * 1.05f), Offset(cx, cy - u * 0.80f), u * 0.06f)
    if (phase in 2f..2.25f) {
        drawCircle(Color(0xFFFFE082), u * 0.16f, Offset(cx, cy - u * 0.72f))
        drawCircle(Color.White, u * 0.07f, Offset(cx, cy - u * 0.72f))
    }
    // piston
    drawRect(hl(0), Offset(cx - u * 0.38f, pistonY), Size(u * 0.76f, u * 0.20f))
    // bielle + vilebrequin
    val crankA = (phase * PI.toFloat()) // 2 tours par cycle 4 temps
    val crank = Offset(cx + sin(crankA) * u * 0.30f, cy + u * 0.62f - cos(crankA) * u * 0.30f)
    drawLine(hl(1), Offset(cx, pistonY + u * 0.20f), crank, u * 0.09f)
    drawCircle(hl(1), u * 0.34f, Offset(cx, cy + u * 0.62f), style = Stroke(u * 0.06f))
    drawCircle(hl(1), u * 0.09f, crank)
    drawCircle(muted, u * 0.06f, Offset(cx, cy + u * 0.62f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlane(
    cx: Float, cy: Float, u: Float, accent: Color, muted: Color, phase: Float, sel: Int) {
    fun hl(i: Int) = if (i == sel) accent else muted.copy(alpha = 0.75f)
    // fuselage
    drawOval(Color(0xFFDCE6F2), Offset(cx - u * 1.05f, cy - u * 0.16f), Size(u * 2.1f, u * 0.34f))
    drawOval(hl(1), Offset(cx - u * 1.05f, cy - u * 0.16f), Size(u * 2.1f, u * 0.34f), style = Stroke(u * 0.04f))
    // hublots
    for (i in 0..6) drawCircle(Color(0xFF33506E), u * 0.035f,
        Offset(cx - u * 0.55f + i * u * 0.17f, cy - u * 0.03f))
    // aile
    val wing = Path().apply {
        moveTo(cx - u * 0.05f, cy + u * 0.08f); lineTo(cx - u * 0.42f, cy + u * 0.78f)
        lineTo(cx - u * 0.12f, cy + u * 0.78f); lineTo(cx + u * 0.28f, cy + u * 0.10f); close()
    }
    drawPath(wing, hl(0))
    // aileron
    drawLine(hl(4), Offset(cx - u * 0.42f, cy + u * 0.78f), Offset(cx - u * 0.12f, cy + u * 0.78f), u * 0.07f)
    // moteur + hélice tournante
    drawOval(hl(2), Offset(cx + u * 0.18f, cy + u * 0.30f), Size(u * 0.42f, u * 0.20f))
    val propA = phase * 6f
    drawLine(hl(2), Offset(cx + u * 0.62f, cy + u * 0.40f - cos(propA) * u * 0.34f),
        Offset(cx + u * 0.62f, cy + u * 0.40f + cos(propA) * u * 0.34f), u * 0.05f)
    // empennage
    val tail = Path().apply {
        moveTo(cx - u * 1.0f, cy - u * 0.05f); lineTo(cx - u * 1.12f, cy - u * 0.62f)
        lineTo(cx - u * 0.82f, cy - u * 0.60f); lineTo(cx - u * 0.72f, cy - u * 0.08f); close()
    }
    drawPath(tail, hl(3))
    drawLine(hl(3), Offset(cx - u * 0.95f, cy + u * 0.10f), Offset(cx - u * 1.15f, cy + u * 0.38f), u * 0.07f)
    // train d'atterrissage
    drawLine(hl(5), Offset(cx + u * 0.05f, cy + u * 0.16f), Offset(cx + u * 0.05f, cy + u * 0.55f), u * 0.05f)
    drawCircle(hl(5), u * 0.11f, Offset(cx + u * 0.05f, cy + u * 0.62f))
    drawLine(hl(5), Offset(cx - u * 0.85f, cy + u * 0.14f), Offset(cx - u * 0.85f, cy + u * 0.42f), u * 0.04f)
    drawCircle(hl(5), u * 0.07f, Offset(cx - u * 0.85f, cy + u * 0.48f))
    // flux d'air
    for (i in 0..2) {
        val y = cy - u * 0.45f + i * u * 0.4f
        drawLine(Color(0xFF7FD4FF).copy(alpha = 0.6f), Offset(cx + u * 1.2f, y), Offset(cx + u * 0.95f, y), 3f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGears(
    cx: Float, cy: Float, u: Float, accent: Color, muted: Color, phase: Float, sel: Int) {
    fun hl(i: Int) = if (i == sel) accent else muted.copy(alpha = 0.75f)
    fun gear(center: Offset, r: Float, teeth: Int, angle: Float, color: Color) {
        for (i in 0 until teeth) {
            val a = angle + i * 2f * PI.toFloat() / teeth
            drawLine(color, Offset(center.x + cos(a) * r * 0.82f, center.y + sin(a) * r * 0.82f),
                Offset(center.x + cos(a) * r * 1.12f, center.y + sin(a) * r * 1.12f), r * 0.22f)
        }
        drawCircle(color, r * 0.85f, center, style = Stroke(r * 0.28f))
        drawCircle(color, r * 0.18f, center)
    }
    gear(Offset(cx - u * 0.42f, cy - u * 0.1f), u * 0.52f, 12, phase * 1.2f, hl(0))
    gear(Offset(cx + u * 0.38f, cy - u * 0.1f), u * 0.34f, 8, -phase * 1.8f + 0.4f, hl(0))
    // levier
    drawLine(hl(1), Offset(cx - u * 0.85f, cy + u * 0.72f), Offset(cx + u * 0.55f, cy + u * 0.38f), u * 0.07f)
    val tri = Path().apply {
        moveTo(cx - u * 0.05f, cy + u * 0.55f); lineTo(cx - u * 0.22f, cy + u * 0.88f)
        lineTo(cx + u * 0.12f, cy + u * 0.88f); close()
    }
    drawPath(tri, hl(1))
    drawRect(hl(1), Offset(cx + u * 0.42f, cy + u * 0.05f), Size(u * 0.34f, u * 0.34f))
    // poulie
    drawCircle(hl(2), u * 0.20f, Offset(cx + u * 0.72f, cy - u * 0.62f), style = Stroke(u * 0.07f))
    drawLine(hl(2), Offset(cx + u * 0.52f, cy - u * 0.62f), Offset(cx + u * 0.52f, cy - u * 0.05f), u * 0.04f)
    drawLine(hl(2), Offset(cx + u * 0.92f, cy - u * 0.62f), Offset(cx + u * 0.92f, cy - u * 0.30f), u * 0.04f)
    // vis
    for (i in 0..5) {
        drawLine(hl(3), Offset(cx - u * 0.95f + i * u * 0.09f, cy - u * 0.78f),
            Offset(cx - u * 0.88f + i * u * 0.09f, cy - u * 0.52f), u * 0.045f)
    }
    drawLine(hl(3), Offset(cx - u * 1.0f, cy - u * 0.65f), Offset(cx - u * 0.38f, cy - u * 0.65f), u * 0.06f)
}

@Composable
private fun QuizExplorer(text: Color, muted: Color, accent: Color, panel: Color) {
    var index by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<Int?>(null) }
    val answers = remember { mutableStateListOf<Int?>().apply { addAll(List(QUIZ.size) { null }) } }
    val finished = index >= QUIZ.size
    Text("Quiz d'observation : ciel, corps et machines. ${QUIZ.size} questions, explication à chaque réponse.",
        color = muted, fontSize = 12.sp)
    if (finished) {
        InfoCard(panel) {
            Text("🏁 Score : ${quizScore(answers)} / ${QUIZ.size}", color = text,
                fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(when {
                quizScore(answers) == QUIZ.size -> "Sans faute, observateur accompli !"
                quizScore(answers) >= QUIZ.size * 3 / 4 -> "Excellent œil d'observateur."
                quizScore(answers) >= QUIZ.size / 2 -> "Bien parti : la carte du ciel et les schémas t'aideront pour la suite."
                else -> "C'est en observant qu'on apprend : refais un tour dans Explorer puis réessaie."
            }, color = muted, fontSize = 13.sp)
            Button(onClick = {
                index = 0; chosen = null
                for (i in answers.indices) answers[i] = null
            }, colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("Recommencer le quiz") }
        }
    } else {
        val q = QUIZ[index]
        LinearProgressIndicator(progress = { (index + 1) / QUIZ.size.toFloat() }, color = accent,
            modifier = Modifier.fillMaxWidth())
        InfoCard(panel) {
            Text("Question ${index + 1} / ${QUIZ.size}", color = muted, fontSize = 12.sp)
            Text(q.question, color = text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            q.choices.forEachIndexed { i, choice ->
                val isChosen = chosen == i
                val isRight = i == q.answer
                OutlinedButton(onClick = {
                    if (chosen == null) { chosen = i; answers[index] = i }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text((if (chosen != null && isRight) "✅ " else if (isChosen) "❌ " else "") + choice,
                        color = if (chosen != null && isRight) Color(0xFF4ADE80) else text)
                }
            }
            if (chosen != null) {
                Text((if (chosen == q.answer) "Bonne réponse ! " else "Pas tout à fait. ") + q.why,
                    color = muted, fontSize = 13.sp)
                Button(onClick = { index++; chosen = null },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                    Text(if (index == QUIZ.size - 1) "Voir mon score" else "Question suivante")
                }
            }
        }
    }
}
