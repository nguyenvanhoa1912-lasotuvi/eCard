package vn.ecard.app.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import vn.ecard.app.data.Occasion
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Khung thiệp tải từ mạng (GitHub Pages của repo eCard: docs/frames).
 * - index.json mô tả từng khung (dịp, vùng chữ, màu, hạn dùng).
 * - Ảnh nhỏ (_t.jpg) tải sẵn để hiện danh sách; ảnh đầy đủ chỉ tải khi người dùng chọn khung.
 * - Mọi thứ lưu trong bộ nhớ app → lần sau mở không cần mạng.
 * Thêm khung mới chỉ cần cập nhật docs/frames, không phải phát hành lại app.
 */
object RemoteFrames {
    private const val BASE = "https://nguyenvanhoa1912-lasotuvi.github.io/eCard/frames/"
    /** Nguồn dự phòng cho ảnh (tên tệp không đổi nên dùng CDN được). Thử lần lượt. */
    private val IMAGE_MIRRORS = listOf(
        BASE,
        "https://cdn.jsdelivr.net/gh/nguyenvanhoa1912-lasotuvi/eCard@main/frames/",
        "https://raw.githubusercontent.com/nguyenvanhoa1912-lasotuvi/eCard/main/frames/"
    )
    private var appCtx: Context? = null
    /** Khung đóng gói sẵn trong app (assets/rframes) → dùng ngay, không cần mạng. */
    private var bundled: Set<String> = emptySet()
    private const val REFRESH_MS = 3 * 60 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dir: File? = null
    @Volatile private var entries: List<ImageFrames.Entry> = emptyList()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    /** Tăng mỗi khi có ảnh mới tải xong → màn hình vẽ lại. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
        val d = File(ctx.applicationContext.filesDir, "rframes").apply { mkdirs() }
        if (dir == d && entries.isNotEmpty()) return
        dir = d
        val idx = File(d, "index.json")
        // Danh sách đã lưu dùng ngay; danh sách mới chỉ áp dụng ngay nếu trước đó chưa có gì,
        // để khung đang chọn không bị đổi chỗ khi người dùng đang soạn thiệp.
        bundled = runCatching { ctx.assets.list("rframes")?.toSet() }.getOrNull() ?: emptySet()
        runCatching {
            entries = if (idx.exists()) parse(idx.readText())
            else ctx.assets.open("rframes/index.json").use { parse(it.readBytes().toString(Charsets.UTF_8)) }
        }
        scope.launch {
            val stale = !idx.exists() || System.currentTimeMillis() - idx.lastModified() > REFRESH_MS
            if (stale) {
                val txt = (runCatching { fetch(BASE + "index.json") }.getOrNull()
                    ?: runCatching { fetch(IMAGE_MIRRORS[2] + "index.json") }.getOrNull())?.toString(Charsets.UTF_8)
                if (txt != null && runCatching { parse(txt) }.isSuccess) {
                    val wasEmpty = entries.isEmpty()
                    idx.writeText(txt)
                    if (wasEmpty) { entries = parse(txt); bump() }
                }
            }
            prefetchThumbs()
            cleanup()
            prefetchUpcomingFull()
        }
    }

    fun list(o: Occasion, today: LocalDate): List<ImageFrames.Entry> =
        entries.filter { o in it.occasions && (it.expires == null || !today.isAfter(it.expires)) }

    /** Ảnh khung: ảnh đầy đủ nếu đã có; nếu chưa thì trả ảnh nhỏ (và tải ảnh đầy đủ về nền). */
    fun bitmap(id: String, targetW: Float, sample: Int): Bitmap? {
        val d = dir ?: return null
        val full = File(d, "$id.jpg")
        val thumb = File(d, "${id}_t.jpg")
        val wantFull = targetW > 300f
        if (wantFull && full.exists()) return decode(full, sample)
        if (wantFull && "$id.jpg" in bundled) return decodeAsset("$id.jpg", sample)
        if (!wantFull && "${id}_t.jpg" in bundled) return decodeAsset("${id}_t.jpg", 1)
        if (wantFull) download("$id.jpg")
        if (thumb.exists()) return decode(thumb, 1)
        download("${id}_t.jpg")
        return null
    }

    fun hasFull(id: String): Boolean = "$id.jpg" in bundled || (dir?.let { File(it, "$id.jpg").exists() } ?: false)

