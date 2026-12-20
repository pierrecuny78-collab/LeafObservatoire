# LeafObservatoire

Application Android Leaf en Kotlin et Jetpack Compose. Première version : fonctionnalités locales, interface française, données persistantes et icône Leaf. APK debug générée par GitHub Actions.

## Version 0.2.0 — observation pratique du ciel (+ fiches d'origine conservées)

Le code 0.1.0 était un « observatoire des organisations et services »
(fiches points positifs / à améliorer / sources / note). Cette version ajoute
le territoire demandé — l'observation pratique du ciel, distincte du savoir
de LeafAstronomie — sans rien effacer : les fiches d'origine restent dans
leurs catégories (Organisation, Service, Lieu, Produit), relues exactement
depuis l'ancien format (`leafobservatoire`/`items`) et tenues à jour.

- Panneau « Le ciel ce soir » : phase de Lune calculée sur l'appareil
  (âge, éclairage, prochaine pleine/nouvelle lune), conseil d'observation,
  saison en cours, liste de la nuit.
- 36 contenus de départ modifiables : Lune et planètes, constellations de
  saison, amas, galaxies et nébuleuses (Messier), journal de nuit, matériel,
  conditions (Bortle, seeing), modèles de fiches d'observation.
- Bibliothèque visible dès l'entrée : recherche, catégories, favoris,
  récents, aléatoire, magnitudes, statuts Observé / À observer.
- Thème « Nuit rouge » pour protéger la vision nocturne, personnalisation,
  grille dense, mode sûr.
- Export/import JSON (fusion sans doublons), journal de crash intégré.

Limite honnête : pas de carte du ciel en temps réel ni de météo ; la phase
de Lune est calculée localement, précise à quelques heures.

## Version 0.3.0 — plus de fonctions, plus fluide

- Nouvelles catégories, modèles d'ajout rapide et 18 fiches de départ supplémentaires (ajoutées une seule fois à la mise à jour, sans toucher aux fiches existantes ni ressusciter les anciennes graines supprimées).
- Panneau spécial enrichi propre à ce Leaf (voir l'écran d'accueil).
- Fluidité : recherche différée et indexée (cache borné), liste paginée (60 par 60), sauvegarde et import/export en arrière-plan, curseur enregistré au lever du doigt, animations légères, mode calme et sûr.
- Enlevé : l'onglet Ajouter qui doublonnait le bouton +, le pied de territoire en bas de liste (reste dans les Réglages).
- Nouveaux filtres (À moi, Notés), tris (favoris d'abord, valeur ↑), nuage d'étiquettes cliquable, export CSV, copie de la liste, répartition par catégorie, alerte titres en double.
- Installer par-dessus l'ancienne version, sans désinstaller.
