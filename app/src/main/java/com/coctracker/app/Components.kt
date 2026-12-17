package com.coctracker.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState

/** প্যানেল কার্ড; onClick দিলে ট্যাপযোগ্য হয় */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.975f else 1f,
        spring(stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Pal.Panel)
            .border(BorderStroke(1.dp, Pal.Line.copy(alpha = 0.7f)), shape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
                else Modifier
            )
            .padding(padding),
        content = content,
    )
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** টাউন হল ব্যাজ: সোনালি প্লেট */
@Composable
fun ThBadge(th: Int, size: Dp = 44.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.verticalGradient(listOf(Pal.Gold, Pal.GoldDeep))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TH", color = Pal.OnGold.copy(alpha = 0.7f), fontSize = (size.value * 0.2f).sp, fontWeight = FontWeight.Bold, lineHeight = (size.value * 0.22f).sp)
            Text("$th", color = Pal.OnGold, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.ExtraBold, lineHeight = (size.value * 0.42f).sp)
        }
    }
}

@Composable
fun Avatar(letter: String, color: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.16f)).border(1.dp, color.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, color = color, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
    }
}

/** অ্যাপের স্মরণীয় উপাদান: সোনালি অ্যানিমেটেড প্রগ্রেস রিং */
@Composable
fun RingProgress(percent: Int, diameter: Dp = 96.dp, stroke: Dp = 10.dp) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(percent) { target = percent / 100f }
    val p by animateFloatAsState(target, tween(1000), label = "ring")
    Box(
        Modifier.size(diameter).drawBehind {
            // রিংয়ের পেছনে হালকা সোনালি আভা: পুরো অ্যাপে একটাই উজ্জ্বল মুহূর্ত
            val r = this.size.minDimension * 0.95f
            drawCircle(Brush.radialGradient(listOf(Pal.Gold.copy(alpha = 0.20f), Color.Transparent), radius = r), radius = r)
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val arcSize = Size(this.size.width - s, this.size.height - s)
            val topLeft = Offset(s / 2, s / 2)
            drawArc(
                color = Pal.Line, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(s),
            )
            rotate(-90f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Pal.GoldDeep, Pal.Gold, Pal.GoldDeep)),
                    startAngle = 0f, sweepAngle = 360f * p, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(s, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(p * 100f + 0.5f).toInt().coerceIn(0, 100)}%", fontWeight = FontWeight.ExtraBold, fontSize = (diameter.value * 0.24f).sp, color = Pal.Text)
            Text("ম্যাক্স", fontSize = (diameter.value * 0.12f).sp, color = Pal.TextLo)
        }
    }
}

@Composable
fun AnimatedBar(progress: Float, color: Color, height: Dp = 8.dp) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(progress) { t = progress }
    val p by animateFloatAsState(t, tween(700), label = "bar")
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(Pal.Line.copy(alpha = 0.6f))) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(p.coerceIn(0f, 1f)).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color))),
        )
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Pal.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Pal.PanelHi.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1)
        Text(label, color = Pal.TextLo, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, desc: String, onClick: () -> Unit, tint: Color = Pal.Text) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint) }
}

@Composable
fun Shimmer(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val a by t.animateFloat(0.35f, 0.8f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Pal.PanelHi.copy(alpha = a)))
}

@Composable
fun LoadingSkeleton(onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onBack != null) RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "ফিরুন", onBack)
        Shimmer(Modifier.fillMaxWidth().height(140.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { Shimmer(Modifier.weight(1f).height(60.dp)) }
        }
        repeat(5) { Shimmer(Modifier.fillMaxWidth().height(68.dp)) }
    }
}

@Composable
fun ErrorState(msg: String, onRetry: () -> Unit, onBack: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("লোড করা যায়নি", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(msg, color = Pal.TextLo, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Pal.Gold, contentColor = Pal.OnGold),
            shape = RoundedCornerShape(14.dp),
        ) { Text("আবার চেষ্টা করুন", fontWeight = FontWeight.Bold) }
        if (onBack != null) TextButton(onClick = onBack) { Text("ফিরে যান", color = Pal.TextLo) }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    Row(modifier.clip(RoundedCornerShape(14.dp)).background(Pal.PanelHi).padding(4.dp)) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) Pal.Gold else Pal.PanelHi, tween(220), label = "segBg")
            val fg by animateColorAsState(if (sel) Pal.OnGold else Pal.TextLo, tween(220), label = "segFg")
            Text(
                label,
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable {
                        if (!sel) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(i)
                        }
                    }
                    .padding(vertical = 9.dp),
                color = fg,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** টেনে রিফ্রেশ: সূচক স্ট্যাটাস বারের নিচে, অ্যাপের রঙে */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CocPullRefresh(isRefreshing: Boolean, onRefresh: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                containerColor = Pal.PanelHi,
                color = Pal.Gold,
            )
        },
        content = content,
    )
}

