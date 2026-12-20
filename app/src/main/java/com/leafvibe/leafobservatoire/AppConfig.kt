package com.leafvibe.leafobservatoire

import androidx.compose.ui.graphics.Color

object AppConfig {
    const val name = "LeafObservatoire"
    const val version = "0.3.0"
    const val tagline = "Observer le ciel, noter ce qu'on voit"
    const val glyph = "🔭"
    const val prefsName = "leafobservatoire"
    const val legacyKey = "items"
    const val legacyKind = "observatoire"
    const val thirdTheme = "Nuit rouge"
    const val searchHint = "Rechercher un objet du ciel, une constellation, une fiche…"
    const val addLabel = "Observer"
    const val addTitle = "Nouvelle observation"
    const val addHint = "Un objet du ciel à observer, une nuit à consigner, ou une fiche d'observation (organisation, service, lieu, produit) comme dans la première version."
    const val activeLabel = "en liste de nuit"
    const val hasToggle = true
    const val toggleLabel = "Sur ma liste de la nuit"
    const val hasValue = true
    const val valueLabel = "Magnitude"
    const val valueUnit = ""
    const val valueMin = -5.0
    const val valueMax = 15.0
    const val extraLabel = "Source, lien ou coordonnées"
    const val subLabel = "Constellation, lieu ou contexte"
    const val extraTitle = "🌙 Le ciel ce soir"
    val darkBg = Color(0xFF0B1220)
    val darkPanel = Color(0xFF16233A)
    val accents = listOf(Color(0xFFA8DADC), Color(0xFFF4D35E), Color(0xFFFB7185),
        Color(0xFF4ADE80), Color(0xFFA78BFA), Color(0xFF38BDF8))
    val categories = listOf("Lune & planètes", "Constellations", "Étoiles & amas",
        "Galaxies & nébuleuses", "Journal de nuit", "Matériel",
        "Conditions & lieux", "Organisation", "Service", "Lieu", "Produit", "Personnel", "Phénomènes", "Étoiles doubles", "Comètes & astéroïdes", "Sites d'observation")
    val statuses = listOf("Observé", "À observer", "En cours de suivi", "Archivé")
    const val territory = "Territoire : l'observation pratique — le ciel d'abord (Lune du jour calculée, planètes, constellations de saison, objets Messier, journal de nuit, matériel, conditions), distinct de LeafAstronomie qui porte le savoir. Tes fiches d'observation de la première version (organisations, services, lieux, produits : points positifs, à améliorer, sources, note) sont conservées dans leurs catégories d'origine."
    const val limits = "Limite honnête : la phase de Lune est calculée sur l'appareil (précise à quelques heures), mais pas de carte du ciel en temps réel ni de météo : pour pointer, une carte tournante ou une appli de planétarium reste le compagnon. Les magnitudes et saisons sont des repères, le ciel réel dépend de ton lieu et de la pollution lumineuse."

    val quickAdds = listOf(
        Triple("Objet à observer", "Étoiles & amas", "Constellation"),
        Triple("Nuit d'observation", "Journal de nuit", "Lieu et date"),
        Triple("Matériel à régler", "Matériel", "Instrument"),
        Triple("Lieu à tester", "Sites d'observation", "Commune"),
        Triple("Fiche organisation", "Organisation", "Ville / contexte"))

    fun categoryGlyph(category: String): String = when (category) {
        "Lune & planètes" -> "🪐"; "Constellations" -> "✨"; "Étoiles & amas" -> "⭐"
        "Galaxies & nébuleuses" -> "🌌"; "Journal de nuit" -> "📓"; "Matériel" -> "🔭"
        "Conditions & lieux" -> "🌃"; "Organisation" -> "🏢"; "Service" -> "🛎"
        "Lieu" -> "📍"; "Produit" -> "📦"; "Phénomènes" -> "🌠"; "Étoiles doubles" -> "👯"; "Comètes & astéroïdes" -> "☄"; "Sites d'observation" -> "🏕"; else -> "🔭"
    }

