package com.infogiant.merihealth

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.screens.*
import com.infogiant.merihealth.ui.theme.BrandColors
import com.infogiant.merihealth.ui.theme.MeriHealthTheme
import kotlinx.coroutines.delay

enum class MainTab { PERIOD, PREGNANCY, RECORDS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = HealthRepository(applicationContext)
        setContent {
            MeriHealthTheme {
                MeriHealthAppRoot(repo = repo)
            }
        }
    }
}

private fun playChime() {
    runCatching {
        val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 500)
    }
}

@Composable
fun MeriHealthAppRoot(repo: HealthRepository) {
    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(MainTab.PERIOD) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    var lang by remember { mutableStateOf(repo.loadLanguage()) }
    var profile by remember { mutableStateOf(repo.loadProfile()) }
    var periods by remember { mutableStateOf(repo.loadPeriods()) }
    var intimacyLogs by remember { mutableStateOf(repo.loadIntimacyLogs()) }
    var bcEvents by remember { mutableStateOf(repo.loadBirthControlEvents()) }
    var selectedDateIso by remember { mutableStateOf(AdCalendar.getTodayIso()) }
    val dataset = remember { repo.loadPregnancyDataset() }

    LaunchedEffect(profile, intimacyLogs) {
        while (true) {
            val nowTime = AdCalendar.getCurrentTimeHhMm()
            if (profile.alarms.medicationAlarmsEnabled && profile.pregnancy.medications.any { it.scheduledTime == nowTime }) {
                playChime()
            }
            val metrics = CycleEngine.computeCycleMetrics(periods, profile)
            if (profile.alarms.emergencyPillAlarmsEnabled && CycleEngine.findActive72hReminder(intimacyLogs, periods, profile, metrics) != null) {
                playChime()
            }
            delay(60_000)
        }
    }

    if (showSplash) {
        SplashScreen(onDismiss = { showSplash = false })
        return
    }

    if (!profile.onboardingComplete) {
        OnboardingScreen(
            initialProfile = profile,
            lang = lang,
            onChangeLang = { lang = it; repo.saveLanguage(it) },
            onComplete = { completed ->
                profile = completed; repo.saveProfile(completed)
                if (!completed.lastPeriodStartIso.isNullOrBlank()) {
                    val entry = PeriodEntry("p-${System.currentTimeMillis()}", completed.lastPeriodStartIso, completed.lastPeriodEndIso)
                    periods = periods + entry; repo.savePeriods(periods)
                }
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BrandColors.BlushBg, BrandColors.BlushSoft)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header (Help moved here after removing B.S.)
            Surface(color = Color.White.copy(alpha = 0.94f), border = BorderStroke(1.dp, BrandColors.RoseBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.custom_app_logo),
                            contentDescription = "meri Health",
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Text("meri Health", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { showHelp = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = BrandColors.DeepRose)
                            Spacer(Modifier.width(4.dp))
                            Text("Help", fontSize = 12.sp, color = BrandColors.DeepRose, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = BrandColors.TextSecondary)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 92.dp)
            ) {
                when (activeTab) {
                    MainTab.PERIOD -> PeriodScreen(
                        profile = profile,
                        periods = periods,
                        intimacyLogs = intimacyLogs,
                        birthControlEvents = bcEvents,
                        selectedDateIso = selectedDateIso,
                        onSelectDateIso = { selectedDateIso = it },
                        onChangeGoal = { g ->
                            if (g == UserGoal.PREGNANT) {
                                val prev = if (profile.goal == UserGoal.PREGNANT) profile.previousGoal else profile.goal
                                profile = profile.copy(goal = g, previousGoal = prev, pregnancy = profile.pregnancy.copy(isPregnant = true))
                                repo.saveProfile(profile)
                                activeTab = MainTab.PREGNANCY
                            } else {
                                profile = profile.copy(goal = g, previousGoal = g, pregnancy = profile.pregnancy.copy(isPregnant = false))
                                repo.saveProfile(profile)
                            }
                        },
                        onLogPeriodStartToday = {
                            val today = AdCalendar.getTodayIso()
                            if (periods.none { it.startDate == today }) {
                                periods = periods + PeriodEntry("p-${System.currentTimeMillis()}", today, null)
                                repo.savePeriods(periods)
                            }
                            profile = profile.copy(lastPeriodStartIso = today, lastPeriodEndIso = null, unknownLastPeriod = false)
                            repo.saveProfile(profile)
                            selectedDateIso = today
                        },
                        onLogPeriodEndToday = {
                            val today = AdCalendar.getTodayIso()
                            val latest = periods.maxByOrNull { it.startDate }
                            if (latest != null && today >= latest.startDate) {
                                periods = periods.map { if (it.id == latest.id) it.copy(endDate = today) else it }
                                repo.savePeriods(periods)
                                profile = profile.copy(lastPeriodStartIso = latest.startDate, lastPeriodEndIso = today)
                                repo.saveProfile(profile)
                            }
                        },
                        onUpdateLatestPeriod = { id, start, end ->
                            if (end == null || end >= start) {
                                periods = periods.map { if (it.id == id) it.copy(startDate = start, endDate = end) else it }
                                repo.savePeriods(periods)
                                val newest = periods.maxByOrNull { it.startDate }
                                profile = profile.copy(lastPeriodStartIso = newest?.startDate, lastPeriodEndIso = newest?.endDate, unknownLastPeriod = newest == null)
                                repo.saveProfile(profile)
                            }
                        },
                        onDeletePeriod = { id ->
                            periods = periods.filter { it.id != id }
                            repo.savePeriods(periods)
                            val newest = periods.maxByOrNull { it.startDate }
                            profile = profile.copy(lastPeriodStartIso = newest?.startDate, lastPeriodEndIso = newest?.endDate)
                            repo.saveProfile(profile)
                        },
                        onAddIntimacyLog = { log -> intimacyLogs = intimacyLogs + log; repo.saveIntimacyLogs(intimacyLogs) },
                        onUpdateLatestIntimacyLog = { log -> intimacyLogs = intimacyLogs.map { if (it.id == log.id) log else it }; repo.saveIntimacyLogs(intimacyLogs) },
                        onDeleteIntimacyLog = { id -> intimacyLogs = intimacyLogs.filter { it.id != id }; repo.saveIntimacyLogs(intimacyLogs) },
                        onLogIpillNow = {
                            val nowTime = AdCalendar.getCurrentTimeHhMm()
                            val today = AdCalendar.getTodayIso()
                            val latestSex = intimacyLogs.maxByOrNull { "${it.date}T${it.time}" }
                            if (latestSex != null) {
                                intimacyLogs = intimacyLogs.map { if (it.id == latestSex.id) it.copy(emergencyPillTaken = true, emergencyPillTime = "$today $nowTime") else it }
                                repo.saveIntimacyLogs(intimacyLogs)
                            }
                            bcEvents = bcEvents + BirthControlEvent("bc-${System.currentTimeMillis()}", today, nowTime, BirthControlMethod.IPILL, "Emergency pill taken")
                            repo.saveBirthControlEvents(bcEvents)
                        }
                    )

                    MainTab.PREGNANCY -> PregnancyScreen(
                        profile = profile,
                        dataset = dataset,
                        onUpdateProfile = { profile = it; repo.saveProfile(it) },
                        onRevertToPeriodTab = { activeTab = MainTab.PERIOD }
                    )

                    MainTab.RECORDS -> RecordsScreen(
                        profile = profile,
                        periods = periods,
                        intimacyLogs = intimacyLogs,
                        birthControlEvents = bcEvents,
                        onDeletePeriod = { id -> periods = periods.filter { it.id != id }; repo.savePeriods(periods) },
                        onDeleteIntimacyLog = { id -> intimacyLogs = intimacyLogs.filter { it.id != id }; repo.saveIntimacyLogs(intimacyLogs) }
                    )
                }
            }
        }

        // Floating Bottom Pill Navigation (Period, Pregnancy, Records)
        Surface(
            color = Color.White.copy(alpha = 0.96f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, BrandColors.RoseBorder),
            shadowElevation = 10.dp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 14.dp).fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    Triple(MainTab.PERIOD, "Period", Icons.Rounded.CalendarMonth),
                    Triple(MainTab.PREGNANCY, "Pregnancy", Icons.Rounded.ChildCare),
                    Triple(MainTab.RECORDS, "Records", Icons.Rounded.ListAlt)
                ).forEach { (tab, label, icon) ->
                    val selected = activeTab == tab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) BrandColors.DeepRose else Color.Transparent)
                            .clickable { activeTab = tab },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selected) Color.White else BrandColors.TextMuted)
                        Spacer(Modifier.width(4.dp))
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else BrandColors.TextMuted)
                    }
                }
            }
        }

        if (showHelp) {
            HelpDialog(profile = profile, onDismiss = { showHelp = false })
        }
        if (showSettings) {
            SettingsDialog(
                profile = profile,
                lang = lang,
                onChangeLang = { lang = it; repo.saveLanguage(it) },
                onUpdateProfile = { profile = it; repo.saveProfile(it) },
                onResetAllData = {
                    repo.clearAll()
                    profile = UserProfile()
                    periods = emptyList()
                    intimacyLogs = emptyList()
                    bcEvents = emptyList()
                },
                onDismiss = { showSettings = false }
            )
        }
    }
}
