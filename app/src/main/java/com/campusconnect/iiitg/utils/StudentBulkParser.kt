package com.campusconnect.iiitg.utils

import com.campusconnect.iiitg.model.StudentProfile
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

data class StudentBulkParseResult(
    val students: List<StudentProfile>,
    val errors: List<String>
)

object StudentBulkParser {

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun parseStream(input: InputStream, fileNameOrMime: String): StudentBulkParseResult {
        val bytes = input.readBytes()
        return parseBytes(bytes, fileNameOrMime)
    }

    fun parseBytes(bytes: ByteArray, fileNameOrMime: String): StudentBulkParseResult {
        if (bytes.isEmpty()) {
            return StudentBulkParseResult(emptyList(), listOf("Selected file is empty."))
        }
        val hint = fileNameOrMime.lowercase()
        val isZipMagic = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        val isLegacyXlsMagic = bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()

        if (isLegacyXlsMagic || (hint.endsWith(".xls") && !isZipMagic)) {
            return StudentBulkParseResult(
                emptyList(),
                listOf("Legacy Excel (.xls) binary format is not supported directly. In Excel, use Save As -> .xlsx or .csv and upload again.")
            )
        }

        if (hint.endsWith(".xlsx") || hint.contains("spreadsheetml") || isZipMagic) {
            return parseXlsx(bytes)
        }

        val text = bytes.toString(Charsets.UTF_8)
        return parseByExtension(text, fileNameOrMime)
    }

    fun parseByExtension(content: String, fileNameOrMime: String): StudentBulkParseResult {
        val hint = fileNameOrMime.lowercase()
        val trimmed = content.trimStart()
        return if (hint.endsWith(".xml") || hint.contains("xml") || trimmed.startsWith("<")) {
            parseXml(content)
        } else {
            parseCsv(content)
        }
    }

    fun parseXlsx(xlsxBytes: ByteArray): StudentBulkParseResult {
        return try {
            var sharedStringsXml: ByteArray? = null
            var sheet1Xml: ByteArray? = null
            var firstWorksheetName: String? = null

            ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.lowercase()
                    when {
                        name == "xl/sharedstrings.xml" -> sharedStringsXml = zis.readBytes()
                        name == "xl/worksheets/sheet1.xml" -> sheet1Xml = zis.readBytes()
                        name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                            if (sheet1Xml == null && (firstWorksheetName == null || name < firstWorksheetName!!)) {
                                firstWorksheetName = name
                                sheet1Xml = zis.readBytes()
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val sheetBytes = sheet1Xml
                ?: return StudentBulkParseResult(emptyList(), listOf("No worksheet data found inside Excel (.xlsx) file."))

            val sharedStrings = sharedStringsXml?.let { parseSharedStrings(it) } ?: emptyList()
            val rows = parseWorksheetRows(sheetBytes, sharedStrings)
            parseTabularRows(rows, "Excel sheet")
        } catch (e: Exception) {
            StudentBulkParseResult(
                emptyList(),
                listOf("Unable to read Excel (.xlsx) file: ${e.localizedMessage ?: "Invalid workbook"}")
            )
        }
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(bytes))
        val siNodes = doc.getElementsByTagName("si")
        val result = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val si = siNodes.item(i) as? Element ?: continue
            val tNodes = si.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            result += sb.toString()
        }
        return result
    }

