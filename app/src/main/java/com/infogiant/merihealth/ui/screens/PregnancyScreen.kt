package com.infogiant.merihealth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.theme.AdDatePickerField
import com.infogiant.merihealth.ui.theme.BrandColors

@Composable
fun PregnancyScreen(
    profile: UserProfile,
    dataset: PregnancyDatasetJson,
    onUpdateProfile: (UserProfile) -> Unit,
    onRevertToPeriodTab: () -> Unit
) {
    val today = remember { AdCalendar.getTodayIso() }
    val gestation = remember(profile.pregnancy, today) {
        CycleEngine.computePregnancyGestation(profile.pregnancy, today)
    }
    var selectedWeek by remember(gestation.weeks, gestation.hasDate) { mutableIntStateOf(gestation.weeks) }
    var showAddMed by remember { mutableStateOf(false) }
    var showWeeklyLogDialog by remember { mutableStateOf(false) }
    var confirmRevert by remember { mutableStateOf(false) }

    val weekObj = remember(dataset, selectedWeek) {
        dataset.weekly_timeline.find { it.week == selectedWeek } ?: dataset.weekly_timeline.firstOrNull()
    }
    val bmiResult = remember(profile.weightKg, profile.heightCm) {
        CycleEngine.computeBmiStatus(profile.weightKg, profile.heightCm)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(selectedWeek, dataset.weekly_timeline.size) {
        val idx = dataset.weekly_timeline.indexOfFirst { it.week == selectedWeek }
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Active Pregnancy Toggle + Revert to Period Tracking
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pregnancy Tracking", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                        Text(
                            if (gestation.hasDate) "Week ${gestation.weeks} (+${gestation.remainderDays} d) · Due: ${AdCalendar.formatDate(gestation.eddIso)}"
                            else "Enter your conceived date below to calculate week & due date",
                            fontSize = 16.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Switch(
                        checked = profile.pregnancy.isPregnant,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                confirmRevert = true
                            } else {
                                onUpdateProfile(profile.copy(
                                    previousGoal = if (profile.goal == UserGoal.PREGNANT) profile.previousGoal else profile.goal,
                                    goal = UserGoal.PREGNANT,
                                    pregnancy = profile.pregnancy.copy(isPregnant = true)
                                ))
                            }
                        }
                    )
                }

                AdDatePickerField(
                    label = "Conceived Date (A.D., Optional)",
                    valueIso = profile.pregnancy.dateValueIso
                ) { iso ->
                    onUpdateProfile(profile.copy(
                        previousGoal = if (profile.goal == UserGoal.PREGNANT) profile.previousGoal else profile.goal,
                        goal = UserGoal.PREGNANT,
                        pregnancy = profile.pregnancy.copy(isPregnant = true, dateValueIso = iso)
                    ))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (profile.pregnancy.dateValueIso.isNotBlank()) {
                        OutlinedButton(onClick = {
                            onUpdateProfile(profile.copy(pregnancy = profile.pregnancy.copy(dateValueIso = "")))
                        }, modifier = Modifier.weight(1f)) {
                            Text("Clear Date", fontSize = 12.sp, color = BrandColors.DeepRose)
                        }
                    }
                    OutlinedButton(onClick = { confirmRevert = true }, modifier = Modifier.weight(1f)) {
                        Text("Not Pregnant — Revert", fontSize = 12.sp, color = BrandColors.PeriodCrimson, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showAddMed = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Med", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { showWeeklyLogDialog = true }, modifier = Modifier.weight(1f)) {
                        Text("Log Week Weight", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateProfile(profile.copy(alarms = profile.alarms.copy(medicationAlarmsEnabled = !profile.alarms.medicationAlarmsEnabled)))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (profile.alarms.medicationAlarmsEnabled) "Alarm: ON" else "Alarm: OFF", fontSize = 11.sp)
                    }
                }
            }
        }

        // BMI & Weekly Weight Progression Card
        Surface(color = Color.White, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Weekly Pregnancy Weight & Health Progression", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandColors.TextPrimary)
                bmiResult?.let { bmi ->
                    val (bg, fg) = when (bmi.status) {
                        BmiCategoryStatus.GREEN -> BrandColors.SafeMintFill to BrandColors.SafeMintText
                        BmiCategoryStatus.YELLOW -> BrandColors.AmberBg to Color(0xFF7A3E00)
                        BmiCategoryStatus.RED -> Color(0xFFFFEBEE) to BrandColors.PeriodCrimson
                    }
                    Surface(color = bg, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            "BMI ${bmi.bmi} (${bmi.categoryLabel}) · Target pregnancy gain: ${bmi.pregnancyGainRange}",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.padding(10.dp).fillMaxWidth()
                        )
                    }
                }
                if (profile.pregnancy.weeklyLogs.isEmpty()) {
                    Text("No weekly weight entries yet. Tap 'Log Week Weight' to track changes week by week.", fontSize = 12.sp, color = BrandColors.TextMuted)
                } else {
                    val sortedLogs = profile.pregnancy.weeklyLogs.sortedBy { it.week }
                    val delta = sortedLogs.last().weightKg - sortedLogs.first().weightKg
                    Text(
                        "Progression: ${sortedLogs.first().weightKg} kg (Wk ${sortedLogs.first().week}) → ${sortedLogs.last().weightKg} kg (Wk ${sortedLogs.last().week}) · Change: ${if (delta >= 0) "+" else ""}${(kotlin.math.round(delta * 10) / 10.0)} kg",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose
                    )
                    sortedLogs.reversed().take(5).forEach { wl ->
                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(BrandColors.BlushBg).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Wk ${wl.week}: ${wl.weightKg} kg ${if (wl.systolicBp != null && wl.diastolicBp != null) "· BP ${wl.systolicBp}/${wl.diastolicBp}" else ""}", fontSize = 12.sp)
                            IconButton(onClick = {
                                onUpdateProfile(profile.copy(pregnancy = profile.pregnancy.copy(weeklyLogs = profile.pregnancy.weeklyLogs.filter { it.id != wl.id })))
                            }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = BrandColors.TextMuted) }
                        }
                    }
                }
            }
        }

        // Scheduled Medications on Timeline
        if (profile.pregnancy.medications.isNotEmpty()) {
            Surface(color = Color(0xFFF3E5F5), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Color(0xFFCE93D8))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Medication Schedule & Alarm Times", fontWeight = FontWeight.Bold, color = Color(0xFF4A148C), fontSize = 14.sp)
                    profile.pregnancy.medications.forEach { med ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("• ${med.name} (${med.dosage}) at ${med.scheduledTime}", fontSize = 12.sp, color = Color(0xFF4A148C), modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                onUpdateProfile(profile.copy(pregnancy = profile.pregnancy.copy(medications = profile.pregnancy.medications.filter { it.id != med.id })))
                            }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFF6A1B9A)) }
                        }
                    }
                }
            }
        }

        // Compact 1-Phase Visible Scrollable Timeline Selector (Preserves Screen Real Estate)
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Week Selector (Scroll for other weeks)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { if (selectedWeek > 1) selectedWeek-- }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev week", tint = BrandColors.DeepRose)
                        }
                        IconButton(onClick = { if (selectedWeek < 42) selectedWeek++ }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week", tint = BrandColors.DeepRose)
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().height(104.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(dataset.weekly_timeline, key = { it.week }) { w ->
                        val isSel = w.week == selectedWeek
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) BrandColors.RoseBorder else BrandColors.BlushBg)
                                .clickable { selectedWeek = w.week }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Week ${w.week}: ${w.stage_title}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                                Text("Size: ${w.fetal_biometrics.size_comparison}", fontSize = 11.sp, color = BrandColors.TextMuted)
                            }
                            if (gestation.hasDate && w.week == gestation.weeks) {
                                Text("CURRENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                            }
                        }
                    }
                }
            }
        }

        // Focused Current / Selected Phase Baby Development Card (Only 1 Phase Visible)
        weekObj?.let { w ->
            Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Baby Now — Week ${w.week} · ${w.stage_title}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                    Text("Baby Size: ${w.fetal_biometrics.size_comparison} (${w.fetal_biometrics.approximate_length})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("What Has Developed in This Phase:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    w.fetal_development.forEach { Text("• $it", fontSize = 12.sp) }
                    Text("What Mother Should Do Now:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandColors.SafeMintText)
                    w.what_mother_should_do_now.forEach { Text("• $it", fontSize = 12.sp) }
                    Text("Foods to Eat Today (Water: ${w.nutrition_and_food_today.hydration_target_liters}L):", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A3E00))
                    Text(w.nutrition_and_food_today.recommended_foods.joinToString(", "), fontSize = 12.sp)
                    Text("Medications & Supplements:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandColors.FertileBerry)
                    w.baseline_medications_and_supplements.forEach { Text("• $it", fontSize = 12.sp) }
                }
            }
        }
    }

    if (confirmRevert) {
        AlertDialog(
            onDismissRequest = { confirmRevert = false },
            title = { Text("Revert to Period Tracking?", fontWeight = FontWeight.Bold) },
            text = { Text("Your saved periods, intimacy logs, and birth control records remain completely intact. Pregnancy tracking will be turned off.") },
            confirmButton = {
                Button(onClick = {
                    val targetGoal = if (profile.previousGoal == UserGoal.CONCEIVE) UserGoal.CONCEIVE else UserGoal.AVOID
                    onUpdateProfile(profile.copy(goal = targetGoal, pregnancy = profile.pregnancy.copy(isPregnant = false)))
                    confirmRevert = false
                    onRevertToPeriodTab()
                }, colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)) { Text("Confirm & Return to Period") }
            },
            dismissButton = { TextButton(onClick = { confirmRevert = false }) { Text("Cancel") } }
        )
    }

    if (showWeeklyLogDialog) {
        var wkText by remember { mutableStateOf(selectedWeek.toString()) }
        var wtText by remember { mutableStateOf(profile.weightKg?.toString() ?: "") }
        var sysText by remember { mutableStateOf("") }
        var diaText by remember { mutableStateOf("") }
        var kicksText by remember { mutableStateOf("") }
        var sympText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeeklyLogDialog = false },
            title = { Text("Log Weekly Weight & Vitals", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wkText, onValueChange = { wkText = it }, label = { Text("Week (1-42)") }, singleLine = true)
                    OutlinedTextField(value = wtText, onValueChange = { wtText = it }, label = { Text("Weight (kg)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sysText, onValueChange = { sysText = it }, label = { Text("BP Systolic") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = diaText, onValueChange = { diaText = it }, label = { Text("BP Diastolic") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = kicksText, onValueChange = { kicksText = it }, label = { Text("Fetal Kicks (optional)") }, singleLine = true)
                    OutlinedTextField(value = sympText, onValueChange = { sympText = it }, label = { Text("Symptoms / Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val wVal = wtText.toDoubleOrNull()
                    val wkVal = (wkText.toIntOrNull() ?: selectedWeek).coerceIn(1, 42)
                    if (wVal != null && wVal > 0.0) {
                        val entry = PregnancyWeeklyLog(
                            id = "wk-${System.currentTimeMillis()}",
                            week = wkVal,
                            loggedDate = today,
                            weightKg = wVal,
                            systolicBp = sysText.toIntOrNull(),
                            diastolicBp = diaText.toIntOrNull(),
                            fetalKicks = kicksText.trim(),
                            symptoms = sympText.trim()
                        )
                        val updatedLogs = profile.pregnancy.weeklyLogs.filter { it.week != wkVal } + entry
                        onUpdateProfile(profile.copy(weightKg = wVal, pregnancy = profile.pregnancy.copy(weeklyLogs = updatedLogs)))
                    }
                    showWeeklyLogDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWeeklyLogDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddMed) {
        var name by remember { mutableStateOf("") }
        var dosage by remember { mutableStateOf("1 tablet") }
        var time by remember { mutableStateOf("08:00") }
        AlertDialog(
            onDismissRequest = { showAddMed = false },
            title = { Text("Add Pregnancy Medication", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Medication Name") }, singleLine = true)
                    OutlinedTextField(value = dosage, onValueChange = { dosage = it }, label = { Text("Dosage") }, singleLine = true)
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Reminder Time (HH:mm)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val med = MedicationEntry("med-${System.currentTimeMillis()}", name.trim(), dosage.trim(), time.trim())
                        onUpdateProfile(profile.copy(pregnancy = profile.pregnancy.copy(isPregnant = true, medications = profile.pregnancy.medications + med)))
                    }
                    showAddMed = false
                }, colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddMed = false }) { Text("Cancel") } }
        )
    }
}
