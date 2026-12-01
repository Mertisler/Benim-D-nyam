package com.loc.benimdunyam.data.character

import android.graphics.Picture
import android.util.LruCache
import com.caverock.androidsvg.SVG

/**
 * SVG → Picture dönüşümü ve önbelleği. Picture vektör olarak kalır; her boyutta net çizilir.
 * Listelerde aynı karakter tekrar tekrar ayrıştırılmasın diye son kullanılanlar saklanır.
 */
object CharacterPictureCache {
    private const val SIZE = 704
    private val cache = LruCache<String, Picture>(96)

    private fun key(spec: CharacterSpec, face: String?) =
        listOf(spec.head, face ?: spec.face, spec.facialHair, spec.accessory, spec.skin, spec.hair, spec.clothing, spec.version)
            .joinToString("|")

    /** Ana iş parçacığında çağırmayın (ilk çizim ayrıştırma içerir). */
    fun picture(catalog: OpenPeepsCatalog, spec: CharacterSpec, face: String? = null): Picture {
        val k = key(spec, face)
        cache.get(k)?.let { return it }
        val svg = SVG.getFromString(catalog.svg(spec, face))
        svg.documentWidth = SIZE.toFloat()
        svg.documentHeight = SIZE.toFloat()
        return svg.renderToPicture(SIZE, SIZE).also { cache.put(k, it) }
    }

    const val PICTURE_SIZE = SIZE
}
