package com.rentzy.design.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * A small set of stroke-based icons built from the Rentzy prototype's SVG paths.
 * Defined in-house (via [PathParser]) so the app needs no `material-icons-extended`
 * dependency. Each icon is drawn in black and recolored by `Icon(tint = …)`.
 */
object RentzyIcons {
    val Home: ImageVector by lazy {
        strokeIcon("home", "M3 10.5 12 3l9 7.5", "M5 9.5V21h14V9.5", "M9.5 21v-6h5v6")
    }
    val Chart: ImageVector by lazy {
        strokeIcon("chart", "M4 20V10M10 20V5M16 20v-7M22 20H2")
    }
    val Building: ImageVector by lazy {
        strokeIcon(
            "building",
            "M6 3h12a2 2 0 0 1 2 2v16H4V5a2 2 0 0 1 2-2z",
            "M8.5 7h1.5M14 7h1.5M8.5 11h1.5M14 11h1.5M8.5 15h1.5M14 15h1.5",
        )
    }
    val Receipt: ImageVector by lazy {
        strokeIcon(
            "receipt",
            "M5 3v18l2-1.4 2 1.4 2-1.4 2 1.4 2-1.4 2 1.4V3l-2 1.4-2-1.4-2 1.4-2-1.4-2 1.4Z",
            "M9 8.5h6M9 12.5h4",
        )
    }
    val Wallet: ImageVector by lazy {
        strokeIcon(
            "wallet",
            "M4 7h16a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z",
            "M3 10h18",
            "M16 14h2",
        )
    }
    val More: ImageVector by lazy {
        strokeIcon("more", "M5 12h.4M11.8 12h.4M18.6 12h.4")
    }
    val Card: ImageVector by lazy {
        strokeIcon(
            "card",
            "M3 6h18a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H3a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1z",
            "M2 10h20",
            "M6 14h4",
        )
    }
    val Folder: ImageVector by lazy {
        strokeIcon(
            "folder",
            "M3 7h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z",
            "M16 7V6a2 2 0 0 0-2-2H6",
        )
    }
    val Plus: ImageVector by lazy {
        strokeIcon("plus", "M12 5v14M5 12h14")
    }
    val Bell: ImageVector by lazy {
        strokeIcon("bell", "M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9", "M13.7 21a2 2 0 0 1-3.4 0")
    }
}

private fun strokeIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
