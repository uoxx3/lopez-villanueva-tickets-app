package lopez.villanueva.extensions

import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownToHtmlTest {
    @Test
    fun convertsMarkdownFormattingToHtml() {
        val html = "**Important**\n\n- First item\n- Second item".toHtmlFromMarkdown()

        assertTrue(html.contains("<strong>Important</strong>"))
        assertTrue(html.contains("<ul>"))
        assertTrue(html.contains("<li>First item</li>"))
        assertTrue(html.contains("<li>Second item</li>"))
    }

    @Test
    fun escapesRawHtmlInsteadOfPassingItThrough() {
        val html = "<script>alert(1)</script>".toHtmlFromMarkdown()

        assertTrue(html.contains("&lt;script&gt;"))
        assertTrue(!html.contains("<script>"))
    }
}
