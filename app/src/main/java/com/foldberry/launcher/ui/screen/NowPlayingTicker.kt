package com.foldberry.launcher.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.foldberry.launcher.data.NowPlayingText
import com.foldberry.launcher.ui.MediaInfo
import com.foldberry.launcher.ui.SheetFieldColor
import com.foldberry.launcher.ui.icons.FoldBerryIcons
import com.foldberry.launcher.ui.rememberMediaInfo
import kotlinx.coroutines.delay

/** 流す速さ(1 秒あたり)。実機のカバーでは「曲名 - アーティスト」が短めで約 10 秒で抜ける。 */
private val TickerSpeed = 80.dp

/** ジャケットと曲名の間・ジャケットの角の丸み。 */
private val ArtGap = 10.dp
private val ArtCorner = 4.dp

/** 曲名とアーティストが別々に届くアプリで、流し始めてから最初に戻らないように待つ時間。 */
private const val SETTLE_MS = 500L

/** 文字の長さの上限(行の幅の何倍か)。超える分は「…」で省き、日付と通知が隠れる時間を約 17 秒までに抑える(2026-12-25 オーナー決定)。 */
private const val MAX_TEXT_ROWS = 2

/**
 * 最後まで流した曲。開閉で画面が作り直されても同じ曲を流し直さないよう、プロセスで共有する(保存はしない)。
 * 読み書きはメインスレッドだけ。
 */
private var lastShownSong: String? = null

/**
 * 日付の行([content]=日付と通知)に、再生中の曲名を右端から左端へ曲ごとに 1 回流す(仕様書 §4.2。カバーだけ。2026-12-25 オーナー要望)。
 * 先頭にジャケット(動画はサムネイル)を行の高さの正方形で付ける。無ければ音符: 画像が曲名より遅れて届くアプリでも
 * 幅が変わらず、流れている途中で文字がずれないように、場所は常に取って届いたら差し替える。
 * 流れている間は行を丸ごと使い、[content] は描かない(場所は残すので下のカレンダーは動かない。タップも効いたまま)。
 * 途中で止まった(一時停止・ホームを離れた・開閉)ときは流したことにせず、次に条件がそろったら最初から流す。
 */
@Composable
internal fun NowPlayingTicker(style: TextStyle, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val media by rememberMediaInfo()
    val active = (media as? MediaInfo.Active)?.takeIf { it.playing }
    val line = active?.let { NowPlayingText.line(it.title, it.artist) }
    // アートや再生位置の更新では変わらない値にする(更新のたびに最初から流れないように)。
    val song = line?.let { "${active.packageName}\n$it" }

    val measurer = rememberTextMeasurer()
    var rowWidth by remember { mutableIntStateOf(0) }
    val text = remember(line, style, measurer, rowWidth) {
        line?.takeIf { rowWidth > 0 }?.let {
            measurer.measure(
                it, style, overflow = TextOverflow.Ellipsis, softWrap = false, maxLines = 1,
                constraints = Constraints(maxWidth = rowWidth * MAX_TEXT_ROWS),
            )
        }
    }
    val density = LocalDensity.current
    val speed = with(density) { TickerSpeed.toPx() }
    val gap = with(density) { ArtGap.toPx() }
    val art = active?.art
    val note = rememberVectorPainter(FoldBerryIcons.Line.Music)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var rowHeight by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(song, text, rowWidth, rowHeight, speed, lifecycle) {
        if (song == null || text == null || rowWidth == 0) return@LaunchedEffect
        // 他のアプリの表示中・画面オフ中に変わった曲は、ホームが見えたときに流す。
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (song == lastShownSong) return@repeatOnLifecycle
            delay(SETTLE_MS)
            try {
                progress.snapTo(0f)
                running = true
                val millis = ((rowWidth + rowHeight + gap + text.size.width) / speed * 1000).toInt()
                progress.animateTo(1f, tween(millis, easing = LinearEasing))
                lastShownSong = song
            } finally {
                running = false
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .onSizeChanged { rowWidth = it.width; rowHeight = it.height }
            // 自分のレイヤに分ける: 無いと流れている間、背景や時計まで毎フレーム描き直しになる。
            .graphicsLayer()
            // 位置は描画の段階だけで読む(毎フレームの再構成を避ける)。
            .drawWithContent {
                if (!running || text == null) {
                    drawContent()
                } else {
                    val side = size.height
                    val x = size.width - progress.value * (size.width + side + gap + text.size.width)
                    clipRect {
                        translate(left = x) { drawArt(art, note, side) }
                        drawText(text, topLeft = Offset(x + side + gap, (side - text.size.height) / 2f))
                    }
                }
            },
    ) { content() }
}

/** 一辺 [side] の角丸の正方形にジャケットを描く。横長のサムネイルは中央を切り出す(音楽のタイルの Artwork と同じ)。無ければ音符。 */
private fun DrawScope.drawArt(art: ImageBitmap?, note: Painter, side: Float) {
    val shape = Path().apply { addRoundRect(RoundRect(Rect(0f, 0f, side, side), CornerRadius(ArtCorner.toPx()))) }
    clipPath(shape) {
        if (art != null) {
            val crop = minOf(art.width, art.height)
            drawImage(
                art,
                srcOffset = IntOffset((art.width - crop) / 2, (art.height - crop) / 2),
                srcSize = IntSize(crop, crop),
                dstSize = IntSize(side.toInt(), side.toInt()),
            )
        } else {
            drawRect(SheetFieldColor, size = Size(side, side))
            val icon = side * 0.6f
            translate((side - icon) / 2f, (side - icon) / 2f) {
                with(note) { draw(Size(icon, icon), colorFilter = ColorFilter.tint(Color(0x99FFFFFF))) }
            }
        }
    }
}
