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
        val original = listOf(LeafItem(id = 42, title = "Titre \\"cité\\" é", category = "Cat",
            sub = "sous", desc = "ligne1\\nligne2", tags = listOf("a", "b"), status = "Actif",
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
            "[{\\"title\\":\\"Nouveau\\",\\"category\\":\\"Cat\\"},{\\"name\\":\\"Autre nom\\"}," +
            "{\\"title\\":\\"\\"},\\"pas un objet\\"]")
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
        // nouvelle lune de référence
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

}
