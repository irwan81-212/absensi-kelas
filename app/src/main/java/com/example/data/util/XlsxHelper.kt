package com.example.data.util

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportedStudentRow(
    val nis: String,
    val nama: String,
    val jk: String // "L" or "P"
)

data class AnnualRecapExportRow(
    val no: Int,
    val nis: String,
    val nama: String,
    val jk: String,
    val hadir: Int,
    val sakit: Int,
    val izin: Int,
    val alfa: Int,
    val totalHari: Int,
    val persentase: String
)

object XlsxHelper {

    fun writeTemplateXlsx(outputStream: OutputStream) {
        val headers = listOf("No", "NIS", "Nama Lengkap", "L/P")
        val rows = listOf(
            listOf("1", "2026001", "Contoh Nama Siswa Pertama", "L"),
            listOf("2", "2026002", "Contoh Nama Siswa Kedua", "P")
        )
        writeSimpleXlsx(outputStream, "Template_Siswa", headers, rows)
    }

    fun writeAnnualRecapXlsx(
        outputStream: OutputStream,
        year: Int,
        rows: List<AnnualRecapExportRow>
    ) {
        val headers = listOf(
            "No", "NIS / NISN", "Nama Lengkap Siswa", "L/P",
            "Hadir (H)", "Sakit (S)", "Izin (I)", "Alfa (A)",
            "Total Hari Tercatat", "Persentase Kehadiran"
        )
        val dataRows = rows.map { r ->
            listOf(
                r.no.toString(),
                r.nis.ifBlank { "-" },
                r.nama,
                r.jk,
                r.hadir.toString(),
                r.sakit.toString(),
                r.izin.toString(),
                r.alfa.toString(),
                r.totalHari.toString(),
                r.persentase
            )
        }
        writeSimpleXlsx(outputStream, "Rekap_$year", headers, dataRows)
    }

