package vn.ecard.app.render

import android.graphics.Bitmap

/** Bố cục tranh thư pháp. */
enum class PaintLayout(val label: String, val icon: String) {
    VN_FLOW("Thư pháp Việt", "🖌️"),
    VN_STEP("Thư pháp bậc thang", "🌸"),
    HAN_VERTICAL("Hán tự viết dọc", "🏯")
}

/** Họa tiết thủy mặc. */
enum class Motif(val label: String) {
    BAMBOO_BOAT("Tre · thuyền"),
    PLUM("Mai đỏ"),
    PEACH("Đào hồng"),
    LOTUS("Sen"),
    PINE_MOUNTAIN("Tùng · núi"),
    MOON("Trăng · núi"),
    NONE("Không họa tiết")
}

/** Nền tranh. */
enum class Paper(val label: String) {
    RICE("Giấy dó"),
    WHITE("Giấy trắng"),
    STONE("Bia đá"),
    DARK("Nền đậm")
}

/** Màu mực. */
enum class Ink(val label: String, val hex: String, val onDark: String) {
    BLACK("Mực đen", "#1E1A16", "#F3EEDF"),
    CINNABAR("Son đỏ", "#C0501E", "#FF8A50"),
    RED("Đỏ thắm", "#A31515", "#EF5350"),
    GOLD("Vàng kim", "#9C7424", "#E8C25A")
}

data class PaintingSpec(
    val layout: PaintLayout = PaintLayout.VN_FLOW,
    val motif: Motif = Motif.BAMBOO_BOAT,
    val paper: Paper = Paper.RICE,
    /** Chữ lớn. Bố cục bậc thang: nhiều cụm cách nhau bằng dấu "/". */
    val headline: String = "Tri Ân",
    /** Các dòng chữ nhỏ (xuống dòng = dòng mới). Bậc thang: nhóm cách nhau bằng dòng trống. */
    val body: String = "",
    /** Dòng ghi nguồn hoặc ký tên nhỏ. */
    val source: String = "",
    val seal: String = "福",
    val headInk: Ink = Ink.CINNABAR,
    val bodyInk: Ink = Ink.BLACK,
    val headFont: CardFont = CardFont.CALLI_BOLD,
    val bodyFont: CardFont = CardFont.CALLI_BRUSH,
    val textScale: Float = 1f,
    val aspect: Aspect = Aspect.PORTRAIT,
    val photo: Bitmap? = null,
    val photoDim: Float = 0.25f,
    /** Tranh nền vẽ sẵn (1..n). 0 = nền trơn + họa tiết tự vẽ. */
    val scene: Int = 1,
    /** Dịch khối chữ (tỉ lệ theo chiều rộng / chiều cao tranh) và phóng to khối chữ. */
    val offX: Float = 0f,
    val offY: Float = 0f,
    val zoom: Float = 1f
)

/** Tranh nền thủy mặc vẽ sẵn (assets/paintings), khổ 4:5, có vùng để chữ riêng. */
class PaintScene(val id: Int, val label: String, val l: Float, val t: Float, val r: Float, val b: Float)

object PaintScenes {
    val all = listOf(
        PaintScene(1, "Mai đỏ · trăng", 0.08f, 0.10f, 0.76f, 0.70f),
        PaintScene(2, "Mộc lan · sơn thủy", 0.09f, 0.05f, 0.70f, 0.50f),
        PaintScene(3, "Trúc · mặt trời", 0.24f, 0.07f, 0.90f, 0.74f),
        PaintScene(4, "Sen trắng", 0.08f, 0.06f, 0.92f, 0.68f),
        PaintScene(5, "Hạc · tùng", 0.07f, 0.10f, 0.66f, 0.70f),
        PaintScene(6, "Cá chép · sen", 0.10f, 0.08f, 0.88f, 0.55f),
        PaintScene(7, "Mai trắng · chim", 0.52f, 0.30f, 0.94f, 0.94f),
        PaintScene(8, "Thuyền · tùng", 0.07f, 0.05f, 0.93f, 0.46f),
        PaintScene(9, "Sen hồng", 0.32f, 0.05f, 0.93f, 0.60f),
        PaintScene(10, "Mã đáo thành công", 0.09f, 0.07f, 0.91f, 0.57f),
        PaintScene(11, "Hỷ thước · mai", 0.09f, 0.08f, 0.91f, 0.50f),
        PaintScene(12, "Mai vàng · trăng", 0.07f, 0.07f, 0.93f, 0.68f),
        PaintScene(13, "Sơn thủy · thác", 0.07f, 0.06f, 0.93f, 0.68f),
        PaintScene(14, "Trúc · chim sẻ", 0.10f, 0.08f, 0.90f, 0.47f)
    )
    fun get(id: Int) = all.firstOrNull { it.id == id }

