package com.infogiant.merihealth.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.theme.BrandColors

@Composable
fun HelpDialog(
    profile: UserProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var message by remember {
        mutableStateOf("Hello meri Health Team, I have a question.\nGoal: ${profile.goal.name}\nQuestion: ")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Help & WhatsApp Consultation", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message to Health Specialist") }, minLines = 3)
                Button(
                    onClick = {
                        val url = "https://wa.me/9779843447633?text=" + Uri.encode(message)
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.WhatsAppGreen),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Chat on WhatsApp", color = Color.White, fontWeight = FontWeight.Bold) }
                HorizontalDivider(color = BrandColors.RoseBorder)
                HealthRepository.VERIFIED_FAQS.forEach { faq ->
                    Text(faq.question, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(faq.answer, fontSize = 12.sp, color = BrandColors.TextSecondary)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun SettingsDialog(
    profile: UserProfile,
    lang: AppLanguage,
    onChangeLang: (AppLanguage) -> Unit,
    onUpdateProfile: (UserProfile) -> Unit,
    onResetAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmResetScreen by remember { mutableStateOf(false) }

    if (confirmResetScreen) {
        AlertDialog(
            onDismissRequest = { confirmResetScreen = false },
            title = { Text("Reset All meri Health Data?", fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson) },
            text = { Text("This will permanently delete all periods, intimacy logs, pregnancy timeline, medications, and settings on this device.") },
            confirmButton = {
                Button(
                    onClick = { onResetAllData(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PeriodCrimson)
                ) { Text("Yes, Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { confirmResetScreen = false }) { Text("Cancel") } }
        )
        return
    }

    var draft by remember { mutableStateOf(profile) }
    var weightText by remember { mutableStateOf(profile.weightKg?.toString() ?: "") }
    var heightText by remember { mutableStateOf(profile.heightCm?.toString() ?: "") }
    val bmiResult = remember(draft.weightKg, draft.heightCm) { CycleEngine.computeBmiStatus(draft.weightKg, draft.heightCm) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("meri Health Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Language", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(AppLanguage.EN to "EN", AppLanguage.HI to "हिन्दी", AppLanguage.NE to "नेपाली").forEach { (id, lbl) ->
                        OutlinedButton(onClick = { onChangeLang(id) }, modifier = Modifier.weight(1f)) {
                            Text(lbl, fontSize = 11.sp, fontWeight = if (lang == id) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weightText, onValueChange = { weightText = it; draft = draft.copy(weightKg = it.toDoubleOrNull()) }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = heightText, onValueChange = { heightText = it; draft = draft.copy(heightCm = it.toDoubleOrNull()) }, label = { Text("Height (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                bmiResult?.let { bmi ->
                    Text("BMI ${bmi.bmi}: ${bmi.categoryLabel}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = when (bmi.status) { BmiCategoryStatus.GREEN -> BrandColors.SafeMintText; BmiCategoryStatus.YELLOW -> Color(0xFF7A3E00); BmiCategoryStatus.RED -> BrandColors.PeriodCrimson })
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Medication Alarm Sound", fontSize = 13.sp)
                    Switch(checked = draft.alarms.medicationAlarmsEnabled, onCheckedChange = {
                        draft = draft.copy(alarms = draft.alarms.copy(medicationAlarmsEnabled = it))
                    })
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("72h Emergency Pill Alarm", fontSize = 13.sp)
                    Switch(checked = draft.alarms.emergencyPillAlarmsEnabled, onCheckedChange = {
                        draft = draft.copy(alarms = draft.alarms.copy(emergencyPillAlarmsEnabled = it))
                    })
                }
                OutlinedButton(
                    onClick = { confirmResetScreen = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Reset All Data", color = BrandColors.PeriodCrimson, fontWeight = FontWeight.Bold) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpdateProfile(draft); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