/** লোডিং, ত্রুটি ও তথ্য আসার মধ্যে নরম ক্রসফেড; একই ধরনের অবস্থার ভেতরে আপডেট হলে ঝিলিক নেই */
@Composable
fun <T> StateCrossfade(state: UiState<T>, content: @Composable (UiState<T>) -> Unit) {
    AnimatedContent(
        targetState = state,
        contentKey = {
            when (it) {
                UiState.Idle, UiState.Loading -> 0
                is UiState.Error -> 1
                is UiState.Success -> 2
            }
        },
        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(180)) },
        label = "stateCrossfade",
    ) { st -> content(st) }
}

@Composable
fun AssetImage(path: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(Avatars.peek(path), path) {
        if (value == null) value = withContext(Dispatchers.IO) { Avatars.load(ctx, path) }
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        bmp?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
    }
}

/** ট্রুপ/স্পেল/হিরোর ছবি; ছবি না থাকলে প্রথম অক্ষরের বৃত্ত */
@Composable
fun ItemIcon(section: Section, name: String, color: Color, size: Dp = 46.dp) {
    val ctx = LocalContext.current
    val path = remember(section, name) { Avatars.find(ctx, section, name) }
    if (path == null) {
        Avatar(name.take(1).uppercase(), color, size)
    } else {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { AssetImage(path, size * 0.92f) }
    }
}

/** টাউন হল / বিল্ডার হলের ছবি ও লেভেল; ছবি না থাকলে সোনালি প্লেট */
@Composable
fun HallBadge(level: Int, size: Dp = 44.dp, builder: Boolean = false) {
    val ctx = LocalContext.current
    val path = remember(level, builder) { Avatars.hall(ctx, level, builder) }
    if (path == null) {
        ThBadge(level, size)
        return
    }
    Box(Modifier.size(size)) {
        AssetImage(path, size)
        Text(
            "$level",
            Modifier.align(Alignment.BottomEnd)
                .background(Pal.Gold, RoundedCornerShape(50))
                .padding(horizontal = (size.value * 0.1f).dp),
            color = Pal.OnGold, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.26f).sp,
        )
    }
}

/** Supercell Fan Content Policy অনুযায়ী বাধ্যতামূলক নোটিশ */
@Composable
fun Disclaimer(modifier: Modifier = Modifier) {
    Text(
        "This content is not affiliated with, endorsed, sponsored, or specifically approved by Supercell and Supercell is not responsible for it. For more information see Supercell's Fan Content Policy: www.supercell.com/fan-content-policy",
        modifier = modifier,
        color = Pal.TextLo,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        textAlign = TextAlign.Center,
    )
}

fun ago(ts: Long): String {
    val m = (System.currentTimeMillis() - ts) / 60_000
    return when {
        m < 1 -> "এইমাত্র"
        m < 60 -> "$m মিনিট আগে"
        m < 1440 -> "${m / 60} ঘণ্টা আগে"
        else -> "${m / 1440} দিন আগে"
    }
}

/** তথ্য কখন হালনাগাদ হয়েছে; রিফ্রেশ ব্যর্থ হলে লাল সতর্কতা */
@Composable
fun FreshnessLine(updatedAt: Long, note: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (note != null) {
            Text("$note। আগের তথ্য দেখাচ্ছে।", color = Pal.Red, style = MaterialTheme.typography.bodySmall)
        }
        if (updatedAt > 0) {
            Text("হালনাগাদ: ${ago(updatedAt)}", color = Pal.TextLo, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** ক্ল্যান ট্যাবের শিল্ড আইকন */
val ShieldIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Shield", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2f)
            lineTo(20f, 5.5f)
            verticalLineTo(12f)
            curveTo(20f, 16.8f, 16.6f, 20.4f, 12f, 22f)
            curveTo(7.4f, 20.4f, 4f, 16.8f, 4f, 12f)
            verticalLineTo(5.5f)
            close()
        }
    }.build()
}
