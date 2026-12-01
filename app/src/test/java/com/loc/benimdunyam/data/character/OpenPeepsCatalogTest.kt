package com.loc.benimdunyam.data.character

import android.app.Application
import com.caverock.androidsvg.SVG
import com.loc.benimdunyam.feature.character.CharacterAiMapper
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Karakter kataloğu: varlık dosyası, birleştirme, tutarlılık ve yapay zekâ eşlemesi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class OpenPeepsCatalogTest {

    private val catalog = File("src/main/assets/${OpenPeepsCatalog.ASSET_PATH}").inputStream().use(OpenPeepsCatalog::parse)

    private val annem = CharacterSpec(
        head = "grayBun", face = "lovingGrin1", accessory = "glasses",
        skin = "ffdbb4", hair = "e8e1e1", clothing = "e78276"
    )

    @Test
    fun katalogBeklenenParcalariIcerir() {
        assertEquals(48, catalog.heads.size)
        assertEquals(30, catalog.faces.size)
        assertEquals(16, catalog.facialHairs.size)
        assertEquals(8, catalog.accessories.size)
        assertTrue("hijab" in catalog.heads)
        assertTrue("turban" in catalog.heads)
        assertTrue("grayBun" in catalog.heads)
        assertTrue(OpenPeepsCatalog.BLINK_FACE in catalog.faces)
        assertTrue(catalog.restingFaces.isNotEmpty() && "monster" !in catalog.restingFaces)
        assertTrue(catalog.hairColorableHeads.isNotEmpty())
        assertEquals(5, catalog.skinColors.size)
    }

    @Test
    fun svgTumYerTutuculariDoldurulurVeGecerliSvgOlur() {
        val svg = catalog.svg(annem)
        assertFalse(svg.contains("{{"))
        assertTrue(svg.contains("#ffdbb4"))
        assertTrue(svg.contains("#e78276"))
        // AndroidSVG ayrıştırabiliyor (telefondaki çizimle aynı kütüphane).
        val parsed = SVG.getFromString(svg)
        assertEquals("0 0 704 704", parsed.documentViewBox.let { "${it.left.toInt()} ${it.top.toInt()} ${it.width().toInt()} ${it.height().toInt()}" })
    }

    @Test
    fun ayniParametrelerAyniCizimFarkliIfadeFarkliYuz() {
        assertEquals(catalog.svg(annem), catalog.svg(annem.copy()))
        assertNotEquals(catalog.svg(annem), catalog.svg(annem, OpenPeepsCatalog.BLINK_FACE))
        // Geçersiz ifade verilirse dinlenme yüzü kullanılır.
        assertEquals(catalog.svg(annem), catalog.svg(annem, "yok-boyle-bir-ifade"))
    }

    @Test
    fun gecersizDegerlerDuzeltilir() {
        val n = catalog.normalize(CharacterSpec("bilinmeyen", "x", "y", "z", "renk", "#E8E1E1", "1234567"))
        assertTrue(n.head in catalog.heads)
        assertTrue(n.face in catalog.restingFaces)
        assertNull(n.facialHair)
        assertNull(n.accessory)
        assertEquals(catalog.skinColors.first(), n.skin)
        assertEquals("e8e1e1", n.hair)
        assertEquals(catalog.clothingColors.first(), n.clothing)
    }

    @Test
    fun rastgeleTohumaBagli() {
        assertEquals(catalog.random(42), catalog.random(42))
        assertTrue((1L..20L).map(catalog::random).toSet().size > 10)
        val r = catalog.random(7)
        assertEquals(r, catalog.normalize(r))
    }

    @Test
    fun yapayZekaCevabiKarakteraCevrilir() {
        val spec = CharacterAiMapper.toSpec(mapOf(
            "head" to "hijab", "face" to "smile", "facialHair" to "yok", "accessory" to "glasses2",
            "skin" to "edb98a", "hair" to "2c1b18", "clothing" to "9ddadb"
        ), catalog)
        assertEquals("hijab", spec.head)
        assertNull(spec.facialHair)
        assertEquals("glasses2", spec.accessory)
        // Bozuk cevap da geçerli bir karaktere düşer.
        val broken = CharacterAiMapper.toSpec(mapOf("head" to 5, "accessory" to "yok"), catalog)
        assertEquals(broken, catalog.normalize(broken))
        // Sunucuya gönderilen seçenekler katalogla aynı.
        assertEquals(catalog.heads, CharacterAiMapper.options(catalog)["head"])
    }
}
