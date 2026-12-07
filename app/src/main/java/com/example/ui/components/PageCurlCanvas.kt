package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a realistic cylindrical/conical paper page curl between [frontBitmap] and [underBitmap].
 *
 * [curlProgress] == 0f displays [frontBitmap] flat; [curlProgress] == 1f displays [underBitmap] flat.
 * [anchorYFraction] (0..1) and [verticalDragBias] (-1..1) tilt the fold smoothly so corner peels
 * curl diagonally while middle horizontal swipes roll vertically across the page.
 */
@Composable
fun PageCurlCanvas(
    frontBitmap: Bitmap?,
    underBitmap: Bitmap?,
    frontPageNumber: Int,
    underPageNumber: Int,
    curlProgress: Float,
    anchorYFraction: Float,
    verticalDragBias: Float,
    paperColor: Color,
    inkColor: Color,
    colorFilter: ColorFilter?,
    modifier: Modifier = Modifier
) {
    val bgPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val bitmapPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val backMirrorPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val shaderPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val flapShadowPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val flapEdgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
    }
    val fitRect = remember { RectF() }
    val reflectMatrix = remember { Matrix() }
    val matrixValues = remember { FloatArray(9) }
    val flatFrontPath = remember { Path() }
    val flapPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val p = curlProgress.coerceIn(0f, 1f)
        val androidColorFilter = colorFilter?.asAndroidColorFilter()
        val isDark = paperColor.luminance() < 0.3f
        val paperArgb = paperColor.toArgb()

        bitmapPaint.colorFilter = androidColorFilter
        bitmapPaint.alpha = 255
        bgPaint.color = paperArgb

        textPaint.color = inkColor.copy(alpha = 0.55f).toArgb()
        textPaint.textSize = (minOf(w, h) * 0.042f).coerceIn(28f, 52f)

        val canvas = drawContext.canvas.nativeCanvas

        fun drawPageSurface(bmp: Bitmap?, pageNum: Int) {
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                computeFitRect(w, h, bmp.width, bmp.height, fitRect)
                canvas.drawBitmap(bmp, null, fitRect, bitmapPaint)
            } else {
                canvas.drawText("Page $pageNum", w * 0.5f, h * 0.5f, textPaint)
            }
        }

        // Fast paths when flat
        if (p <= 0.001f) {
            drawPageSurface(frontBitmap, frontPageNumber)
            return@Canvas
        }
        if (p >= 0.999f) {
            drawPageSurface(underBitmap, underPageNumber)
            return@Canvas
        }

        // Compute smooth fold angle from touch position & diagonal drag direction
        val centeredY = (anchorYFraction.coerceIn(0f, 1f) - 0.5f) * 2f
        val rawTilt = (centeredY * 0.40f + (-verticalDragBias.coerceIn(-1f, 1f)) * 0.24f)
            .coerceIn(-0.54f, 0.54f)
        val foldAngle = rawTilt * (1f - 0.32f * p * p)
        val nx = cos(foldAngle)
        val ny = sin(foldAngle)
        val n = Offset(nx, ny)

        // Projection range of page rectangle onto fold normal n
        val s0 = 0f
        val s1 = w * nx
        val s2 = h * ny
        val s3 = w * nx + h * ny
        val sMin = minOf(s0, s1, s2, s3)
        val sMax = maxOf(s0, s1, s2, s3)
        val span = (sMax - sMin).coerceAtLeast(1f)
        val d = sMax - p * span

        val pagePoly = listOf(
            Offset(0f, 0f),
            Offset(w, 0f),
            Offset(w, h),
            Offset(0f, h)
        )

        val flatFrontPoly = clipHalfPlane(pagePoly, n, d, keepLessOrEqual = true)
        val peeledPoly = clipHalfPlane(pagePoly, n, d, keepLessOrEqual = false)

        // Strength curve ramps smoothly from 0 at ends and peaks in mid-turn
        val midIntensity = sin(p * PI).toFloat().coerceIn(0f, 1f)
        val edgeFade = (p / 0.06f).coerceIn(0f, 1f) * ((1f - p) / 0.06f).coerceIn(0f, 1f)
        val effectStrength = (0.35f + 0.65f * midIntensity) * edgeFade
        val bowAmount = minOf(w, h) * 0.016f * midIntensity

        // 1. Draw flat underlying page across full bounds
        drawPageSurface(underBitmap, underPageNumber)

        // Anchor point on infinite fold line for parallel gradient shaders
        val centerX = w * 0.5f
        val centerY = h * 0.5f
        val centerProj = centerX * nx + centerY * ny
        val foldAnchorX = centerX + (d - centerProj) * nx
        val foldAnchorY = centerY + (d - centerProj) * ny

        // 2. Soft drop shadow cast by curled fold onto revealed underlying page
        val underShadowW = (w * 0.14f * midIntensity).coerceAtLeast(w * 0.035f) * edgeFade
        if (underShadowW > 1f) {
            shaderPaint.shader = LinearGradient(
                foldAnchorX,
                foldAnchorY,
                foldAnchorX + nx * underShadowW,
                foldAnchorY + ny * underShadowW,
                intArrayOf(
                    Color.Black.copy(alpha = (if (isDark) 0.50f else 0.34f) * effectStrength).toArgb(),
                    Color.Black.copy(alpha = (if (isDark) 0.24f else 0.14f) * effectStrength).toArgb(),
                    Color.Black.copy(alpha = (if (isDark) 0.06f else 0.03f) * effectStrength).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.28f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, shaderPaint)
            shaderPaint.shader = null
        }

        // 3. Draw flat unpeeled portion of front page
        if (flatFrontPoly.size >= 3) {
            buildBowedFoldPath(flatFrontPoly, n, d, bowAmount, flatFrontPath)
            canvas.save()
            canvas.clipPath(flatFrontPath)
            drawPageSurface(frontBitmap, frontPageNumber)

            // Subtle crease ambient occlusion just before the page lifts into the curl
            val creaseW = (w * 0.045f * effectStrength).coerceAtLeast(2f)
            shaderPaint.shader = LinearGradient(
                foldAnchorX - nx * creaseW,
                foldAnchorY - ny * creaseW,
                foldAnchorX,
                foldAnchorY,
                intArrayOf(
                    android.graphics.Color.TRANSPARENT,
                    Color.Black.copy(alpha = (if (isDark) 0.20f else 0.09f) * effectStrength).toArgb()
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, shaderPaint)
            shaderPaint.shader = null
            canvas.restore()
        }

        // 4. Construct and draw the curled back-side flap
        if (peeledPoly.size >= 3) {
            val rollCompress = 0.84f
            val onePlusC = 1f + rollCompress
            val maxRollWidth = w * 0.33f

            val reflectedRawPoly = peeledPoly.map { v ->
                val dist = (v.x * nx + v.y * ny) - d
                Offset(
                    x = v.x - onePlusC * dist * nx,
                    y = v.y - onePlusC * dist * ny
                )
            }
            val flapPoly = clipHalfPlane(
                reflectedRawPoly,
                n,
                d - maxRollWidth,
                keepLessOrEqual = false
            )

            if (flapPoly.size >= 3) {
                buildBowedFoldPath(
                    poly = flapPoly,
                    n = n,
                    d = d,
                    bowAmount = bowAmount,
                    outPath = flapPath,
                    outerLimit = d - maxRollWidth,
                    outerBow = -bowAmount * 0.45f
                )

                // Soft floating shadow cast by the curled paper flap onto pages below
                val blurRadius = (minOf(w, h) * 0.028f * effectStrength).coerceAtLeast(1f)
                flapShadowPaint.color = Color.Black.copy(
                    alpha = (if (isDark) 0.48f else 0.26f) * effectStrength
                ).toArgb()
                flapShadowPaint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
                canvas.save()
                canvas.translate(-nx * (blurRadius * 0.25f), blurRadius * 0.18f)
                canvas.drawPath(flapPath, flapShadowPaint)
                canvas.restore()
                flapShadowPaint.maskFilter = null

                // Clip to the curled flap and paint back-of-paper + mirrored text + cylinder shading
                canvas.save()
                canvas.clipPath(flapPath)

                val backPaperColor = if (isDark) {
                    lerp(paperColor, Color(0xFF2B313F), 0.35f).copy(alpha = 0.96f)
                } else {
                    lerp(paperColor, Color(0xFFE9E4D8), 0.22f).copy(alpha = 0.94f)
                }
                bgPaint.color = backPaperColor.toArgb()
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                // Mirrored front page content visible faintly through paper back
                if (frontBitmap != null && !frontBitmap.isRecycled && frontBitmap.width > 0 && frontBitmap.height > 0) {
                    matrixValues[0] = 1f - onePlusC * nx * nx
                    matrixValues[1] = -onePlusC * nx * ny
                    matrixValues[2] = onePlusC * d * nx
                    matrixValues[3] = -onePlusC * nx * ny
                    matrixValues[4] = 1f - onePlusC * ny * ny
                    matrixValues[5] = onePlusC * d * ny
                    matrixValues[6] = 0f
                    matrixValues[7] = 0f
                    matrixValues[8] = 1f
                    reflectMatrix.setValues(matrixValues)

                    backMirrorPaint.colorFilter = androidColorFilter
                    backMirrorPaint.alpha = ((if (isDark) 0.20f else 0.24f) * 255f).toInt()
                    computeFitRect(w, h, frontBitmap.width, frontBitmap.height, fitRect)

                    canvas.save()
                    canvas.concat(reflectMatrix)
                    canvas.drawBitmap(frontBitmap, null, fitRect, backMirrorPaint)
                    canvas.restore()
                }

                // Cylindrical highlight + crease gradient across the curled flap
                val flapWidth = flapPoly.maxOf { d - (it.x * nx + it.y * ny) }.coerceAtLeast(8f)
                shaderPaint.shader = LinearGradient(
                    foldAnchorX,
                    foldAnchorY,
                    foldAnchorX - nx * flapWidth,
                    foldAnchorY - ny * flapWidth,
                    intArrayOf(
                        Color.Black.copy(alpha = (if (isDark) 0.26f else 0.14f) * effectStrength).toArgb(),
                        android.graphics.Color.TRANSPARENT,
                        Color.White.copy(alpha = if (isDark) 0.12f else 0.38f).toArgb(),
                        Color.Black.copy(alpha = (if (isDark) 0.14f else 0.06f) * effectStrength).toArgb(),
                        Color.Black.copy(alpha = (if (isDark) 0.30f else 0.16f) * effectStrength).toArgb()
                    ),
                    floatArrayOf(0f, 0.16f, 0.45f, 0.80f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, shaderPaint)
                shaderPaint.shader = null
                canvas.restore()

                // Crisp hairline paper edge so curled sheet stands out against matching paper
                flapEdgePaint.color = inkColor.copy(alpha = (if (isDark) 0.22f else 0.13f) * effectStrength).toArgb()
                canvas.drawPath(flapPath, flapEdgePaint)
            }
        }
    }
}

private fun computeFitRect(boxW: Float, boxH: Float, bmpW: Int, bmpH: Int, out: RectF) {
    val bw = bmpW.toFloat().coerceAtLeast(1f)
    val bh = bmpH.toFloat().coerceAtLeast(1f)
    val scale = minOf(boxW / bw, boxH / bh)
    val dw = bw * scale
    val dh = bh * scale
    val left = (boxW - dw) * 0.5f
    val top = (boxH - dh) * 0.5f
    out.set(left, top, left + dw, top + dh)
}

private fun clipHalfPlane(
    poly: List<Offset>,
    normal: Offset,
    limit: Float,
    keepLessOrEqual: Boolean
): List<Offset> {
    if (poly.size < 3) return emptyList()
    val result = ArrayList<Offset>(poly.size + 2)
    val eps = 1e-4f

    fun signedDist(p: Offset): Float = (p.x * normal.x + p.y * normal.y) - limit
    fun isInside(d: Float): Boolean = if (keepLessOrEqual) d <= eps else d >= -eps

    for (i in poly.indices) {
        val cur = poly[i]
        val next = poly[(i + 1) % poly.size]
        val dCur = signedDist(cur)
        val dNext = signedDist(next)
        val curIn = isInside(dCur)
        val nextIn = isInside(dNext)

        if (curIn) {
            result.add(cur)
        }
        if (curIn != nextIn) {
            val denom = dCur - dNext
            if (abs(denom) > 1e-6f) {
                val t = (dCur / denom).coerceIn(0f, 1f)
                result.add(
                    Offset(
                        x = cur.x + (next.x - cur.x) * t,
                        y = cur.y + (next.y - cur.y) * t
                    )
                )
            }
        }
    }
    return result
}

private fun buildBowedFoldPath(
    poly: List<Offset>,
    n: Offset,
    d: Float,
    bowAmount: Float,
    outPath: Path,
    outerLimit: Float? = null,
    outerBow: Float = 0f
) {
    outPath.reset()
    if (poly.isEmpty()) return
    outPath.moveTo(poly[0].x, poly[0].y)

    for (i in poly.indices) {
        val p1 = poly[i]
        val p2 = poly[(i + 1) % poly.size]
        val proj1 = p1.x * n.x + p1.y * n.y
        val proj2 = p2.x * n.x + p2.y * n.y
        val edgeLenSq = (p2.x - p1.x) * (p2.x - p1.x) + (p2.y - p1.y) * (p2.y - p1.y)

        val onFoldEdge = edgeLenSq > 16f && abs(proj1 - d) < 1.5f && abs(proj2 - d) < 1.5f
        val onOuterEdge = outerLimit != null &&
            edgeLenSq > 16f &&
            abs(proj1 - outerLimit) < 1.5f &&
            abs(proj2 - outerLimit) < 1.5f

        when {
            onFoldEdge && abs(bowAmount) > 0.25f -> {
                val midX = (p1.x + p2.x) * 0.5f + n.x * bowAmount
                val midY = (p1.y + p2.y) * 0.5f + n.y * bowAmount
                outPath.quadTo(midX, midY, p2.x, p2.y)
            }
            onOuterEdge && abs(outerBow) > 0.25f -> {
                val midX = (p1.x + p2.x) * 0.5f + n.x * outerBow
                val midY = (p1.y + p2.y) * 0.5f + n.y * outerBow
                outPath.quadTo(midX, midY, p2.x, p2.y)
            }
            else -> {
                outPath.lineTo(p2.x, p2.y)
            }
        }
    }
    outPath.close()
}
