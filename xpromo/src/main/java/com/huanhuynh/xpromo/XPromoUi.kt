package com.huanhuynh.xpromo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Mã ngôn ngữ giao diện XPromo theo ngôn ngữ đang hiển thị của app (giới hạn trong `XPromoConfig.languages`). */
@Composable
fun xpromoLang(xpromo: XPromo): String {
    val cfg = LocalConfiguration.current
    val current = cfg.locales[0].language
    return XPromoTexts.pickLang(current, xpromo.config.languages)
}

@Composable
fun xpromoTexts(xpromo: XPromo): XPromoTexts = XPromoTexts.of(xpromoLang(xpromo))

/** Icon app: tải từ URL (có cache), lỗi thì dùng icon đóng gói sẵn, cuối cùng mới hiện emoji. */
@Composable
fun XPromoIcon(xpromo: XPromo, app: PromoApp, size: Dp = 44.dp) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, app.icon, app.id) {
        value = xpromo.icon(app.icon, app.id)
    }
    val shape = RoundedCornerShape(size * 0.24f)
    Box(
        Modifier.size(size).clip(shape).background(androidx.compose.ui.graphics.Color(0xFFEEF0F3)),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        else Text(app.emoji, fontSize = (size.value * 0.5f).sp)
    }
}

/** Kiểu hiển thị mục "Ứng dụng khác". */
enum class XPromoLayout {
    /** Dải thẻ cuộn ngang (mặc định từ 1.0.15) – chỉ cao một hàng, hợp với màn Cài đặt. */
    Carousel,
    /** Danh sách dọc kiểu cũ, có nút "Xem thêm N ứng dụng". */
    List,
}

/**
 * Mục "Ứng dụng khác của chúng tôi" (đặt trong Cài đặt / Giới thiệu). App chưa cài lên trước (nút "Dùng ngay"/"Cài"),
 * app đã cài xếp sau (nút "Mở") khi `showInstalled`. Chỉ gợi ý app có ngôn ngữ đang dùng.
 * Không hiện gì nếu danh sách rỗng hoặc bị tắt từ xa.
 *
 * [layout] = [XPromoLayout.Carousel] (mặc định): một dải thẻ cuộn ngang, hiện tối đa [maxExpanded] app (app chung nhóm
 * chủ đề lên trước). [XPromoLayout.List]: danh sách dọc [max] app + nút "Xem thêm" (khi [expandable]).
 */
@Composable
fun MoreAppsSection(
    xpromo: XPromo,
    modifier: Modifier = Modifier,
    placement: String = "settings",
    title: String = xpromoTexts(xpromo).moreApps,
    max: Int = 4,
    /** Chỉ hiện các app này (theo thứ tự). null = tất cả, xếp theo nhóm chủ đề. */
    ids: List<String>? = null,
    /** Hiện cả app đã cài (nút "Mở"), xếp sau app chưa cài. */
    showInstalled: Boolean = true,
    /**
     * Có nút "Xem thêm N ứng dụng" để mở rộng danh sách ra nhóm 2 (app nhóm liên quan / nhóm khác / đã cài),
     * tối đa [maxExpanded] app tất cả. Nhóm 1 (hiện sẵn) là các app chung nhóm chủ đề, tối đa [max]. Chỉ dùng cho [XPromoLayout.List].
     */
    expandable: Boolean = true,
    maxExpanded: Int = 12,
    layout: XPromoLayout = XPromoLayout.Carousel,
) {
    if (layout == XPromoLayout.Carousel) {
        MoreAppsCarousel(xpromo, modifier, placement, title, ids, showInstalled, maxExpanded)
    } else {
        MoreAppsList(xpromo, modifier, placement, title, max, ids, showInstalled, expandable, maxExpanded)
    }
}

