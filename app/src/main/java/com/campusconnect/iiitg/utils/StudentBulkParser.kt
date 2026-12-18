package com.campusconnect.iiitg.utils

import com.campusconnect.iiitg.model.StudentProfile
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

data class StudentBulkParseResult(
    val students: List<StudentProfile>,
    val errors: List<String>
)

object StudentBulkParser {

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun parseByExtension(content: String, fileNameOrMime: String): StudentBulkParseResult {
        val hint = fileNameOrMime.lowercase()
        val trimmed = content.trimStart()
        return if (hint.endsWith(".xml") || hint.contains("xml") || trimmed.startsWith("<")) {
            parseXml(content)
        } else {
            parseCsv(content)
        }
    }

    fun parseCsv(csvContent: String): StudentBulkParseResult {
        val rows = parseCsvRows(csvContent)
        if (rows.isEmpty()) {
            return StudentBulkParseResult(emptyList(), listOf("CSV file is empty."))
        }

        val headers = rows.first().map { normalizeKey(it) }
        if (headers.none { it == "email" || it == "studentemail" || it == "instituteemail" }) {
            return StudentBulkParseResult(
                emptyList(),
                listOf("Missing required 'email' column in CSV header.")
            )
        }

        val students = mutableListOf<StudentProfile>()
        val errors = mutableListOf<String>()

        rows.drop(1).forEachIndexed { idx, row ->
            if (row.all { it.isBlank() }) return@forEachIndexed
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
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            }
            val builder = factory.newDocumentBuilder()
            val document = builder.parse(InputSource(StringReader(trimmed)))
            document.documentElement.normalize()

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
