package vn.ecard.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

/** Dấu "Tạo bằng eCard" trên ảnh + lời giới thiệu kèm link khi chia sẻ. */
object Branding {
    const val STORE_URL = "https://play.google.com/store/apps/details?id=vn.nguyenvanhoa.ecard"
    private const val LINK = "$STORE_URL&referrer=utm_source%3Dshare%26utm_medium%3Dcard"
    private const val PREFS = "ecard_settings"
    private const val KEY = "stamp_on"

    fun enabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }

    /** Lời kèm khi chia sẻ. Thiệp chia buồn: chỉ để link, không câu quảng bá. */
    fun shareText(solemn: Boolean): String =
        if (solemn) "eCard: $LINK"
        else "🎉 Thiệp này mình tự tạo bằng eCard – Tự Tạo Thiệp: thiệp Việt–Anh–Trung, thư pháp, nhắc ngày âm lịch. " +
            "Tải miễn phí: $LINK"

    /** Vẽ dấu nhỏ ở góc dưới phải, màu tự chọn theo độ sáng nền. Trả về chính bitmap (vẽ tại chỗ nếu được). */
    fun stamp(src: Bitmap, solemn: Boolean): Bitmap {
        val bmp = if (src.isMutable) src else src.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        val text = if (solemn) "eCard" else "✦ Tạo bằng eCard – Tự Tạo Thiệp"
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = w * (if (solemn) 0.020f else 0.022f)
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.03f
        }
        val margin = w * 0.025f
        val x = w - margin
        val y = h - margin
        val tw = p.measureText(text)
        val dark = isDark(bmp, (x - tw).toInt(), (y - p.textSize).toInt(), x.toInt(), y.toInt())
        val base = if (dark) Color.WHITE else Color.rgb(40, 30, 20)
        // Viền mờ nhẹ ngược màu để đọc được trên nền rối
        p.style = Paint.Style.STROKE
        p.strokeWidth = p.textSize * 0.12f
        p.color = Color.argb(70, 255 - Color.red(base), 255 - Color.green(base), 255 - Color.blue(base))
        Canvas(bmp).drawText(text, x, y, p)
        p.style = Paint.Style.FILL
        p.color = Color.argb(if (solemn) 120 else 150, Color.red(base), Color.green(base), Color.blue(base))
        Canvas(bmp).drawText(text, x, y, p)
        return bmp
    }

    private fun isDark(b: Bitmap, l: Int, t: Int, r: Int, btm: Int): Boolean {
        val x0 = l.coerceIn(0, b.width - 1); val x1 = r.coerceIn(x0 + 1, b.width)
        val y0 = t.coerceIn(0, b.height - 1); val y1 = btm.coerceIn(y0 + 1, b.height)
        var sum = 0L; var n = 0
        val stepX = ((x1 - x0) / 24).coerceAtLeast(1); val stepY = ((y1 - y0) / 6).coerceAtLeast(1)
        var y = y0
        while (y < y1) {
            var x = x0
            while (x < x1) {
                val c = b.getPixel(x, y)
                sum += (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000; n++
                x += stepX
            }
            y += stepY
        }
        return n == 0 || sum / n < 140
    }

    /** Tệp đã lưu của thiệp chia buồn có hậu tố _s để chia sẻ lại đúng lời. */
    fun isSolemnFile(name: String) = name.endsWith("_s.png")
}
