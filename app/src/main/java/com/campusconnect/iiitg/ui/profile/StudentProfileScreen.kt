package com.campusconnect.iiitg.ui.profile

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.data.repository.StudentRepository
import com.campusconnect.iiitg.model.IIITGConstants
import com.campusconnect.iiitg.model.StudentProfile
import kotlinx.coroutines.launch

@Composable
fun StudentProfileScreen(
    userEmail: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { StudentRepository() }
    val scope = rememberCoroutineScope()

    val existingProfile by produceState<StudentProfile?>(initialValue = null, key1 = userEmail) {
        repo.observeStudentProfile(userEmail).collect { value = it }
    }

    var rollNumber by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var programme by remember { mutableStateOf(IIITGConstants.programmes.first()) }
    var department by remember { mutableStateOf(IIITGConstants.departments.first()) }
    var batchYear by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(IIITGConstants.genders.first()) }
    var hostel by remember { mutableStateOf(IIITGConstants.hostels.first()) }
    var roomNumber by remember { mutableStateOf("") }
    var messPlan by remember { mutableStateOf(IIITGConstants.messPlans.first()) }
    var studentPhone by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var parentRelation by remember { mutableStateOf(IIITGConstants.parentRelations.first()) }
    var parentPhone by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("") }
    var homeAddress by remember { mutableStateOf("") }

    var isSaving by remember { mutableStateOf(false) }
    var initializedForEmail by remember { mutableStateOf("") }

    LaunchedEffect(existingProfile, userEmail) {
        val loaded = existingProfile
        val tag = "${userEmail}_${loaded?.updatedAt?.seconds ?: 0L}"
        if (loaded != null && initializedForEmail != tag) {
            rollNumber = loaded.rollNumber
            fullName = loaded.fullName
            programme = loaded.programme.ifBlank { "B.Tech" }
            department = loaded.department.ifBlank { "CSE" }
            batchYear = loaded.batchYear
            semester = loaded.semester
            gender = loaded.gender.ifBlank { "Male" }
            hostel = loaded.hostel.ifBlank { "Annex-1" }
            roomNumber = loaded.roomNumber
            messPlan = loaded.messPlan.ifBlank { "Regular" }
            studentPhone = loaded.studentPhone
            parentName = loaded.parentName
            parentRelation = loaded.parentRelation.ifBlank { "Father" }
            parentPhone = loaded.parentPhone
            emergencyContact = loaded.emergencyContact
            bloodGroup = loaded.bloodGroup
            homeAddress = loaded.homeAddress
            initializedForEmail = tag
        }
    }

    val isVerified = existingProfile?.isVerified == true

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("My IIITG Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            color = if (isVerified) Color(0xFF2E7D32).copy(alpha = 0.1f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            shape = RoundedCornerShape(10.dp),
            border = if (isVerified) BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.35f)) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isVerified) Icons.Default.Verified else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isVerified) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isVerified) {
                        "Verified by IT Cell (${existingProfile?.verifiedBy?.ifBlank { "Admin" }}). Official academic & hostel fields are locked; contact details remain editable."
                    } else {
                        "Complete your IIITG details for faster leave, mess rebate, and grievance verification."
                    },
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = userEmail.trim().lowercase(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Institute Email") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { if (!isVerified) rollNumber = it },
                    readOnly = isVerified,
                    label = { Text("Roll Number *") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = batchYear,
                    onValueChange = { if (!isVerified) batchYear = it },
                    readOnly = isVerified,
                    label = { Text("Batch Year") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            ProfileDropdown("Programme", programme, IIITGConstants.programmes, enabled = !isVerified) { programme = it }
            ProfileDropdown("Department", department, IIITGConstants.departments, enabled = !isVerified) { department = it }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Box(modifier = Modifier.weight(1f)) {
                    ProfileDropdown("Gender", gender, IIITGConstants.genders, enabled = !isVerified) { gender = it }
                }
            }

            ProfileDropdown("Hostel / Annex", hostel, IIITGConstants.hostels, enabled = !isVerified) { hostel = it }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { if (!isVerified) roomNumber = it },
                    readOnly = isVerified,
                    label = { Text("Room No.") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Box(modifier = Modifier.weight(1f)) {
                    ProfileDropdown("Mess Plan", messPlan, IIITGConstants.messPlans, enabled = true) { messPlan = it }
                }
            }

            OutlinedTextField(
                value = studentPhone,
                onValueChange = { studentPhone = it },
                label = { Text("Student Mobile Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent / Guardian Name") },
                    modifier = Modifier.weight(1.4f),
                    singleLine = true
                )
                Box(modifier = Modifier.weight(1f)) {
                    ProfileDropdown("Relation", parentRelation, IIITGConstants.parentRelations, enabled = true) { parentRelation = it }
                }
            }

            OutlinedTextField(
                value = parentPhone,
                onValueChange = { parentPhone = it },
                label = { Text("Parent Contact Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Emergency Contact") },
                    modifier = Modifier.weight(1.4f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text("Blood Group") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = homeAddress,
                onValueChange = { homeAddress = it },
                label = { Text("Home Address") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    if (fullName.isBlank() || rollNumber.isBlank()) {
                        Toast.makeText(context, "Full Name and Roll Number are required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSaving = true
                    scope.launch {
                        val updated = StudentProfile(
                            email = userEmail.trim().lowercase(),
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
                            isVerified = existingProfile?.isVerified ?: false,
                            verifiedBy = existingProfile?.verifiedBy.orEmpty()
                        )
                        repo.updateOwnProfileByStudent(userEmail, updated, isVerified)
                            .onSuccess {
                                isSaving = false
                                Toast.makeText(context, "Profile saved!", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                isSaving = false
                                Toast.makeText(context, err.localizedMessage ?: "Failed to save profile", Toast.LENGTH_LONG).show()
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White)
                else Text(if (isVerified) "Update Contact Details" else "Save My Profile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileDropdown(
    label: String,
    selected: String,
    options: List<String>,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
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
