package com.velin.launcher.ui.theme

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

/**
 * 上質な書籍用紙の微細な繊維・粒子感（グレイン）と、
 * 開いたページのような柔らかなエッジ陰影を描画する背景サーフェス。
 *
 * 160x160 のシームレスなグレインタイルを初回のみ生成し ShaderBrush でキャッシュするため、
 * 再描画時の CPU/GPU 負荷を最小限に抑えながら本物の紙のマットな質感を再現します。
 */
@Composable
fun PaperSurface(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = PaperTheme.colors
    val baseColor = if (elevated) colors.paperElevated else colors.paper
    val grainBrush = remember(colors.isDark) {
        createPaperGrainBrush(isDark = colors.isDark)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // 1. ベースの紙色
                drawRect(color = baseColor)

                // 2. 開いた書籍ページの微かな周辺ビネット＆背表紙側（左端）の陰影
                if (!elevated) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to colors.paperVignette.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                            0.07f to Color.Transparent,
                            0.94f to Color.Transparent,
                            1.0f to colors.paperVignette.copy(alpha = if (colors.isDark) 0.25f else 0.32f)
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to colors.paperVignette.copy(alpha = if (colors.isDark) 0.35f else 0.40f),
                            0.10f to Color.Transparent,
                            0.88f to Color.Transparent,
                            1.0f to colors.paperVignette.copy(alpha = if (colors.isDark) 0.40f else 0.45f)
                        )
                    )
                }

                // 3. 微細なコットン紙グレイン粒子タイル
                drawRect(brush = grainBrush)
            },
        content = content
    )
}

/**
 * 書籍用コットン紙の微細な凹凸・繊維粒子の ShaderBrush を生成する。
 */
private fun createPaperGrainBrush(isDark: Boolean): ShaderBrush {
    val size = 160
    val pixels = IntArray(size * size)
    val rng = Random(seed = 192837465)

    // まず2次元のソフトノイズマップを作り、自然な紙肌にする
    val raw = FloatArray(size * size) { rng.nextFloat() * 2f - 1f }

    for (y in 0 until size) {
        val yPrev = (y - 1 + size) % size
        val yNext = (y + 1) % size
        for (x in 0 until size) {
            val xPrev = (x - 1 + size) % size
            val xNext = (x + 1) % size

            val center = raw[y * size + x]
            val neighbors = (
                raw[y * size + xPrev] +
                    raw[y * size + xNext] +
                    raw[yPrev * size + x] +
                    raw[yNext * size + x]
                ) * 0.25f

            // 微粒子と柔らかな紙ムラを合成
            val blended = center * 0.62f + neighbors * 0.38f

            // ごく稀に天然紙特有の極小ファイバー（繊維の点）を混ぜる
            val fiberBoost = if (rng.nextFloat() < 0.006f) -0.85f else 0f
            val value = (blended + fiberBoost).coerceIn(-1f, 1f)

            val pixelColor = if (isDark) {
                if (value >= 0f) {
                    val alpha = (value * 11f).toInt().coerceIn(0, 14)
                    AndroidColor.argb(alpha, 240, 232, 215)
                } else {
                    val alpha = (-value * 14f).toInt().coerceIn(0, 18)
                    AndroidColor.argb(alpha, 0, 0, 0)
                }
            } else {
                if (value >= 0f) {
                    val alpha = (value * 13f).toInt().coerceIn(0, 16)
                    AndroidColor.argb(alpha, 255, 253, 248)
                } else {
                    // 茶褐色の微細な紙繊維トーン
                    val alpha = (-value * 14f).toInt().coerceIn(0, 18)
                    AndroidColor.argb(alpha, 78, 64, 48)
                }
            }
            pixels[y * size + x] = pixelColor
        }
    }

    val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    val shader = ImageShader(
        image = bitmap.asImageBitmap(),
        tileModeX = TileMode.Repeated,
        tileModeY = TileMode.Repeated
    )
    return ShaderBrush(shader)
}