    private fun parseWorksheetRows(sheetBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(sheetBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val allRows = mutableListOf<List<String>>()

        for (r in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(r) as? Element ?: continue
            val cellNodes = rowEl.getElementsByTagName("c")
            val rowCells = mutableMapOf<Int, String>()
            var fallbackColIndex = 0
            var maxColIndex = -1

            for (c in 0 until cellNodes.length) {
                val cellEl = cellNodes.item(c) as? Element ?: continue
                val ref = cellEl.getAttribute("r")
                val colIndex = if (ref.isNotBlank()) columnRefToIndex(ref) else fallbackColIndex
                fallbackColIndex = colIndex + 1
                if (colIndex > maxColIndex) maxColIndex = colIndex

                val cellType = cellEl.getAttribute("t")
                val valueText = when (cellType) {
                    "s" -> {
                        val vText = firstDirectChildText(cellEl, "v").trim()
                        val idx = vText.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        val isNodes = cellEl.getElementsByTagName("t")
                        val sb = StringBuilder()
                        for (tIdx in 0 until isNodes.length) {
                            sb.append(isNodes.item(tIdx).textContent.orEmpty())
                        }
                        sb.toString()
                    }
                    else -> {
                        val rawVal = firstDirectChildText(cellEl, "v").trim()
                        // Excel stores integers (e.g. roll numbers / phone numbers) with optional ".0"
                        if (rawVal.endsWith(".0") && rawVal.dropLast(2).all { it.isDigit() }) {
                            rawVal.dropLast(2)
                        } else {
                            rawVal
                        }
                    }
                }
                rowCells[colIndex] = valueText
            }

            if (maxColIndex >= 0) {
                val ordered = List(maxColIndex + 1) { idx -> rowCells[idx].orEmpty() }
                allRows += ordered
            }
        }
        return allRows
    }

    private fun firstDirectChildText(parent: Element, tagName: String): String {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child.nodeType == Node.ELEMENT_NODE && child.nodeName == tagName) {
                return child.textContent.orEmpty()
            }
        }
        return ""
    }

    private fun columnRefToIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch.isLetter()) {
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    fun parseCsv(csvContent: String): StudentBulkParseResult {
        val rows = parseCsvRows(csvContent)
        return parseTabularRows(rows, "CSV file")
    }

    private fun parseTabularRows(rows: List<List<String>>, sourceLabel: String): StudentBulkParseResult {
        val nonBlankRows = rows.filter { row -> row.any { it.isNotBlank() } }
        if (nonBlankRows.isEmpty()) {
            return StudentBulkParseResult(emptyList(), listOf("$sourceLabel is empty."))
        }

        val headers = nonBlankRows.first().map { normalizeKey(it) }
        if (headers.none { it == "email" || it == "studentemail" || it == "instituteemail" || it == "mail" }) {
            return StudentBulkParseResult(
                emptyList(),
                listOf("Missing required 'email' column in $sourceLabel header row.")
            )
        }

        val students = mutableListOf<StudentProfile>()
        val errors = mutableListOf<String>()

        nonBlankRows.drop(1).forEachIndexed { idx, row ->
            val rowNumber = idx + 2
            val map = mutableMapOf<String, String>()
            headers.forEachIndexed { colIdx, key ->
                if (key.isNotBlank() && colIdx < row.size) {
                    map[key] = row[colIdx].trim()
                }
            }
            buildProfileFromMap(map, rowNumber, students, errors)
        }

        return StudentBulkParseResult(students, errors)
    }

    fun parseXml(xmlContent: String): StudentBulkParseResult {
        val trimmed = xmlContent.trim()
        if (trimmed.isEmpty()) {
            return StudentBulkParseResult(emptyList(), listOf("XML file is empty."))
        }

        return try {
            val builder = newSafeDocumentBuilder()
            val document = builder.parse(InputSource(StringReader(trimmed)))
            document.documentElement.normalize()

            // Support Microsoft Excel "XML Spreadsheet 2003" (<Workbook>...<Row><Cell><Data>)
            val excelRows = document.getElementsByTagName("Row")
            if (excelRows.length > 0 && document.getElementsByTagName("Cell").length > 0) {
                val tabular = mutableListOf<List<String>>()
                for (r in 0 until excelRows.length) {
                    val rowEl = excelRows.item(r) as? Element ?: continue
                    val cellList = rowEl.getElementsByTagName("Cell")
                    val rowVals = mutableListOf<String>()
                    for (c in 0 until cellList.length) {
                        val cellEl = cellList.item(c) as? Element ?: continue
                        val dataNodes = cellEl.getElementsByTagName("Data")
                        val valStr = if (dataNodes.length > 0) {
                            dataNodes.item(0).textContent?.trim().orEmpty()
                        } else {
                            cellEl.textContent?.trim().orEmpty()
                        }
                        rowVals += valStr
                    }
                    if (rowVals.any { it.isNotBlank() }) tabular += rowVals
                }
                return parseTabularRows(tabular, "Excel XML")
            }

            val rootTag = document.documentElement.tagName.lowercase()
            val candidateTags = listOf("student", "record", "row", "item")
            val nodeList = candidateTags.asSequence()
                .map { tag -> document.getElementsByTagName(tag) }
                .firstOrNull { it.length > 0 }
                ?: if (rootTag in candidateTags) {
                    document.getElementsByTagName(document.documentElement.tagName)
                } else {
                    null
                }

            if (nodeList == null || nodeList.length == 0) {
                return StudentBulkParseResult(
                    emptyList(),
                    listOf("No <student>, <record>, or <row> elements found in XML.")
                )
            }

            val students = mutableListOf<StudentProfile>()
            val errors = mutableListOf<String>()

            for (i in 0 until nodeList.length) {
                val node = nodeList.item(i) as? Element ?: continue
                val map = mutableMapOf<String, String>()

                val attrs = node.attributes
                for (a in 0 until attrs.length) {
                    val attr = attrs.item(a)
                    val key = normalizeKey(attr.nodeName)
                    if (key.isNotBlank()) map[key] = attr.nodeValue.trim()
                }

                val children = node.childNodes
                for (c in 0 until children.length) {
                    val child = children.item(c)
                    if (child.nodeType == Node.ELEMENT_NODE) {
                        val key = normalizeKey(child.nodeName)
                        val value = child.textContent?.trim().orEmpty()
                        if (key.isNotBlank() && value.isNotEmpty()) {
                            map[key] = value
                        }
                    }
                }

                buildProfileFromMap(map, i + 1, students, errors)
            }

            StudentBulkParseResult(students, errors)
        } catch (e: Exception) {
            StudentBulkParseResult(
                emptyList(),
                listOf("Invalid XML format: ${e.localizedMessage ?: "Parse failure"}")
            )
        }
    }

    private fun newSafeDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    }.newDocumentBuilder()

    private fun buildProfileFromMap(
        map: Map<String, String>,
        rowIndex: Int,
        outStudents: MutableList<StudentProfile>,
        outErrors: MutableList<String>
    ) {
        val rawEmail = firstOf(map, "email", "studentemail", "instituteemail", "mail")
            .trim()
            .lowercase()

        if (!emailRegex.matches(rawEmail)) {
            outErrors += "Row $rowIndex: Invalid or missing email '$rawEmail'."
            return
        }

        val fullName = firstOf(map, "fullname", "name", "studentname")
        val rollNumber = firstOf(map, "rollnumber", "rollno", "roll", "enrollmentno")
        val programme = firstOf(map, "programme", "program", "degree").ifBlank { "B.Tech" }
        val department = firstOf(map, "department", "dept", "branch", "discipline").ifBlank { "CSE" }
        val batchYear = firstOf(map, "batchyear", "batch", "year", "admissionyear")
        val semester = firstOf(map, "semester", "sem")
        val gender = firstOf(map, "gender", "sex")
        val hostel = firstOf(map, "hostel", "annex", "hostelname").ifBlank { "Annex-1" }
        val roomNumber = firstOf(map, "roomnumber", "roomno", "room")
        val messPlan = firstOf(map, "messplan", "mess").ifBlank { "Regular" }
        val studentPhone = firstOf(map, "studentphone", "phone", "mobile", "contact")
        val parentName = firstOf(map, "parentname", "guardianname", "fathername")
        val parentRelation = firstOf(map, "parentrelation", "relation").ifBlank { "Father" }
        val parentPhone = firstOf(map, "parentphone", "parentcontact", "guardianphone")
        val emergencyContact = firstOf(map, "emergencycontact", "emergencyphone", "emergency")
        val bloodGroup = firstOf(map, "bloodgroup", "blood")
        val homeAddress = firstOf(map, "homeaddress", "address")
        val verifiedRaw = firstOf(map, "isverified", "verified")
        val isVerified = when (verifiedRaw.lowercase()) {
            "false", "0", "no" -> false
            else -> true
        }
        val activeRaw = firstOf(map, "isactive", "active")
        val isActive = when (activeRaw.lowercase()) {
            "false", "0", "no" -> false
            else -> true
        }

        outStudents += StudentProfile(
            email = rawEmail,
            rollNumber = rollNumber,
            fullName = fullName,
            programme = programme,
            department = department,
            batchYear = batchYear,
            semester = semester,
            gender = gender,
            hostel = hostel,
            roomNumber = roomNumber,
            messPlan = messPlan,
            studentPhone = studentPhone,
            parentName = parentName,
            parentRelation = parentRelation,
            parentPhone = parentPhone,
            emergencyContact = emergencyContact,
            bloodGroup = bloodGroup,
            homeAddress = homeAddress,
            isVerified = isVerified,
            isActive = isActive
        )
    }

    private fun firstOf(map: Map<String, String>, vararg keys: String): String {
        for (k in keys) {
            val v = map[k]
            if (!v.isNullOrBlank()) return v
        }
        return ""
    }

    private fun normalizeKey(raw: String): String {
        return raw.trim()
            .removePrefix("\uFEFF")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
    }

    internal fun parseCsvRows(input: String): List<List<String>> {
        val cleaned = input.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < cleaned.length && cleaned[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow += cell.toString()
                    cell.clear()
                }
                ch == '\r' -> {
                    if (i + 1 < cleaned.length && cleaned[i + 1] == '\n') i++
                    currentRow += cell.toString()
                    cell.clear()
                    rows += currentRow.toList()
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow += cell.toString()
                    cell.clear()
                    rows += currentRow.toList()
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += cell.toString()
            rows += currentRow.toList()
        }
        return rows
    }

    fun sampleCsvTemplate(): String = """
        email,rollNumber,fullName,programme,department,batchYear,semester,gender,hostel,roomNumber,messPlan,studentPhone,parentName,parentRelation,parentPhone,emergencyContact,bloodGroup,homeAddress
        student23b@iiitg.ac.in,230101045,Aarav Sharma,B.Tech,CSE,2023,6,Male,Annex-1,A-204,Regular,9876543210,Rajesh Sharma,Father,9811122233,9811122233,O+,Guwahati Assam
    """.trimIndent()

    fun sampleXmlTemplate(): String = """
        <students>
          <student>
            <email>student23b@iiitg.ac.in</email>
            <rollNumber>230101045</rollNumber>
            <fullName>Aarav Sharma</fullName>
            <programme>B.Tech</programme>
            <department>CSE</department>
            <batchYear>2023</batchYear>
            <semester>6</semester>
            <gender>Male</gender>
            <hostel>Annex-1</hostel>
            <roomNumber>A-204</roomNumber>
            <messPlan>Regular</messPlan>
            <studentPhone>9876543210</studentPhone>
            <parentName>Rajesh Sharma</parentName>
            <parentRelation>Father</parentRelation>
            <parentPhone>9811122233</parentPhone>
            <emergencyContact>9811122233</emergencyContact>
            <bloodGroup>O+</bloodGroup>
            <homeAddress>Guwahati Assam</homeAddress>
          </student>
        </students>
    """.trimIndent()
}
