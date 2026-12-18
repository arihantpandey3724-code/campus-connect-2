package com.campusconnect.iiitg.ui.academics

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.campusconnect.iiitg.ui.components.DirectorySection

@Composable
fun PhoneDirectory(isAdmin: Boolean = false) {
    DirectorySection(
        collectionName = "directory",
        isAdmin = isAdmin,
        addTitle = "Admin: Add Contact",
        addButtonLabel = "Save to Directory",
        searchPlaceholder = "Search contact...",
        saveToast = "Saved!",
        deleteToast = "Deleted",
        accentColor = MaterialTheme.colorScheme.primary,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    )
}
