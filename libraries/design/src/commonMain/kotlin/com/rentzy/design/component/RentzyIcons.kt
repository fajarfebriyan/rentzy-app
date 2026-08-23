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
    val Search: ImageVector by lazy {
        strokeIcon("search", "M11 18a7 7 0 1 1 0-14 7 7 0 0 1 0 14z", "M20 20l-3-3")
    }
    val ChevronLeft: ImageVector by lazy {
        strokeIcon("chevronLeft", "m15 18-6-6 6-6")
    }
    val ChevronRight: ImageVector by lazy {
        strokeIcon("chevronRight", "m9 6 6 6-6 6")
    }
    val Pencil: ImageVector by lazy {
        strokeIcon("pencil", "M12 20h9", "M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z")
    }
    val Close: ImageVector by lazy {
        strokeIcon("close", "M6 6 18 18", "M18 6 6 18")
    }
    val Check: ImageVector by lazy {
        strokeIcon("check", "M20 6 9 17l-5-5")
    }
    val WhatsApp: ImageVector by lazy {
        filledIcon(
            "whatsapp",
            "M12 2a10 10 0 0 0-8.6 15l-1.3 4.7 4.8-1.3A10 10 0 1 0 12 2Zm5.3 14.1c-.2.6-1.3 1.2-1.8 1.2-.5.1-1 .1-1.7-.1-.4-.1-.9-.3-1.6-.6-2.8-1.2-4.6-4-4.7-4.2-.1-.2-1.1-1.5-1.1-2.8 0-1.3.7-2 .9-2.2.2-.3.5-.3.7-.3h.5c.2 0 .4 0 .6.5l.8 1.9c.1.1.1.3 0 .5l-.4.5c-.2.2-.3.4-.1.6.2.4.9 1.4 1.9 2 .8.5 1.1.5 1.3.4.2-.1.5-.6.7-.8.2-.3.4-.2.6-.1l1.8.9c.2.1.4.2.5.3.1.2.1.7-.1 1.4Z",
        )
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

private fun filledIcon(name: String, vararg paths: String): ImageVector =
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
                fill = SolidColor(Color.Black),
                stroke = null,
            )
        }
    }.build()
