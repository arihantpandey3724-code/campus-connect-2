package com.campusconnect.iiitg.ui.academics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun GradeCalculator() {
    var currentCpi by remember { mutableStateOf("") }
    var creditsDone by remember { mutableStateOf("") }
    var targetCpi by remember { mutableStateOf("") }
    var calculationResult by remember { mutableStateOf("") }

    // 1. ADD THE STATE VARIABLE HERE
    var totalProgramCredits by remember { mutableStateOf("160") } // Default to 160

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("SPI/CPI Goal Setting", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))

        // 2. ADD THE TEXTFIELD TO YOUR UI HERE
        OutlinedTextField(
            value = totalProgramCredits,
            onValueChange = { totalProgramCredits = it },
            label = { Text("Total Program Credits") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = currentCpi, onValueChange = { currentCpi = it }, label = { Text("Current CPI") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = creditsDone, onValueChange = { creditsDone = it }, label = { Text("Total Credits Completed") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = targetCpi, onValueChange = { targetCpi = it }, label = { Text("Desired Final CPI") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

        Button(
            onClick = {
                val cur = currentCpi.toDoubleOrNull() ?: 0.0
                val done = creditsDone.toDoubleOrNull() ?: 0.0
                val target = targetCpi.toDoubleOrNull() ?: 0.0

                // 3. UPDATE THE CALCULATION LOGIC HERE
                val totalCredits = totalProgramCredits.toDoubleOrNull() ?: 160.0
                val remaining = totalCredits - done

                if (remaining <= 0) {
                    calculationResult = "You have already completed the credits!"
                } else {
                    val neededSPI = ((target * totalCredits) - (cur * done)) / remaining
                    calculationResult = if (neededSPI > 10.0) "Impossible Target (Need > 10 SPI)"
                    else "You need an average of ${String.format("%.2f", neededSPI)} SPI in remaining semesters."
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) { Text("Check Feasibility") }

        if (calculationResult.isNotEmpty()) {
            Card(modifier = Modifier.padding(top = 16.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                Text(calculationResult, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
