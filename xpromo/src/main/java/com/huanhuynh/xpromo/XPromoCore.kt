package com.huanhuynh.xpromo

import kotlinx.serialization.Serializable

/*
 * XPromo – quảng bá chéo các app của HuanHuynh. Thư viện: https://github.com/thanhhuan1990/xpromo-android
 * Dùng: implementation("com.github.thanhhuan1990:xpromo-android:<version>") (repo https://jitpack.io),
 * gọi XPromo.init(...) trong Application, đặt MoreAppsSection / XPromoCard ở chỗ phù hợp.
 * <queries> và bản dự phòng assets/xpromo/apps.json nằm sẵn trong thư viện (tự gộp vào app).
 * Danh sách app trực tuyến: https://thanhhuan1990.github.io/xpromo/apps.json
 */

@Serializable
data class PromoFeed(
    val schemaVersion: Int = 1,
    val version: String = "",
    val developer: String = "",
    val apps: List<PromoApp> = emptyList(),
)

@Serializable
data class PromoApp(
    /** Package name trên Google Play. */
    val id: String,
    val name: String,
    val tagline: String = "",
    /** Hiện khi chưa tải được icon. */
    val emoji: String = "📱",
    /** URL PNG vuông (khuyến nghị 192 px). */
    val icon: String? = null,
    /** Nhóm chủ đề để ghép app liên quan: spiritual, household, health, finance, daily, education, games, fun… */
    val groups: List<String> = emptyList(),
    /** Mã quốc gia ISO (VN, US…). Rỗng = mọi nơi. */
    val countries: List<String> = emptyList(),
    val priority: Int = 0,
    val enabled: Boolean = true,
    /** Bản dịch tên/mô tả theo mã ngôn ngữ (en, zh…). Thiếu thì dùng name/tagline gốc (tiếng Việt). */
    val i18n: Map<String, PromoText> = emptyMap(),
    /**
     * Ngôn ngữ giao diện của app đích (vi, en, zh, ja). App chưa cài chỉ được gợi ý khi người dùng đang dùng
     * app nguồn bằng một trong các ngôn ngữ này – không gợi ý app chỉ có tiếng Việt cho người dùng tiếng Anh.
     * Rỗng = phù hợp mọi ngôn ngữ.
     */
    val languages: List<String> = emptyList(),
    /** Thông tin riêng cho Android (tuỳ chọn). `android.enabled` ghi đè `enabled` trên Android – app chỉ có iOS ghi `false`. */
    val android: PromoPlatform? = null,
) {
    /** Bật trên Android: `android.enabled` nếu có, ngược lại `enabled`. */
    val enabledOnAndroid: Boolean get() = android?.enabled ?: enabled

    fun nameIn(lang: String): String = i18n[lang]?.name?.takeIf { it.isNotBlank() } ?: name
    fun taglineIn(lang: String): String = i18n[lang]?.tagline?.takeIf { it.isNotBlank() } ?: tagline
    fun supports(lang: String?): Boolean = lang == null || languages.isEmpty() || lang in languages
}

/** Phần riêng theo nền tảng trong feed (`android`). Trường `ios` do thư viện iOS/Flutter đọc, bản Android bỏ qua. */
@Serializable
data class PromoPlatform(val enabled: Boolean? = null)

@Serializable
data class PromoText(val name: String? = null, val tagline: String? = null)

/** Số lần một app đã được hiện / được bấm trên máy này (để không hiện mãi một app người dùng không quan tâm). */
data class PromoStats(val views: Int = 0, val clicks: Int = 0)