    private fun s(id: Long, title: String, cat: String, sub: String, desc: String,
                  tags: String, status: String, on: Boolean, value: Double) = LeafItem(
        id = 4000 + id, title = title, category = cat, sub = sub, desc = desc,
        tags = tags.split(",").map { it.trim() }, status = status, on = on,
        value = value, updated = 4000 + id, seed = true)

    fun seeds(): List<LeafItem> = listOf(
        s(1, "La Lune au terminateur", "Lune & planètes", "À observer en croissant ou quartier", "C'est le long de la ligne jour/nuit lunaire que les cratères et montagnes ressortent en relief. La pleine Lune, elle, écrase les contrastes.", "lune,cratères,débutant", "À observer", true, -12.0),
        s(2, "Jupiter et ses 4 lunes", "Lune & planètes", "Planète géante", "Aux jumelles on voit déjà Io, Europe, Ganymède et Callisto alignées ; au télescope, les bandes nuageuses et parfois la Grande Tache rouge.", "jupiter,lunes,débutant", "À observer", true, -2.0),
        s(3, "Saturne et ses anneaux", "Lune & planètes", "Planète aux anneaux", "Le choc classique du premier télescope : les anneaux se voient dès 50x de grossissement, Titan comme un point à côté.", "saturne,anneaux", "À observer", true, 0.0),
        s(4, "Vénus en croissant", "Lune & planètes", "Étoile du berger", "Matin ou soir, près de l'horizon. Au télescope elle montre des phases comme la Lune.", "vénus,phases", "À observer", false, -4.0),
        s(5, "Mars à l'opposition", "Lune & planètes", "Planète rouge", "Tous les deux ans environ, Mars se rapproche : calotte polaire et zones sombres deviennent accessibles aux petits instruments.", "mars,opposition", "À observer", false, -1.0),
        s(6, "Orion, le chasseur d'hiver", "Constellations", "Hiver, plein sud le soir", "Trois étoiles alignées pour la ceinture, Bételgeuse orange à l'épaule, Rigel bleue au pied, et la nébuleuse M42 sous la ceinture.", "hiver,orion,débutant", "À observer", true, 0.0),
        s(7, "La Grande Ourse", "Constellations", "Toute l'année, nord", "La casserole qui ne se couche jamais sous nos latitudes ; ses deux étoiles du bord pointent vers l'étoile Polaire.", "nord,repère,débutant", "Observé", true, 0.0),
        s(8, "Cassiopée en W", "Constellations", "Automne et hiver, nord", "Le W facile à repérer, riche en amas d'étoiles aux jumelles, en pleine Voie lactée.", "automne,amas", "À observer", false, 0.0),
        s(9, "Le Cygne et la Voie lactée", "Constellations", "Été, au zénith", "La croix du Cygne traverse le fleuve d'étoiles de la Voie lactée : Albireo, double orange et bleue, au bec.", "été,voie lactée", "À observer", false, 0.0),
        s(10, "Le Scorpion d'été", "Constellations", "Été, bas au sud", "Antarès rouge au cœur, la queue qui se recourbe. Il faut un horizon sud dégagé et sombre.", "été,scorpion", "À observer", false, 0.0),
        s(11, "Le Lion de printemps", "Constellations", "Printemps, sud", "Le point d'interrogation inversé, Régulus au cœur, et des galaxies à chercher sous le ventre du Lion.", "printemps,galaxies", "À observer", false, 0.0),
        s(12, "Persée et son double amas", "Constellations", "Automne, nord-est", "Le double amas de Persée (NGC 869/884) : deux essaims d'étoiles dans le même champ de jumelles.", "automne,amas,jumelles", "À observer", false, 4.0),
        s(13, "Les Pléiades (M45)", "Étoiles & amas", "Taureau, automne-hiver", "Le petit chariot de sept sœurs, superbe aux jumelles. Cherche le voile bleuté autour des étoiles sous un ciel noir.", "amas,jumelles,débutant", "À observer", true, 1.6),
        s(14, "Amas d'Hercule (M13)", "Étoiles & amas", "Hercule, printemps-été", "Le plus bel amas globulaire du nord : une boule de centaines de milliers d'étoiles, granuleuse au télescope.", "amas globulaire", "À observer", false, 5.8),
        s(15, "Albireo, double colorée", "Étoiles & amas", "Cygne, été", "Une étoile dorée et sa compagne bleue : le plus beau contraste de couleurs du ciel d'été.", "double,couleurs", "À observer", false, 3.0),
        s(16, "Sirius, la plus brillante", "Étoiles & amas", "Grand Chien, hiver", "Elle scintille de toutes les couleurs près de l'horizon. Sa compagne naine blanche est un défi d'expert.", "étoile,hiver", "Observé", false, -1.5),
        s(17, "L'étoile Polaire", "Étoiles & amas", "Petite Ourse, nord", "Elle marque presque le nord céleste : tout le ciel tourne autour d'elle. Utile pour mettre un télescope en station.", "nord,repère", "Observé", false, 2.0),
        s(18, "Galaxie d'Andromède (M31)", "Galaxies & nébuleuses", "Andromède, automne", "À 2,5 millions d'années-lumière, visible à l'œil nu sous un ciel noir comme une tache allongée. L'objet le plus lointain visible sans instrument.", "galaxie,automne,débutant", "À observer", true, 3.4),
        s(19, "Nébuleuse d'Orion (M42)", "Galaxies & nébuleuses", "Orion, hiver", "Une pouponnière d'étoiles visible aux jumelles ; au télescope, le Trapèze de quatre jeunes étoiles au cœur.", "nébuleuse,hiver,débutant", "À observer", true, 4.0),
        s(20, "Nébuleuse de la Lyre (M57)", "Galaxies & nébuleuses", "Lyre, été", "Un petit anneau de fumée entre les deux étoiles du bas de la Lyre : le reste d'une étoile comme le Soleil.", "nébuleuse planétaire,été", "À observer", false, 8.8),
        s(21, "Nébuleuse de la Lagune (M8)", "Galaxies & nébuleuses", "Sagittaire, été", "Grande nébuleuse d'été près du centre galactique, avec son amas d'étoiles intégré.", "nébuleuse,été", "À observer", false, 6.0),
        s(22, "Galaxie du Tourbillon (M51)", "Galaxies & nébuleuses", "Chiens de Chasse, printemps", "La spirale de face qui dévore sa petite voisine : bras spiraux sous un ciel bien noir.", "galaxie,printemps", "À observer", false, 8.4),
        s(23, "Nuit modèle : première sortie", "Journal de nuit", "Modèle de compte rendu", "Date, lieu, heure, météo, Lune, objets vus, ce qui a marché, ce qu'on oublie la prochaine fois. Duplique cette fiche à chaque sortie.", "journal,modèle", "En cours de suivi", true, 0.0),
        s(24, "Pluie d'étoiles filantes", "Journal de nuit", "Perséides en août, Géminides en décembre", "Allongé, loin des lumières, sans instrument : compte les météores par quart d'heure et note les plus beaux.", "météores,été", "À observer", false, 0.0),
        s(25, "Dessiner ce qu'on voit", "Journal de nuit", "Croquis à l'oculaire", "Un crayon, un cercle pour le champ, les étoiles en points : dessiner force l'œil à vraiment regarder.", "dessin,technique", "À observer", false, 0.0),
        s(26, "Jumelles 10x50", "Matériel", "Le meilleur premier instrument", "Légères, grand champ, parfaites pour les amas, la Voie lactée et la Lune. S'appuyer ou se caler pour stabiliser.", "jumelles,débutant", "En cours de suivi", true, 0.0),
        s(27, "Télescope Dobson 200 mm", "Matériel", "Le rapport diamètre/prix roi", "Simple, stable, lumineux : planètes et ciel profond. Prévoir collimation et oculaires de 25 et 10 mm.", "télescope,dobson", "À observer", false, 0.0),
        s(28, "Lampe rouge et vision nocturne", "Matériel", "Protéger l'adaptation à l'obscurité", "20 minutes pour que l'œil s'adapte ; une lampe blanche ruine tout. Rouge faible uniquement, téléphone en mode nuit rouge (thème Nuit rouge de l'appli).", "lampe,vision", "En cours de suivi", true, 0.0),
        s(29, "Carte du ciel tournante", "Matériel", "Repérage sans écran", "Régler date et heure, tenir au-dessus de la tête : ce qui est dans l'ovale est dans le ciel.", "carte,repérage", "En cours de suivi", false, 0.0),
        s(30, "Échelle de Bortle", "Conditions & lieux", "Pollution lumineuse, de 1 à 9", "1 = ciel de désert, Voie lactée qui projette une ombre ; 9 = centre-ville, seules la Lune et les planètes. Note le Bortle de tes lieux.", "bortle,pollution lumineuse", "En cours de suivi", true, 0.0),
        s(31, "Seeing et transparence", "Conditions & lieux", "Les deux qualités d'une nuit", "Seeing = stabilité de l'air (planètes nettes ou bouillonnantes) ; transparence = clarté du ciel (objets faibles visibles ou noyés). Note les deux sur 5.", "seeing,transparence", "En cours de suivi", false, 0.0),
        s(32, "Trouver un lieu noir", "Conditions & lieux", "À préparer de jour", "Repérer de jour : horizon dégagé, pas de lampadaire direct, accès et stationnement sûrs, prévenir quelqu'un.", "lieu,sécurité", "À observer", false, 0.0),
        s(33, "Fiche organisation (modèle)", "Organisation", "Ville / contexte", "Points positifs de l'organisation observée ; points à améliorer dans tes notes ; source ou lien consulté dans la fiche.", "fiche,modèle", "En cours de suivi", false, 0.0),
        s(34, "Fiche service (modèle)", "Service", "Ville / contexte", "Qualité du service, délais, accueil : ce qui marche, ce qui coince, avec la source de ton observation.", "fiche,modèle", "En cours de suivi", false, 0.0),
        s(35, "Fiche lieu (modèle)", "Lieu", "Ville / contexte", "Un lieu observé : ambiance, accessibilité, points forts et points à améliorer, note personnelle en étoiles.", "fiche,modèle", "En cours de suivi", false, 0.0),
        s(36, "Fiche produit (modèle)", "Produit", "Contexte d'achat ou d'usage", "Produit observé à l'usage : qualités réelles, défauts constatés, source ou lien du produit.", "fiche,modèle", "En cours de suivi", false, 0.0)
    ,
        s(101, "Perséides, pluie d'août", "Phénomènes", "Étoiles filantes — été", "Pic vers le 12 août : jusqu'à 60 météores par heure sous ciel noir, loin de la Lune. S'allonger et regarder large, sans instrument.", "été,météores", "À observer", true, 2.0),
        s(102, "Géminides, pluie de décembre", "Phénomènes", "Étoiles filantes — hiver", "Pic vers le 14 décembre, souvent la plus riche de l'année : vêtements très chauds, thermos, patience.", "hiver,météores", "À observer", false, 2.0),
        s(103, "Passage de l'ISS", "Phénomènes", "Station spatiale", "Un point très brillant qui traverse le ciel en quelques minutes, sans clignoter : les horaires se prévoient à la minute.", "iss,passage", "À observer", true, -3.0),
        s(104, "Lumière zodiacale", "Phénomènes", "Printemps / automne", "Faible lueur triangulaire après le crépuscule au printemps : exige un ciel vraiment noir et aucun éclairage.", "printemps,lueur", "À observer", false, 5.0),
        s(105, "Epsilon de la Lyre, la double-double", "Étoiles doubles", "Lyre — été", "Deux étoiles, chacune double elle-même : un bon test de la qualité du ciel et du télescope.", "été,double", "À observer", false, 4.6),
        s(106, "Mizar et Alcor", "Étoiles doubles", "Grande Ourse — printemps", "Le test de vue des anciens : séparer les deux à l'œil nu dans le manche de la casserole.", "printemps,double", "À observer", true, 2.2),
        s(107, "Comète du moment", "Comètes & astéroïdes", "À suivre", "Les comètes brillantes sont rares et imprévisibles : noter ici celle du moment, sa magnitude et sa trajectoire.", "comète,suivi", "En cours de suivi", false, 8.0),
        s(108, "Astéroïde géocroiseur en approche", "Comètes & astéroïdes", "Suivi", "Un point qui bouge d'heure en heure par rapport aux étoiles : le dessiner deux fois dans la nuit prouve le déplacement.", "astéroïde,déplacement", "En cours de suivi", false, 11.0),
        s(109, "Mon site noir de référence", "Sites d'observation", "Lieu habituel", "Horizon dégagé, pas de lampadaire direct, accès voiture facile : noter le Bortle estimé et les meilleurs mois.", "lieu,bortle", "En cours de suivi", true, 0.0),
        s(110, "Sortie club ou observatoire public", "Sites d'observation", "Soirée publique", "Observer dans de gros instruments et apprendre des autres : noter les dates des prochaines soirées.", "club,public", "À observer", false, 0.0),
        s(111, "Voie lactée d'été au zénith", "Galaxies & nébuleuses", "Été", "En juillet-août vers minuit, la bande laiteuse traverse le ciel du Cygne au Sagittaire : jumelles indispensables.", "été,voie lactée", "À observer", true, 4.0),
        s(112, "Amas globulaire d'Hercule au télescope", "Étoiles & amas", "M13 — printemps/été", "À fort grossissement, le bord de l'amas se résout en centaines d'étoiles : le spectacle monte avec le diamètre.", "printemps,amas", "À observer", false, 5.8),
        s(113, "Mers et cratères de la Lune", "Lune & planètes", "Lune", "Mer de la Tranquillité, cratère Tycho et ses raies, Copernic au terminateur : une carte lunaire change tout.", "lune,carte", "À observer", true, -12.0),
        s(114, "Occultation : la Lune cache une étoile", "Phénomènes", "Événement daté", "L'étoile disparaît d'un coup derrière le bord lunaire : chronométrer la seconde exacte est un vrai sport.", "lune,occultation", "À observer", false, 3.0),
        s(115, "Collimation du télescope", "Matériel", "Réglage", "Miroirs alignés = étoiles ponctuelles. Vérifier sur une étoile brillante défocalisée avant chaque grande nuit.", "réglage,miroirs", "En cours de suivi", false, 0.0),
        s(116, "Oculaires : lequel pour quoi", "Matériel", "Grossissement", "Faible grossissement pour les grandes nébuleuses, fort pour Lune et planètes : le calculateur du panneau aide.", "oculaire,grossissement", "En cours de suivi", true, 0.0),
        s(117, "Checklist de sortie", "Journal de nuit", "Préparation", "Lampe rouge, piles, cartes, carnet, vêtements chauds, thermos, chaise : cocher avant de partir, pas sur place.", "checklist,sortie", "En cours de suivi", true, 0.0),
        s(118, "Bilan de saison", "Journal de nuit", "Retour", "Objets vus, plus belle nuit, ce qui reste à tenter : relire avant la saison suivante.", "bilan,saison", "En cours de suivi", false, 0.0)
    )
}
