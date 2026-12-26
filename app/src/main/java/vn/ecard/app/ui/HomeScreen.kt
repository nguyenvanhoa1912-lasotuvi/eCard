package vn.ecard.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import vn.ecard.app.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ecard.app.data.CalEvent
import vn.ecard.app.data.Category
import vn.ecard.app.data.Occasion
import vn.ecard.app.render.PaintLayout

const val PRIVACY_URL = "https://nguyenvanhoa1912-lasotuvi.github.io/eCard/privacy-policy.html"

@Composable
fun HomeScreen(upcoming: List<CalEvent>, onOpen: (Occasion, String?) -> Unit, onOpenPainting: (PaintLayout) -> Unit = {}) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF8E1B1B), Color(0xFF3A0A0A))),
                        RoundedCornerShape(18.dp)
                    )
                    .border(1.dp, EC.Gold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground), "Logo eCard",
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFFAF7F1)).scale(1.45f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("eCard – Tự Tạo Thiệp", color = EC.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Đông · Tây · Kim · Cổ", color = EC.Text.copy(alpha = 0.85f), fontSize = 13.sp)
                        Text("Việt · English · 中文", color = EC.Text.copy(alpha = 0.85f), fontSize = 13.sp)
                    }
                }
                if (upcoming.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Sắp tới", color = EC.Gold, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    upcoming.take(3).forEach { e ->
                        val left = e.daysLeft()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .clickable { onOpen(e.occasion, e.name) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(e.type.icon, fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(e.name, color = EC.Text, modifier = Modifier.weight(1f), fontSize = 14.sp, maxLines = 1)
                            CountdownBadge(
                                if (left == 0L) "Hôm nay" else if (left == 1L) "Ngày mai" else "Còn $left ngày",
                                big = true
                            )
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "TRANH THƯ PHÁP", color = EC.Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        items(PaintLayout.values().toList()) { l ->
            PaintingTile(l) { onOpenPainting(l) }
        }
        Category.values().forEach { cat ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    cat.label.uppercase(), color = EC.Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(vn.ecard.app.data.OccasionCountdown.sort(Occasion.values().filter { it.category == cat })) { o ->
                OccasionTile(o, vn.ecard.app.data.OccasionCountdown.daysLeft(o)) { onOpen(o, null) }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            val ctx = LocalContext.current
            val version = remember {
                runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Chính sách quyền riêng tư",
                    color = EC.Gold, fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                        }
                    }.padding(8.dp)
                )
                if (vn.ecard.app.ads.Ads.ready && vn.ecard.app.ads.Ads.privacyOptionsRequired()) {
                    Text(
                        "Tùy chọn quyền riêng tư quảng cáo",
                        color = EC.Gold, fontSize = 13.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { vn.ecard.app.ads.Ads.showPrivacyOptions(ctx) }.padding(8.dp)
                    )
                }
                Text("eCard – Tự Tạo Thiệp · phiên bản $version", color = EC.Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun OccasionTile(o: Occasion, daysLeft: Long? = null, onClick: () -> Unit) {
    val bg = if (o.solemn) listOf(Color(0xFF2A2E33), Color(0xFF15171A)) else listOf(EC.Surface2, EC.Surface)
    Box(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(Brush.verticalGradient(bg), RoundedCornerShape(14.dp))
            .border(1.dp, (if (o.solemn) Color(0xFFC9CCD1) else EC.Gold).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(o.icon, fontSize = 28.sp)
            Spacer(Modifier.height(4.dp))
            Text(o.label, color = EC.Text, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 14.sp, maxLines = 2)
            Text(o.title.zh, color = EC.Muted, fontSize = 11.sp, maxLines = 1)
        }
        if (daysLeft != null && daysLeft <= 30) {
            CountdownBadge(if (daysLeft == 0L) "Hôm nay" else "Còn $daysLeft ngày", Modifier.align(Alignment.TopEnd))
        }
    }
}

/** Nhãn đếm ngược nổi 3D: nền vàng óng, chữ trắng đậm có bóng — nhìn thấy ngay khi mở app. */
@Composable
fun CountdownBadge(text: String, modifier: Modifier = Modifier, big: Boolean = false) {
    val shape = RoundedCornerShape(if (big) 12.dp else 9.dp)
    Box(
        modifier
            .shadow(if (big) 6.dp else 4.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFD866), Color(0xFFF0A81C), Color(0xFFB87206))), shape)
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFF8A5200))), shape)
            .padding(horizontal = if (big) 10.dp else 7.dp, vertical = if (big) 4.dp else 2.dp)
    ) {
        Text(
            text, color = Color.White, fontWeight = FontWeight.ExtraBold,
            fontSize = if (big) 13.sp else 10.5.sp, maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(Color(0xAA5A3300), androidx.compose.ui.geometry.Offset(0f, 2f), 3f)
            )
        )
    }
}