    private fun decodeAsset(name: String, sample: Int): Bitmap? = runCatching {
        appCtx!!.assets.open("rframes/$name").use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply {
                inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888
            })
        }
    }.getOrNull()

    private fun decode(f: File, sample: Int): Bitmap? = runCatching {
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply {
            inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888
        })
    }.getOrNull()

    private fun download(name: String) {
        val d = dir ?: return
        if (!inFlight.add(name)) return
        scope.launch {
            try {
                fetchImage(d, name)
            } finally { inFlight.remove(name) }
        }
    }

    /** Tải một ảnh qua các nguồn dự phòng; trả true nếu đã có trên máy. */
    private fun fetchImage(d: File, name: String): Boolean {
        val target = File(d, name)
        if (target.exists() || name in bundled) return true
        for (base in IMAGE_MIRRORS) {
            val bytes = fetch(base + name) ?: continue
            if (bytes.size < 1000 || !(bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte())) continue
            val tmp = File(d, "$name.part")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) { tmp.delete(); continue }
            ImageFrames.evict(name.removeSuffix(".jpg").removeSuffix("_t"))
            bump()
            return true
        }
        return false
    }

    /** Chắc chắn có ảnh đầy đủ của khung (chờ tải xong). Dùng khi người dùng chọn khung hoặc bấm Lưu/Chia sẻ. */
    suspend fun ensureFull(id: String): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val d = dir ?: return@withContext false
        repeat(2) { if (fetchImage(d, "$id.jpg")) return@withContext true }
        false
    }

    /** Mạng Wi-Fi: tải sẵn ảnh đầy đủ của các dịp sắp tới (≤ 14 ngày) để mở là dùng ngay. */
    private fun prefetchUpcomingFull() {
        val d = dir ?: return
        val ctx = appCtx ?: return
        val unmetered = runCatching {
            val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
            cm.isActiveNetworkMetered.not()
        }.getOrDefault(false)
        if (!unmetered) return
        val today = LocalDate.now()
        val soon = Occasion.values().filter {
            runCatching { (vn.ecard.app.data.OccasionCountdown.daysLeft(it, today) ?: -1L) in 0L..14L }.getOrDefault(false)
        }.toSet()
        entries.filter { e -> (e.expires == null || !today.isAfter(e.expires)) && e.occasions.any { it in soon } }
            .forEach { fetchImage(d, "${it.file}.jpg") }
    }

    private fun prefetchThumbs() {
        val d = dir ?: return
        val today = LocalDate.now()
        entries.filter { it.expires == null || !today.isAfter(it.expires) }
            .forEach { if (!File(d, "${it.file}_t.jpg").exists()) download("${it.file}_t.jpg") }
    }

    /** Xoá ảnh của khung đã hết hạn hoặc không còn trong danh sách. */
    private fun cleanup() {
        val d = dir ?: return
        val today = LocalDate.now()
        val keep = entries.filter { it.expires == null || !today.isAfter(it.expires) }.map { it.file }.toSet()
        d.listFiles()?.forEach { f ->
            if (f.name == "index.json") return@forEach
            val id = f.name.removeSuffix(".part").removeSuffix(".jpg").removeSuffix("_t")
            if (id !in keep) f.delete()
        }
    }

    private fun bump() { _version.value = _version.value + 1 }

    private fun fetch(url: String): ByteArray? {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 8_000; c.readTimeout = 25_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("Cache-Control", "no-cache")
            if (c.responseCode != 200) null else c.inputStream.use { it.readBytes() }
        } catch (_: Exception) { null } finally { c.disconnect() }
    }

    private fun parse(txt: String): List<ImageFrames.Entry> {
        val arr = JSONObject(txt).getJSONArray("frames")
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val a = o.getJSONArray("area")
                val occ = o.getJSONArray("occasions").let { oa ->
                    (0 until oa.length()).mapNotNull { k -> runCatching { Occasion.valueOf(oa.getString(k)) }.getOrNull() }.toSet()
                }
                ImageFrames.Entry(
                    file = o.getString("id"),
                    label = o.optString("label", ""),
                    occasions = occ,
                    area = RectF(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), a.getDouble(2).toFloat(), a.getDouble(3).toFloat()),
                    title = o.optString("title", "#A51F24"),
                    body = o.optString("body", "#2D4A2E"),
                    ornament = o.optString("ornament", "#B08A3E"),
                    hideTitle = o.optBoolean("hideTitle", true),
                    expires = o.optString("expires", "").takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
                    dark = o.optBoolean("dark", false),
                    remote = true
                )
            }.getOrNull()
        }.filter { it.occasions.isNotEmpty() }
    }
}
