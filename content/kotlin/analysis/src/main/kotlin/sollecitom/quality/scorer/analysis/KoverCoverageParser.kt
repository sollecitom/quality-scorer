package sollecitom.quality.scorer.analysis

import org.w3c.dom.Element
import sollecitom.quality.scorer.model.CoverageReport
import java.io.File
import java.io.IOException
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses a kover / JaCoCo-format XML report into a [CoverageReport]. The aggregate LINE and BRANCH totals are
 * the `<counter>` elements that are direct children of the root `<report>`. Pure JDK XML — no dependency, and
 * external DTD loading is disabled so it stays offline (JaCoCo reports carry a DOCTYPE).
 */
object KoverCoverageParser {

    fun parseFile(file: File): CoverageReport? = file.takeIf { it.isFile }?.readTextOrNull()?.let(::parse)

    fun parse(xml: String): CoverageReport? {
        val root = try {
            val factory = DocumentBuilderFactory.newInstance()
            runCatching { factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            factory.isValidating = false
            factory.newDocumentBuilder().parse(xml.byteInputStream()).documentElement
        } catch (_: Exception) {
            return null
        } ?: return null

        if (root.tagName != "report") return null
        val counters = (0 until root.childNodes.length)
            .mapNotNull { root.childNodes.item(it) as? Element }
            .filter { it.tagName == "counter" }
        val lineRate = counters.singleOrNull { it.getAttribute("type") == "LINE" }?.let(::rate) ?: return null
        val branches = counters.filter { it.getAttribute("type") == "BRANCH" }
        val branchRate = if (branches.isEmpty()) 1.0 else branches.singleOrNull()?.let(::rate) ?: return null
        return CoverageReport(lineRate = lineRate, branchRate = branchRate)
    }

    private fun rate(counter: Element): Double? {
        val missed = counter.getAttribute("missed").toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val covered = counter.getAttribute("covered").toLongOrNull()?.takeIf { it >= 0 } ?: return null
        if (covered > Long.MAX_VALUE - missed) return null
        val total = missed + covered
        if (total == 0L) return if (counter.getAttribute("type") == "BRANCH") 1.0 else null
        return covered.toDouble() / total
    }
}

private fun File.readTextOrNull(): String? = try {
    readText()
} catch (_: IOException) {
    null
}
