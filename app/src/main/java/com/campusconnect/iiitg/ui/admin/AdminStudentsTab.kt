package com.campusconnect.iiitg.ui.admin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.IIITGConstants
import com.campusconnect.iiitg.model.StudentProfile
import com.campusconnect.iiitg.utils.StudentBulkParseResult
import com.campusconnect.iiitg.utils.StudentBulkParser
import com.campusconnect.iiitg.utils.safeDial
import com.campusconnect.iiitg.viewmodel.AdminDashboardUiState
import com.campusconnect.iiitg.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStudentsTab(
    profile: AdminProfile,
    uiState: AdminDashboardUiState,
    adminViewModel: AdminViewModel
) {
    val context = LocalContext.current
    val canEditStudents = profile.canManageStudents

    var searchQuery by remember { mutableStateOf("") }
    var filterChip by remember { mutableStateOf("All") }

    var inspectedStudent by remember { mutableStateOf<StudentProfile?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var isEditingExisting by remember { mutableStateOf(false) }
    var studentToDelete by remember { mutableStateOf<StudentProfile?>(null) }

    var showImportDialog by remember { mutableStateOf(false) }
    var importModeTab by remember { mutableIntStateOf(0) } // 0 = File / Paste, 1 = Sample Schema
    var rawBulkText by remember { mutableStateOf("") }
    var bulkSourceName by remember { mutableStateOf("pasted.csv") }
    var parsePreview by remember { mutableStateOf<StudentBulkParseResult?>(null) }

    // Student editor form state
    var fEmail by remember { mutableStateOf("") }
    var fRoll by remember { mutableStateOf("") }
    var fName by remember { mutableStateOf("") }
    var fProgramme by remember { mutableStateOf(IIITGConstants.programmes.first()) }
    var fDept by remember { mutableStateOf(IIITGConstants.departments.first()) }
    var fBatch by remember { mutableStateOf("") }
    var fSemester by remember { mutableStateOf("") }
    var fGender by remember { mutableStateOf("") }
    var fHostel by remember { mutableStateOf(IIITGConstants.hostels.first()) }
    var fRoom by remember { mutableStateOf("") }
    var fMessPlan by remember { mutableStateOf(IIITGConstants.messPlans.first()) }
    var fPhone by remember { mutableStateOf("") }
    var fParentName by remember { mutableStateOf("") }
    var fParentRel by remember { mutableStateOf(IIITGConstants.parentRelations.first()) }
    var fParentPhone by remember { mutableStateOf("") }
    var fEmergency by remember { mutableStateOf("") }
    var fBlood by remember { mutableStateOf("") }
    var fAddress by remember { mutableStateOf("") }
    var fVerified by remember { mutableStateOf(true) }

    fun openAddStudent() {
        isEditingExisting = false
        fEmail = ""
        fRoll = ""
        fName = ""
        fProgramme = IIITGConstants.programmes.first()
        fDept = IIITGConstants.departments.first()
        fBatch = ""
        fSemester = ""
        fGender = ""
        fHostel = IIITGConstants.hostels.first()
        fRoom = ""
        fMessPlan = IIITGConstants.messPlans.first()
        fPhone = ""
        fParentName = ""
        fParentRel = IIITGConstants.parentRelations.first()
        fParentPhone = ""
        fEmergency = ""
        fBlood = ""
        fAddress = ""
        fVerified = true
        showEditorDialog = true
    }

    fun openEditStudent(s: StudentProfile) {
        isEditingExisting = true
        fEmail = s.email
        fRoll = s.rollNumber
        fName = s.fullName
        fProgramme = s.programme.ifBlank { "B.Tech" }
        fDept = s.department.ifBlank { "CSE" }
        fBatch = s.batchYear
        fSemester = s.semester
        fGender = s.gender
        fHostel = s.hostel.ifBlank { "Annex-1" }
        fRoom = s.roomNumber
        fMessPlan = s.messPlan.ifBlank { "Regular" }
        fPhone = s.studentPhone
        fParentName = s.parentName
        fParentRel = s.parentRelation.ifBlank { "Father" }
        fParentPhone = s.parentPhone
        fEmergency = s.emergencyContact
        fBlood = s.bloodGroup
        fAddress = s.homeAddress
        fVerified = s.isVerified
        showEditorDialog = true
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val name = uri.lastPathSegment.orEmpty()
                val hint = "$name $mime"
                val parsed = context.contentResolver.openInputStream(uri)?.use { stream ->
                    StudentBulkParser.parseStream(stream, hint)
                } ?: StudentBulkParseResult(emptyList(), listOf("Unable to open selected file."))
                bulkSourceName = name.ifBlank { mime }.ifBlank { "excel_upload" }
                parsePreview = parsed
                if (parsed.students.isEmpty() && parsed.errors.isNotEmpty()) {
                    Toast.makeText(context, parsed.errors.first(), Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Failed to read file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (studentToDelete != null) {
        val target = studentToDelete!!
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Remove Student Record?") },
            text = { Text("Remove ${target.displayLabel} (${target.email}) from the IIITG Student Directory?") },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.deleteStudent(target.email, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    studentToDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) { Text("Cancel") }
            }
        )
    }

    // Read-only detail inspection sheet
    if (inspectedStudent != null) {
        val s = inspectedStudent!!
        AlertDialog(
            onDismissRequest = { inspectedStudent = null },
            title = { Text(s.displayLabel, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Roll Number: ${s.rollNumber.ifBlank { "-" }}", fontWeight = FontWeight.SemiBold)
                    Text("Email: ${s.email}", fontSize = 12.sp, color = Color.Gray)
                    Text("Programme & Dept: ${s.programme} • ${s.department}")
                    if (s.batchYear.isNotBlank() || s.semester.isNotBlank()) {
                        Text("Batch / Sem: ${s.batchYear.ifBlank { "-" }} / Sem ${s.semester.ifBlank { "-" }}")
                    }
                    Text("Hostel & Room: ${s.hostelLine}")
                    Text("Mess Plan: ${s.messPlan}")
                    if (s.gender.isNotBlank()) Text("Gender: ${s.gender}")
                    if (s.bloodGroup.isNotBlank()) Text("Blood Group: ${s.bloodGroup}")
                    if (s.studentPhone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Mobile: ${s.studentPhone}", modifier = Modifier.weight(1f))
                            IconButton(onClick = { safeDial(context, s.studentPhone) }) {
                                Icon(Icons.Default.Call, "Call Student", tint = Color(0xFF2E7D32))
                            }
                        }
                    }
                    if (s.parentName.isNotBlank() || s.parentPhone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Guardian: ${s.parentName} (${s.parentRelation}) ${s.parentPhone}", modifier = Modifier.weight(1f))
                            if (s.parentPhone.isNotBlank()) {
                                IconButton(onClick = { safeDial(context, s.parentPhone) }) {
                                    Icon(Icons.Default.Call, "Call Guardian", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    if (s.emergencyContact.isNotBlank()) Text("Emergency Contact: ${s.emergencyContact}")
                    if (s.homeAddress.isNotBlank()) Text("Address: ${s.homeAddress}", fontSize = 12.sp)
                    Text(
                        text = if (s.isVerified) "Status: Verified (${s.verifiedBy.ifBlank { "IT Cell" }})" else "Status: Pending Verification",
                        fontSize = 12.sp,
                        color = if (s.isVerified) Color(0xFF2E7D32) else Color(0xFFEF6C00),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                if (canEditStudents) {
                    Button(onClick = {
                        val copy = s
                        inspectedStudent = null
                        openEditStudent(copy)
                    }) { Text("Edit") }
                } else {
                    TextButton(onClick = { inspectedStudent = null }) { Text("Close") }
                }
            },
            dismissButton = {
                if (canEditStudents) {
                    TextButton(onClick = { inspectedStudent = null }) { Text("Close") }
                }
            }
        )
    }

    // IT Cell Add/Edit Dialog
    if (showEditorDialog && canEditStudents) {
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (isEditingExisting) "Edit Student Profile" else "Add IIITG Student") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fEmail,
                        onValueChange = { if (!isEditingExisting) fEmail = it.trim().lowercase() },
                        readOnly = isEditingExisting,
                        label = { Text("Institute Email *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fRoll,
                            onValueChange = { fRoll = it },
                            label = { Text("Roll Number *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fBatch,
                            onValueChange = { fBatch = it },
                            label = { Text("Batch Year") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = fName,
                        onValueChange = { fName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StudentDropdown("Programme", fProgramme, IIITGConstants.programmes) { fProgramme = it }
                    StudentDropdown("Department", fDept, IIITGConstants.departments) { fDept = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fSemester,
                            onValueChange = { fSemester = it },
                            label = { Text("Semester") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            StudentDropdown("Gender", fGender.ifBlank { "Male" }, IIITGConstants.genders) { fGender = it }
                        }
                    }
                    StudentDropdown("Hostel / Annex", fHostel, IIITGConstants.hostels) { fHostel = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fRoom,
                            onValueChange = { fRoom = it },
                            label = { Text("Room No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            StudentDropdown("Mess Plan", fMessPlan, IIITGConstants.messPlans) { fMessPlan = it }
                        }
                    }
                    OutlinedTextField(
                        value = fPhone,
                        onValueChange = { fPhone = it },
                        label = { Text("Student Mobile") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fParentName,
                            onValueChange = { fParentName = it },
                            label = { Text("Parent / Guardian Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = fParentRel,
                            onValueChange = { fParentRel = it },
                            label = { Text("Relation") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = fParentPhone,
                        onValueChange = { fParentPhone = it },
                        label = { Text("Parent Contact") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fEmergency,
                            onValueChange = { fEmergency = it },
                            label = { Text("Emergency Contact") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = fBlood,
                            onValueChange = { fBlood = it },
                            label = { Text("Blood Group") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = fAddress,
                        onValueChange = { fAddress = it },
                        label = { Text("Home Address") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Official Records Verified (Lock Roll/Hostel)", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(checked = fVerified, onCheckedChange = { fVerified = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = fEmail.trim().lowercase()
                    if (!clean.contains("@") || fName.isBlank()) {
                        Toast.makeText(context, "Enter valid email and full name", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val student = StudentProfile(
                        email = clean,
                        rollNumber = fRoll,
                        fullName = fName,
                        programme = fProgramme,
                        department = fDept,
                        batchYear = fBatch,
                        semester = fSemester,
                        gender = fGender,
                        hostel = fHostel,
                        roomNumber = fRoom,
                        messPlan = fMessPlan,
                        studentPhone = fPhone,
                        parentName = fParentName,
                        parentRelation = fParentRel,
                        parentPhone = fParentPhone,
                        emergencyContact = fEmergency,
                        bloodGroup = fBlood,
                        homeAddress = fAddress,
                        isVerified = fVerified,
                        verifiedBy = if (fVerified) profile.email else ""
                    )
                    adminViewModel.saveStudent(student, profile) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    showEditorDialog = false
                }) { Text("Save Student") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") }
            }
        )
    }

    // IT Cell Bulk Excel (.xlsx) / CSV / XML Import Dialog
    if (showImportDialog && canEditStudents) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Students (Excel / CSV / XML)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabRow(selectedTabIndex = importModeTab) {
                        Tab(selected = importModeTab == 0, onClick = { importModeTab = 0 }, text = { Text("Upload / Paste") })
                        Tab(selected = importModeTab == 1, onClick = { importModeTab = 1 }, text = { Text("Sheet Format") })
                    }
                    if (importModeTab == 0) {
                        Button(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "text/xml",
                                        "application/xml",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Excel (.xlsx), .csv, or .xml")
                        }
                        if (bulkSourceName != "pasted.csv" && parsePreview != null) {
                            Text("Loaded file: $bulkSourceName", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedTextField(
                            value = rawBulkText,
                            onValueChange = {
                                rawBulkText = it
                                bulkSourceName = "pasted"
                                parsePreview = null
                            },
                            label = { Text("Or Paste CSV / XML Rows Directly") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            maxLines = 7
                        )
                        OutlinedButton(
                            onClick = {
                                parsePreview = StudentBulkParser.parseByExtension(rawBulkText, bulkSourceName)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = rawBulkText.isNotBlank()
                        ) { Text("Validate Pasted Text") }

                        parsePreview?.let { res ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Ready to register: ${res.students.size} valid student(s)",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32),
                                        fontSize = 13.sp
                                    )
                                    if (res.errors.isNotEmpty()) {
                                        Text(
                                            "Warnings (${res.errors.size}): ${res.errors.take(3).joinToString(" | ")}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text("Excel (.xlsx) & CSV Header Columns:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(
                            "Required column: email. Optional: rollNumber, fullName, programme, department, batchYear, semester, gender, hostel, roomNumber, messPlan, studentPhone, parentName, parentRelation, parentPhone, emergencyContact, bloodGroup, homeAddress.",
                            fontSize = 11.sp,
                            color = Color.DarkGray
                        )
                        OutlinedTextField(
                            value = StudentBulkParser.sampleCsvTemplate(),
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Text("Sample XML Format:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        OutlinedTextField(
                            value = StudentBulkParser.sampleXmlTemplate(),
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 6
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                rawBulkText = StudentBulkParser.sampleCsvTemplate()
                                bulkSourceName = "sample.csv"
                                parsePreview = StudentBulkParser.parseCsv(rawBulkText)
                                importModeTab = 0
                            }) { Text("Use Sample CSV") }
                            TextButton(onClick = {
                                rawBulkText = StudentBulkParser.sampleXmlTemplate()
                                bulkSourceName = "sample.xml"
                                parsePreview = StudentBulkParser.parseXml(rawBulkText)
                                importModeTab = 0
                            }) { Text("Use Sample XML") }
                        }
                    }
                }
            },
            confirmButton = {
                val preview = parsePreview
                val hasValidImport = (preview?.students?.isNotEmpty() == true) || rawBulkText.isNotBlank()
                Button(
                    onClick = {
                        val toImport = preview?.students ?: StudentBulkParser.parseByExtension(rawBulkText, bulkSourceName).students
                        if (toImport.isEmpty()) {
                            Toast.makeText(context, "No valid student rows to import", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        adminViewModel.importStudents(toImport, bulkSourceName.ifBlank { "excel_sheet" }, profile) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                        showImportDialog = false
                        rawBulkText = ""
                        parsePreview = null
                    },
                    enabled = hasValidImport
                ) { Text("Register Students") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    val filtered = uiState.students.filter { s ->
        val matchesChip = when (filterChip) {
            "Verified" -> s.isVerified
            "Unverified" -> !s.isVerified
            "All" -> true
            else -> s.hostel.equals(filterChip, ignoreCase = true)
        }
        val q = searchQuery.trim()
        val matchesSearch = q.isBlank() ||
            s.fullName.contains(q, ignoreCase = true) ||
            s.rollNumber.contains(q, ignoreCase = true) ||
            s.email.contains(q, ignoreCase = true) ||
            s.department.contains(q, ignoreCase = true) ||
            s.hostel.contains(q, ignoreCase = true)
        matchesChip && matchesSearch
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (canEditStudents) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { openAddStudent() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Manually", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = {
                        parsePreview = null
                        rawBulkText = ""
                        bulkSourceName = "excel_upload"
                        showImportDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.UploadFile, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Excel / CSV / XML", fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        } else {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(
                    text = "View-Only Directory • Only IT Cell / Super Admin can add, edit, verify, or import student profiles.",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search roll no, name, email, dept, hostel...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val chips = listOf("All", "Verified", "Unverified") + IIITGConstants.hostels
            items(chips) { chip ->
                FilterChip(
                    selected = filterChip == chip,
                    onClick = { filterChip = chip },
                    label = { Text(chip, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching student profiles found.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.email }) { student ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { inspectedStudent = student },
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(student.displayLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    if (student.isVerified) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = "Verified",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = student.shortAcademicLine.ifBlank { student.email },
                                    fontSize = 12.sp,
                                    color = Color.DarkGray
                                )
                                Text(
                                    text = "${student.hostelLine} • ${student.email}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            if (canEditStudents) {
                                IconButton(onClick = { openEditStudent(student) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Student")
                                }
                                IconButton(onClick = { studentToDelete = student }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove Student", tint = Color(0xFFC62828))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
