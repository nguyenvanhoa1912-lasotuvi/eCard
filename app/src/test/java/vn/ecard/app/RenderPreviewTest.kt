package vn.ecard.app

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.ecard.app.data.Lang
import vn.ecard.app.data.Occasion
import vn.ecard.app.data.PhraseLibrary
import vn.ecard.app.render.CardFont
import vn.ecard.app.render.CardFonts
import vn.ecard.app.render.CardRenderer
import vn.ecard.app.render.CardSpec
import vn.ecard.app.render.ThemeFrames
import java.io.File
import java.io.FileOutputStream

/** Vẽ thử toàn bộ khung chủ đề ra PNG để kiểm tra bố cục (chạy trên GitHub Actions). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderPreviewTest {

    @Test
    fun renderAllFrames() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CardFonts.init(ctx)
        val out = File("build/previews").apply { mkdirs() }
        val occs = listOf(Occasion.TET, Occasion.BIRTHDAY, Occasion.WEDDING, Occasion.LONGEVITY, Occasion.CONDOLENCE, Occasion.MID_AUTUMN, Occasion.CHRISTMAS, Occasion.NEW_YEAR)
        for (o in occs) {
            val ph = PhraseLibrary.byOccasion(o).first()
            for (f in 1..ThemeFrames.labels(o).size) {
                val font = listOf(CardFont.SERIF, CardFont.CALLI_BOLD, CardFont.CALLI_LIGHT, CardFont.CALLI_BRUSH, CardFont.CALLI_ROYAL, CardFont.CALLI_CLASSIC, CardFont.CALLI_SLIM, CardFont.CALLI_SWIRL)[(o.ordinal + f) % 4]
                val spec = CardSpec(
                    occasion = o, frame = f,
                    langs = listOf(Lang.VI, Lang.ZH),
                    message = Lang.values().associateWith { ph.text.get(it) },
                    signature = "Gia đình Hòa",
                    font = font,
                    bigWord = if (f == 1 && (o == Occasion.TET || o == Occasion.LONGEVITY)) (if (o == Occasion.TET) "Phúc" else "Thọ") else ""
                )
                val bmp = CardRenderer.render(spec, 0.5f)
                FileOutputStream(File(out, "${o.ordinal.toString().padStart(2, '0')}_${o.name}_$f.png")).use {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    @Test
    fun renderRemoteFrames() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        // Giả lập khung đã tải: chép docs/frames vào bộ nhớ app trước khi khởi tạo.
        val src = File("../docs/frames")
        val dst = File(ctx.filesDir, "rframes").apply { mkdirs() }
        src.listFiles()?.forEach { it.copyTo(File(dst, it.name), overwrite = true) }
        CardFonts.init(ctx)
        val out = File("build/previews").apply { mkdirs() }
        val ids = org.json.JSONObject(File(src, "index.json").readText()).getJSONArray("frames")
        for (o in listOf(Occasion.CHRISTMAS, Occasion.NEW_YEAR)) {
            val ph = PhraseLibrary.byOccasion(o).first()
            val n = vn.ecard.app.render.ImageFrames.list(o, java.time.LocalDate.of(2026, 12, 20)).count { it.remote }
            for (f in 1..n) {
                val spec = CardSpec(occasion = o, frame = f, langs = listOf(Lang.VI, Lang.EN),
                    message = Lang.values().associateWith { ph.text.get(it) }, signature = "Gia đình Hòa",
                    font = CardFont.CALLI_CLASSIC)
                FileOutputStream(File(out, "96_R_${o.name}_${f.toString().padStart(2, '0')}.png")).use {
                    CardRenderer.render(spec, 0.5f).compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
        check(ids.length() > 0)
    }

    @Test
    fun renderStamp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CardFonts.init(ctx)
        val out = File("build/previews").apply { mkdirs() }
        val cases = listOf(Occasion.CHRISTMAS to 1, Occasion.NEW_YEAR to 6, Occasion.TET to 1, Occasion.CONDOLENCE to 1)
        for ((i, c) in cases.withIndex()) {
            val (o, f) = c
            val ph = PhraseLibrary.byOccasion(o).first()
            val spec = CardSpec(occasion = o, frame = f, langs = listOf(Lang.VI),
                message = Lang.values().associateWith { ph.text.get(it) }, signature = "Gia đình Hòa")
            val bmp = vn.ecard.app.ui.Branding.stamp(CardRenderer.render(spec, 1f), o.solemn)
            FileOutputStream(File(out, "97_STAMP_${i + 1}_${o.name}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun renderMovedText() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CardFonts.init(ctx)
        val out = File("build/previews").apply { mkdirs() }
        val ph = PhraseLibrary.byOccasion(Occasion.CHRISTMAS).first()
        val spec = CardSpec(occasion = Occasion.CHRISTMAS, frame = 6, langs = listOf(Lang.VI),
            message = Lang.values().associateWith { ph.text.get(it) }, signature = "Gia đình Hòa",
            font = CardFont.CALLI_CLASSIC, offX = 0.05f, offY = 0.08f, zoom = 1.2f)
        FileOutputStream(File(out, "98_MOVED.png")).use { CardRenderer.render(spec, 0.5f).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderNewFonts() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CardFonts.init(ctx)
        val out = File("build/previews").apply { mkdirs() }
        val cases = listOf(
            CardFont.HAND_SOFT to Occasion.BIRTHDAY, CardFont.HAND_BOLD to Occasion.TET,
            CardFont.BRUSH_CAPS to Occasion.LONGEVITY, CardFont.HAND_GUIDES to Occasion.WEDDING,
            CardFont.CALLI_BOLD to Occasion.TET, CardFont.CALLI_LIGHT to Occasion.BIRTHDAY,
            CardFont.CALLI_BRUSH to Occasion.LONGEVITY, CardFont.CALLI_ROYAL to Occasion.WEDDING,
            CardFont.CALLI_CLASSIC to Occasion.CHRISTMAS, CardFont.CALLI_SLIM to Occasion.MID_AUTUMN,
            CardFont.CALLI_SWIRL to Occasion.NEW_YEAR
        )
        for ((i, c) in cases.withIndex()) {
            val (font, o) = c
            val ph = PhraseLibrary.byOccasion(o).first()
            val spec = CardSpec(
                occasion = o, frame = 1 + i % 3, langs = listOf(Lang.VI),
                message = Lang.values().associateWith { ph.text.get(it) },
                signature = "Ước nguyện – Gia đình Hòa", font = font,
                bigWord = if (font == CardFont.BRUSH_CAPS) "Thọ" else ""
            )
            val bmp = CardRenderer.render(spec, 0.5f)
            FileOutputStream(File(out, "99_FONT_${i + 1}_${font.name}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