/**
 * Mục "Ứng dụng khác" dạng carousel: tiêu đề + "Xem tất cả ›", hàng chip lọc theo danh mục (chỉ hiện khi có ≥ 2 danh mục),
 * dải thẻ cuộn ngang (icon lớn, tên, mô tả 2 dòng, nút mũi tên tròn). "Xem tất cả" mở bảng danh sách đầy đủ.
 * Lượt hiện chỉ tính cho thẻ thực sự lướt tới.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreAppsCarousel(
    xpromo: XPromo,
    modifier: Modifier = Modifier,
    placement: String = "settings",
    title: String = xpromoTexts(xpromo).moreApps,
    ids: List<String>? = null,
    showInstalled: Boolean = true,
    max: Int = 12,
    cardWidth: Dp = 168.dp,
    /** Hiện hàng chip lọc theo danh mục (tự ẩn khi chỉ có 1 danh mục hoặc khi truyền [ids]). */
    showCategories: Boolean = true,
    /** Hiện nút "Xem tất cả" mở bảng danh sách đầy đủ. */
    showSeeAll: Boolean = true,
) {
    val feed by xpromo.feed.collectAsState()
    val tick by xpromo.installTick.collectAsState()
    val lang = xpromoLang(xpromo)
    val texts = XPromoTexts.of(lang)
    val hostGroups = xpromo.config.hostGroups
    val all = remember(feed, ids, showInstalled, tick, lang) {
        val list = if (ids != null) xpromo.targets(ids, feed, showInstalled, lang) else xpromo.candidates(feed, showInstalled, lang)
        if (ids != null) list else XPromoPicker.splitForList(list, hostGroups, max).let { (f, r) -> f + r }
    }
    if (all.isEmpty()) return
    val cats = remember(all, ids, showCategories, feed) {
        if (ids != null || !showCategories) emptyList()
        else XPromoPicker.categoriesOf(all, hostGroups, feed.categoriesOrDefault).takeIf { it.size >= 2 }.orEmpty()
    }
    var picked by rememberSaveable { mutableStateOf(XPromoPicker.ALL) }
    // Danh mục đã chọn không còn app (vd vừa cài hết) → quay về "Tất cả".
    val category = cats.firstOrNull { it.id == picked } // null = "Tất cả"
    val apps = remember(all, category, max) { all.filter { XPromoPicker.inCategory(it, category) }.take(max) }
    var sheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val state = rememberLazyListState()
    val logged = remember { mutableSetOf<String>() }
    var listLogged by remember { mutableStateOf(false) }
    LaunchedEffect(category?.id) { state.scrollToItem(0) }
    // Lượt hiện: chỉ app lọt vào khung nhìn. Sự kiện xpromo_list_view gửi một lần.
    LaunchedEffect(apps.map { it.id }) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.map { it.key } }.collect { keys ->
            val fresh = apps.filter { it.id in keys && logged.add(it.id) }
            if (fresh.isEmpty()) return@collect
            if (!listLogged) { listLogged = true; xpromo.onListShown(fresh, placement) } else xpromo.onItemsSeen(fresh)
        }
    }
    val primary = MaterialTheme.colorScheme.primary
    // Nền là ảnh sáng cố định → chữ/thẻ dùng bảng màu sáng cố định (kể cả khi app ở chế độ tối) để luôn đọc rõ.
    val ink = Color(0xFF1B1B1F)
    val muted = Color(0xFF5F6368)
    val paper = Color.White
    // Ảnh nền: phủ kín khung và cắt phần dư (ContentScale.Crop) – giữ đúng tỉ lệ, không kéo giãn, không chừa khoảng trống.
    // drawable-nodpi: Android không tự phóng ảnh theo mật độ màn hình.
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
        Image(
            painterResource(R.drawable.xpromo_bg), contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(),
        )
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showSeeAll) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).clickable {
                            sheet = true
                            xpromo.onItemsSeen(all.filter { logged.add(it.id) })
                            xpromo.config.analytics("xpromo_see_all", mapOf("placement" to placement, "count" to all.size, "source" to xpromo.config.selfPackage))
                        }.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(texts.seeAll, color = primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (cats.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    items(listOf<PromoCategory?>(null) + cats, key = { it?.id ?: XPromoPicker.ALL }) { cat ->
                        val key = cat?.id ?: XPromoPicker.ALL
                        val selected = cat?.id == category?.id
                        Surface(
                            onClick = {
                                if (!selected) {
                                    picked = key
                                    xpromo.config.analytics("xpromo_filter", mapOf("placement" to placement, "category" to key, "source" to xpromo.config.selfPackage))
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary else paper,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else ink,
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    categoryIcon(cat?.icon ?: cat?.id ?: "grid"), contentDescription = null, modifier = Modifier.size(18.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else muted,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    cat?.nameIn(lang) ?: texts.all,
                                    style = MaterialTheme.typography.labelLarge, maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 14.dp),
            ) {
                items(apps, key = { it.id }) { app ->
                    val installed = remember(app.id, tick) { xpromo.isInstalled(app.id) }
                    Surface(
                        onClick = { xpromo.open(context, app, placement) },
                        shape = RoundedCornerShape(20.dp), color = paper, contentColor = ink,
                        modifier = Modifier.width(cardWidth),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            XPromoIcon(xpromo, app, 64.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                app.nameIn(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                app.taglineIn(lang), style = MaterialTheme.typography.bodySmall,
                                color = muted,
                                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (installed) texts.installed else "", style = MaterialTheme.typography.labelMedium,
                                    color = muted, maxLines = 1, modifier = Modifier.weight(1f),
                                )
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(primary.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }) {
            Text(
                title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
            )
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 12.dp, bottom = 24.dp)) {
                items(all, key = { it.id }) { app ->
                    val installed = remember(app.id, tick) { xpromo.isInstalled(app.id) }
                    Row(
                        Modifier.fillMaxWidth().clickable { xpromo.open(context, app, placement) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        XPromoIcon(xpromo, app, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.nameIn(lang), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                app.taglineIn(lang), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(onClick = { xpromo.open(context, app, placement) }) { Text(if (installed) texts.open else texts.install) }
                    }
                }
            }
        }
    }
}

/** Icon chip danh mục. Bộ icon lõi của Material thiếu vài hình nên vẽ bằng path (24×24). */
private fun categoryIcon(icon: String): ImageVector = when (icon) {
    "grid", XPromoPicker.ALL -> GridIcon
    "puzzle", "games" -> PuzzleIcon
    "school", "education" -> SchoolIcon
    "settings", "utilities" -> Icons.Filled.Settings
    "heart", "health" -> Icons.Filled.Favorite
    else -> Icons.Filled.Star
}

private fun pathIcon(name: String, d: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(addPathNodes(d), fill = SolidColor(Color.Black)).build()

private val GridIcon by lazy {
    pathIcon(
        "xpromo_grid",
        "M5,3h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" +
            "M15,3h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" +
            "M5,13h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" +
            "M15,13h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z",
    )
}
private val PuzzleIcon by lazy {
    pathIcon(
        "xpromo_puzzle",
        "M20.5,11H19V7c0,-1.1 -0.9,-2 -2,-2h-4V3.5C13,2.12 11.88,1 10.5,1S8,2.12 8,3.5V5H4c-1.1,0 -1.99,0.9 -1.99,2v3.8H3.5" +
            "c1.49,0 2.7,1.21 2.7,2.7s-1.21,2.7 -2.7,2.7H2V20c0,1.1 0.9,2 2,2h3.8v-1.5c0,-1.49 1.21,-2.7 2.7,-2.7 1.49,0 2.7,1.21 2.7,2.7" +
            "V22H17c1.1,0 2,-0.9 2,-2v-4h1.5c1.38,0 2.5,-1.12 2.5,-2.5S21.88,11 20.5,11z",
    )
}
private val SchoolIcon by lazy {
    pathIcon("xpromo_school", "M5,13.18v4L12,21l7,-3.82v-4L12,17l-7,-3.82zM12,3L1,9l11,6 9,-4.91V17h2V9L12,3z")
}

/** Danh sách dọc kiểu cũ (≤ 1.0.14), dùng qua `MoreAppsSection(layout = XPromoLayout.List)`. */
@Composable
private fun MoreAppsList(
    xpromo: XPromo,
    modifier: Modifier,
    placement: String,
    title: String,
    max: Int,
    ids: List<String>?,
    showInstalled: Boolean,
    expandable: Boolean,
    maxExpanded: Int,
) {
    val feed by xpromo.feed.collectAsState()
    // Đổi mỗi khi app quay lại màn hình → đọc lại app nào đã cài (vừa cài xong từ Google Play thì hiện "Mở").
    val tick by xpromo.installTick.collectAsState()
    val lang = xpromoLang(xpromo)
    val texts = XPromoTexts.of(lang)
    val all = remember(feed, ids, showInstalled, tick, lang) {
        if (ids != null) xpromo.targets(ids, feed, showInstalled, lang) else xpromo.candidates(feed, showInstalled, lang)
    }
    val (apps, more) = remember(all, max, maxExpanded, expandable) {
        val (first, rest) = if (ids != null) all.take(max) to all.drop(max)
        else XPromoPicker.splitForList(all, xpromo.config.hostGroups, max)
        first to (if (expandable) rest.take((maxExpanded - first.size).coerceAtLeast(0)) else emptyList())
    }
    if (apps.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(apps.map { it.id }) { xpromo.onListShown(apps, placement) }
    LaunchedEffect(expanded) {
        if (expanded && more.isNotEmpty()) {
            xpromo.onListShown(more, placement)
            xpromo.config.analytics("xpromo_list_expand", mapOf("placement" to placement, "count" to more.size, "source" to xpromo.config.selfPackage))
        }
    }
    Column(modifier) {
        Text(
            title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
                val shown = if (expanded) apps + more else apps
                shown.forEachIndexed { i, app ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().clickable { xpromo.open(context, app, placement) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        XPromoIcon(xpromo, app, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.nameIn(lang), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                app.taglineIn(lang), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val installed = remember(app.id, tick) { xpromo.isInstalled(app.id) }
                        TextButton(onClick = { xpromo.open(context, app, placement) }) { Text(if (installed) texts.open else texts.install) }
                    }
                }
                if (more.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            if (expanded) texts.showLess else texts.showMore.format(more.size),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Thẻ gợi ý theo ngữ cảnh (đặt ở "điểm nghỉ" như màn trống, sau khi hoàn thành việc).
 * Tự giới hạn tần suất (mặc định ≥ 3 ngày/lần), có nút ✕ để ẩn app đó 30 ngày. Ghi rõ là app cùng nhà phát triển.
 */
@Composable
fun XPromoCard(
    xpromo: XPromo,
    placement: String,
    modifier: Modifier = Modifier,
    label: String = xpromoTexts(xpromo).sameDeveloper,
) {
    val feed by xpromo.feed.collectAsState()
    val lang = xpromoLang(xpromo)
    val texts = XPromoTexts.of(lang)
    val tick by xpromo.installTick.collectAsState()
    var hidden by remember { mutableStateOf(false) }
    val app = remember(feed, tick, lang) { xpromo.nextCard(feed, lang) }
    if (app == null || hidden) return
    val context = LocalContext.current
    LaunchedEffect(app.id) { xpromo.onCardShown(app, placement) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { hidden = true; xpromo.dismiss(app, placement) }) {
                    Icon(Icons.Filled.Close, contentDescription = texts.hide, modifier = Modifier.size(18.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                XPromoIcon(xpromo, app, 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(app.nameIn(lang), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        app.taglineIn(lang), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { xpromo.open(context, app, placement) }) { Text(texts.view) }
            }
        }
    }
}

/**
 * Thẻ gợi ý một app cụ thể theo ngữ cảnh, kèm câu dẫn riêng.
 * `targets`: danh sách (package, câu dẫn) theo thứ tự ưu tiên – hiện app đầu tiên còn đủ điều kiện
 * (đang bật, chưa cài, chưa bị ẩn). Không giới hạn tần suất; nút ✕ ẩn app đó `hideDays` ngày.
 * `deepLinks`: package → đường dẫn mở thẳng một màn của app đích khi app đó đã cài (1.0.7).
 */
@Composable
fun XPromoTargetCard(
    xpromo: XPromo,
    targets: List<Pair<String, String>>,
    placement: String,
    modifier: Modifier = Modifier,
    label: String = xpromoTexts(xpromo).sameDeveloper,
    button: String = xpromoTexts(xpromo).view,
    openButton: String = xpromoTexts(xpromo).open,
    /** Hiện cả app đã cài (nút "Mở") khi các app chưa cài đều không còn. */
    showInstalled: Boolean = true,
    /** package → deep link mở thẳng một màn của app đích khi đã cài, vd "thansohoc://app/dat-ten-con". */
    deepLinks: Map<String, String> = emptyMap(),
) {
    val feed by xpromo.feed.collectAsState()
    val lang = xpromoLang(xpromo)
    val texts = XPromoTexts.of(lang)
    var dismissed by remember { mutableStateOf(setOf<String>()) }
    val ids = targets.map { it.first }.filter { it !in dismissed }
    val tick by xpromo.installTick.collectAsState()
    val app = remember(feed, ids, showInstalled, tick, lang) { xpromo.target(ids, feed, showInstalled, lang) } ?: return
    val installed = remember(app.id, tick) { xpromo.isInstalled(app.id) }
    val headline = targets.firstOrNull { it.first == app.id }?.second.orEmpty()
    val context = LocalContext.current
    LaunchedEffect(app.id, placement) { xpromo.onTargetShown(app, placement) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { dismissed = dismissed + app.id; xpromo.dismiss(app, placement) }) {
                    Icon(Icons.Filled.Close, contentDescription = texts.hide, modifier = Modifier.size(18.dp))
                }
            }
            if (headline.isNotBlank()) {
                Text(
                    headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 10.dp, bottom = 8.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                XPromoIcon(xpromo, app, 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(app.nameIn(lang), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        app.taglineIn(lang), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { xpromo.open(context, app, placement, deepLinks[app.id]) }) { Text(if (installed) openButton else button) }
            }
        }
    }
}
