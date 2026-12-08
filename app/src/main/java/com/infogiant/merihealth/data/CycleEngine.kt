package com.infogiant.merihealth.data

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object CycleEngine {

    fun computeAgeYears(birthdayIso: String, refIso: String): Int? {
        if (birthdayIso.isBlank()) return null
        return (AdCalendar.diffDaysIso(birthdayIso, refIso) / 365.25).toInt().coerceAtLeast(0)
    }

    fun computeAgeGroup(birthdayIso: String, refIso: String): AgeGroup {
        val age = computeAgeYears(birthdayIso, refIso) ?: 25
        return when {
            age < 20 -> AgeGroup.UNDER_20
            age <= 29 -> AgeGroup.AGE_20_29
            age <= 35 -> AgeGroup.AGE_30_35
            else -> AgeGroup.OVER_35
        }
    }

    fun computeBmiStatus(weightKg: Double?, heightCm: Double?): BmiResult? {
        if (weightKg == null || heightCm == null || weightKg <= 0.0 || heightCm <= 0.0) return null
        val hM = heightCm / 100.0
        val bmi = ((weightKg / (hM * hM)) * 10.0).roundToInt() / 10.0
        return when {
            bmi >= 18.5 && bmi < 25.0 -> BmiResult(bmi, BmiCategoryStatus.GREEN, "Healthy BMI (OK)", "BMI is in the healthy 18.5-24.9 range.", "11.5-16.0 kg")
            bmi >= 17.0 && bmi < 18.5 -> BmiResult(bmi, BmiCategoryStatus.YELLOW, "Underweight - Action Needed", "Slightly underweight (17.0-18.4). Increase nutrient-dense meals.", "12.5-18.0 kg")
            bmi >= 25.0 && bmi < 30.0 -> BmiResult(bmi, BmiCategoryStatus.YELLOW, "Overweight - Action Needed", "Overweight (25.0-29.9). Balanced diet and daily walking help cycle health.", "7.0-11.5 kg")
            bmi < 17.0 -> BmiResult(bmi, BmiCategoryStatus.RED, "Severely Underweight (Not OK)", "BMI < 17.0 may disrupt ovulation. Consult a doctor.", "12.5-18.0 kg")
            else -> BmiResult(bmi, BmiCategoryStatus.RED, "High BMI / Obese (Not OK)", "BMI >= 30.0 increases BP risk and can reduce emergency pill effectiveness.", "5.0-9.0 kg")
        }
    }

    fun computePillSafetyWarnings(
        profile: UserProfile,
        logs: List<IntimacyLog>,
        bcEvents: List<BirthControlEvent>,
        todayIso: String
    ): List<PillSafetyWarning> {
        val list = mutableListOf<PillSafetyWarning>()
        val age = computeAgeYears(profile.birthdayIso, todayIso)
        val bmi = computeBmiStatus(profile.weightKg, profile.heightCm)
        val conds = profile.medicalConditions.map { it.lowercase() }.toSet()
        val custom = profile.customCondition.lowercase()

        val ecLast30 = logs.count { it.emergencyPillTaken && AdCalendar.diffDaysIso(it.date, todayIso) in 0..30 } +
            bcEvents.count { b -> b.method == BirthControlMethod.IPILL && AdCalendar.diffDaysIso(b.date, todayIso) in 0..30 && logs.none { l -> l.emergencyPillTaken && l.date == b.date } }
        val dailyPillActive = profile.birthControl == BirthControlMethod.PILL || logs.any { it.contraceptiveUsed == SexContraceptive.DAILY_PILL && AdCalendar.diffDaysIso(it.date, todayIso) <= 30 }
        val anyPill = dailyPillActive || profile.birthControl == BirthControlMethod.IPILL || ecLast30 > 0

        if (ecLast30 >= 2) {
            list.add(PillSafetyWarning("ec-overuse", true, "Frequent Emergency Pill Warning", "You logged $ecLast30 emergency pills in 30 days. Repeated use disrupts cycles and is less reliable than regular birth control."))
        }
        if (anyPill && age != null && age >= 35 && (profile.pregnancy.smokingStatus == "active_smoker" || profile.pregnancy.smokingStatus == "vaping_nicotine" || custom.contains("smok"))) {
            list.add(PillSafetyWarning("age35-smoke", true, "Age 35+ & Smoking Pill Risk", "At age 35+ with smoking, estrogen pills increase clot and stroke risk. Ask a doctor for non-estrogen options."))
        }
        if (anyPill && age != null && age < 20 && (ecLast30 >= 1 || profile.birthControl == BirthControlMethod.IPILL)) {
            list.add(PillSafetyWarning("under20-ec", false, "Youth Cycle Advisory (<20 yrs)", "Under age 20, emergency pills can delay periods. Seek guidance for reliable regular contraception."))
        }
        if (anyPill && conds.contains("hypertension")) {
            list.add(PillSafetyWarning("cond-bp", true, "Hypertension Contraindication", "Hypertension is active in your profile. Hormonal pills can raise blood pressure; consult your doctor."))
        }
        if (anyPill && conds.contains("diabetes")) {
            list.add(PillSafetyWarning("cond-dm", false, "Diabetes Caution With Pills", "With Diabetes, hormonal pills can affect blood glucose and vascular risk. Confirm safety with your clinician."))
        }
        if (anyPill && ((bmi != null && bmi.bmi >= 30.0) || (profile.weightKg != null && profile.weightKg >= 75.0))) {
            list.add(PillSafetyWarning("bmi-pill", false, "Weight / BMI May Reduce Pill Efficacy", "Above 75 kg or BMI >= 30, standard emergency pills can be less effective. Ask a doctor about Copper IUD options."))
        }
        if (profile.pregnancy.isPregnant && anyPill) {
            list.add(PillSafetyWarning("preg-pill", true, "Active Pregnancy & Pill Conflict", "Pregnancy tracking is active while contraceptive pills are selected. Contraceptive pills must not be taken during pregnancy."))
        }
        return list
    }

    fun computePregnancyGestation(preg: PregnancyProfile, refIso: String): PregnancyGestation {
        if (preg.dateValueIso.isBlank()) {
            return PregnancyGestation(hasDate = false, weeks = 1, remainderDays = 0, eddIso = "")
        }
        val anchor = preg.dateValueIso
        val (days, edd) = when (preg.datingMethod) {
            PregnancyDatingMethod.CONCEPTION_DATE -> (AdCalendar.diffDaysIso(anchor, refIso) + 14) to AdCalendar.addDaysIso(anchor, 266)
            PregnancyDatingMethod.LMP -> AdCalendar.diffDaysIso(anchor, refIso) to AdCalendar.addDaysIso(anchor, 280)
            PregnancyDatingMethod.ULTRASOUND_EDD -> (280 - AdCalendar.diffDaysIso(refIso, anchor)) to anchor
        }
        val clamped = days.coerceIn(0, 294)
        val week = (clamped / 7 + 1).coerceIn(1, 42)
        val rem = clamped % 7
        return PregnancyGestation(hasDate = true, weeks = week, remainderDays = rem, eddIso = edd)
    }

    fun computeCycleMetrics(periods: List<PeriodEntry>, profile: UserProfile): CycleMetrics {
        val sorted = periods.sortedBy { it.startDate }
        val cycleLengths = mutableListOf<Int>()
        val periodLengths = mutableListOf<Int>()
        val warnings = mutableListOf<String>()

        for (i in 1 until sorted.size) {
            val diff = AdCalendar.diffDaysIso(sorted[i - 1].startDate, sorted[i].startDate)
            if (diff in 12..90) cycleLengths.add(diff)
        }
        for (p in sorted) {
            if (!p.endDate.isNullOrBlank() && p.endDate >= p.startDate) {
                val dur = AdCalendar.diffDaysIso(p.startDate, p.endDate) + 1
                if (dur in 1..20) periodLengths.add(dur)
            }
        }

        val avgCycle = if (cycleLengths.isNotEmpty()) cycleLengths.average().roundToInt() else 28
        val avgPeriod = if (periodLengths.isNotEmpty()) periodLengths.average().roundToInt() else 5

        val latestCycle = cycleLengths.lastOrNull()
        val latestBleed = periodLengths.lastOrNull()
        if (latestCycle != null && latestCycle < 21) warnings.add("Recent cycle ($latestCycle days) < 21 days. Consult a gynecologist.")
        if (latestCycle != null && latestCycle > 35) warnings.add("Recent cycle ($latestCycle days) > 35 days. Medical check recommended.")
        if (latestBleed != null && latestBleed > 8) warnings.add("Bleeding lasted $latestBleed days (>8 days). Medical review recommended.")

        val ovulationOffset = max(10, avgCycle - 14)
        val fertileStart = max(avgPeriod + 1, ovulationOffset - 5)
        val fertileEnd = ovulationOffset + 1

        return CycleMetrics(avgCycle, avgPeriod, ovulationOffset, fertileStart, fertileEnd, warnings.isNotEmpty(), warnings)
    }

    private fun getActiveAnchor(isoDate: String, periods: List<PeriodEntry>, profile: UserProfile): PeriodEntry? {
        val list = periods.toMutableList()
        if (list.isEmpty() && !profile.unknownLastPeriod && !profile.lastPeriodStartIso.isNullOrBlank()) {
            list.add(PeriodEntry("profile-anchor", profile.lastPeriodStartIso, profile.lastPeriodEndIso))
        }
        return list.filter { it.startDate <= isoDate }.maxByOrNull { it.startDate }
    }

    private fun computePregnancyChance(
        phase: DayPhase,
        projectedDay: Int?,
        metrics: CycleMetrics,
        profile: UserProfile,
        logs: List<IntimacyLog>,
        targetIso: String
    ): Pair<Int, String> {
        if (profile.pregnancy.isPregnant || profile.goal == UserGoal.PREGNANT) {
            return 100 to "Currently tracking active pregnancy."
        }
        val base = when (phase) {
            DayPhase.MENSTRUAL -> 2.0
            DayPhase.OVULATION -> 33.0
            DayPhase.FERTILE -> {
                val dist = abs(metrics.ovulationDayOffset - (projectedDay ?: metrics.ovulationDayOffset))
                when (dist) { 1 -> 29.0; 2 -> 24.0; 3 -> 17.0; else -> 11.0 }
            }
            DayPhase.SAFE -> 3.0
            else -> 12.0
        }

        var mult = when (profile.birthControl) {
            BirthControlMethod.IUD, BirthControlMethod.IMPLANT -> 0.02
            BirthControlMethod.INJECTION -> 0.06
            BirthControlMethod.PILL -> 0.08
            BirthControlMethod.CONDOM -> 0.14
            BirthControlMethod.IPILL -> {
                val d = profile.ipillTakenDateTime?.substringBefore("T")?.substringBefore(" ")
                if (!d.isNullOrBlank() && AdCalendar.diffDaysIso(d, targetIso) in 0..5) 0.15 else 1.0
            }
            BirthControlMethod.NONE -> 1.0
        }
        var note = "Based on cycle phase & method"

        val recent = logs.filter { AdCalendar.diffDaysIso(it.date, targetIso) in 0..3 }.maxByOrNull { "${it.date}T${it.time}" }
        if (recent != null) {
            if (!recent.ejaculatedInside) mult = minOf(mult, 0.25)
            when (recent.contraceptiveUsed) {
                SexContraceptive.CONDOM -> mult = minOf(mult, 0.14)
                SexContraceptive.IUD, SexContraceptive.IMPLANT -> mult = minOf(mult, 0.02)
                SexContraceptive.DAILY_PILL, SexContraceptive.INJECTION -> mult = minOf(mult, 0.08)
                else -> {}
            }
            if (recent.emergencyPillTaken) {
                mult *= 0.12
                note = "Emergency pill taken (${recent.emergencyPillTime ?: "logged"}) reduces conception risk"
            } else if (recent.contraceptiveUsed == SexContraceptive.NONE && recent.ejaculatedInside) {
                note = "Unprotected sex with internal ejaculation logged"
            }
        }
        val pct = (base * mult).roundToInt().coerceIn(1, 95)
        return pct to note
    }

    fun evaluateCycleDay(
        isoDate: String,
        periods: List<PeriodEntry>,
        intimacyLogs: List<IntimacyLog>,
        profile: UserProfile,
        metrics: CycleMetrics
    ): CycleDayStatus {
        val dayLogs = intimacyLogs.filter { it.date == isoDate }
        val anchor = getActiveAnchor(isoDate, periods, profile)
            ?: run {
                val (pct, exp) = computePregnancyChance(DayPhase.UNKNOWN, null, metrics, profile, intimacyLogs, isoDate)
                return CycleDayStatus(
                    isoDate = isoDate,
                    cycleDay = null,
                    phase = DayPhase.UNKNOWN,
                    phaseLabel = "Waiting for Period Log",
                    isPeriodDay = false,
                    isFertileDay = false,
                    isOvulationDay = false,
                    isSafeDay = false,
                    hasWarning = false,
                    warningReason = null,
                    pregnancyChancePercent = pct,
                    pregnancyChanceExplain = exp,
                    whatToDo = listOf("Tap 'Log Period Started Today' when bleeding begins."),
                    whatToAvoid = listOf("Avoid relying on calendar estimates until a period is logged."),
                    intimacyLogs = dayLogs
                )
            }

        val cycleDayRaw = AdCalendar.diffDaysIso(anchor.startDate, isoDate) + 1
        val explicitMatch = periods.find { p ->
            val end = if (!p.endDate.isNullOrBlank() && p.endDate >= p.startDate) p.endDate else AdCalendar.addDaysIso(p.startDate, metrics.averagePeriodLength - 1)
            isoDate in p.startDate..end
        }
        val projectedDay = if (cycleDayRaw > metrics.averageCycleLength && isoDate > anchor.startDate) {
            ((cycleDayRaw - 1) % metrics.averageCycleLength) + 1
        } else cycleDayRaw

        val isPeriod = explicitMatch != null || (projectedDay in 1..metrics.averagePeriodLength)
        val isOvulation = projectedDay == metrics.ovulationDayOffset
        val isFertile = !isPeriod && projectedDay in metrics.fertileStartOffset..metrics.fertileEndOffset
        val isLate = cycleDayRaw > 35 && explicitMatch == null

        val phase = when {
            isPeriod -> DayPhase.MENSTRUAL
            isOvulation -> DayPhase.OVULATION
            isFertile -> DayPhase.FERTILE
            isLate -> DayPhase.IRREGULAR
            else -> DayPhase.SAFE
        }

        val label = when (phase) {
            DayPhase.MENSTRUAL -> "Period / Menstruation"
            DayPhase.OVULATION -> "Peak Ovulation Day"
            DayPhase.FERTILE -> "High Fertility Window"
            DayPhase.IRREGULAR -> "Extended Cycle (>35 Days)"
            DayPhase.SAFE -> "Lower Pregnancy Chance"
            DayPhase.UNKNOWN -> "Waiting for Period Log"
        }

        val (pct, exp) = computePregnancyChance(phase, projectedDay, metrics, profile, intimacyLogs, isoDate)
        val doList = when (phase) {
            DayPhase.MENSTRUAL -> listOf("Stay hydrated and eat iron-rich foods with vitamin C.", "Change pads every 4-6 hours.")
            DayPhase.FERTILE, DayPhase.OVULATION ->
                if (profile.goal == UserGoal.AVOID) listOf("Use a condom or verify active birth control.", "Log any unprotected sex immediately for 72h emergency pill tracking.")
                else listOf("Intercourse every 1-2 days maximizes conception.", "Take 400 mcg folic acid daily.")
            DayPhase.IRREGULAR -> listOf("Take a urine pregnancy test if sexually active.", "Consult a doctor to check PCOS/thyroid.")
            else -> listOf("Lower chance phase — keep daily pills or prenatal care consistent.")
        }
        val avoidList = when (phase) {
            DayPhase.MENSTRUAL -> listOf("Avoid heavy lifting during cramps.")
            DayPhase.FERTILE, DayPhase.OVULATION ->
                if (profile.goal == UserGoal.AVOID) listOf("Avoid unprotected intercourse with internal ejaculation today.")
                else listOf("Avoid alcohol, smoking, and chemical lubricants.")
            DayPhase.IRREGULAR -> listOf("Avoid unprescribed period-inducing tablets.")
            else -> listOf("Avoid skipping scheduled pills or injections.")
        }

        return CycleDayStatus(
            isoDate = isoDate,
            cycleDay = cycleDayRaw,
            phase = phase,
            phaseLabel = label,
            isPeriodDay = isPeriod,
            isFertileDay = isFertile,
            isOvulationDay = isOvulation,
            isSafeDay = phase == DayPhase.SAFE,
            hasWarning = isLate || metrics.hasIrregularWarning,
            warningReason = if (isLate) "Day $cycleDayRaw exceeds 35 days." else metrics.warningMessages.firstOrNull(),
            pregnancyChancePercent = pct,
            pregnancyChanceExplain = exp,
            whatToDo = doList,
            whatToAvoid = avoidList,
            intimacyLogs = dayLogs
        )
    }

    fun getPostSexSuggestion(log: IntimacyLog, profile: UserProfile): Pair<String, List<String>>? {
        if (profile.goal != UserGoal.AVOID || log.emergencyPillTaken) return null
        if (log.contraceptiveUsed != SexContraceptive.NONE && log.contraceptiveUsed != SexContraceptive.WITHDRAWAL) return null
        val ad = AdCalendar.parseIso(log.date)
        val parts = log.time.split(":")
        val cal = Calendar.getInstance().apply {
            set(ad.year, ad.month - 1, ad.day, parts.getOrNull(0)?.toIntOrNull() ?: 12, parts.getOrNull(1)?.toIntOrNull() ?: 0, 0)
        }
        val hours = ((System.currentTimeMillis() - cal.timeInMillis) / 3_600_000.0).coerceAtLeast(0.0)
        return when {
            hours <= 72.0 -> "Within 72h Emergency Window" to listOf(
                "Take an emergency contraceptive pill (levonorgestrel 1.5 mg) as soon as possible.",
                "Log the exact time you take the pill to update pregnancy chance."
            )
            hours <= 120.0 -> "72h Pill Window Passed (${(hours / 24).toInt()} days ago)" to listOf(
                "Standard 72-hour oral emergency pills are no longer effective after 72h.",
                "Within 120h (5 days), ask a clinic about a Copper IUD or prescription 120h option.",
                "Take a urine pregnancy test 14 days after the intercourse date."
            )
            else -> "Emergency Window Passed (${(hours / 24).toInt()} days ago)" to listOf(
                "72h and 120h emergency pill windows have passed — do not take emergency pills now.",
                "Monitor for your next period and take a morning urine pregnancy test 14 days post-sex.",
                "Start a reliable ongoing contraceptive method for future protection."
            )
        }
    }

    fun findActive72hReminder(
        logs: List<IntimacyLog>,
        periods: List<PeriodEntry>,
        profile: UserProfile,
        metrics: CycleMetrics
    ): Emergency72hReminder? {
        if (profile.goal != UserGoal.AVOID || profile.pregnancy.isPregnant) return null
        if (profile.birthControl in setOf(BirthControlMethod.PILL, BirthControlMethod.INJECTION, BirthControlMethod.IUD, BirthControlMethod.IMPLANT)) return null

        val nowMs = System.currentTimeMillis()
        val sorted = logs.sortedByDescending { "${it.date}T${it.time}" }
        for (log in sorted) {
            if (log.emergencyPillTaken) continue
            if (log.contraceptiveUsed != SexContraceptive.NONE && log.contraceptiveUsed != SexContraceptive.WITHDRAWAL) continue
            val ad = AdCalendar.parseIso(log.date)
            val parts = log.time.split(":")
            val cal = Calendar.getInstance().apply {
                set(ad.year, ad.month - 1, ad.day, parts.getOrNull(0)?.toIntOrNull() ?: 12, parts.getOrNull(1)?.toIntOrNull() ?: 0, 0)
            }
            val hours = (nowMs - cal.timeInMillis) / 3_600_000.0
            if (hours in 0.0..72.0) {
                val status = evaluateCycleDay(log.date, periods, logs, profile, metrics)
                if (status.pregnancyChancePercent >= 5 || log.ejaculatedInside) {
                    val cp = when { hours < 24 -> 0; hours < 48 -> 1; else -> 2 }
                    return Emergency72hReminder(log, hours.toInt(), (72 - hours).toInt().coerceAtLeast(0), cp)
                }
            }
        }
        return null
    }
}
