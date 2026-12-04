package vn.ecard.app.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import vn.ecard.app.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Quảng cáo AdMob (phương án B):
 *  - Banner nhỏ cuối màn hình Trang chủ / Thư viện lời / Lịch nhắc (không có trong màn hình soạn thiệp).
 *  - Quảng cáo toàn màn hình sau khi lưu hoặc chia sẻ, tối đa 1 lần mỗi 3 phút.
 * Hỏi đồng ý (UMP) trước khi tải quảng cáo — bắt buộc với người dùng châu Âu.
 */
object Ads {

    private const val GAP_MS = 3 * 60 * 1000L

    private val started = AtomicBoolean(false)
    var ready by mutableStateOf(false)
        private set

    private var interstitial: InterstitialAd? = null
    private var loading = false
    private var lastShown = 0L
    private lateinit var consent: ConsentInformation

    fun start(activity: Activity) {
        consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            {
                runCatching {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        if (consent.canRequestAds()) initSdk(activity)
                    }
                }
            },
            { if (consent.canRequestAds()) initSdk(activity) }
        )
        // Đã đồng ý từ lần trước thì khởi động ngay, không chờ cập nhật
        if (consent.canRequestAds()) initSdk(activity)
    }

    private fun initSdk(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        runCatching {
            MobileAds.initialize(activity.applicationContext) {
                ready = true
                runCatching { loadInterstitial(activity.applicationContext) }
            }
        }
    }

    private fun loadInterstitial(ctx: Context) {
        if (!ready || loading || interstitial != null) return
        loading = true
        InterstitialAd.load(ctx, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad; loading = false }
                override fun onAdFailedToLoad(err: LoadAdError) { interstitial = null; loading = false }
            })
    }

    /**
     * Gọi sau khi lưu / trước khi mở bảng chia sẻ. Có quảng cáo và đủ 3 phút thì hiện,
     * [then] chạy sau khi người dùng đóng quảng cáo (hoặc chạy ngay nếu không hiện).
     */
    fun afterAction(ctx: Context, then: () -> Unit = {}) {
        val activity = ctx.findActivity()
        val ad = interstitial
        val now = SystemClock.elapsedRealtime()
        if (activity == null || ad == null || (lastShown != 0L && now - lastShown < GAP_MS)) {
            then()
            activity?.let { loadInterstitial(it.applicationContext) }
            return
        }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { then(); loadInterstitial(activity.applicationContext) }
            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) { then(); loadInterstitial(activity.applicationContext) }
        }
        lastShown = now
        runCatching { ad.show(activity) }.onFailure { then() }
    }

    /** Có cần hiện nút "Tùy chọn quyền riêng tư" (người dùng châu Âu) không. */
    fun privacyOptionsRequired(): Boolean =
        ::consent.isInitialized &&
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(ctx: Context) {
        val a = ctx.findActivity() ?: return
        UserMessagingPlatform.showPrivacyOptionsForm(a) { }
    }

    private fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}

/** Banner thích ứng theo bề ngang màn hình. Chỉ hiện khi SDK đã sẵn sàng. */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (!Ads.ready) return
    val widthDp = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            runCatching {
                AdView(ctx).apply {
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                    adUnitId = BuildConfig.AD_BANNER
                    adListener = object : AdListener() {}
                    loadAd(AdRequest.Builder().build())
                } as android.view.View
            }.getOrElse { android.view.View(ctx) }
        },
        onRelease = { v -> runCatching { (v as? AdView)?.destroy() } }
    )
}
