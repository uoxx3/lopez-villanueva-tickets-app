package lopez.villanueva.extensions

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer

private val markdownParser = Parser.builder().build()
private val markdownHtmlRenderer = HtmlRenderer.builder()
    .escapeHtml(true)
    .build()

fun String.toHtmlFromMarkdown(): String {
    val document = markdownParser.parse(this)
    return markdownHtmlRenderer.render(document)
}
