package com.movie.app.best.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * whats_new markdown blob -> (text, isHeading) list.
 * Headings keep the "##"/"#" prefix stripped; the literal "What's New" heading is dropped.
 */
fun parseWhatsNew(raw: String): List<Pair<String, Boolean>> {
    return raw.lines().mapNotNull { line ->
        val t = line.trim()
        if (t.isEmpty()) return@mapNotNull null
        val isHeading = t.startsWith("#")
        val cleaned = t
            .removePrefix("### ").removePrefix("## ").removePrefix("# ")
            .removePrefix("- ").removePrefix("* ").removePrefix("▸ ")
            .trim()
        if (cleaned.isEmpty()) return@mapNotNull null
        if (isHeading && cleaned.startsWith("What's New", ignoreCase = true)) return@mapNotNull null
        cleaned to isHeading
    }
}

/**
 * Shared, scroll-friendly renderer for the release "What's New" list.
 * Wrap it in a bounded + verticalScroll container so it never pushes the buttons off-screen.
 */
@Composable
fun WhatsNewContent(
    raw: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
    itemColor: Color = Color.White.copy(alpha = 0.78f),
    bulletColor: Color = Color(0xFFE50914),
    headingColor: Color = Color(0xFFFF5252),
) {
    val lines = remember(raw) { parseWhatsNew(raw) }
    Column(modifier = modifier) {
        lines.forEach { (text, isHeading) ->
            if (isHeading) {
                Text(
                    text = text,
                    color = headingColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize.value - 0.5f).sp,
                    modifier = Modifier.padding(top = 11.dp, bottom = 4.dp)
                )
            } else {
                Row(modifier = Modifier.padding(vertical = 2.5.dp)) {
                    Text("▸ ", color = bulletColor, fontSize = fontSize)
                    Text(
                        text = text,
                        color = itemColor,
                        fontSize = fontSize,
                        lineHeight = (fontSize.value * 1.35f).sp
                    )
                }
            }
        }
    }
}
