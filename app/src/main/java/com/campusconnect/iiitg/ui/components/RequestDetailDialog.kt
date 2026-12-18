package com.campusconnect.iiitg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.campusconnect.iiitg.data.repository.RequestDetailRepository
import com.campusconnect.iiitg.model.IIITGConstants
import com.campusconnect.iiitg.model.RequestQueryMessage
import com.campusconnect.iiitg.model.StudentProfile
import com.campusconnect.iiitg.utils.safeDial
import com.campusconnect.iiitg.viewmodel.AdminViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

enum class RequestKind(val collectionName: String, val title: String) {
    LEAVE("leaves", "Outstation Leave Details"),
    MESS_REBATE("mess_rebates", "Mess Rebate Details"),
    GRIEVANCE("all_grievances", "Grievance Ticket Details")
}

fun requestStatusColor(status: String): Color = when (status) {
    "Approved", "Resolved" -> Color(0xFF2E7D32)
    "Rejected" -> Color(0xFFC62828)
    "Query Raised" -> Color(0xFFE65100)
    "Query Replied" -> Color(0xFF6A1B9A)
    "In Progress" -> Color(0xFF1565C0)
    else -> Color(0xFFEF6C00)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailDialog(
    kind: RequestKind,
    requestData: Map<String, Any>,
    studentProfile: StudentProfile?,
    isAdminView: Boolean,
    queries: List<RequestQueryMessage>,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onVerify: ((note: String) -> Unit)? = null,
    onRaiseQuery: ((fieldRef: String, message: String) -> Unit)? = null,
    onDecision: ((newStatus: String, reason: String) -> Unit)? = null,
    onStudentReply: ((replyText: String) -> Unit)? = null,
    onStudentWithdrawOrCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val status = requestData["status"]?.toString() ?: "Pending"
    val statusColor = requestStatusColor(status)

    val isVerified = requestData["isVerified"] as? Boolean ?: false
    val verifiedBy = requestData["verifiedBy"]?.toString().orEmpty()
    val verificationNote = requestData["verificationNote"]?.toString().orEmpty()
    val adminRemark = requestData["adminRemark"]?.toString().orEmpty()
    val reviewedBy = requestData["reviewedBy"]?.toString().orEmpty()

    var showVerifyBox by remember { mutableStateOf(false) }
    var verifyNoteText by remember { mutableStateOf("") }

    var showRaiseQueryBox by remember { mutableStateOf(false) }
    var queryTopicExpanded by remember { mutableStateOf(false) }
    var queryTopic by remember { mutableStateOf(IIITGConstants.queryTopics.first()) }
    var queryMessage by remember { mutableStateOf("") }

    var decisionReason by remember { mutableStateOf("") }
    var studentReplyText by remember { mutableStateOf("") }

    val actionableForLeaveOrRebate = status in setOf("Pending", "Query Raised", "Query Replied")
    val actionableForGrievance = status != "Resolved"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Surface(
                                    color = statusColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = status.uppercase(),
                                        color = statusColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (isVerified) {
                                    Surface(
                                        color = Color(0xFF2E7D32).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = Color(0xFF2E7D32),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                "VERIFIED",
                                                fontSize = 10.sp,
                                                color = Color(0xFF2E7D32),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Verification strip
                    if (isVerified) {
                        Surface(
                            color = Color(0xFF4CAF50).copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Verified by ${verifiedBy.ifBlank { "Admin" }}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                                if (verificationNote.isNotBlank()) {
                                    Text(verificationNote, fontSize = 12.sp, color = Color.DarkGray, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }

                    // Student Details Card (Admin sees full student directory context; student sees summary)
                    val email = requestData["userEmail"]?.toString().orEmpty()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Student Details", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                if (studentProfile != null) {
                                    Surface(
                                        color = if (studentProfile.isVerified) Color(0xFF2E7D32).copy(alpha = 0.14f) else Color(0xFFEF6C00).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (studentProfile.isVerified) "ID VERIFIED" else "SELF-REPORTED",
                                            color = if (studentProfile.isVerified) Color(0xFF2E7D32) else Color(0xFFEF6C00),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (studentProfile != null) {
                                Text(
                                    text = "${studentProfile.displayLabel} (${studentProfile.rollNumber.ifBlank { "No Roll No." }})",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${studentProfile.programme} • ${studentProfile.department}" +
                                        (studentProfile.batchYear.takeIf { it.isNotBlank() }?.let { " • Batch $it" } ?: "") +
                                        (studentProfile.semester.takeIf { it.isNotBlank() }?.let { " • Sem $it" } ?: ""),
                                    fontSize = 12.sp,
                                    color = Color.DarkGray
                                )
                                Text(
                                    text = "Hostel: ${studentProfile.hostelLine} • Mess: ${studentProfile.messPlan}",
                                    fontSize = 12.sp
                                )
                                if (studentProfile.bloodGroup.isNotBlank()) {
                                    Text("Blood Group: ${studentProfile.bloodGroup}", fontSize = 12.sp, color = Color.DarkGray)
                                }
                                Text("Email: $email", fontSize = 12.sp, color = Color.Gray)

                                if (studentProfile.studentPhone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Student Phone: ${studentProfile.studentPhone}", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        if (isAdminView) {
                                            IconButton(onClick = { safeDial(context, studentProfile.studentPhone) }, modifier = Modifier.size(30.dp)) {
                                                Icon(Icons.Default.Call, "Call Student", tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                if (studentProfile.parentName.isNotBlank() || studentProfile.parentPhone.isNotBlank()) {
                                    val parentLabel = listOfNotNull(
                                        studentProfile.parentName.takeIf { it.isNotBlank() },
                                        studentProfile.parentRelation.takeIf { it.isNotBlank() }?.let { "($it)" },
                                        studentProfile.parentPhone.takeIf { it.isNotBlank() }
                                    ).joinToString(" ")
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Guardian: $parentLabel", fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        if (isAdminView && studentProfile.parentPhone.isNotBlank()) {
                                            IconButton(onClick = { safeDial(context, studentProfile.parentPhone) }, modifier = Modifier.size(30.dp)) {
                                                Icon(Icons.Default.Call, "Call Guardian", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text("Email: $email", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Student IIITG profile record not yet populated.",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    // Request-Specific Information Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = if (kind == RequestKind.GRIEVANCE && requestData["isUrgent"] as? Boolean == true) {
                            BorderStroke(1.5.dp, Color.Red)
                        } else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Request Information", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            val submittedAt = (requestData["timestamp"] as? Timestamp)?.toDate()?.let {
                                SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(it)
                            }.orEmpty()
                            if (submittedAt.isNotBlank()) {
                                DetailKeyValue("Submitted On", submittedAt)
                            }

                            when (kind) {
                                RequestKind.LEAVE -> {
                                    DetailKeyValue("Destination", requestData["destination"]?.toString().orEmpty())
                                    DetailKeyValue("Departure Date", requestData["departureDate"]?.toString().orEmpty())
                                    val ret = requestData["returnDate"]?.toString().orEmpty()
                                    if (ret.isNotBlank()) DetailKeyValue("Expected Return", ret)
                                    val reason = requestData["reason"]?.toString().orEmpty()
                                    if (reason.isNotBlank()) DetailKeyValue("Reason", reason)
                                    val pPhone = requestData["parentContact"]?.toString().orEmpty()
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            DetailKeyValue("Leave Parent Contact", pPhone.ifBlank { "Not specified" })
                                        }
                                        if (isAdminView && pPhone.isNotBlank()) {
                                            IconButton(onClick = { safeDial(context, pPhone) }, modifier = Modifier.size(30.dp)) {
                                                Icon(Icons.Default.Call, "Call Leave Contact", tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                RequestKind.MESS_REBATE -> {
                                    val from = requestData["from"]?.toString().orEmpty()
                                    val to = requestData["to"]?.toString().orEmpty()
                                    val days = AdminViewModel.computeRebateDays(from, to)
                                    DetailKeyValue("From Date", from)
                                    DetailKeyValue("To Date", to)
                                    if (days != null) DetailKeyValue("Total Duration", "$days day(s)")
                                    DetailKeyValue("Reason", requestData["reason"]?.toString().orEmpty().ifBlank { "Not specified" })
                                }
                                RequestKind.GRIEVANCE -> {
                                    val urgent = requestData["isUrgent"] as? Boolean ?: false
                                    if (urgent) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "PRIORITY: ${requestData["urgencyReason"]}",
                                                color = Color.Red,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    DetailKeyValue("Category", requestData["category"]?.toString().orEmpty())
                                    DetailKeyValue("Problem Type", requestData["problemType"]?.toString().orEmpty())
                                    DetailKeyValue("Hostel / Block", requestData["annex"]?.toString().orEmpty())
                                    DetailKeyValue("Location", requestData["location"]?.toString().orEmpty().ifBlank { "General" })
                                    DetailKeyValue("Description", requestData["description"]?.toString().orEmpty())
                                }
                            }
                        }
                    }

                    // Official Decision Reason / Remark (when present)
                    if (adminRemark.isNotBlank() || reviewedBy.isNotBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Official Decision Note", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (adminRemark.isNotBlank()) Text(adminRemark, fontSize = 13.sp)
                                if (reviewedBy.isNotBlank()) Text("Reviewed by: $reviewedBy", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }

                    // Queries & Replies Thread
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.HelpOutline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Queries & Clarifications (${queries.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }

                            if (queries.isEmpty()) {
                                Text(
                                    "No queries raised on this request yet.",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            } else {
                                val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
                                queries.forEach { q ->
                                    val bubbleColor = if (q.isFromAdmin) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                    }
                                    Surface(
                                        color = bubbleColor,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (q.isFromAdmin) "${q.senderName} (${q.senderRole}) • ${q.fieldRef}" else "${q.senderName} (Student Reply)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = fmt.format(q.timestamp.toDate()),
                                                    fontSize = 10.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(q.message, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Admin Workflow Section
                    if (isAdminView) {
                        HorizontalDivider()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onVerify != null && !isVerified) {
                                OutlinedButton(
                                    onClick = { showVerifyBox = !showVerifyBox; showRaiseQueryBox = false },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isBusy
                                ) {
                                    Text("Verify Details")
                                }
                            }
                            val canQuery = if (kind == RequestKind.GRIEVANCE) actionableForGrievance else actionableForLeaveOrRebate
                            if (onRaiseQuery != null && canQuery) {
                                OutlinedButton(
                                    onClick = { showRaiseQueryBox = !showRaiseQueryBox; showVerifyBox = false },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isBusy
                                ) {
                                    Text("Raise Query")
                                }
                            }
                        }

                        if (showVerifyBox && onVerify != null) {
                            Surface(
                                color = Color(0xFF4CAF50).copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = verifyNoteText,
                                        onValueChange = { verifyNoteText = it },
                                        label = { Text("Verification Note (Optional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            onVerify(verifyNoteText)
                                            verifyNoteText = ""
                                            showVerifyBox = false
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Confirm Verified") }
                                }
                            }
                        }

                        if (showRaiseQueryBox && onRaiseQuery != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExposedDropdownMenuBox(
                                        expanded = queryTopicExpanded,
                                        onExpandedChange = { queryTopicExpanded = !queryTopicExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = queryTopic,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Query Field / Topic") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = queryTopicExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = queryTopicExpanded,
                                            onDismissRequest = { queryTopicExpanded = false }
                                        ) {
                                            IIITGConstants.queryTopics.forEach { topic ->
                                                DropdownMenuItem(
                                                    text = { Text(topic) },
                                                    onClick = {
                                                        queryTopic = topic
                                                        queryTopicExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = queryMessage,
                                        onValueChange = { queryMessage = it },
                                        label = { Text("Query Message for Student *") },
                                        placeholder = { Text("Explain what detail or clarification is needed...") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )
                                    Button(
                                        onClick = {
                                            if (queryMessage.isNotBlank()) {
                                                onRaiseQuery(queryTopic, queryMessage)
                                                queryMessage = ""
                                                showRaiseQueryBox = false
                                            }
                                        },
                                        enabled = !isBusy && queryMessage.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Send Query to Student") }
                                }
                            }
                        }

                        val canDecide = if (kind == RequestKind.GRIEVANCE) actionableForGrievance else actionableForLeaveOrRebate
                        if (onDecision != null && canDecide) {
                            OutlinedTextField(
                                value = decisionReason,
                                onValueChange = { decisionReason = it },
                                label = { Text("Reason / Remark for Decision (Optional)") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )

                            if (kind == RequestKind.GRIEVANCE) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onDecision("Pending", decisionReason) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Pending", fontSize = 12.sp) }
                                    Button(
                                        onClick = { onDecision("In Progress", decisionReason) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("In Progress", fontSize = 12.sp) }
                                    Button(
                                        onClick = { onDecision("Resolved", decisionReason) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Resolve", fontSize = 12.sp) }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onDecision("Approved", decisionReason) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { onDecision("Rejected", decisionReason) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    } else {
                        // Student interactive actions: Reply to raised query + Withdraw/Cancel if pending
                        if (status == "Query Raised" && onStudentReply != null) {
                            HorizontalDivider()
                            Surface(
                                color = Color(0xFFE65100).copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE65100).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Action Needed: Reply to Official Query",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFE65100)
                                    )
                                    OutlinedTextField(
                                        value = studentReplyText,
                                        onValueChange = { studentReplyText = it },
                                        label = { Text("Your Reply *") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )
                                    Button(
                                        onClick = {
                                            if (studentReplyText.isNotBlank()) {
                                                onStudentReply(studentReplyText)
                                                studentReplyText = ""
                                            }
                                        },
                                        enabled = !isBusy && studentReplyText.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Send Reply") }
                                }
                            }
                        }

                        if (kind != RequestKind.GRIEVANCE && actionableForLeaveOrRebate && onStudentWithdrawOrCancel != null) {
                            TextButton(
                                onClick = onStudentWithdrawOrCancel,
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Withdraw / Cancel Request", color = Color(0xFFC62828))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailKeyValue(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Text(value.ifBlank { "-" }, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun LiveRequestDetailModal(
    kind: RequestKind,
    requestData: Map<String, Any>,
    studentProfile: StudentProfile?,
    isAdminView: Boolean,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onVerify: ((note: String) -> Unit)? = null,
    onRaiseQuery: ((fieldRef: String, message: String) -> Unit)? = null,
    onDecision: ((newStatus: String, reason: String) -> Unit)? = null,
    onStudentReply: ((replyText: String) -> Unit)? = null,
    onStudentWithdrawOrCancel: (() -> Unit)? = null
) {
    val docId = requestData["docId"]?.toString().orEmpty()
    val repo = remember { RequestDetailRepository() }
    val queries by produceState<List<RequestQueryMessage>>(
        initialValue = emptyList(),
        key1 = kind.collectionName,
        key2 = docId
    ) {
        repo.observeQueries(kind.collectionName, docId).collect { value = it }
    }

    RequestDetailDialog(
        kind = kind,
        requestData = requestData,
        studentProfile = studentProfile,
        isAdminView = isAdminView,
        queries = queries,
        isBusy = isBusy,
        onDismiss = onDismiss,
        onVerify = onVerify,
        onRaiseQuery = onRaiseQuery,
        onDecision = onDecision,
        onStudentReply = onStudentReply,
        onStudentWithdrawOrCancel = onStudentWithdrawOrCancel
    )
}

@Composable
fun RequestSummaryCard(
    title: String,
    subtitle: String,
    metaLine: String,
    status: String,
    isVerified: Boolean = false,
    hasOpenQuery: Boolean = false,
    isUrgent: Boolean = false,
    onClick: () -> Unit
) {
    val statusColor = requestStatusColor(status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(if (isUrgent) 4.dp else 2.dp),
        border = if (isUrgent) BorderStroke(1.5.dp, Color.Red) else null,
        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(color = statusColor.copy(alpha = 0.18f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = status.uppercase(),
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 12.sp, color = Color.DarkGray)
                }
                Text(metaLine, fontSize = 11.sp, color = Color.Gray)

                if (isVerified || hasOpenQuery || isUrgent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        if (isVerified) {
                            Surface(color = Color(0xFF2E7D32).copy(alpha = 0.14f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    "VERIFIED",
                                    color = Color(0xFF2E7D32),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (hasOpenQuery || status == "Query Raised") {
                            Surface(color = Color(0xFFE65100).copy(alpha = 0.16f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    "QUERY OPEN",
                                    color = Color(0xFFE65100),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isUrgent) {
                            Surface(color = Color.Red.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    "URGENT",
                                    color = Color.Red,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open Details",
                tint = Color.Gray
            )
        }
    }
}

@Composable
fun PortalPausedBanner(title: String, message: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        border = BorderStroke(1.5.dp, Color(0xFFC62828)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF44336).copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFC62828))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold, color = Color(0xFFC62828), fontSize = 15.sp)
            }
            Text(message, fontSize = 13.sp, color = Color.DarkGray)
            Text(
                "Previously submitted requests remain active in History, including replies to official queries.",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}
