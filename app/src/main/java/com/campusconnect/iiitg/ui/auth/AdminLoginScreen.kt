package com.campusconnect.iiitg.ui.auth

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.R
import com.campusconnect.iiitg.model.AdminProfile
import com.campusconnect.iiitg.model.AdminRole
import com.campusconnect.iiitg.viewmodel.AppSessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLoginScreen(
    sessionViewModel: AppSessionViewModel,
    onBackToStudentLogin: () -> Unit
) {
    val context = LocalContext.current
    var roleExpanded by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf<AdminRole?>(null) }

    var isFetchingOfficials by remember { mutableStateOf(false) }
    var officials by remember { mutableStateOf<List<AdminProfile>>(emptyList()) }
    var fetchError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedOfficial by remember { mutableStateOf<AdminProfile?>(null) }
    var manualEntryMode by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(selectedRole) {
        val role = selectedRole ?: return@LaunchedEffect
        isFetchingOfficials = true
        fetchError = null
        selectedOfficial = null
        manualEntryMode = false
        searchQuery = ""
        sessionViewModel.fetchOfficialsForRole(role) { result ->
            isFetchingOfficials = false
            result.onSuccess { list ->
                officials = list
            }.onFailure { err ->
                officials = emptyList()
                fetchError = err.localizedMessage ?: "Unable to load officials"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToStudentLogin) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Official / Admin Portal",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(16.dp))

        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = "IIITG Logo",
            modifier = Modifier.size(100.dp)
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Select your administrative role, choose your profile, and authenticate with your verified credentials.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        // Step 1: Role Dropdown
        ExposedDropdownMenuBox(
            expanded = roleExpanded,
            onExpandedChange = { roleExpanded = !roleExpanded }
        ) {
            OutlinedTextField(
                value = selectedRole?.displayName ?: "Select Official Role",
                onValueChange = {},
                readOnly = true,
                label = { Text("1. Select Role") },
                leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = roleExpanded,
                onDismissRequest = { roleExpanded = false }
            ) {
                AdminRole.entries.forEach { role ->
                    DropdownMenuItem(
                        text = { Text(role.displayName) },
                        onClick = {
                            selectedRole = role
                            roleExpanded = false
                        }
                    )
                }
            }
        }

        // Step 2: Personnel List for selected role
        if (selectedRole != null) {
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2. Personnel (${selectedRole!!.shortLabel})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = {
                    manualEntryMode = !manualEntryMode
                    if (manualEntryMode) {
                        selectedOfficial = null
                    }
                }) {
                    Text(if (manualEntryMode) "Pick From List" else "Enter Email Manually", fontSize = 12.sp)
                }
            }

            if (!manualEntryMode) {
                if (officials.size > 3) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search official by name or scope...") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                when {
                    isFetchingOfficials -> {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    fetchError != null -> {
                        Text(fetchError!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                    }
                    officials.isEmpty() -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "No officials listed under ${selectedRole!!.displayName} yet.",
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = { manualEntryMode = true }) {
                                    Text("Sign in with Official Email Instead")
                                }
                            }
                        }
                    }
                    else -> {
                        val filtered = officials.filter {
                            it.displayLabel.contains(searchQuery, ignoreCase = true) ||
                                it.designation.contains(searchQuery, ignoreCase = true) ||
                                it.scope.contains(searchQuery, ignoreCase = true) ||
                                it.email.contains(searchQuery, ignoreCase = true)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filtered.forEach { person ->
                                val isSelected = selectedOfficial?.email == person.email
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedOfficial = person
                                            email = person.email
                                        },
                                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Person,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(person.displayLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text(person.designation, fontSize = 12.sp, color = Color.DarkGray)
                                            Text(person.email, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = person.scope,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 3: Authenticate selected person (or manual entry)
        if (selectedOfficial != null || manualEntryMode) {
            Spacer(Modifier.height(20.dp))
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (selectedOfficial != null) {
                            "3. Verify ${selectedOfficial!!.displayLabel}"
                        } else {
                            "3. Verify Official Account"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (manualEntryMode) email = it.trim().lowercase() },
                        label = { Text("Official Email") },
                        readOnly = !manualEntryMode,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(onClick = {
                            if (email.isNotBlank()) {
                                sessionViewModel.sendPasswordReset(
                                    email = email,
                                    onSuccess = { Toast.makeText(context, "Reset link sent!", Toast.LENGTH_SHORT).show() },
                                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                                )
                            } else {
                                Toast.makeText(context, "Enter email first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Text("Forgot Password?", fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (email.isBlank() || password.isBlank()) {
                                Toast.makeText(context, "Enter email and password", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isSigningIn = true
                            sessionViewModel.loginAsAdmin(
                                email = email,
                                password = password,
                                expectedRole = selectedRole,
                                onSuccess = {
                                    isSigningIn = false
                                },
                                onError = { err ->
                                    isSigningIn = false
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !isSigningIn
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White)
                        } else {
                            Text("Verify & Enter Admin Console")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