/** Chữ cố định của giao diện XPromo. */
data class XPromoTexts(
    val moreApps: String,
    val sameDeveloper: String,
    val open: String,
    val install: String,
    val view: String,
    val hide: String,
    /** Nút mở rộng danh sách, `%d` = số app còn lại. */
    val showMore: String = "Xem thêm %d ứng dụng",
    val showLess: String = "Thu gọn",
    /** Carousel: nút mở danh sách đầy đủ. */
    val seeAll: String = "Xem tất cả",
    /** Carousel: chip "Tất cả". */
    val all: String = "Tất cả",
    /** Carousel: nhãn nhỏ trên thẻ app đã cài. */
    val installed: String = "Đã cài",
    /** Carousel: tên chip theo mã danh mục ([XPromoPicker.CATEGORIES]). */
    val categories: Map<String, String> = CATEGORY_VI,
) {
    companion object {
        val CATEGORY_VI = mapOf(
            "games" to "Giải trí", "education" to "Học tập", "spiritual" to "Tâm linh", "utilities" to "Tiện ích", "health" to "Sức khỏe",
        )
        val VI = XPromoTexts("Ứng dụng khác của chúng tôi", "Ứng dụng cùng nhà phát triển", "Mở", "Cài", "Xem", "Ẩn gợi ý",
            "Xem thêm %d ứng dụng", "Thu gọn", "Xem tất cả", "Tất cả", "Đã cài", CATEGORY_VI)
        val EN = XPromoTexts("More apps from us", "From the same developer", "Open", "Get", "View", "Hide",
            "See %d more apps", "Show less", "See all", "All", "Installed",
            mapOf("games" to "Games", "education" to "Learning", "spiritual" to "Astrology", "utilities" to "Utilities", "health" to "Health"))
        val ZH = XPromoTexts("我们的其他应用", "同一开发者的应用", "打开", "安装", "查看", "隐藏",
            "查看另外 %d 个应用", "收起", "查看全部", "全部", "已安装",
            mapOf("games" to "游戏", "education" to "学习", "spiritual" to "命理", "utilities" to "工具", "health" to "健康"))
        val JA = XPromoTexts("ほかのアプリ", "同じ開発者のアプリ", "開く", "入手", "見る", "非表示",
            "ほかのアプリをさらに %d 件見る", "閉じる", "すべて見る", "すべて", "インストール済み",
            mapOf("games" to "ゲーム", "education" to "学習", "spiritual" to "占い", "utilities" to "ツール", "health" to "健康"))
        fun of(lang: String): XPromoTexts = when (lang) { "en" -> EN; "zh" -> ZH; "ja" -> JA; else -> VI }

        /** Chọn ngôn ngữ: ngôn ngữ hiện tại nếu app hỗ trợ, ngược lại ngôn ngữ đầu tiên của app. */
        fun pickLang(current: String, supported: List<String>): String =
            if (current in supported) current else supported.firstOrNull() ?: "vi"
    }
}

/** Chọn & sắp xếp app để quảng bá (thuần Kotlin → unit test được). */
object XPromoPicker {

    /** Đã hiện từng ấy lần mà chưa lần nào được bấm → coi như người dùng không quan tâm, xếp sau. */
    const val FATIGUE_VIEWS = 5

    /**
     * Nhóm gần nhau: app chung nhóm với app nguồn +2 điểm mỗi nhóm, app thuộc nhóm "liên quan" +1.
     * Ví dụ đang ở app tâm linh (spiritual) thì app hằng ngày/gia đình vẫn được ưu tiên hơn game.
     */
    val RELATED: Map<String, Set<String>> = mapOf(
        "spiritual" to setOf("daily", "household"),
        "household" to setOf("finance", "health", "daily", "spiritual"),
        "finance" to setOf("household", "daily"),
        "health" to setOf("household", "daily"),
        "daily" to setOf("spiritual", "household", "finance", "health", "education"),
        "education" to setOf("daily", "games"),
        "games" to setOf("fun", "education"),
        "fun" to setOf("games"),
    )

    fun groupScore(app: PromoApp, hostGroups: List<String>): Int = app.groups.sumOf { g: String ->
        val points: Int = when {
            g in hostGroups -> 2
            hostGroups.any { h -> RELATED[h]?.contains(g) == true } -> 1
            else -> 0
        }
        points
    }

    private fun fatigued(s: PromoStats?): Boolean = s != null && s.clicks == 0 && s.views >= FATIGUE_VIEWS

