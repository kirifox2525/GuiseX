package com.houvven.guise.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UpdateNotesText(notes: String, modifier: Modifier = Modifier) {
    val body = remember(notes) {
        val document = Parser.builder().build().parse(notes)
        val html = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true).build().render(document)
        AnnotatedString.fromHtml(html)
    }
    Text(body, modifier = modifier, style = MiuixTheme.textStyles.body2)
}