    private fun writeSimpleXlsx(
        outputStream: OutputStream,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val safeSheetName = escapeXml(sheetName.take(31).ifBlank { "Sheet1" })
        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """.trimIndent()
            )

            writeZipEntry(
                zip,
                "_rels/.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """.trimIndent()
            )

            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets>
                        <sheet name="$safeSheetName" sheetId="1" r:id="rId1"/>
                    </sheets>
                </workbook>
                """.trimIndent()
            )

            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """.trimIndent()
            )

            writeZipEntry(
                zip,
                "xl/styles.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                    <fonts count="2">
                        <font><sz val="11"/><name val="Calibri"/></font>
                        <font><b/><sz val="11"/><name val="Calibri"/></font>
                    </fonts>
                    <fills count="2">
                        <fill><patternFill patternType="none"/></fill>
                        <fill><patternFill patternType="gray125"/></fill>
                    </fills>
                    <borders count="1">
                        <border><left/><right/><top/><bottom/><diagonal/></border>
                    </borders>
                    <cellStyleXfs count="1">
                        <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
                    </cellStyleXfs>
                    <cellXfs count="2">
                        <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                        <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
                    </cellXfs>
                </styleSheet>
                """.trimIndent()
            )

            val sheetXml = buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
                append("<sheetData>")

                // Header row (style s="1" bold)
                append("""<row r="1">""")
                headers.forEachIndexed { colIdx, value ->
                    val ref = "${colLetter(colIdx)}1"
                    append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(value)}</t></is></c>""")
                }
                append("</row>")

                // Data rows
                rows.forEachIndexed { rowOffset, rowValues ->
                    val rowNum = rowOffset + 2
                    append("""<row r="$rowNum">""")
                    rowValues.forEachIndexed { colIdx, value ->
                        val ref = "${colLetter(colIdx)}$rowNum"
                        val numericVal = value.toIntOrNull()
                        if (numericVal != null && (colIdx == 0 || (headers.size > 4 && colIdx in 4..8))) {
                            append("""<c r="$ref"><v>$numericVal</v></c>""")
                        } else {
                            append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
                        }
                    }
                    append("</row>")
                }

                append("</sheetData></worksheet>")
            }
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun parseStudentsFromStream(inputStream: InputStream, fileNameOrMime: String?): List<ImportedStudentRow> {
        val rawBytes = inputStream.readBytes()
        if (rawBytes.isEmpty()) return emptyList()

        // Check ZIP magic bytes ("PK") for .xlsx
        val isZip = rawBytes.size >= 2 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        val rawRows = if (isZip || fileNameOrMime?.contains("sheet", ignoreCase = true) == true || fileNameOrMime?.endsWith(".xlsx", true) == true) {
            parseXlsxRows(rawBytes)
        } else {
            parseCsvRows(rawBytes)
        }

        if (rawRows.isEmpty()) return emptyList()

        val headerRow = rawRows.first().map { it.trim() }
        val namaIdx = findHeaderIndex(headerRow, listOf("Nama Lengkap", "Nama", "NAMA", "Nama Siswa"))
        val nisIdx = findHeaderIndex(headerRow, listOf("NIS", "NISN", "NIS / NISN"))
        val jkIdx = findHeaderIndex(headerRow, listOf("L/P", "JK", "Jenis Kelamin"))

        if (namaIdx == -1) return emptyList()

        val imported = mutableListOf<ImportedStudentRow>()
        for (i in 1 until rawRows.size) {
            val row = rawRows[i]
            val nama = row.getOrNull(namaIdx)?.trim().orEmpty()
            if (nama.isBlank()) continue
            val nis = if (nisIdx >= 0) row.getOrNull(nisIdx)?.trim().orEmpty() else ""
            val jkRaw = if (jkIdx >= 0) row.getOrNull(jkIdx)?.trim().orEmpty().uppercase() else "L"
            val jk = if (jkRaw.startsWith("P")) "P" else "L"
            imported.add(ImportedStudentRow(nis = nis, nama = nama, jk = jk))
        }
        return imported
    }

    private fun findHeaderIndex(headers: List<String>, candidates: List<String>): Int {
        for (candidate in candidates) {
            val idx = headers.indexOfFirst { it.equals(candidate, ignoreCase = true) }
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun parseCsvRows(bytes: ByteArray): List<List<String>> {
        val text = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        return lines.map { line -> splitCsvLine(line, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    name == "xl/sharedStrings.xml" -> sharedStringsBytes = zis.readBytes()
                    name == "xl/worksheets/sheet1.xml" -> firstSheetBytes = zis.readBytes()
                    firstSheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                        firstSheetBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetBytes = firstSheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheet(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var inSi = false
        val currentText = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        currentText.clear()
                    } else if (inSi && parser.name == "t") {
                        currentText.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si" && inSi) {
                        strings.add(currentText.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var inRow = false
        var currentColIdx = 0
        var currentCellType = ""
        var currentCellValue = ""
        var inInlineStr = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableMapOf()
                        }
                        "c" -> if (inRow) {
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = if (ref != null) parseColIndexFromRef(ref) else currentColIdx
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            currentCellValue = ""
                            inInlineStr = false
                        }
                        "is" -> if (inRow) inInlineStr = true
                        "t" -> if (inRow && inInlineStr) {
                            currentCellValue += parser.nextText()
                        }
                        "v" -> if (inRow) {
                            val rawV = parser.nextText()
                            currentCellValue = if (currentCellType == "s") {
                                val idx = rawV.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                            } else {
                                rawV
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "is" -> inInlineStr = false
                        "c" -> if (inRow) {
                            currentRow[currentColIdx] = currentCellValue
                            currentColIdx++
                        }
                        "row" -> if (inRow) {
                            val maxCol = currentRow.keys.maxOrNull() ?: -1
                            if (maxCol >= 0) {
                                val list = (0..maxCol).map { currentRow[it].orEmpty() }
                                rows.add(list)
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseColIndexFromRef(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }
}
