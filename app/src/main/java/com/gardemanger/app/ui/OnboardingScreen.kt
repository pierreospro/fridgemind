package com.gardemanger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gardemanger.app.PRIVACY_POLICY_URL
import com.gardemanger.app.ui.theme.Cream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.SageGreen

@Composable
internal fun OnboardingScreen(copy: Copy, onAccept: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Garde-Manger", color = Ink, fontWeight = FontWeight.Bold, fontSize = 32.sp)
        Text(copy.tagline, color = MutedGreen, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        Text(copy.welcomeTitle, color = Ink, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        Text(copy.welcomeBody, color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(copy.aiTitle, color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(copy.aiBody, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                Text(copy.expiryNote, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                TextButton(onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }) {
                    Text(copy.privacy, color = SageGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Button(
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(copy.accept, modifier = Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun SettingsDialog(copy: Copy, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.settings, color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(copy.settingsBody, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                Text(copy.expiryNote, color = MutedGreen, fontSize = 13.sp, lineHeight = 18.sp)
                TextButton(onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }) {
                    Text(copy.privacy, color = SageGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(copy.close, color = SageGreen) }
        },
        containerColor = Cream,
    )
}
