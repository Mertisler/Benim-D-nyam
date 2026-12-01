package com.loc.benimdunyam.data.character

import android.content.Context
import com.google.gson.Gson
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.random.Random

/**
 * Bir kişinin sabit karakteri. Aynı değerler her zaman aynı çizimi verir.
 * Renkler # olmadan 6 haneli onaltılık değerdir. [face] karakterin "dinlenme" ifadesidir;
 * sahnelerde ifade geçici olarak değiştirilir, karakterin kendisi değişmez.
 */
data class CharacterSpec(
    val head: String,
    val face: String,
    val facialHair: String? = null,
    val accessory: String? = null,
    val skin: String,
    val hair: String,
    val clothing: String,
    val version: Int = 1
)

/** assets/characters/open_peeps_v1.json biçimi (tools/karakter-deneme/uretici/disa-aktar.mjs üretir). */
internal data class OpenPeepsData(
    val surum: Int = 1,
    val kaynak: String = "",
    val viewBox: String = "0 0 704 704",
    val cerceve: String = "",
    val parcalar: Map<String, Map<String, String>> = emptyMap(),
    val palet: Map<String, List<String>> = emptyMap()
)

/**
 * Open Peeps (Pablo Stanley, CC0) parça kataloğu: seçenekler, birleştirme ve rastgele karakter.
 * Saf Kotlin; çizim (SVG → resim) [CharacterPictureCache] içindedir.
 */
class OpenPeepsCatalog internal constructor(private val data: OpenPeepsData) {

    val heads: List<String> = data.parcalar["head"].orEmpty().keys.sorted()
    val faces: List<String> = data.parcalar["face"].orEmpty().keys.sorted()
    val facialHairs: List<String> = data.parcalar["facialHair"].orEmpty().keys.sorted()
    val accessories: List<String> = data.parcalar["accessories"].orEmpty().keys.sorted()
    val skinColors: List<String> = data.palet["skin"].orEmpty()
    val hairColors: List<String> = data.palet["hair"].orEmpty()
    val clothingColors: List<String> = data.palet["clothing"].orEmpty()

    /** Saç rengi yalnızca bu başlarda görünür; diğerlerinde saç çizginin parçasıdır (siyah). */
    val hairColorableHeads: Set<String> =
        data.parcalar["head"].orEmpty().filterValues { it.contains("{{hair}}") }.keys

    /** Karakterin dinlenme yüzü olarak uygun ifadeler (öfke/canavar gibi ifadeler hariç). */
    val restingFaces: List<String> = RESTING_FACES.filter { it in faces }

    /** Geçersiz ya da kaldırılmış değerleri en yakın geçerli değere çevirir. */
    fun normalize(spec: CharacterSpec): CharacterSpec = spec.copy(
        head = spec.head.takeIf { it in heads } ?: heads.first(),
        face = spec.face.takeIf { it in faces } ?: (restingFaces.firstOrNull() ?: faces.first()),
        facialHair = spec.facialHair?.takeIf { it in facialHairs },
        accessory = spec.accessory?.takeIf { it in accessories },
        skin = hex(spec.skin) ?: skinColors.first(),
        hair = hex(spec.hair) ?: hairColors.first(),
        clothing = hex(spec.clothing) ?: clothingColors.first()
    )

    /** Karakterin SVG'si. [faceOverride] sahnelerde/canlılıkta geçici ifade içindir. */
    fun svg(spec: CharacterSpec, faceOverride: String? = null): String {
        val s = normalize(spec)
        val face = faceOverride?.takeIf { it in faces } ?: s.face
        val parts = data.parcalar
        return data.cerceve
            .replace("{{head}}", parts["head"]?.get(s.head).orEmpty())
            .replace("{{face}}", parts["face"]?.get(face).orEmpty())
            .replace("{{facialHair}}", s.facialHair?.let { parts["facialHair"]?.get(it) }.orEmpty())
            .replace("{{accessories}}", s.accessory?.let { parts["accessories"]?.get(it) }.orEmpty())
            .replace("{{skin}}", "#${s.skin}")
            .replace("{{clothing}}", "#${s.clothing}")
            .replace("{{hair}}", "#${s.hair}")
    }

    /** Tohuma bağlı rastgele karakter: aynı tohum → aynı karakter (ör. kişi kimliğinden). */
    fun random(seed: Long): CharacterSpec {
        val r = Random(seed)
        return CharacterSpec(
            head = heads.filterNot { it.startsWith("noHair") }.random(r),
            face = restingFaces.random(r),
            facialHair = if (r.nextInt(100) < 20) facialHairs.random(r) else null,
            accessory = if (r.nextInt(100) < 20) accessories.filter { it.startsWith("glasses") }.random(r) else null,
            skin = skinColors.random(r),
            hair = hairColors.take(6).random(r),
            clothing = clothingColors.random(r)
        )
    }

    companion object {
        const val ASSET_PATH = "characters/open_peeps_v1.json"
        const val BLINK_FACE = "eyesClosed"
        const val LICENSE = "Karakter çizimleri: Open Peeps, Pablo Stanley — CC0 1.0"

        private val RESTING_FACES = listOf(
            "smile", "calm", "cute", "smileBig", "lovingGrin1", "lovingGrin2", "explaining", "serious",
            "cheeky", "solemn", "driven", "smileTeethGap", "eatingHappy", "blank", "old", "tired", "awe", "concerned"
        )
        private val HEX = Regex("^[0-9a-fA-F]{6}$")
        private fun hex(value: String?): String? = value?.removePrefix("#")?.takeIf { HEX.matches(it) }?.lowercase()

        fun parse(input: InputStream): OpenPeepsCatalog =
            InputStreamReader(input, Charsets.UTF_8).use { OpenPeepsCatalog(Gson().fromJson(it, OpenPeepsData::class.java)) }

        @Volatile private var instance: OpenPeepsCatalog? = null

        /** Uygulama içinde tek kopya; ilk çağrıda varlık dosyasından okunur (~250 KB). */
        fun get(context: Context): OpenPeepsCatalog =
            instance ?: synchronized(this) {
                instance ?: context.applicationContext.assets.open(ASSET_PATH).use(::parse).also { instance = it }
            }
    }
}
