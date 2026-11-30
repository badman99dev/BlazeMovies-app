package com.movie.app.best.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Shared custom vector icons used across the app.
 */
object AppIcons {

    /** YouTube-style curved share arrow (points right, sweeping tail). */
    val Share: ImageVector by lazy {
        val nodes = PathParser().parsePathString(
            "M13 5.5v-2a1 1 0 0 1 1.7-.7l6.5 6.5a1 1 0 0 1 0 1.4l-6.5 6.5a1 1 0 0 1-1.7-.7v-2.2" +
                "c-4.6.1-7.4 1.4-9.3 4.1-.5.7-1.6.4-1.6-.5C2.1 11.8 5.6 6 13 5.5z"
        ).toNodes()
        ImageVector.Builder(
            name = "AppShareCurved",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(pathData = nodes, fill = SolidColor(Color.White))
        }.build()
    }

    /**
     * YouTube outline logo (rounded rectangle + play triangle).
     * Path from "YouTube Outline" by Agence DnD (svgrepo, Logo license).
     */
    val YoutubeOutline: ImageVector by lazy {
        val pathData = "M20.5949 4.45999C21.5421 4.71353 22.2865 5.45785 22.54 6.40501" +
            "C22.9982 8.12001 23 11.7004 23 11.7004C23 11.7004 23 15.2807 22.54 16.9957" +
            "C22.2865 17.9429 21.5421 18.6872 20.5949 18.9407C18.88 19.4007 12 19.4007 12 19.4007" +
            "C12 19.4007 5.12001 19.4007 3.405 18.9407C2.45785 18.6872 1.71353 17.9429 1.45999 16.9957" +
            "C1 15.2807 1 11.7004 1 11.7004C1 11.7004 1 8.12001 1.45999 6.40501" +
            "C1.71353 5.45785 2.45785 4.71353 3.405 4.45999C5.12001 4 12 4 12 4" +
            "C12 4 18.88 4 20.5949 4.45999ZM15.5134 11.7007L9.79788 15.0003V8.40101L15.5134 11.7007Z"
        val nodes = PathParser().parsePathString(pathData).toNodes()
        ImageVector.Builder(
            name = "AppYoutubeOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = nodes,
                pathFillType = PathFillType.EvenOdd,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineJoin = StrokeJoin.Round,
                strokeLineCap = StrokeCap.Round
            )
        }.build()
    }
}