package com.foldberry.launcher.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// BB OS(Bold 系)風の帯と罫線(2026-11-28 オーナー決定)。カレンダー(docs/mock/calendar2-mock.html の案 B)と
// Hub(docs/mock/hub2-mock.html の案 B)はフリップの表裏なので、同じ色をここ 1 か所で持つ。

/** カードの地と枠線。 */
val BbCardBackground = Color(0xB80E0F13)
val BbCardBorder = Color(0x1AFFFFFF)

/** マス目・行の区切りの罫線。 */
val BbGridLine = Color(0x0DFFFFFF)

/** 帯の上の文字(曜日・日付の帯、種類の列の記号)。 */
val BbBandText = Color(0xB3FFFFFF)

private val HeaderBrush = Brush.verticalGradient(
    0f to Color(0xFF3A3E46), 0.5f to Color(0xFF23262C), 0.51f to Color(0xFF1A1C21), 1f to Color(0xFF15171B),
)
private val SubBandTop = Color(0xFF2A2D33)
private val SubBandBottom = Color(0xFF1F2126)
private val SubBandBrush = Brush.verticalGradient(listOf(SubBandTop, SubBandBottom))
private val SideBandBrush = Brush.horizontalGradient(listOf(SubBandTop, SubBandBottom))
private val HeaderHighlight = Color(0x2EFFFFFF)
private val SubBandEdge = Color(0x99000000)

/** 見出しの帯: 中ほどで光が切れる光沢。上端に明るい線、下端に黒い線。 */
fun Modifier.bbHeaderBand(): Modifier = drawBehind {
    val line = 1.dp.toPx()
    drawRect(HeaderBrush)
    drawRect(HeaderHighlight, size = Size(size.width, line))
    drawRect(Color.Black, Offset(0f, size.height - line), Size(size.width, line))
}

/** 見出しの下の帯(曜日・日付の区切り): 上から下へ暗くなり、下端に暗い線。 */
fun Modifier.bbSubBand(): Modifier = drawBehind {
    val line = 1.dp.toPx()
    drawRect(SubBandBrush)
    drawRect(SubBandEdge, Offset(0f, size.height - line), Size(size.width, line))
}

/** 縦の帯(Hub の種類の列): 左から右へ暗くなり、右端に暗い線。 */
fun Modifier.bbSideBand(): Modifier = drawBehind {
    val line = 1.dp.toPx()
    drawRect(SideBandBrush)
    drawRect(SubBandEdge, Offset(size.width - line, 0f), Size(line, size.height))
}