    /**
     * Loại: chính app đang chạy, app user đã ẩn; app chưa cài thì loại thêm app tắt / không dành cho quốc gia này /
     * không có ngôn ngữ [lang]. App đã cài: bỏ qua nếu `includeInstalled = false` (mặc định), ngược lại giữ
     * (kể cả app đang tắt) và xếp sau app chưa cài – để hiện nút "Mở".
     * Sắp: chưa cài trước → app chưa "nhàm" (xem [FATIGUE_VIEWS]) → điểm nhóm → priority → tên.
     */
    fun rank(
        feed: PromoFeed,
        selfPackage: String,
        hostGroups: List<String>,
        country: String?,
        isInstalled: (String) -> Boolean,
        hidden: Set<String> = emptySet(),
        includeInstalled: Boolean = false,
        lang: String? = null,
        stats: Map<String, PromoStats> = emptyMap(),
    ): List<PromoApp> {
        val c = country?.uppercase()
        return feed.apps
            .asSequence()
            .filter { it.id != selfPackage && it.id !in hidden }
            .map { it to isInstalled(it.id) }
            .filter { (app, installed) ->
                if (installed) includeInstalled
                else app.enabledOnAndroid && app.supports(lang) &&
                    (app.countries.isEmpty() || (c != null && c in app.countries.map(String::uppercase)))
            }
            .sortedWith(
                compareBy<Pair<PromoApp, Boolean>> { it.second }
                    .thenBy { (app, _) -> fatigued(stats[app.id]) }
                    .thenByDescending { (app, _) -> groupScore(app, hostGroups) }
                    .thenByDescending { it.first.priority }
                    .thenBy { it.first.name }
            )
            .map { it.first }
            .toList()
    }

    /** Mã chip "Tất cả". */
    const val ALL = "all"

    /** Danh mục (chip lọc trên carousel) → các nhóm chủ đề thuộc danh mục. Một app có thể nằm ở nhiều danh mục. */
    val CATEGORIES: List<Pair<String, Set<String>>> = listOf(
        "games" to setOf("games", "fun"),
        "education" to setOf("education"),
        "spiritual" to setOf("spiritual"),
        "utilities" to setOf("daily", "household", "finance"),
        "health" to setOf("health"),
    )

    fun inCategory(app: PromoApp, category: String): Boolean =
        category == ALL || CATEGORIES.firstOrNull { it.first == category }?.second?.any { it in app.groups } == true

    /** Các danh mục có ít nhất một app trong [apps]; danh mục của app nguồn ([hostGroups]) lên đầu. */
    fun categoriesOf(apps: List<PromoApp>, hostGroups: List<String>): List<String> =
        CATEGORIES.filter { (_, gs) -> apps.any { a -> a.groups.any { it in gs } } }
            .sortedByDescending { (_, gs) -> hostGroups.any { it in gs } }
            .map { it.first }

    /**
     * Chia danh sách đã xếp hạng thành 2 nhóm cho mục "Ứng dụng khác":
     * nhóm 1 = app chung nhóm chủ đề với app nguồn (tối đa [max]), hiện ngay;
     * nhóm 2 = các app còn lại (nhóm liên quan, nhóm khác, app đã cài), hiện khi bấm "Xem thêm".
     * Không có app chung nhóm thì nhóm 1 là [max] app đầu. Thứ tự trong mỗi nhóm giữ như [ranked].
     */
    fun splitForList(ranked: List<PromoApp>, hostGroups: List<String>, max: Int): Pair<List<PromoApp>, List<PromoApp>> {
        val sameGroup = ranked.filter { app -> app.groups.any { it in hostGroups } }.take(max)
        val first = sameGroup.ifEmpty { ranked.take(max) }
        val ids = first.map { it.id }.toSet()
        return first to ranked.filter { it.id !in ids }
    }

    /**
     * App cho thẻ gợi ý: xoay vòng trong nhóm đầu (tối đa 3 app) theo số lần đã hiện,
     * bỏ app vừa hiện lần trước ([lastId]) nếu còn lựa chọn khác, để user không thấy mãi một app.
     */
    fun pickForCard(ranked: List<PromoApp>, shownCount: Int, lastId: String? = null): PromoApp? {
        if (ranked.isEmpty()) return null
        val top = ranked.take(3)
        val pool = top.filter { it.id != lastId }.ifEmpty { top }
        return pool[shownCount.mod(pool.size)]
    }

    /** Link Google Play kèm UTM để Play Console thống kê lượt cài theo app nguồn & vị trí. */
    fun playReferrer(selfPackage: String, placement: String): String =
        "utm_source%3D$selfPackage%26utm_medium%3Dxpromo%26utm_campaign%3D$placement"

    fun marketUri(target: String, selfPackage: String, placement: String): String =
        "market://details?id=$target&referrer=${playReferrer(selfPackage, placement)}"

    fun webUri(target: String, selfPackage: String, placement: String): String =
        "https://play.google.com/store/apps/details?id=$target&referrer=${playReferrer(selfPackage, placement)}"
}
