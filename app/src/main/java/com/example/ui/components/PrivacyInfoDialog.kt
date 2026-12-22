package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Privacy & Your Data") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrivacySection(
                    heading = "What Track x collects",
                    body = "Your Google account identifier, display name, and email (for sign-in), plus the goods, gadgets, check-in logs, valuations, and currency preferences you enter."
                )
                PrivacySection(
                    heading = "Photos stay on your device",
                    body = "When you attach an item photo using the Android Photo Picker, Track x stores only a local reference on your device. Photos are never uploaded to cloud servers."
                )
                PrivacySection(
                    heading = "How data is protected",
                    body = "All synced records are encrypted in transit and stored privately under your own user account in Firebase Firestore. Other users cannot view or modify your inventory."
                )
                PrivacySection(
                    heading = "No ads or data selling",
                    body = "Track x contains no third-party advertising SDKs and does not sell or share your personal or inventory data with advertisers."
                )
                PrivacySection(
                    heading = "Delete your data anytime",
                    body = "Open Account & Preferences and tap \"Delete Account & Data\" to permanently remove all of your synced assets, check-in logs, valuation history, and profile."
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_privacy_dialog_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun PrivacySection(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
