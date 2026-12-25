package com.leafvibe.leafobservatoire

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    private fun item(id: Long, title: String, cat: String = "Cat", fav: Boolean = false,
                     on: Boolean = false, rating: Int = 0, value: Double = 0.0,
                     updated: Long = id) = LeafItem(id = id, title = title, category = cat,
        fav = fav, on = on, rating = rating, value = value, updated = updated)

    @Test fun rechercheSansAccents() {
        val items = listOf(item(1, "Énergie solaire"), item(2, "Autre chose"))
        assertEquals(1, filterItems(items, "energie", "Tout", "Tous", QuickFilter.TOUS, SortMode.AZ).size)
        assertEquals(1, filterItems(items, "SOLAIRE", "Tout", "Tous", QuickFilter.TOUS, SortMode.AZ).size)
        assertEquals(0, filterItems(items, "introuvable", "Tout", "Tous", QuickFilter.TOUS, SortMode.AZ).size)
    }

    @Test fun filtresFavorisActifsCategorie() {
        val items = listOf(item(1, "A", "X", fav = true), item(2, "B", "X", on = true), item(3, "C", "Y"))
        assertEquals(listOf("A"), filterItems(items, "", "Tout", "Tous", QuickFilter.FAVORIS, SortMode.AZ).map { it.title })
        assertEquals(listOf("B"), filterItems(items, "", "Tout", "Tous", QuickFilter.ACTIFS, SortMode.AZ).map { it.title })
        assertEquals(2, filterItems(items, "", "X", "Tous", QuickFilter.TOUS, SortMode.AZ).size)
    }

    @Test fun tris() {
        val items = listOf(item(1, "b", rating = 5, value = 1.0), item(2, "a", rating = 1, value = 9.0))
        assertEquals("a", filterItems(items, "", "Tout", "Tous", QuickFilter.TOUS, SortMode.AZ).first().title)
        assertEquals("b", filterItems(items, "", "Tout", "Tous", QuickFilter.TOUS, SortMode.NOTE).first().title)
        assertEquals("a", filterItems(items, "", "Tout", "Tous", QuickFilter.TOUS, SortMode.VALEUR).first().title)
    }

    @Test fun jsonAllerRetour() {
        val original = listOf(LeafItem(id = 42, title = "Titre \"cité\" é", category = "Cat",
            sub = "sous", desc = "ligne1\nligne2", tags = listOf("a", "b"), status = "Actif",
            fav = true, on = true, value = 12.5, rating = 4, note = "note", extra = "lien",
            updated = 123456789L))
        val json = LeafJson.exportJson("Test", "0.2.0", original)
        val back = LeafJson.parseItems(json)
        assertEquals(1, back.size)
        assertEquals(original[0].title, back[0].title)
        assertEquals(original[0].desc, back[0].desc)
        assertEquals(original[0].tags, back[0].tags)
        assertEquals(12.5, back[0].value, 0.001)
        assertEquals(4, back[0].rating)
        assertTrue(back[0].fav && back[0].on)
    }

    @Test fun importTolerantEtFusionSansDoublon() {
        val imported = LeafJson.parseItems(
            "[{\"title\":\"Nouveau\",\"category\":\"Cat\"},{\"name\":\"Autre nom\"}," +
            "{\"title\":\"\"},\"pas un objet\"]")
        assertEquals(2, imported.size)
        val existing = listOf(item(1, "Nouveau"))
        val (merged, added) = mergeImport(existing, imported)
        assertEquals(1, added)
        assertEquals(2, merged.size)
    }

    @Test fun grainesRichesEtCategories() {
        val seeds = AppConfig.seeds()
        assertTrue("contenu de départ riche", seeds.size >= 30)
        assertTrue(seeds.all { it.title.isNotBlank() && it.desc.isNotBlank() })
        assertEquals(seeds.size, seeds.map { it.id }.distinct().size)
        assertTrue(categoryCounts(seeds, AppConfig.categories).size >= 8)
        val st = stats(seeds)
        assertEquals(seeds.size, st.total)
    }


    @Test fun migrationAncienFormatObservatoire() {
        val inner = "{\"name\":\"Mairie\",\"type\":\"Organisation\"," +
            "\"place\":\"Lille\",\"positive\":\"Accueil rapide\"," +
            "\"negative\":\"Attente le lundi\",\"source\":\"visite\",\"rating\":4}"
        val legacy = "[\"" + LeafJson.esc(inner) + "\"]"
        val items = LeafJson.parseObservatoire(legacy)
        assertEquals(1, items.size)
        assertEquals("Mairie", items[0].title)
        assertEquals("Organisation", items[0].category)
        assertEquals("Lille", items[0].sub)
        assertEquals("Accueil rapide", items[0].desc)
        assertTrue(items[0].note.contains("Attente le lundi"))
        assertEquals(4, items[0].rating)
        val back = LeafJson.parseObservatoire(LeafJson.observatoireToJson(items))
        assertEquals("Mairie", back[0].title)
        assertEquals(4, back[0].rating)
    }

    @Test fun phaseDeLune() {
        assertEquals(0.0, moonAgeDays(NEW_MOON_REF_MS), 0.01)
        assertEquals(0.0, moonIllumination(0.0), 0.01)
        assertEquals(1.0, moonIllumination(SYNODIC_DAYS / 2), 0.01)
        assertEquals("Pleine lune", moonPhaseName(14.8))
        assertEquals("Nouvelle lune", moonPhaseName(0.5))
        assertEquals("Premier quartier", moonPhaseName(7.4))
        assertTrue(moonAdvice(1.0).contains("Ciel noir"))
        assertEquals("été", seasonName(7))
        assertEquals("hiver", seasonName(1))
    }
    @Test fun nouveautes030() {
        val seeds = AppConfig.seeds()
        assertTrue("au moins 50 fiches de départ", seeds.size >= 50)
        assertTrue("nouvelles graines présentes", seeds.count { it.id % 1000 >= 100 } >= 18)
        assertTrue(AppConfig.categories.size >= 16)
        assertTrue(AppConfig.quickAdds.isNotEmpty())
        assertTrue(AppConfig.quickAdds.all { it.second in AppConfig.categories })
        // fusion 0.3.0 : seules les nouvelles graines absentes sont ajoutées
        val existing = seeds.filter { it.id % 1000 < 100 }.drop(3) +
            item(999999, "Ma fiche à moi")
        val missing = missingNewSeeds(existing, seeds)
        assertEquals(seeds.count { it.id % 1000 >= 100 }, missing.size)
        assertTrue(missing.none { it.title == "Ma fiche à moi" })
        assertEquals(0, missingNewSeeds(existing + missing, seeds).size)
        // filtres et tris 0.3.0
        val items = listOf(item(1, "a", fav = true, rating = 2, value = 5.0),
                           item(2, "b", rating = 0, value = 1.0))
        assertEquals(listOf("a"), filterItems(items, "", "Tout", "Tous", QuickFilter.NOTED, SortMode.AZ).map { it.title })
        assertEquals("b", filterItems(items, "", "Tout", "Tous", QuickFilter.TOUS, SortMode.VALEUR_ASC).first().title)
        assertEquals("a", filterItems(items, "", "Tout", "Tous", QuickFilter.FAVORIS, SortMode.FAVORIS).first().title)
        // étiquettes, doublons, exports
        val tagged = listOf(item(1, "X").copy(tags = listOf("maison", "énergie")),
                            item(2, "x").copy(tags = listOf("maison")))
        assertEquals("maison" to 2, topTags(tagged).first())
        assertEquals(listOf("x"), duplicateTitles(tagged))
        assertTrue(csvExport(tagged).startsWith("Titre;Catégorie"))
        assertTrue(csvExport(tagged).lines().size == 3)
        assertTrue(textList("Test", tagged).contains("• X"))
        // index de recherche borné et cohérent après modification
        val it1 = item(7, "Énergie solaire", updated = 1)
        assertTrue(matches(it1, "energie"))
        assertFalse(matches(it1.copy(title = "Autre", updated = 2), "energie"))
    }

    @Test fun grossissementEtBortle() {
        assertEquals(75.0, magnification(750.0, 10.0), 0.001)
        assertEquals(0.0, magnification(750.0, 0.0), 0.001)
        assertEquals(1.0, trueFieldDegrees(50.0), 0.001)
        assertTrue(bortleLabel(1).contains("exceptionnel"))
        assertTrue(bortleLabel(9).contains("pollué"))
        // anciennes fiches organisations toujours là
        assertTrue(AppConfig.categories.containsAll(listOf("Organisation", "Service", "Lieu", "Produit")))
        assertTrue(AppConfig.seeds().any { it.category == "Organisation" })
    }

    @Test fun nouveautes040Explorer() {
        // carte du ciel : constellations complètes et cohérentes
        assertTrue("au moins 16 constellations", CONSTELLATIONS.size >= 16)
        assertEquals(CONSTELLATIONS.size, CONSTELLATIONS.map { it.name }.distinct().size)
        CONSTELLATIONS.forEach { c ->
            assertTrue(c.stars.size >= 4)
            assertTrue(c.lines.all { (a, b) -> a in c.stars.indices && b in c.stars.indices })
            assertTrue(c.cx in 0f..1f && c.cy in 0f..1f)
            assertTrue(c.story.isNotBlank() && c.toSee.isNotBlank() && c.mainStar.isNotBlank())
        }
        assertEquals("Orion", constellationByName("Orion")?.name)
        assertNull(constellationByName("Inexistante"))
        // système solaire : 8 planètes, angles moyens bornés et périodiques
        assertEquals(8, PLANETS.size)
        assertEquals(listOf("Mercure","Vénus","Terre","Mars","Jupiter","Saturne","Uranus","Neptune"),
            PLANETS.map { it.name })
        PLANETS.forEach { p ->
            val a = planetAngleDeg(1767225600000L, p.periodDays, p.phase0)
            assertTrue(a in 0.0..360.0)
            val b = planetAngleDeg(1767225600000L + (p.periodDays * 86400000.0).toLong(),
                p.periodDays, p.phase0)
            assertEquals(a, b, 0.5)
        }
        // corps, sens, machines
        assertTrue(BODY_SYSTEMS.size >= 7)
        assertTrue(BODY_SYSTEMS.any { it.name == "L'œil" })
        assertTrue(BODY_SYSTEMS.any { it.name == "L'oreille" })
        BODY_SYSTEMS.forEach { sys ->
            assertTrue(sys.parts.size >= 3)
            assertTrue(sys.parts.all { it.detail.isNotBlank() && it.fact.isNotBlank() })
        }
        assertTrue(MACHINES.any { it.name == "Moteur à explosion" })
        assertTrue(MACHINES.any { it.name == "Avion" })
        MACHINES.forEach { m -> assertTrue(m.parts.size >= 4) }
        // quiz cohérent
        assertTrue(QUIZ.size >= 16)
        QUIZ.forEach { q ->
            assertEquals(3, q.choices.size)
            assertTrue(q.answer in q.choices.indices)
            assertTrue(q.why.isNotBlank())
        }
        assertEquals(QUIZ.size, quizScore(QUIZ.map { it.answer }))
        assertEquals(0, quizScore(List(QUIZ.size) { null }))
        // graines 0.4.0 : ajout unique, anciennes fiches intactes
        val seeds = AppConfig.seeds()
        assertTrue("au moins 72 fiches de départ", seeds.size >= 72)
        assertTrue(seeds.count { it.id % 1000 >= 200 } >= 18)
        assertTrue(AppConfig.categories.containsAll(listOf("Corps humain", "Sens", "Machines",
            "Organisation", "Service", "Lieu", "Produit")))
        val existing = seeds.filter { it.id % 1000 < 200 }.drop(5) +
            item(888888, "Fiche organisation de Pierre", "Organisation")
        val missing = missingSeedsFrom(existing, seeds, 200)
        assertEquals(seeds.count { it.id % 1000 >= 200 }, missing.size)
        assertEquals(0, missingSeedsFrom(existing + missing, seeds, 200).size)
        assertTrue((existing + missing).any { it.title == "Fiche organisation de Pierre" })
        assertEquals("0.4.0", AppConfig.version)
    }
}
