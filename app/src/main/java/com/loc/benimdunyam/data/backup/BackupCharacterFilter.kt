package com.loc.benimdunyam.data.backup

import com.google.gson.JsonParser
import com.loc.benimdunyam.data.local.entity.PersonCharacterEntity

/**
 * Yedekteki karakterlerden geri yüklenebilecek olanlar: kişisi yedekte bulunan, kimliği tekil,
 * içeriği okunabilir ve makul boyutlu olanlar. Karakterler isteğe bağlı veri olduğu için
 * hatalı bir karakter yedeğin tamamını reddettirmez.
 */
object BackupCharacterFilter {
    private const val MAX_SPEC_LENGTH = 8_000

    fun restorable(data: BackupData): List<PersonCharacterEntity> =
        restorable(data.people.mapTo(HashSet()) { it.id }, data.characters)

    fun restorable(people: Set<String>, characters: List<PersonCharacterEntity>?): List<PersonCharacterEntity> {
        // Yedek dosyası Gson ile okunduğu için "boş olamaz" alanlar bile bozuk dosyada null gelebilir.
        @Suppress("USELESS_CAST", "SENSELESS_COMPARISON")
        // Liste elemanları da null gelebilir: önce tip olarak null'a izin verip ayıklarız.
        return (characters as List<PersonCharacterEntity?>?).orEmpty()
            .asSequence()
            .filterNotNull()
            .filter { (it.personId as String?) != null && it.personId in people }
            .filter { (it.specJson as String?)?.let { json -> json.length in 2..MAX_SPEC_LENGTH && isJsonObject(json) } == true }
            .filter { (it.source as String?)?.let { src -> src.length <= 20 } == true }
            .filter { (it.description?.length ?: 0) <= 1_000 && it.updatedAt >= 0 }
            .distinctBy { it.personId }
            .toList()
    }

    private fun isJsonObject(text: String): Boolean =
        runCatching { JsonParser.parseString(text).isJsonObject }.getOrDefault(false)

    /**
     * Senkron: katalogdaki karakterlerden bu cihaza uygulanacak olanlar. Kişi bu cihazda
     * yoksa atlanır (kişi bir anıyla gelince sonraki turda uygulanır). Yerel karakter
     * daha yeniyse ya da aynıysa ezilmez (son yazan kazanır, eşitlikte yerel kalır).
     */
    fun toApplyFromSync(
        remote: List<PersonCharacterEntity>,
        localPeople: Set<String>,
        local: Map<String, PersonCharacterEntity>
    ): List<PersonCharacterEntity> = remote.filter { c ->
        c.personId in localPeople && local[c.personId].let { it == null || c.updatedAt > it.updatedAt }
    }
}
