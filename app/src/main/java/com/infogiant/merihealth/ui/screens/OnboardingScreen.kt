package com.infogiant.merihealth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.*
import com.infogiant.merihealth.ui.theme.AdDatePickerField
import com.infogiant.merihealth.ui.theme.BrandColors

@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    lang: AppLanguage,
    onChangeLang: (AppLanguage) -> Unit,
    onComplete: (UserProfile) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    val today = remember { AdCalendar.getTodayIso() }
    var draft by remember {
        mutableStateOf(
            if (initialProfile.lastPeriodStartIso == null)
                initialProfile.copy(
                    lastPeriodStartIso = AdCalendar.addDaysIso(today, -12),
                    lastPeriodEndIso = AdCalendar.addDaysIso(today, -8),
                    pregnancy = initialProfile.pregnancy.copy(dateValueIso = "")
                )
            else initialProfile
        )
    }
    var weightText by remember { mutableStateOf(draft.weightKg?.toString() ?: "") }
    var heightText by remember { mutableStateOf(draft.heightCm?.toString() ?: "") }
    var periodDateError by remember { mutableStateOf<String?>(null) }

    val bmiResult = remember(draft.weightKg, draft.heightCm) {
        CycleEngine.computeBmiStatus(draft.weightKg, draft.heightCm)
    }
    val pillWarnings = remember(draft, today) {
        CycleEngine.computePillSafetyWarnings(draft, emptyList(), emptyList(), today)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BrandColors.BlushBg, BrandColors.BlushSoft, BrandColors.RoseBorder)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BrandColors.RoseBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Step $step of 3", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.DeepRose)
                Text("Welcome to meri Health", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary)
                Text("Track your Period, Intimacy, and Pregnancy Like a Pro!", fontSize = 12.sp, color = BrandColors.TextMuted)
                HorizontalDivider(color = BrandColors.RoseBorder)

                when (step) {
                    1 -> {
                        Text("Language (English Default)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(AppLanguage.EN to "English", AppLanguage.HI to "हिन्दी", AppLanguage.NE to "नेपाली").forEach { (id, lbl) ->
                                val active = lang == id
                                OutlinedButton(
                                    onClick = { onChangeLang(id) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, if (active) BrandColors.DeepRose else BrandColors.RoseBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (active) BrandColors.RoseBorder else Color.White,
                                        contentColor = if (active) BrandColors.DeepRose else BrandColors.TextPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }
                        }

                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { draft = draft.copy(name = it) },
                            label = { Text("Your Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AdDatePickerField(
                            label = "Birthday (A.D.)",
                            valueIso = draft.birthdayIso,
                            onChangeIso = { draft = draft.copy(birthdayIso = it) }
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { txt ->
                                    weightText = txt
                                    draft = draft.copy(weightKg = txt.toDoubleOrNull())
                                },
                                label = { Text("Weight (kg)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { txt ->
                                    heightText = txt
                                    draft = draft.copy(heightCm = txt.toDoubleOrNull())
                                },
                                label = { Text("Height (cm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        bmiResult?.let { bmi ->
                            val (bg, fg) = when (bmi.status) {
                                BmiCategoryStatus.GREEN -> BrandColors.SafeMintFill to BrandColors.SafeMintText
                                BmiCategoryStatus.YELLOW -> BrandColors.AmberBg to Color(0xFF7A3E00)
                                BmiCategoryStatus.RED -> Color(0xFFFFEBEE) to BrandColors.PeriodCrimson
                            }
                            Surface(color = bg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))) {
                                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                    Text("BMI ${bmi.bmi} · ${bmi.categoryLabel}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg)
                                    Text(bmi.summary, fontSize = 11.sp, color = fg)
                                }
                            }
                        }

                        Button(
                            onClick = { step = 2 },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Next: Goal & Cycle", fontWeight = FontWeight.Bold) }
                    }

                    2 -> {
                        Text("Your Current Goal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                UserGoal.AVOID to "Avoid Pregnancy",
                                UserGoal.CONCEIVE to "Get Pregnant",
                                UserGoal.PREGNANT to "Already Pregnant"
                            ).forEach { (g, lbl) ->
                                val active = draft.goal == g
                                OutlinedButton(
                                    onClick = {
                                        val prev = if (g == UserGoal.PREGNANT) (if (draft.goal == UserGoal.PREGNANT) draft.previousGoal else draft.goal) else g
                                        draft = draft.copy(goal = g, previousGoal = prev, pregnancy = draft.pregnancy.copy(isPregnant = g == UserGoal.PREGNANT))
                                    },
                                    border = BorderStroke(1.5.dp, if (active) BrandColors.DeepRose else BrandColors.RoseBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (active) BrandColors.RoseBorder else Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(lbl, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary) }
                            }
                        }

                        if (draft.goal == UserGoal.PREGNANT) {
                            Text(
                                text = if (draft.pregnancy.dateValueIso.isBlank()) "Enter your own conceived date below when ready (optional — left blank so you can explore):" else "Conceived Date set: ${AdCalendar.formatDate(draft.pregnancy.dateValueIso)}",
                                fontSize = 11.sp, color = BrandColors.TextMuted
                            )
                            AdDatePickerField(
                                label = "Conceived Date (A.D., Optional)",
                                valueIso = draft.pregnancy.dateValueIso,
                                onChangeIso = { draft = draft.copy(pregnancy = draft.pregnancy.copy(dateValueIso = it, isPregnant = true)) }
                            )
                            if (draft.pregnancy.dateValueIso.isNotBlank()) {
                                TextButton(onClick = { draft = draft.copy(pregnancy = draft.pregnancy.copy(dateValueIso = "")) }) {
                                    Text("Clear Conceived Date", fontSize = 12.sp, color = BrandColors.DeepRose)
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.unknownLastPeriod, onCheckedChange = { draft = draft.copy(unknownLastPeriod = it); periodDateError = null })
                                Text("Don't know / Log when period starts", fontSize = 13.sp)
                            }
                            if (!draft.unknownLastPeriod) {
                                val startVal = draft.lastPeriodStartIso ?: today
                                val endVal = draft.lastPeriodEndIso ?: startVal
                                AdDatePickerField("Last Period Start Date (A.D.)", startVal) { newStart ->
                                    draft = draft.copy(lastPeriodStartIso = newStart)
                                    periodDateError = if (endVal < newStart) "Period end date cannot be earlier than start date." else null
                                }
                                AdDatePickerField("Last Period End Date (A.D.)", endVal) { newEnd ->
                                    draft = draft.copy(lastPeriodEndIso = newEnd)
                                    periodDateError = if (newEnd < startVal) "Period end date cannot be earlier than start date." else null
                                }
                                periodDateError?.let { err ->
                                    Text(err, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandColors.PeriodCrimson)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back") }
                            Button(
                                onClick = {
                                    val s = draft.lastPeriodStartIso
                                    val e = draft.lastPeriodEndIso
                                    if (!draft.unknownLastPeriod && draft.goal != UserGoal.PREGNANT && s != null && e != null && e < s) {
                                        periodDateError = "Period end date cannot be earlier than start date."
                                    } else {
                                        step = 3
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                                modifier = Modifier.weight(2f).height(48.dp)
                            ) { Text("Next: Health & Start", fontWeight = FontWeight.Bold) }
                        }
                    }

                    else -> {
                        Text("Birth Control Method", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BirthControlMethod.entries.forEach { method ->
                                val active = draft.birthControl == method
                                OutlinedButton(
                                    onClick = { draft = draft.copy(birthControl = method) },
                                    border = BorderStroke(1.dp, if (active) BrandColors.DeepRose else BrandColors.RoseBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (active) BrandColors.RoseBorder else Color.White),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(method.labelEn, fontSize = 12.sp, color = BrandColors.TextPrimary) }
                            }
                        }

                        pillWarnings.forEach { w ->
                            Surface(
                                color = if (w.isDanger) Color(0xFFFFF0F3) else BrandColors.AmberBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (w.isDanger) BrandColors.PeriodCrimson else BrandColors.AmberWarn)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(w.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (w.isDanger) BrandColors.PeriodCrimson else Color(0xFF7A3E00))
                                    Text(w.message, fontSize = 11.sp, color = BrandColors.TextPrimary)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { step = 2 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back") }
                            Button(
                                onClick = {
                                    val ageGrp = CycleEngine.computeAgeGroup(draft.birthdayIso, today)
                                    val safeStart = if (draft.unknownLastPeriod) null else draft.lastPeriodStartIso
                                    val safeEnd = if (draft.unknownLastPeriod || safeStart == null || (draft.lastPeriodEndIso != null && draft.lastPeriodEndIso!! < safeStart)) null else draft.lastPeriodEndIso
                                    onComplete(
                                        draft.copy(
                                            ageGroup = ageGrp,
                                            lastPeriodStartIso = safeStart,
                                            lastPeriodEndIso = safeEnd,
                                            onboardingComplete = true
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepRose),
                                modifier = Modifier.weight(2f).height(48.dp)
                            ) { Text("Save & Start Tracking", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}