/** Nút Tranh thư pháp: khung gỗ cổ, giấy dó, chữ Phúc (Việt) hoặc 福 (Hán phồn thể), triện đỏ. */
@Composable
private fun PaintingTile(l: PaintLayout, onClick: () -> Unit) {
    val viet = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.kolker))
    val han = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.yujiboku))
    val ink = Color(0xFF2A1A10)
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(5.dp, shape)
            .background(Brush.verticalGradient(listOf(EC.Surface2, EC.Surface)), shape)
            .border(1.dp, EC.Gold.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                val w = size.width; val h = size.height
                val fw = w * 0.80f; val fh = h
                val x0 = (w - fw) / 2f
                // Khung gỗ
                drawRoundRect(
                    Brush.linearGradient(listOf(Color(0xFF7A3E17), Color(0xFF3B1A08), Color(0xFF6A3412)),
                        androidx.compose.ui.geometry.Offset(x0, 0f), androidx.compose.ui.geometry.Offset(x0 + fw, fh)),
                    topLeft = androidx.compose.ui.geometry.Offset(x0, 0f),
                    size = androidx.compose.ui.geometry.Size(fw, fh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f)
                )
                val b = fw * 0.09f
                // Viền vàng trong khung
                drawRect(Color(0xFFD9B25A), androidx.compose.ui.geometry.Offset(x0 + b * 0.55f, b * 0.55f),
                    androidx.compose.ui.geometry.Size(fw - b * 1.1f, fh - b * 1.1f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f))
                // Giấy dó
                drawRect(
                    Brush.radialGradient(listOf(Color(0xFFFBF3DF), Color(0xFFEAD9B4)),
                        androidx.compose.ui.geometry.Offset(w / 2f, fh / 2f), fw * 0.7f),
                    androidx.compose.ui.geometry.Offset(x0 + b, b),
                    androidx.compose.ui.geometry.Size(fw - 2 * b, fh - 2 * b)
                )
                // Góc trang trí
                val c = b * 0.55f
                listOf(x0 + b * 0.28f to b * 0.28f, x0 + fw - b * 0.28f - c to b * 0.28f,
                    x0 + b * 0.28f to fh - b * 0.28f - c, x0 + fw - b * 0.28f - c to fh - b * 0.28f - c).forEach { (cx, cy) ->
                    drawRect(Color(0xFFE8C25A), androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Size(c, c))
                }
                // Triện đỏ
                val sz = fw * 0.11f
                drawRoundRect(Color(0xFFB3261E), androidx.compose.ui.geometry.Offset(x0 + fw - b - sz * 1.35f, fh - b - sz * 1.35f),
                    androidx.compose.ui.geometry.Size(sz, sz), androidx.compose.ui.geometry.CornerRadius(2f, 2f))
            }
            when (l) {
                PaintLayout.HAN_VERTICAL -> Text("福", fontFamily = han, color = Color(0xFF9E1B16), fontSize = 46.sp)
                PaintLayout.VN_STEP -> Box(Modifier.fillMaxWidth(0.54f).height(66.dp).padding(bottom = 10.dp)) {
                    Text("Phúc", fontFamily = viet, color = ink, fontSize = 25.sp, modifier = Modifier.align(Alignment.TopStart))
                    Text("An", fontFamily = viet, color = ink, fontSize = 19.sp, modifier = Modifier.align(Alignment.Center).padding(start = 10.dp, top = 4.dp))
                    Text("Khang", fontFamily = viet, color = ink, fontSize = 16.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp))
                }
                else -> Text("Phúc", fontFamily = viet, color = ink, fontSize = 38.sp)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(l.label, color = EC.Gold, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 14.sp,
            maxLines = 2, fontWeight = FontWeight.SemiBold)
    }
}
