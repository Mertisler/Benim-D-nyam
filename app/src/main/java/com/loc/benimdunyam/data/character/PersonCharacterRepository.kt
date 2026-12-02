package com.loc.benimdunyam.data.character

import com.google.gson.Gson
import com.loc.benimdunyam.data.backup.BackupWriteCoordinator
import com.loc.benimdunyam.data.local.dao.PersonCharacterDao
import com.loc.benimdunyam.data.local.entity.PersonCharacterEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

enum class CharacterSource(val wire: String) {
    MANUAL("manual"), RANDOM("random"), AI("ai");

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: MANUAL
    }
}

data class PersonCharacter(
    val personId: String,
    val spec: CharacterSpec,
    val description: String?,
    val source: CharacterSource,
    val updatedAt: Long
)

/** Kişilerin sabit karakterleri. Yazımlar yedekleme kilidine katılır (diğer depolar gibi). */
@Singleton
class PersonCharacterRepository @Inject constructor(
    private val dao: PersonCharacterDao,
    private val writeCoordinator: BackupWriteCoordinator,
    private val catalogFreshness: com.loc.benimdunyam.data.sync.work.SyncCatalogFreshness,
    private val auth: com.google.firebase.auth.FirebaseAuth
) {
    /** Karakter değişince şifreli ilişki kataloğu bir sonraki eşitlemede yeniden gönderilir. */
    private fun markCatalogStale() {
        auth.currentUser?.uid?.let { uid -> runCatching { catalogFreshness.markStale(uid) } }
    }

    private val gson = Gson()

    private fun PersonCharacterEntity.toModel(): PersonCharacter? = runCatching {
        PersonCharacter(personId, gson.fromJson(specJson, CharacterSpec::class.java), description, CharacterSource.from(source), updatedAt)
    }.getOrNull()?.takeIf { it.spec.head.isNotBlank() }

    fun observe(personId: String): Flow<PersonCharacter?> =
        dao.observe(personId).map { it?.toModel() }.flowOn(Dispatchers.IO)

    /** kişi kimliği → karakter (listelerde ve anı etiketlerinde). */
    fun observeAll(): Flow<Map<String, CharacterSpec>> =
        dao.observeAll().map { rows -> rows.mapNotNull { it.toModel() }.associate { it.personId to it.spec } }.flowOn(Dispatchers.IO)

    suspend fun save(
        personId: String,
        spec: CharacterSpec,
        description: String?,
        source: CharacterSource,
        now: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        require(personId.isNotBlank()) { "Kişi kimliği boş olamaz." }
        writeCoordinator.withRegularWrite {
            dao.upsert(
                PersonCharacterEntity(
                    personId = personId,
                    specJson = gson.toJson(spec),
                    description = description?.trim()?.take(MAX_DESCRIPTION)?.takeIf(String::isNotEmpty),
                    source = source.wire,
                    updatedAt = now
                )
            )
        }
        markCatalogStale()
    }

    suspend fun delete(personId: String) = withContext(Dispatchers.IO) {
        writeCoordinator.withRegularWrite { dao.delete(personId) }
        markCatalogStale()
    }

    companion object {
        const val MAX_DESCRIPTION = 500
    }
}
