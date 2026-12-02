package com.loc.benimdunyam.data.backup

import com.google.gson.Gson
import com.loc.benimdunyam.data.local.entity.PersonCharacterEntity
import com.loc.benimdunyam.data.local.entity.PersonEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Yedekteki karakterler: geçerliler geri yüklenir, bozuk/sahipsiz olanlar atlanır; eski yedek açılır. */
class BackupCharacterFilterTest {

    private fun data(vararg characters: PersonCharacterEntity) = BackupData(
        journals = emptyList(),
        people = listOf(PersonEntity("p1", "Ayşe", null, 1, 1), PersonEntity("p2", "Mehmet", null, 1, 1)),
        mentions = emptyList(), seasons = emptyList(), episodes = emptyList(), specialMemories = emptyList(),
        characters = characters.toList()
    )

    private fun c(id: String, json: String = "{\"head\":\"bun\"}", source: String = "manual") =
        PersonCharacterEntity(id, json, null, source, 5)

    @Test
    fun gecerliKarakterlerKalirBozukVeSahipsizlerAtlanir() {
        val result = BackupCharacterFilter.restorable(data(
            c("p1"),
            c("yok-boyle-kisi"),
            c("p2", json = "bozuk json"),
            c("p2", json = "[1,2]"),
            c("p1", json = "{\"head\":\"short1\"}")   // aynı kişi ikinci kez
        ))
        assertEquals(listOf("p1"), result.map { it.personId })
        assertEquals("{\"head\":\"bun\"}", result.single().specJson)
    }

    @Test
    fun eskiYedekteKarakterAlaniYoksaBosListe() {
        // Eski uygulamanın ürettiği JSON: "characters" alanı hiç yok.
        val json = """{"version":2,"exportTimestamp":1,"journals":[],"people":[],"mentions":[],
            "seasons":[],"episodes":[],"specialMemories":[]}"""
        val old = Gson().fromJson(json, BackupData::class.java)
        assertNull(old.characters)
        assertTrue(BackupCharacterFilter.restorable(old).isEmpty())
    }

    @Test
    fun alanlariNullGelenBozukKayitCokertmez() {
        val json = """{"version":2,"exportTimestamp":1,"journals":[],"people":[{"id":"p1","name":"A","createdAt":1,"updatedAt":1}],
            "mentions":[],"seasons":[],"episodes":[],"specialMemories":[],
            "characters":[{"personId":"p1"},null,{"personId":"p1","specJson":"{}","source":"ai","updatedAt":3}]}"""
        val parsed = Gson().fromJson(json, BackupData::class.java)
        assertEquals(listOf("p1"), BackupCharacterFilter.restorable(parsed).map { it.personId })
    }

    @Test
    fun senkrondaYeniOlanKazanirKisiYoksaAtlanir() {
        val remote = listOf(
            PersonCharacterEntity("p1", "{}", null, "ai", 20),      // yerelden yeni → uygulanır
            PersonCharacterEntity("p2", "{}", null, "ai", 5),       // yerel daha yeni → atlanır
            PersonCharacterEntity("p3", "{}", null, "ai", 99),      // yerelde karakter yok → uygulanır
            PersonCharacterEntity("p4", "{}", null, "ai", 99),      // kişi bu cihazda yok → atlanır
            PersonCharacterEntity("p5", "{}", null, "ai", 10)       // eşit → yerel kalır
        )
        val local = mapOf(
            "p1" to PersonCharacterEntity("p1", "{}", null, "manual", 10),
            "p2" to PersonCharacterEntity("p2", "{}", null, "manual", 50),
            "p5" to PersonCharacterEntity("p5", "{}", null, "manual", 10)
        )
        val result = BackupCharacterFilter.toApplyFromSync(remote, setOf("p1", "p2", "p3", "p5"), local)
        assertEquals(listOf("p1", "p3"), result.map { it.personId })
    }
}