    private var assets: android.content.res.AssetManager? = null
    private val cache = object : android.util.LruCache<String, Bitmap>(40 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    fun init(ctx: android.content.Context) { if (assets == null) assets = ctx.applicationContext.assets }

    fun bitmap(id: Int, thumb: Boolean = false, sample: Int = 1): Bitmap? {
        val am = assets ?: return null
        val name = "paintings/scene_%02d%s.jpg".format(id, if (thumb) "_t" else "")
        val key = "$name@$sample"
        cache.get(key)?.let { return it }
        return runCatching {
            am.open(name).use { android.graphics.BitmapFactory.decodeStream(it, null,
                android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) }
        }.getOrNull()?.also { cache.put(key, it) }
    }
}

/** Mẫu có sẵn: chữ + bố cục + họa tiết gợi ý. */
data class PaintPreset(
    val name: String,
    val layout: PaintLayout,
    val headline: String,
    val body: String,
    val source: String,
    val motif: Motif,
    val paper: Paper,
    val seal: String,
    val headInk: Ink = Ink.BLACK,
    val scene: Int = 1
) {
    fun toSpec(old: PaintingSpec? = null): PaintingSpec {
        val base = old ?: PaintingSpec()
        return base.copy(
            layout = layout, headline = headline, body = body, source = source,
            motif = motif, paper = paper, seal = seal, headInk = headInk,
            photo = null, scene = scene, offX = 0f, offY = 0f, zoom = 1f
        )
    }
}

/**
 * Kho câu thư pháp. Gồm ca dao, tục ngữ, thành ngữ, cổ văn đã hết bản quyền
 * và các câu do eCard tự soạn. Không dùng thơ có bản quyền của người khác.
 */
object PaintPresets {
    val all: List<PaintPreset> = listOf(
        // ── Thư pháp Việt ──
        PaintPreset("Tri Ân thầy cô", PaintLayout.VN_FLOW, "Tri Ân",
            "Ơn thầy như biển rộng,\ndìu con qua sóng gió,\ntừng nét chữ dịu dàng,\ntheo con suốt cuộc đời…", "", Motif.BAMBOO_BOAT, Paper.RICE, "師", Ink.CINNABAR, scene = 3),
        PaintPreset("Không thầy đố mày làm nên", PaintLayout.VN_FLOW, "Thầy",
            "Không thầy đố mày làm nên.\nMột chữ cũng là thầy,\nnửa chữ cũng là thầy.", "Tục ngữ", Motif.PINE_MOUNTAIN, Paper.RICE, "師", Ink.CINNABAR, scene = 5),
        PaintPreset("Chữ Hiếu", PaintLayout.VN_FLOW, "Hiếu",
            "Công cha như núi Thái Sơn,\nnghĩa mẹ như nước trong nguồn chảy ra.\nMột lòng thờ mẹ kính cha,\ncho tròn chữ hiếu mới là đạo con.", "Ca dao", Motif.PINE_MOUNTAIN, Paper.RICE, "孝", scene = 13),
        PaintPreset("Chữ Mẹ", PaintLayout.VN_FLOW, "Mẹ",
            "Mẹ là dòng sông hiền,\nlặng lẽ chảy qua đời con,\nbồi đắp từng mùa thương,\nchẳng một lời kể công.", "", Motif.LOTUS, Paper.RICE, "母", Ink.RED, scene = 4),
        PaintPreset("Chữ Tâm", PaintLayout.VN_FLOW, "Tâm",
            "Tâm an thì vạn sự an,\nlòng thanh thì cảnh cũng nhàn.\nGiữ tâm như nước mùa thu,\ntrong veo soi bóng trăng vàng.", "", Motif.LOTUS, Paper.RICE, "心", scene = 9),
        PaintPreset("Chữ Nhẫn", PaintLayout.VN_FLOW, "Nhẫn",
            "Một điều nhịn,\nchín điều lành.\nLặng một chút, biển trời yên,\nlùi một bước, lòng thênh thang.", "Tục ngữ", Motif.BAMBOO_BOAT, Paper.RICE, "忍", scene = 14),
        PaintPreset("An Nhiên", PaintLayout.VN_FLOW, "An Nhiên",
            "Sống chậm lại một chút,\nthương mình nhiều hơn một chút,\nbuông bớt những muộn phiền,\nđể lòng nhẹ như mây.", "", Motif.MOON, Paper.RICE, "安", scene = 2),
        PaintPreset("Gia Đình", PaintLayout.VN_FLOW, "Gia Đình",
            "Gia hòa vạn sự hưng.\nNhà là nơi để về,\ncó bữa cơm ấm áp,\ncó nụ cười yêu thương.", "", Motif.PEACH, Paper.RICE, "家", Ink.RED, scene = 6),
        PaintPreset("Uống nước nhớ nguồn", PaintLayout.VN_FLOW, "Nhớ Nguồn",
            "Uống nước nhớ nguồn,\năn quả nhớ kẻ trồng cây.\nCây có cội, nước có nguồn,\ncon người có tổ có tông.", "Tục ngữ – Ca dao", Motif.BAMBOO_BOAT, Paper.RICE, "源", scene = 8),
        PaintPreset("Có công mài sắt", PaintLayout.VN_FLOW, "Kiên Trì",
            "Có công mài sắt,\ncó ngày nên kim.\nNước chảy đá mòn,\nchí bền ắt thành.", "Tục ngữ", Motif.PINE_MOUNTAIN, Paper.WHITE, "志", scene = 10),

        // ── Thư pháp bậc thang ──
        PaintPreset("Xuân – Phúc", PaintLayout.VN_STEP, "Xuân / Phúc",
            "về an khang\nnhà sum họp\n\nđầy muôn lối\nlộc đến\ntrăm nhà", "", Motif.PLUM, Paper.WHITE, "春", scene = 1),
        PaintPreset("Phúc – Lộc – Thọ", PaintLayout.VN_STEP, "Phúc / Lộc / Thọ",
            "như Đông Hải\n\ntheo xuân về\n\ntựa Nam Sơn", "", Motif.PLUM, Paper.WHITE, "福", Ink.RED, scene = 12),
        PaintPreset("Tết – An – Vui", PaintLayout.VN_STEP, "Tết / An",
            "đến muôn nhà\nhoa đào nở\n\nkhang thịnh vượng\nvạn sự như ý", "", Motif.PEACH, Paper.RICE, "吉", scene = 11),
        PaintPreset("Hoa – Xuân", PaintLayout.VN_STEP, "Hoa / Xuân",
            "khai phú quý\nsắc thắm tươi\n\nvề đất nước\nlòng người vui", "", Motif.PLUM, Paper.WHITE, "春", Ink.RED, scene = 14),

        // ── Hán tự viết dọc (cổ văn đã hết bản quyền) ──
        PaintPreset("寧靜致遠", PaintLayout.HAN_VERTICAL, "寧靜致遠",
            "夫君子之行，靜以修身，儉以養德。非淡泊無以明志，非寧靜無以致遠。", "諸葛亮《誡子書》", Motif.PINE_MOUNTAIN, Paper.STONE, "靜", scene = 2),
        PaintPreset("上善若水", PaintLayout.HAN_VERTICAL, "上善若水",
            "上善若水。水善利萬物而不爭，處眾人之所惡，故幾於道。", "老子《道德經》", Motif.MOON, Paper.STONE, "水", scene = 13),
        PaintPreset("厚德載物", PaintLayout.HAN_VERTICAL, "厚德載物",
            "天行健，君子以自強不息；地勢坤，君子以厚德載物。", "《周易》", Motif.PINE_MOUNTAIN, Paper.RICE, "德", scene = 5),
        PaintPreset("知足常樂", PaintLayout.HAN_VERTICAL, "知足常樂",
            "知人者智，自知者明。勝人者有力，自勝者強。知足者富。", "老子《道德經》", Motif.LOTUS, Paper.RICE, "樂", scene = 4),
        PaintPreset("學而時習", PaintLayout.HAN_VERTICAL, "學而時習",
            "學而時習之，不亦說乎？有朋自遠方來，不亦樂乎？", "《論語》", Motif.BAMBOO_BOAT, Paper.RICE, "學", scene = 7),
        PaintPreset("家和萬事興", PaintLayout.HAN_VERTICAL, "家和萬事興",
            "家和萬事興，福壽康寧。", "Thành ngữ", Motif.PEACH, Paper.DARK, "家", Ink.GOLD, scene = 6),
        PaintPreset("福壽康寧", PaintLayout.HAN_VERTICAL, "福壽康寧",
            "福如東海，壽比南山。", "Thành ngữ", Motif.PINE_MOUNTAIN, Paper.DARK, "壽", Ink.GOLD, scene = 10)
    )

    fun byLayout(l: PaintLayout) = all.filter { it.layout == l }
}
