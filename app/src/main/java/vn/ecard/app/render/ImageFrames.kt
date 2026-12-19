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
        val expires: LocalDate? = null,
        /** Nền tối → chữ sáng. */
        val dark: Boolean = false,
        /** Khung tải từ mạng (RemoteFrames), không nằm trong assets. */
        val remote: Boolean = false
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
        // ── Bộ mới: Noel, Noel vui, Năm mới 2027 (in sẵn tiêu đề → chỉ viết lời chúc) ──
        Entry("xn_01", "Noel 1", XMAS, RectF(0.12f, 0.42f, 0.8f, 0.76f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_02", "Noel 2", XMAS, RectF(0.1f, 0.34f, 0.62f, 0.56f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_03", "Noel 3", XMAS, RectF(0.15f, 0.38f, 0.85f, 0.6f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_04", "Noel 4", XMAS, RectF(0.17f, 0.4f, 0.83f, 0.8f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_05", "Noel 5", XMAS, RectF(0.36f, 0.38f, 0.86f, 0.84f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_06", "Noel 6", XMAS, RectF(0.1f, 0.27f, 0.9f, 0.62f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true),
        Entry("xn_08", "Noel 8", XMAS, RectF(0.14f, 0.36f, 0.86f, 0.56f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_09", "Noel 9", XMAS, RectF(0.12f, 0.34f, 0.86f, 0.66f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xn_10", "Noel 10", XMAS, RectF(0.16f, 0.42f, 0.8f, 0.78f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false, expires = NY_END),
        Entry("xc_01", "Noel vui 1", XMAS, RectF(0.12f, 0.32f, 0.88f, 0.58f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xc_02", "Noel vui 2", XMAS, RectF(0.12f, 0.32f, 0.88f, 0.58f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xc_03", "Noel vui 3", XMAS, RectF(0.12f, 0.32f, 0.88f, 0.58f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("xc_04", "Noel vui 4", XMAS, RectF(0.12f, 0.32f, 0.88f, 0.58f), "#A51F24", "#2D4A2E", "#B08A3E", hideTitle = true, dark = false),
        Entry("y27_01", "2027 · 1", NY, RectF(0.1f, 0.38f, 0.9f, 0.92f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_02", "2027 · 2", NY, RectF(0.1f, 0.6f, 0.9f, 0.93f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_03", "2027 · 3", NY, RectF(0.1f, 0.63f, 0.9f, 0.93f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_04", "2027 · 4", NY, RectF(0.1f, 0.52f, 0.9f, 0.93f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_05", "2027 · 5", NY, RectF(0.1f, 0.08f, 0.9f, 0.58f), "#6A2E8C", "#3E2A55", "#B08A3E", hideTitle = true, dark = false, expires = NY_END),
        Entry("y27_06", "2027 · 6", NY, RectF(0.1f, 0.1f, 0.9f, 0.52f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_07", "2027 · 7", NY, RectF(0.1f, 0.43f, 0.9f, 0.92f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_08", "2027 · 8", NY, RectF(0.1f, 0.45f, 0.9f, 0.88f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_09", "2027 · 9", NY, RectF(0.1f, 0.06f, 0.9f, 0.6f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_10", "2027 · 10", NY, RectF(0.1f, 0.38f, 0.9f, 0.92f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_11", "2027 · 11", NY, RectF(0.1f, 0.48f, 0.9f, 0.92f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_12", "2027 · 12", NY, RectF(0.1f, 0.06f, 0.9f, 0.64f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_13", "2027 · 13", NY, RectF(0.1f, 0.55f, 0.9f, 0.82f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_14", "2027 · 14", NY, RectF(0.08f, 0.74f, 0.92f, 0.96f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_15", "2027 · 15", NY, RectF(0.1f, 0.3f, 0.9f, 0.92f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        Entry("y27_16", "2027 · 16", NY, RectF(0.1f, 0.36f, 0.9f, 0.9f), "#F3D27A", "#FFF6E6", "#E8C25A", hideTitle = true, dark = true, expires = NY_END),
        // ── Tết Nguyên Đán ──
        Entry("tet_01", "Hoa mai thủy mặc", TET, RectF(0.14f, 0.17f, 0.86f, 0.73f), "#B3201F", "#5A2A1E", "#C0392B", CardStyle.EAST_MODERN)
    )

    private var assets: AssetManager? = null
    private val cache = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun init(ctx: android.content.Context) {
        if (assets == null) assets = ctx.applicationContext.assets
        RemoteFrames.init(ctx)
    }

    /** Bỏ ảnh đã giải mã của một khung khỏi bộ nhớ đệm (khi vừa tải xong bản đầy đủ). */
    fun evict(file: String) {
        cache.snapshot().keys.filter { it.startsWith("$file@") }.forEach { cache.remove(it) }
    }

    /** Các khung còn hiệu lực của một dịp (khung in năm cũ tự ẩn). */
    fun list(o: Occasion, today: LocalDate = LocalDate.now()): List<Entry> =
        RemoteFrames.list(o, today) + ALL.filter { o in it.occasions && (it.expires == null || !today.isAfter(it.expires)) }

    private fun bitmap(e: Entry, targetW: Float): Bitmap? {
        val file = e.file
        val sample = when {
            targetW <= 1080f / 6 -> 8
            targetW <= 1080f / 3 -> 4
            targetW <= 1080f / 1.6f -> 2
            else -> 1
        }
        if (e.remote) {
            val full = targetW > 300f && RemoteFrames.hasFull(file)
            val key = "$file@" + (if (full) "f$sample" else "t")
            cache.get(key)?.let { return it }
            return RemoteFrames.bitmap(file, targetW, sample)?.also { if (full || targetW <= 300f) cache.put(key, it) }
        }
        val am = assets ?: return null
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
        val bmp = bitmap(e, w)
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
            e.divider, dark = e.dark, hideTitle = e.hideTitle
        )
    }
}
