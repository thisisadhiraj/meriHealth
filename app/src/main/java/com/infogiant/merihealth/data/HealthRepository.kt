package com.infogiant.merihealth.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class HealthRepository(context: Context) {
    private val prefs = context.getSharedPreferences("meri_health_offline_v2", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val appContext = context.applicationContext

    fun loadProfile(): UserProfile {
        val raw = prefs.getString("profile", null) ?: return UserProfile()
        return runCatching { gson.fromJson(raw, UserProfile::class.java) }.getOrDefault(UserProfile())
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit().putString("profile", gson.toJson(profile)).apply()
    }

    fun loadPeriods(): List<PeriodEntry> {
        val raw = prefs.getString("periods", null) ?: return emptyList()
        val type = object : TypeToken<List<PeriodEntry>>() {}.type
        return runCatching { gson.fromJson<List<PeriodEntry>>(raw, type) }.getOrDefault(emptyList())
    }

    fun savePeriods(list: List<PeriodEntry>) {
        prefs.edit().putString("periods", gson.toJson(list)).apply()
    }

    fun loadIntimacyLogs(): List<IntimacyLog> {
        val raw = prefs.getString("intimacy", null) ?: return emptyList()
        val type = object : TypeToken<List<IntimacyLog>>() {}.type
        return runCatching { gson.fromJson<List<IntimacyLog>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveIntimacyLogs(list: List<IntimacyLog>) {
        prefs.edit().putString("intimacy", gson.toJson(list)).apply()
    }

    fun loadBirthControlEvents(): List<BirthControlEvent> {
        val raw = prefs.getString("bc_events", null) ?: return emptyList()
        val type = object : TypeToken<List<BirthControlEvent>>() {}.type
        return runCatching { gson.fromJson<List<BirthControlEvent>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveBirthControlEvents(list: List<BirthControlEvent>) {
        prefs.edit().putString("bc_events", gson.toJson(list)).apply()
    }

    fun loadLanguage(): AppLanguage {
        val name = prefs.getString("language", AppLanguage.EN.name)
        return runCatching { AppLanguage.valueOf(name ?: "EN") }.getOrDefault(AppLanguage.EN)
    }

    fun saveLanguage(lang: AppLanguage) {
        prefs.edit().putString("language", lang.name).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    fun loadPregnancyDataset(): PregnancyDatasetJson {
        return runCatching {
            appContext.assets.open("pregnancy_care_timeline_data.json").bufferedReader().use {
                gson.fromJson(it.readText(), PregnancyDatasetJson::class.java)
            }
        }.getOrDefault(PregnancyDatasetJson())
    }

    companion object {
        val VERIFIED_FAQS = listOf(
            FAQItem(
                id = "late",
                question = "Why is my period late or arriving earlier than usual?",
                answer = "Normal cycles range from 21 to 35 days. Stress, travel, or hormonal shifts can move ovulation. Cycles <21 days, >35 days, or bleeding >8 days need medical evaluation.",
                source = "ACOG & WHO"
            ),
            FAQItem(
                id = "ec_pill",
                question = "How fast should an emergency contraceptive pill be taken after unprotected sex?",
                answer = "Levonorgestrel 1.5 mg emergency pill works best within 24 hours and up to 72 hours. If more than 72 hours have passed, consult a clinic promptly about a Copper IUD or 120-hour option.",
                source = "WHO Family Planning"
            ),
            FAQItem(
                id = "pregnancy",
                question = "What should I do when pregnancy is confirmed?",
                answer = "Start 400-800 mcg folic acid daily, avoid all alcohol and smoking, limit caffeine below 200 mg/day, and enter your conceived date in the Pregnancy tab.",
                source = "ACOG & Nepal MoHP"
            )
        )
    }
}
