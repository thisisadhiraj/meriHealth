package com.infogiant.merihealth.data

enum class AppLanguage { EN, HI, NE }
enum class UserGoal { AVOID, CONCEIVE, PREGNANT }

enum class BirthControlMethod(val labelEn: String) {
    NONE("None"),
    CONDOM("Condom"),
    PILL("Daily Birth Control Pill"),
    IPILL("Emergency Contraceptive Pill"),
    INJECTION("3-Month Injection (Sangini)"),
    IUD("IUD (Copper-T / Hormonal)"),
    IMPLANT("Implant")
}

enum class SexContraceptive(val labelEn: String) {
    NONE("None (Unprotected)"),
    CONDOM("Condom"),
    DAILY_PILL("Daily Birth Control Pill"),
    INJECTION("3-Month Injection"),
    IUD("IUD"),
    IMPLANT("Implant"),
    WITHDRAWAL("Withdrawal")
}

enum class ExerciseFrequency(val labelEn: String) {
    SEDENTARY("Rarely / Sedentary"),
    LIGHT("Light (1-2x / week)"),
    MODERATE("Moderate (3-4x / week)"),
    ACTIVE("Active (5+ days / week)")
}

enum class WorkStatus(val labelEn: String) {
    WORKING("Working Outside / Office"),
    STAY_AT_HOME("Stay-at-Home")
}

enum class AgeGroup(val label: String) {
    UNDER_20("<20 yrs"),
    AGE_20_29("20-29 yrs"),
    AGE_30_35("30-35 yrs"),
    OVER_35("35+ yrs")
}

enum class PregnancyDatingMethod(val labelEn: String) {
    CONCEPTION_DATE("Conceived Date"),
    LMP("Last Menstrual Period (LMP)"),
    ULTRASOUND_EDD("Ultrasound EDD")
}

data class MedicationEntry(
    val id: String,
    val name: String,
    val dosage: String = "1 tablet",
    val scheduledTime: String = "08:00",
    val durationDays: Int? = 30,
    val withFood: String = "With meal"
)

data class PregnancyWeeklyLog(
    val id: String,
    val week: Int,
    val loggedDate: String,
    val weightKg: Double,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val fetalKicks: String = "",
    val symptoms: String = "",
    val notes: String = ""
)

data class PregnancyProfile(
    val isPregnant: Boolean = false,
    val datingMethod: PregnancyDatingMethod = PregnancyDatingMethod.CONCEPTION_DATE,
    val dateValueIso: String = "",
    val smokingStatus: String = "never",
    val alcoholStatus: String = "none",
    val caffeineMgPerDay: Int = 100,
    val exerciseLevel: String = "light_walking_yoga",
    val medications: List<MedicationEntry> = emptyList(),
    val weeklyLogs: List<PregnancyWeeklyLog> = emptyList(),
    val otherDetails: String = ""
)

data class AlarmSettings(
    val medicationAlarmsEnabled: Boolean = true,
    val emergencyPillAlarmsEnabled: Boolean = true
)

enum class BmiCategoryStatus { GREEN, YELLOW, RED }

data class BmiResult(
    val bmi: Double,
    val status: BmiCategoryStatus,
    val categoryLabel: String,
    val summary: String,
    val pregnancyGainRange: String
)

data class PillSafetyWarning(
    val id: String,
    val isDanger: Boolean,
    val title: String,
    val message: String
)

data class PregnancyGestation(
    val hasDate: Boolean,
    val weeks: Int,
    val remainderDays: Int,
    val eddIso: String
)

data class UserProfile(
    val name: String = "",
    val birthdayIso: String = "1998-05-15",
    val ageGroup: AgeGroup = AgeGroup.AGE_20_29,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val lastPeriodStartIso: String? = null,
    val lastPeriodEndIso: String? = null,
    val unknownLastPeriod: Boolean = false,
    val goal: UserGoal = UserGoal.AVOID,
    val previousGoal: UserGoal = UserGoal.AVOID,
    val birthControl: BirthControlMethod = BirthControlMethod.NONE,
    val ipillTakenDateTime: String? = null,
    val medicalConditions: List<String> = emptyList(),
    val customCondition: String = "",
    val exerciseFrequency: ExerciseFrequency = ExerciseFrequency.LIGHT,
    val workStatus: WorkStatus = WorkStatus.WORKING,
    val dailyWalkingKm: Float = 2.5f,
    val pillReminderTime: String = "21:00",
    val pillTakenDates: List<String> = emptyList(),
    val lastInjectionDateIso: String? = null,
    val pregnancy: PregnancyProfile = PregnancyProfile(),
    val alarms: AlarmSettings = AlarmSettings(),
    val onboardingComplete: Boolean = false
)

data class PeriodEntry(
    val id: String,
    val startDate: String,
    val endDate: String? = null
)

data class IntimacyLog(
    val id: String,
    val date: String,
    val time: String,
    val contraceptiveUsed: SexContraceptive = SexContraceptive.NONE,
    val isProtected: Boolean = false,
    val ejaculatedInside: Boolean = false,
    val emergencyPillTaken: Boolean = false,
    val emergencyPillTime: String? = null
)

data class BirthControlEvent(
    val id: String,
    val date: String,
    val time: String,
    val method: BirthControlMethod,
    val note: String
)

enum class DayPhase {
    MENSTRUAL, FERTILE, OVULATION, SAFE, IRREGULAR, UNKNOWN
}

data class CycleMetrics(
    val averageCycleLength: Int,
    val averagePeriodLength: Int,
    val ovulationDayOffset: Int,
    val fertileStartOffset: Int,
    val fertileEndOffset: Int,
    val hasIrregularWarning: Boolean,
    val warningMessages: List<String>
)

data class CycleDayStatus(
    val isoDate: String,
    val cycleDay: Int?,
    val phase: DayPhase,
    val phaseLabel: String,
    val isPeriodDay: Boolean,
    val isFertileDay: Boolean,
    val isOvulationDay: Boolean,
    val isSafeDay: Boolean,
    val hasWarning: Boolean,
    val warningReason: String?,
    val pregnancyChancePercent: Int,
    val pregnancyChanceExplain: String,
    val whatToDo: List<String>,
    val whatToAvoid: List<String>,
    val intimacyLogs: List<IntimacyLog>
)

data class Emergency72hReminder(
    val log: IntimacyLog,
    val hoursElapsed: Int,
    val hoursRemaining: Int,
    val checkpointIndex: Int
)

data class PregnancyWeekJson(
    val week: Int = 1,
    val trimester: Int = 1,
    val stage_title: String = "",
    val fetal_biometrics: FetalBiometrics = FetalBiometrics(),
    val fetal_development: List<String> = emptyList(),
    val maternal_body_changes: List<String> = emptyList(),
    val what_mother_should_do_now: List<String> = emptyList(),
    val nutrition_and_food_today: NutritionToday = NutritionToday(),
    val baseline_medications_and_supplements: List<String> = emptyList()
)

data class FetalBiometrics(
    val approximate_length: String = "",
    val size_comparison: String = ""
)

data class NutritionToday(
    val recommended_foods: List<String> = emptyList(),
    val hydration_target_liters: Double = 2.5
)

data class PregnancyDatasetJson(
    val weekly_timeline: List<PregnancyWeekJson> = emptyList()
)

data class FAQItem(
    val id: String,
    val question: String,
    val answer: String,
    val source: String
)
