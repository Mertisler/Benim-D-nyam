package com.loc.benimdunyam.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.loc.benimdunyam.data.local.entity.PersonCharacterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonCharacterDao {
    @Query("SELECT * FROM person_characters WHERE personId = :personId LIMIT 1")
    fun observe(personId: String): Flow<PersonCharacterEntity?>

    @Query("SELECT * FROM person_characters")
    fun observeAll(): Flow<List<PersonCharacterEntity>>

    @Query("SELECT * FROM person_characters")
    suspend fun getAll(): List<PersonCharacterEntity>

    @Query("SELECT * FROM person_characters WHERE personId = :personId LIMIT 1")
    suspend fun get(personId: String): PersonCharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PersonCharacterEntity)

    @Query("DELETE FROM person_characters WHERE personId = :personId")
    suspend fun delete(personId: String)
}
