package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HayaThemeTokens

/**
 * Refined Islamic geometric 8-point star (Rub el Hizb) with subtle inner crescent.
 */
@Composable
fun HayaEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    primaryColor: Color = HayaThemeTokens.extended.goldAccent,
    centerColor: Color = Color.Transparent,
    description: String? = null
) {
    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (description != null) {
                    Modifier.semantics { contentDescription = description }
                } else {
                    Modifier
                }
            )
    ) {
        val side = this.size.minDimension * 0.64f
        val topLeft = Offset(
            (this.size.width - side) / 2f,
            (this.size.height - side) / 2f
        )
        val strokeWidth = (this.size.minDimension * 0.055f).coerceAtLeast(1.6f)

        if (centerColor != Color.Transparent) {
            drawRect(color = centerColor, topLeft = topLeft, size = Size(side, side))
            rotate(45f) {
                drawRect(color = centerColor, topLeft = topLeft, size = Size(side, side))
            }
        }

        drawRect(
            color = primaryColor,
            topLeft = topLeft,
            size = Size(side, side),
            style = Stroke(width = strokeWidth)
        )
        rotate(45f) {
            drawRect(
                color = primaryColor,
                topLeft = topLeft,
                size = Size(side, side),
                style = Stroke(width = strokeWidth)
            )
        }

        // Inner crescent silhouette using subtle intersecting arcs
        val r = this.size.minDimension * 0.16f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val path = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
        }
        val innerCut = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    cx - r * 0.55f,
                    cy - r * 0.92f,
                    cx + r * 1.15f,
                    cy + r * 0.78f
                )
            )
        }
        val crescent = Path().apply {
            op(path, innerCut, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        drawPath(crescent, color = primaryColor)
    }
}

/**
 * Delicate gold hairline divider featuring a centered diamond motif.
 */
@Composable
fun IslamicGoldDivider(
    modifier: Modifier = Modifier,
    color: Color = HayaThemeTokens.extended.goldAccent.copy(alpha = 0.55f)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val midY = size.height / 2f
            val midX = size.width / 2f
            val gap = 14.dp.toPx()

            drawLine(
                color = color,
                start = Offset(0f, midY),
                end = Offset((midX - gap).coerceAtLeast(0f), midY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = color,
                start = Offset((midX + gap).coerceAtMost(size.width), midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )

            val d = 4.dp.toPx()
            val diamond = Path().apply {
                moveTo(midX, midY - d)
                lineTo(midX + d, midY)
                lineTo(midX, midY + d)
                lineTo(midX - d, midY)
                close()
            }
            drawPath(diamond, color = color)
        }
    }
}
