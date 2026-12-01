package com.loc.benimdunyam.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Kişinin sabit karakteri (Open Peeps parçaları ve renkleri, JSON). Kişi silinince karakteri de silinir.
 * Kişi tablosuna sütun eklenmedi: kişi düzenleme akışı karakteri farkında olmadan ezmesin diye.
 */
@Entity(
    tableName = "person_characters",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PersonCharacterEntity(
    @PrimaryKey val personId: String,
    val specJson: String,
    /** Kullanıcının yazdığı görünüş tarifi (ör. "kısa gri saçlı, bıyıklı"). */
    val description: String?,
    /** manual | random | ai */
    val source: String,
    val updatedAt: Long
)
