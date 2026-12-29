package com.timetrace.feature.sync

import java.time.*
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

data class Snapshot(val name: String, val time: Long, val count: Int, val size: Long)

internal fun snapshotName(time: Long, count: Int) = "timetrace-$time-$count-${UUID.randomUUID()}.zip"
internal val snapshotPattern = Regex("""timetrace-([0-9]{13})-([0-9]{1,9})-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\.zip""")

private val snapshotOrder = compareByDescending<Snapshot> { it.time }.thenBy { it.name }

internal fun snapshots(xml: String): List<Snapshot> {
    require(!xml.contains("<!DOCTYPE", true) && !xml.contains("<!ENTITY", true))
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        isExpandEntityReferences = false
    }
    val doc = factory.newDocumentBuilder().parse(xml.byteInputStream())
    val entries = doc.getElementsByTagNameNS("DAV:", "response")
    return (0 until entries.length).mapNotNull { i ->
        val row = entries.item(i) as Element
        fun field(key: String) = row.getElementsByTagNameNS("DAV:", key).item(0)?.textContent?.trim()
        val name = field("href")?.substringAfterLast('/') ?: return@mapNotNull null
        val match = snapshotPattern.matchEntire(name) ?: return@mapNotNull null
        Snapshot(name, match.groupValues[1].toLong(), match.groupValues[2].toInt(),
            field("getcontentlength")?.toLongOrNull() ?: 0L)
    }.distinctBy { it.name }.sortedWith(snapshotOrder)
}

fun cleanupCandidates(items: List<Snapshot>, today: LocalDate = LocalDate.now(),
                      zone: ZoneId = ZoneId.systemDefault()): List<Snapshot> {
    val newest = items.maxOfOrNull { it.time }
    val days = hashSetOf<Long>()
    val weeks = hashSetOf<Long>()
    return items.sortedWith(snapshotOrder).filter {
        val age = today.toEpochDay() - Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate().toEpochDay()
        val daily = age in 0..6 && days.add(age)
        val weekly = age in 0..27 && weeks.add(age / 7)
        age >= 0 && !daily && !weekly && it.time != newest
    }
}
