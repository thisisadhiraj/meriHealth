package com.infogiant.merihealth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.theme.AdDatePickerField
import com.infogiant.merihealth.ui.theme.BrandColors

@Composable
fun PeriodScreen(
    profile: UserProfile,
    periods: List<PeriodEntry>,
    intimacyLogs: List<IntimacyLog>,
    birthControlEvents: List<BirthControlEvent>,
    selectedDateIso: String,
    onSelectDateIso: (String) -> Unit,
    onChangeGoal: (UserGoal) -> Unit,
    onLogPeriodStartToday: () -> Unit,
    onLogPeriodEndToday: () -> Unit,
    onUpdateLatestPeriod: (String, String, String?) -> Unit,
    onDeletePeriod: (String) -> Unit,
    onAddIntimacyLog: (IntimacyLog) -> Unit,
    onUpdateLatestIntimacyLog: (IntimacyLog) -> Unit,
    onDeleteIntimacyLog: (String) -> Unit,
    onLogIpillNow: () -> Unit
) {
    val todayIso = remember { AdCalendar.getTodayIso() }
    val initAd = remember(selectedDateIso) { AdCalendar.parseIso(selectedDateIso) }
    var viewYear by remember { mutableIntStateOf(initAd.year) }
    var viewMonth by remember { mutableIntStateOf(initAd.month) }

    var showSexDialog by remember { mutableStateOf(false) }
    var editingSex by remember { mutableStateOf<IntimacyLog?>(null) }
    var editingPeriod by remember { mutableStateOf<PeriodEntry?>(null) }

    val metrics = remember(periods, profile) { CycleEngine.computeCycleMetrics(periods, profile) }
    val monthGrid = remember(viewYear, viewMonth, todayIso) { AdCalendar.buildMonthGrid(viewYear, viewMonth, todayIso) }
    val selectedStatus = remember(selectedDateIso, periods, intimacyLogs, profile, metrics) {
        CycleEngine.evaluateCycleDay(selectedDateIso, periods, intimacyLogs, profile, metrics)
    }
    val active72h = remember(intimacyLogs, periods, profile, metrics) {
        CycleEngine.findActive72hReminder(intimacyLogs, periods, profile, metrics)
    }
    val mostRecentPeriodId = remember(periods) { periods.maxByOrNull { it.startDate }?.id }
    val mostRecentSexId = remember(intimacyLogs) { intimacyLogs.maxByOrNull { "${it.date}T${it.time}" }?.id }
    val bmiResult = remember(profile.weightKg, profile.heightCm) {
        CycleEngine.computeBmiStatus(profile.weightKg, profile.heightCm)
    }
    val pillWarnings = remember(profile, intimacyLogs, birthControlEvents, todayIso) {
        CycleEngine.computePillSafetyWarnings(profile, intimacyLogs, birthControlEvents, todayIso)
    }
    val recentSexLog = remember(intimacyLogs, todayIso) {
        intimacyLogs
            .filter { AdCalendar.diffDaysIso(it.date, todayIso) in 0..5 }
            .maxByOrNull { "${it.date}T${it.time}" }
    }
    val postSexSuggestion = remember(recentSexLog, profile) {
        recentSexLog?.let { CycleEngine.getPostSexSuggestion(it, profile) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Goal Switcher
        Surface(color = Color.White, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Row(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(UserGoal.AVOID to "Avoid", UserGoal.CONCEIVE to "Conceive", UserGoal.PREGNANT to "Pregnant").forEach { (g, lbl) ->
                    val active = profile.goal == g
                    Button(
                        onClick = { onChangeGoal(g) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) BrandColors.DeepRose else BrandColors.BlushBg,
                            contentColor = if (active) Color.White else BrandColors.TextSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                    ) { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 72h Emergency Pill Banner
        if (active72h != null) {
            Surface(color = BrandColors.AmberBg, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.5.dp, BrandColors.AmberWarn)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("72-Hour Emergency Pill Action Required", fontWeight = FontWeight.Bold, color = Color(0xFF7A3E00), fontSize = 14.sp)
                    Text(
                        "Unprotected sex ${active72h.hoursElapsed}h ago (${active72h.hoursRemaining}h remaining). Take an emergency contraceptive pill immediately.",
                        fontSize = 12.sp, color = Color(0xFF5C3000)
                    )
                    Button(
                        onClick = onLogIpillNow,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Log Pill Taken Now", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        } else if (postSexSuggestion != null) {
            Surface(color = Color.White, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(postSexSuggestion.first, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose, fontSize = 13.sp)
                    postSexSuggestion.second.forEach { tip ->
                        Text("• $tip", fontSize = 12.sp, color = BrandColors.TextSecondary)
                    }
                }
            }
        }

        // Pill Safety Warnings (Age, Health Conditions, BMI)
        pillWarnings.forEach { w ->
            Surface(
                color = if (w.isDanger) Color(0xFFFFF0F3) else BrandColors.AmberBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (w.isDanger) BrandColors.PeriodCrimson else BrandColors.AmberWarn)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(w.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (w.isDanger) BrandColors.PeriodCrimson else Color(0xFF7A3E00))
                    Text(w.message, fontSize = 12.sp, color = BrandColors.TextPrimary)
                }
            }
        }

        // Color-Coded BMI Card
        bmiResult?.let { bmi ->
            val (bg, fg) = when (bmi.status) {
                BmiCategoryStatus.GREEN -> BrandColors.SafeMintFill to BrandColors.SafeMintText
                BmiCategoryStatus.YELLOW -> BrandColors.AmberBg to Color(0xFF7A3E00)
                BmiCategoryStatus.RED -> Color(0xFFFFEBEE) to BrandColors.PeriodCrimson
            }
            Surface(color = bg, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("BMI ${bmi.bmi} · ${bmi.categoryLabel}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = fg)
                    Text(bmi.summary, fontSize = 12.sp, color = fg)
                }
            }
        }

        // Monthly A.D. Calendar
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (viewMonth == 1) { viewYear--; viewMonth = 12 } else viewMonth-- }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = BrandColors.DeepRose)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(monthGrid.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                        Text(
                            "Jump to Today", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.DeepRose,
                            modifier = Modifier.clickable {
                                val now = AdCalendar.parseIso(todayIso)
                                viewYear = now.year; viewMonth = now.month; onSelectDateIso(todayIso)
                            }
                        )
                    }
                    IconButton(onClick = { if (viewMonth == 12) { viewYear++; viewMonth = 1 } else viewMonth++ }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = BrandColors.DeepRose)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    AdCalendar.weekdaysEn.forEach { wd ->
                        Text(wd, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }

                val totalSlots = monthGrid.leadingEmpty + monthGrid.cells.size
                val rows = (totalSlots + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 7) {
                                val slot = r * 7 + c
                                val cellIdx = slot - monthGrid.leadingEmpty
                                if (cellIdx !in monthGrid.cells.indices) {
                                    Spacer(modifier = Modifier.weight(1f).height(46.dp))
                                } else {
                                    val cell = monthGrid.cells[cellIdx]
                                    val st = CycleEngine.evaluateCycleDay(cell.isoDate, periods, intimacyLogs, profile, metrics)
                                    val selected = cell.isoDate == selectedDateIso
                                    val bg = when {
                                        st.isPeriodDay -> BrandColors.PeriodCrimson
                                        st.isOvulationDay -> BrandColors.FertileBerry
                                        st.isFertileDay -> BrandColors.FertileBerry.copy(alpha = 0.16f)
                                        st.isSafeDay -> BrandColors.SafeMintFill
                                        else -> BrandColors.BlushBg
                                    }
                                    val fg = when {
                                        st.isPeriodDay || st.isOvulationDay -> Color.White
                                        st.isFertileDay -> BrandColors.FertileBerry
                                        st.isSafeDay -> BrandColors.SafeMintText
                                        else -> BrandColors.TextPrimary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg)
                                            .then(if (selected) Modifier.border(2.dp, BrandColors.DeepRose, RoundedCornerShape(12.dp)) else Modifier)
                                            .clickable { onSelectDateIso(cell.isoDate) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(cell.displayDay.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Days Since Last Period Split Card + Chance of Pregnancy Today %
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Days Since Last Period", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(AdCalendar.formatDate(selectedDateIso), fontSize = 12.sp, color = BrandColors.TextMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(86.dp).clip(CircleShape).background(BrandColors.DeepRose),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Day", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                            Text(selectedStatus.cycleDay?.toString() ?: "—", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(selectedStatus.phaseLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                        Text("What to Do:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.SafeMintText)
                        selectedStatus.whatToDo.forEach { Text("• $it", fontSize = 12.sp, color = BrandColors.TextPrimary) }
                        Text("What to Avoid:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson)
                        selectedStatus.whatToAvoid.forEach { Text("• $it", fontSize = 12.sp, color = BrandColors.TextPrimary) }
                    }
                }

                // Right below What to Avoid: Chance of Pregnancy Today (%)
                Surface(color = BrandColors.BlushBg, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chance of Pregnancy Today", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                            Text("${selectedStatus.pregnancyChancePercent}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                        }
                        LinearProgressIndicator(
                            progress = { selectedStatus.pregnancyChancePercent / 100f },
                            color = BrandColors.DeepRose,
                            trackColor = BrandColors.RoseBorder,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Text(selectedStatus.pregnancyChanceExplain, fontSize = 11.sp, color = BrandColors.TextMuted)
                    }
                }
            }
        }

        // Action Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onLogPeriodStartToday,
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Log Period Today", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

            OutlinedButton(
                onClick = { editingSex = null; showSexDialog = true },
                border = BorderStroke(1.5.dp, BrandColors.DeepRose),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Log Intimacy", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose) }
        }

        if (periods.any { it.endDate == null }) {
            OutlinedButton(onClick = onLogPeriodEndToday, modifier = Modifier.fillMaxWidth()) {
                Text("Mark Period Ended Today", color = BrandColors.DeepRose, fontWeight = FontWeight.Bold)
            }
        }

        // Top-to-bottom Vertical Timeline (Most recent period & sex editable, older deletable)
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Cycle & Intimacy Timeline", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                periods.sortedByDescending { it.startDate }.forEach { p ->
                    val isLatest = p.id == mostRecentPeriodId
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BrandColors.BlushBg).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isLatest) "Period (Most Recent)" else "Period", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson)
                            Text("${AdCalendar.formatDate(p.startDate)} → ${p.endDate?.let { AdCalendar.formatDate(it) } ?: "Ongoing"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (isLatest) {
                            IconButton(onClick = { editingPeriod = p }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = BrandColors.DeepRose) }
                        }
                        IconButton(onClick = { onDeletePeriod(p.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = BrandColors.TextMuted) }
                    }
                }
                intimacyLogs.sortedByDescending { "${it.date}T${it.time}" }.forEach { s ->
                    val isLatest = s.id == mostRecentSexId
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF8FB)).border(1.dp, BrandColors.RoseBorder, RoundedCornerShape(14.dp)).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isLatest) "Sex (Most Recent)" else "Sex", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                            Text("${AdCalendar.formatDate(s.date)} at ${s.time}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Method: ${s.contraceptiveUsed.labelEn} · Ejac inside: ${if (s.ejaculatedInside) "Yes" else "No"} · Emergency Pill: ${if (s.emergencyPillTaken) s.emergencyPillTime ?: "Yes" else "No"}", fontSize = 11.sp, color = BrandColors.TextSecondary)
                        }
                        if (isLatest) {
                            IconButton(onClick = { editingSex = s; showSexDialog = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = BrandColors.DeepRose) }
                        }
                        IconButton(onClick = { onDeleteIntimacyLog(s.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = BrandColors.TextMuted) }
                    }
                }
                birthControlEvents.sortedByDescending { "${it.date}T${it.time}" }.forEach { b ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF3E5F5)).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Birth Control (${b.method.labelEn})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandColors.FertileBerry)
                            Text("${AdCalendar.formatDate(b.date)} at ${b.time} — ${b.note.replace("i-Pill", "Emergency Pill", ignoreCase = true)}", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showSexDialog) {
        var sDate by remember { mutableStateOf(editingSex?.date ?: selectedDateIso) }
        var sTime by remember { mutableStateOf(editingSex?.time ?: AdCalendar.getCurrentTimeHhMm()) }
        var sMethod by remember { mutableStateOf(editingSex?.contraceptiveUsed ?: SexContraceptive.CONDOM) }
        var sEjac by remember { mutableStateOf(editingSex?.ejaculatedInside ?: false) }
        var sIpill by remember { mutableStateOf(editingSex?.emergencyPillTaken ?: false) }
        var sIpillTime by remember { mutableStateOf(editingSex?.emergencyPillTime ?: "${todayIso} ${AdCalendar.getCurrentTimeHhMm()}") }

        AlertDialog(
            onDismissRequest = { showSexDialog = false },
            title = { Text(if (editingSex != null) "Edit Most Recent Sex" else "Log Intimacy Details", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdDatePickerField("Date (A.D.)", sDate) { sDate = it }
                    OutlinedTextField(value = sTime, onValueChange = { sTime = it }, label = { Text("Time (HH:mm)") }, singleLine = true)
                    Text("Birth Control Used:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    SexContraceptive.entries.take(4).forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { sMethod = m }) {
                            RadioButton(selected = sMethod == m, onClick = { sMethod = m })
                            Text(m.labelEn, fontSize = 12.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sEjac, onCheckedChange = { sEjac = it })
                        Text("Ejaculated inside?", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sIpill, onCheckedChange = { sIpill = it })
                        Text("Emergency pill taken afterward?", fontSize = 12.sp)
                    }
                    if (sIpill) {
                        OutlinedTextField(value = sIpillTime, onValueChange = { sIpillTime = it }, label = { Text("Time pill taken") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val item = IntimacyLog(
                        id = editingSex?.id ?: "sex-${System.currentTimeMillis()}",
                        date = sDate,
                        time = sTime,
                        contraceptiveUsed = sMethod,
                        isProtected = sMethod != SexContraceptive.NONE && sMethod != SexContraceptive.WITHDRAWAL,
                        ejaculatedInside = sEjac,
                        emergencyPillTaken = sIpill,
                        emergencyPillTime = if (sIpill) sIpillTime else null
                    )
                    if (editingSex != null) onUpdateLatestIntimacyLog(item) else onAddIntimacyLog(item)
                    showSexDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSexDialog = false }) { Text("Cancel") } }
        )
    }

    editingPeriod?.let { ep ->
        var pStart by remember { mutableStateOf(ep.startDate) }
        var pEnd by remember { mutableStateOf(ep.endDate ?: ep.startDate) }
        var hasEnd by remember { mutableStateOf(ep.endDate != null) }
        val isInvalid = hasEnd && pEnd < pStart
        AlertDialog(
            onDismissRequest = { editingPeriod = null },
            title = { Text("Edit Most Recent Period", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdDatePickerField("Start Date (A.D.)", pStart) { pStart = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasEnd, onCheckedChange = { hasEnd = it })
                        Text("Period ended", fontSize = 12.sp)
                    }
                    if (hasEnd) AdDatePickerField("End Date (A.D.)", pEnd) { pEnd = it }
                    if (isInvalid) {
                        Text("Period end date cannot be earlier than start date.", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isInvalid,
                    onClick = {
                        onUpdateLatestPeriod(ep.id, pStart, if (hasEnd) pEnd else null)
                        editingPeriod = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingPeriod = null }) { Text("Cancel") } }
        )
    }
}
