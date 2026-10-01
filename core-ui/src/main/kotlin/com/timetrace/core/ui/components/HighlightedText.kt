package com.timetrace.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle

/**
 * Draws [text] with every case-insensitive occurrence of [query] highlighted, which is
 * the 结果高亮关键词 requirement of the search feature.
 */
@Composable
fun HighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    highlightColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    highlightBackground: Color = MaterialTheme.colorScheme.primaryContainer,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val annotated = remember(text, query, highlightColor, highlightBackground) {
        buildAnnotatedString {
            val needle = query.trim()
            if (needle.isEmpty()) {
                append(text)
                return@buildAnnotatedString
            }
            val haystack = text.lowercase()
            val lowerNeedle = needle.lowercase()
            var cursor = 0
            while (cursor < text.length) {
                val hit = haystack.indexOf(lowerNeedle, cursor)
                if (hit < 0) {
                    append(text.substring(cursor))
                    break
                }
                append(text.substring(cursor, hit))
                withStyle(
                    SpanStyle(
                        color = highlightColor,
                        background = highlightBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(text.substring(hit, hit + needle.length))
                }
                cursor = hit + needle.length
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        maxLines = maxLines,
        overflow = overflow
    )
}
