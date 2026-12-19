package com.alarmup.app.data

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class BackupRulesTest {
    private fun xml(name: String) = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder().parse(File("src/main/$name.xml"))

    @Test fun excludesAllDataFromCloudAndDeviceTransfer() {
        val app = xml("AndroidManifest").getElementsByTagName("application").item(0) as Element
        assertEquals("false", app.getAttribute("android:allowBackup"))
        assertEquals("@xml/backup_rules", app.getAttribute("android:fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", app.getAttribute("android:dataExtractionRules"))
        val rules = xml("res/xml/data_extraction_rules")
        val expected = setOf("root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref")
        listOf(
            xml("res/xml/backup_rules").documentElement,
            rules.getElementsByTagName("cloud-backup").item(0) as Element,
            rules.getElementsByTagName("device-transfer").item(0) as Element,
        ).forEach { section ->
            val nodes = section.getElementsByTagName("exclude")
            val actual = (0 until nodes.length).map {
                val node = nodes.item(it) as Element
                assertEquals(".", node.getAttribute("path"))
                node.getAttribute("domain")
            }
            assertEquals(expected, actual.toSet())
        }
    }
}
