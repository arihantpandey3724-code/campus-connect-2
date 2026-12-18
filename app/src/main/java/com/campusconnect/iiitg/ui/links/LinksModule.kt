package com.campusconnect.iiitg.ui.links

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusconnect.iiitg.utils.safeOpenUrl

@Composable
fun LinksModule(onBack: () -> Unit) {
    val handler = LocalUriHandler.current
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var intranetExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize().verticalScroll(scroll)) {
        TextButton(onClick = onBack) { Text("← Dashboard") }
        Text("Institute Directory", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(24.dp))

        Text("CAMPUS INTRANET (Local Only)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { intranetExpanded = !intranetExpanded }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Intranet Services", fontWeight = FontWeight.Bold)
                    }
                    Icon(
                        imageVector = if (intranetExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null
                    )
                }

                if (intranetExpanded) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)

                    val intranetSubLinks = listOf(
                        Triple("Intranet Portal", "http://172.16.0.10", Icons.Default.Web),
                        Triple("Leave Application", "http://172.16.0.6", Icons.Default.Description),
                        Triple("Library (Koha Application)", "http://172.16.0.2", Icons.AutoMirrored.Filled.LibraryBooks)
                    )

                    intranetSubLinks.forEach { (name, url, icon) ->
                        ListItem(
                            modifier = Modifier.clickable { safeOpenUrl(handler, context, url) },
                            headlineContent = { Text(name, fontSize = 14.sp, fontWeight = FontWeight.Medium) },
                            leadingContent = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.Gray) },
                            trailingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp), tint = Color.LightGray) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        LinkSection(
            "INSTITUTE ACADEMICS",
            listOf(
                "Institute Website" to "https://www.iiitg.ac.in",
                "Academic Calendar" to "https://www.iiitg.ac.in/calendar",
                "Syllabus/Curriculum" to "https://www.iiitg.ac.in/curriculum",
                "Faculty Profiles" to "https://www.iiitg.ac.in/faculty",
                "SBI Collect (Fee)" to "https://www.onlinesbi.sbi/sbicollect/"
            ),
            handler,
            context
        )

        Spacer(Modifier.height(24.dp))

        LinkSection(
            "GOVERNMENT PORTALS",
            listOf(
                "Scholarship Portal" to "https://scholarships.gov.in",
                "SWAYAM NPTEL" to "https://swayam.gov.in",
                "DigiLocker" to "https://www.digilocker.gov.in",
                "UGC India" to "https://www.ugc.ac.in",
                "National Academic Depository" to "https://nad.gov.in"
            ),
            handler,
            context
        )

        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun LinkSection(title: String, links: List<Pair<String, String>>, handler: UriHandler, context: Context) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        links.forEach { (name, url) ->
            OutlinedButton(
                onClick = { safeOpenUrl(handler, context, url) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name)
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
