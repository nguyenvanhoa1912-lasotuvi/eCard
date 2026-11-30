package vn.ecard.app.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import vn.ecard.app.data.Occasion
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * Khung thiệp dạng ảnh (vẽ sẵn, khổ 4:5 = 1080×1350) nằm trong assets/frames.
 * Mỗi khung khai báo vùng đặt chữ (tỉ lệ theo ảnh), màu chữ, có ẩn tiêu đề không
 * (khi ảnh đã in sẵn tiêu đề) và ngày hết hạn (khung in sẵn năm).
 */
object ImageFrames {

    class Entry(
        val file: String,
        val label: String,
        val occasions: Set<Occasion>,
        /** Vùng chữ: trái, trên, phải, dưới — tỉ lệ 0..1 theo ảnh 4:5. */
        val area: RectF,
        val title: String,
        val body: String,
        val ornament: String,
        val divider: CardStyle = CardStyle.WEST_CLASSIC,
        val hideTitle: Boolean = false,
        val expires: LocalDate? = null
    )

    private val NY_END: LocalDate = LocalDate.of(2027, 1, 31)
    private val XMAS = setOf(Occasion.CHRISTMAS)
    private val NY = setOf(Occasion.NEW_YEAR)
    private val TET = setOf(Occasion.TET)

    private val ALL = listOf(
        // ── Giáng Sinh ──
        Entry("noel_01", "Ông già Noel", XMAS, RectF(0.25f, 0.12f, 0.86f, 0.61f), "#962228", "#2D4A2E", "#B08A3E"),
        Entry("noel_02", "Người tuyết", XMAS, RectF(0.17f, 0.12f, 0.83f, 0.53f), "#962228", "#2D4A2E", "#B08A3E"),
        Entry("noel_03", "Cây thông · quà", XMAS, RectF(0.28f, 0.11f, 0.87f, 0.60f), "#962228", "#2D4A2E", "#B08A3E"),
        Entry("noel_04", "Thông · nến", XMAS, RectF(0.27f, 0.12f, 0.86f, 0.60f), "#962228", "#2D4A2E", "#B08A3E"),
        Entry("noel_05", "Xe tuần lộc", XMAS, RectF(0.15f, 0.12f, 0.85f, 0.58f), "#962228", "#2D4A2E", "#B08A3E"),
        // ── Năm mới dương lịch (in sẵn 2027) ──
        Entry("ny_01", "Đỏ · 2027", NY, RectF(0.21f, 0.19f, 0.73f, 0.59f), "#B01E23", "#6E1A1A", "#C9A24E", expires = NY_END),
        Entry("ny_02", "Trắng vàng · 2027", NY, RectF(0.21f, 0.19f, 0.73f, 0.59f), "#A8781F", "#5E4A22", "#C9A24E", expires = NY_END),
        Entry("ny_03", "Kim tuyến · 2027", NY, RectF(0.15f, 0.34f, 0.85f, 0.69f), "#9C7424", "#5E4A22", "#C9A24E", hideTitle = true, expires = NY_END),
        Entry("ny_04", "Pháo hoa hồng", NY, RectF(0.16f, 0.28f, 0.84f, 0.67f), "#B5524A", "#7A4A40", "#C9A24E", hideTitle = true, expires = NY_END),
        // ── Tết Nguyên Đán ──
        Entry("tet_01", "Hoa mai thủy mặc", TET, RectF(0.14f, 0.17f, 0.86f, 0.73f), "#B3201F", "#5A2A1E", "#C0392B", CardStyle.EAST_MODERN)
    )

    private var assets: AssetManager? = null
    private val cache = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun init(ctx: android.content.Context) {
        if (assets == null) assets = ctx.applicationContext.assets
    }

    /** Các khung còn hiệu lực của một dịp (khung in năm cũ tự ẩn). */
    fun list(o: Occasion, today: LocalDate = LocalDate.now()): List<Entry> =
        ALL.filter { o in it.occasions && (it.expires == null || !today.isAfter(it.expires)) }

    private fun bitmap(file: String, targetW: Float): Bitmap? {
        val am = assets ?: return null
        val sample = when {
            targetW <= 1080f / 6 -> 8
            targetW <= 1080f / 3 -> 4
            targetW <= 1080f / 1.6f -> 2
            else -> 1
        }
        val key = "$file@$sample"
        cache.get(key)?.let { return it }
        return runCatching {
            am.open("frames/$file.jpg").use { s ->
                BitmapFactory.decodeStream(s, null, BitmapFactory.Options().apply {
                    inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888
                })
            }
        }.getOrNull()?.also { cache.put(key, it) }
    }

    fun draw(cv: Canvas, w: Float, h: Float, e: Entry): FrameResult {
        val u = w / 1000f
        val bmp = bitmap(e.file, w)
        // Ảnh 4:5 trải hết chiều ngang; khổ vuông cắt bớt trên dưới, khổ story nối dải giấy trên dưới.
        val s = w / 1080f
        val dh = 1350f * s
        val oy = (h - dh) / 2f
        if (bmp == null) {
            cv.drawColor(Color.parseColor("#F6EFE2"))
        } else {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            if (oy > 0f) {
                val edge = max(1, bmp.height / 200)
                cv.drawBitmap(bmp, Rect(0, 0, bmp.width, edge), RectF(0f, 0f, w, oy + 1f), paint)
                cv.drawBitmap(bmp, Rect(0, bmp.height - edge, bmp.width, bmp.height), RectF(0f, oy + dh - 1f, w, h), paint)
            }
            cv.drawBitmap(bmp, null, RectF(0f, oy, w, oy + dh), paint)
        }
        val inset = 40 * u
        val area = RectF(
            e.area.left * w,
            max(inset, oy + e.area.top * dh),
            e.area.right * w,
            min(h - inset, oy + e.area.bottom * dh)
        )
        return FrameResult(
            area, Color.parseColor(e.title), Color.parseColor(e.body), Color.parseColor(e.ornament),
            e.divider, dark = false, hideTitle = e.hideTitle
        )
    }
}
