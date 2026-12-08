package com.infogiant.merihealth.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.data.AdCalendar
import com.infogiant.merihealth.data.AdDate

object BrandColors {
    val BlushBg = Color(0xFFFFF5F7)
    val BlushSoft = Color(0xFFFFE8EF)
    val CardWhite = Color(0xFFFFFFFF)
    val RoseBorder = Color(0xFFFCE4EC)
    val DeepRose = Color(0xFFD81B60)
    val PinkGradientStart = Color(0xFFF8BBD0)
    val PinkGradientMid = Color(0xFFEC407A)
    val PinkGradientEnd = Color(0xFFAD1457)
    val TextPrimary = Color(0xFF2D1421)
    val TextSecondary = Color(0xFF5A2D42)
    val TextMuted = Color(0xFF9C5C77)
    val PeriodCrimson = Color(0xFFE11D48)
    val FertileBerry = Color(0xFF8E24AA)
    val SafeMintFill = Color(0xFFE8F5E9)
    val SafeMintText = Color(0xFF2E7D32)
    val AmberWarn = Color(0xFFF57C00)
    val AmberBg = Color(0xFFFFF8E1)
    val WhatsAppGreen = Color(0xFF25D366)
}

private val LightColorScheme = lightColorScheme(
    primary = BrandColors.DeepRose,
    onPrimary = Color.White,
    secondary = BrandColors.PinkGradientMid,
    background = BrandColors.BlushBg,
    surface = BrandColors.CardWhite,
    onBackground = BrandColors.TextPrimary,
    onSurface = BrandColors.TextPrimary,
    outline = BrandColors.RoseBorder
)

@Composable
fun MeriHealthTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColorScheme, content = content)
}

@Composable
fun AdDatePickerField(
    label: String,
    valueIso: String,
    onChangeIso: (String) -> Unit
) {
    val ad = remember(valueIso) { AdCalendar.parseIso(valueIso.ifBlank { AdCalendar.getTodayIso() }) }
    val years = remember { (2038 downTo 1940).toList() }
    val maxDays = AdCalendar.getDaysInMonth(ad.year, ad.month)
    val days = remember(maxDays) { (1..maxDays).toList() }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextSecondary)
            Text(AdCalendar.formatDate(valueIso), fontSize = 11.sp, color = BrandColors.TextMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SimpleDropdown(
                selectedText = ad.year.toString(),
                items = years.map { it to it.toString() },
                modifier = Modifier.weight(1f),
                onSelect = { y ->
                    val clamped = ad.day.coerceAtMost(AdCalendar.getDaysInMonth(y, ad.month))
                    onChangeIso(AdCalendar.toIso(AdDate(y, ad.month, clamped)))
                }
            )
            SimpleDropdown(
                selectedText = AdCalendar.monthsEn[ad.month - 1].take(3),
                items = AdCalendar.monthsEn.mapIndexed { idx, s -> (idx + 1) to s },
                modifier = Modifier.weight(1.1f),
                onSelect = { m ->
                    val clamped = ad.day.coerceAtMost(AdCalendar.getDaysInMonth(ad.year, m))
                    onChangeIso(AdCalendar.toIso(AdDate(ad.year, m, clamped)))
                }
            )
            SimpleDropdown(
                selectedText = ad.day.toString(),
                items = days.map { it to it.toString() },
                modifier = Modifier.weight(0.8f),
                onSelect = { d -> onChangeIso(AdCalendar.toIso(AdDate(ad.year, ad.month, d))) }
            )
        }
    }
}

@Composable
private fun <T> SimpleDropdown(
    selectedText: String,
    items: List<Pair<T, String>>,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BrandColors.RoseBorder),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = BrandColors.TextPrimary),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
        ) {
            Text(selectedText, fontSize = 13.sp, maxLines = 1)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 260.dp)
        ) {
            items.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 14.sp) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}
