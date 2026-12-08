package com.infogiant.merihealth.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.theme.BrandColors
import java.io.File
import java.io.FileOutputStream

@Composable
fun RecordsScreen(
    profile: UserProfile,
    periods: List<PeriodEntry>,
    intimacyLogs: List<IntimacyLog>,
    birthControlEvents: List<BirthControlEvent>,
    onDeletePeriod: (String) -> Unit,
    onDeleteIntimacyLog: (String) -> Unit
) {
    val ctx = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }
    var showPdfSelectDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Health Records", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Periods, Intimacy, Birth Control & Pregnancy", fontSize = 12.sp, color = BrandColors.TextMuted)
                }
                Button(
                    onClick = { showPdfSelectDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top Filter Cards
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("ALL" to "All", "PERIOD" to "Period", "SEX" to "Sex", "PREG" to "Pregnancy").forEach { (id, lbl) ->
                val active = filter == id
                Button(
                    onClick = { filter = id },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) BrandColors.DeepRose else Color.White,
                        contentColor = if (active) Color.White else BrandColors.TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
        }

        // Vertical Timeline List
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filter == "ALL" || filter == "PERIOD") {
                    periods.sortedByDescending { it.startDate }.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BrandColors.BlushBg).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Period", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson)
                                Text("${AdCalendar.formatDate(p.startDate)} → ${p.endDate?.let { AdCalendar.formatDate(it) } ?: "Ongoing"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = { onDeletePeriod(p.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete") }
                        }
                    }
                }
                if (filter == "ALL" || filter == "SEX") {
                    intimacyLogs.sortedByDescending { "${it.date}T${it.time}" }.forEach { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF8FB)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Intimacy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                                Text("${AdCalendar.formatDate(s.date)} at ${s.time} | ${s.contraceptiveUsed.labelEn}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Ejaculated inside: ${if (s.ejaculatedInside) "Yes" else "No"} · Emergency Pill: ${if (s.emergencyPillTaken) s.emergencyPillTime ?: "Yes" else "No"}", fontSize = 11.sp)
                            }
                            IconButton(onClick = { onDeleteIntimacyLog(s.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete") }
                        }
                    }
                }
                if ((filter == "ALL" || filter == "PREG") && profile.pregnancy.isPregnant) {
                    val gestation = CycleEngine.computePregnancyGestation(profile.pregnancy, AdCalendar.getTodayIso())
                    Surface(color = Color(0xFFF3E5F5), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pregnancy Timeline", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A148C))
                            Text(
                                if (gestation.hasDate) "Week ${gestation.weeks} (+${gestation.remainderDays} d) · EDD: ${AdCalendar.formatDate(gestation.eddIso)}"
                                else "Pregnancy tracking active (date not set yet)",
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                            )
                            profile.pregnancy.medications.forEach { m ->
                                Text("Med: ${m.name} (${m.dosage}) at ${m.scheduledTime}", fontSize = 11.sp)
                            }
                            profile.pregnancy.weeklyLogs.sortedByDescending { it.week }.forEach { wl ->
                                Text("Weekly Check (Wk ${wl.week}): ${wl.weightKg} kg", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPdfSelectDialog) {
        var incProfile by remember { mutableStateOf(true) }
        var incPeriods by remember { mutableStateOf(true) }
        var incSex by remember { mutableStateOf(true) }
        var incBc by remember { mutableStateOf(true) }
        var incPreg by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showPdfSelectDialog = false },
            title = { Text("Choose Data to Export as PDF", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { incProfile = true; incPeriods = true; incSex = true; incBc = true; incPreg = true }) { Text("All", fontSize = 11.sp) }
                        OutlinedButton(onClick = { incProfile = true; incPeriods = true; incSex = false; incBc = false; incPreg = false }) { Text("Periods Only", fontSize = 11.sp) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = incProfile, onCheckedChange = { incProfile = it }); Text("Profile & BMI Summary", fontSize = 12.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = incPeriods, onCheckedChange = { incPeriods = it }); Text("Period Cycles (${periods.size})", fontSize = 12.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = incSex, onCheckedChange = { incSex = it }); Text("Intimacy Logs (${intimacyLogs.size})", fontSize = 12.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = incBc, onCheckedChange = { incBc = it }); Text("Birth Control Events (${birthControlEvents.size})", fontSize = 12.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = incPreg, onCheckedChange = { incPreg = it }); Text("Pregnancy, Meds & Weight Logs", fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    enabled = incProfile || incPeriods || incSex || incBc || incPreg,
                    onClick = {
                        exportNativePdf(ctx, profile, periods, intimacyLogs, birthControlEvents, incProfile, incPeriods, incSex, incBc, incPreg)
                        showPdfSelectDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)
                ) { Text("Export PDF") }
            },
            dismissButton = { TextButton(onClick = { showPdfSelectDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun exportNativePdf(
    context: Context,
    profile: UserProfile,
    periods: List<PeriodEntry>,
    intimacyLogs: List<IntimacyLog>,
    bcEvents: List<BirthControlEvent>,
    incProfile: Boolean,
    incPeriods: Boolean,
    incSex: Boolean,
    incBc: Boolean,
    incPreg: Boolean
) {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas = page.canvas
    val paint = Paint().apply { textSize = 12f; color = android.graphics.Color.BLACK }
    var y = 48f
    fun line(txt: String) {
        if (y < 800f) { canvas.drawText(txt, 36f, y, paint); y += 18f }
    }
    line("meri Health - Selected Health Records")
    if (incProfile) {
        val bmi = CycleEngine.computeBmiStatus(profile.weightKg, profile.heightCm)
        line("Name: ${profile.name.ifBlank { "User" }} | Goal: ${profile.goal.name} | BMI: ${bmi?.bmi ?: "—"}")
    }
    if (incPeriods) {
        periods.forEach { line("[PERIOD] ${it.startDate} -> ${it.endDate ?: "Ongoing"}") }
    }
    if (incSex) {
        intimacyLogs.forEach { line("[INTIMACY] ${it.date} ${it.time} | ${it.contraceptiveUsed.labelEn} | ecPill=${it.emergencyPillTaken}") }
    }
    if (incBc) {
        bcEvents.forEach { line("[BC] ${it.date} ${it.time} | ${it.method.labelEn} | ${it.note.replace("i-Pill", "Emergency Pill", ignoreCase = true)}") }
    }
    if (incPreg && profile.pregnancy.isPregnant) {
        profile.pregnancy.medications.forEach { line("[MED] ${it.name} (${it.dosage}) at ${it.scheduledTime}") }
        profile.pregnancy.weeklyLogs.sortedBy { it.week }.forEach { line("[PREG WEIGHT] Week ${it.week}: ${it.weightKg} kg (${it.loggedDate})") }
    }
    doc.finishPage(page)

    val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
    val outFile = File(dir, "meri-health-records-${AdCalendar.getTodayIso()}.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    Toast.makeText(context, "Saved PDF: ${outFile.name}", Toast.LENGTH_LONG).show()
}
