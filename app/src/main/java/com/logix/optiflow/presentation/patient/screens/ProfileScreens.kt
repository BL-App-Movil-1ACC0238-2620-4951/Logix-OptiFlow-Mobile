package com.logix.optiflow.presentation.patient.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.logix.optiflow.BuildConfig
import com.logix.optiflow.R
import com.logix.optiflow.presentation.navigation.Routes
import com.logix.optiflow.presentation.navigation.switchRoot
import com.logix.optiflow.presentation.patient.PatientAccountViewModel
import com.logix.optiflow.presentation.patient.components.PatientScreen
import com.logix.optiflow.presentation.patient.components.patientViewModel
import com.logix.optiflow.presentation.shared.components.Divider
import com.logix.optiflow.presentation.shared.components.HSpace
import com.logix.optiflow.presentation.shared.components.IconTile
import com.logix.optiflow.presentation.shared.components.LIcon
import com.logix.optiflow.presentation.shared.components.PatientLightTopBar
import com.logix.optiflow.presentation.shared.components.PatientTab
import com.logix.optiflow.presentation.shared.components.SolidButton
import com.logix.optiflow.presentation.shared.components.Txt
import com.logix.optiflow.presentation.shared.components.VSpace
import com.logix.optiflow.presentation.shared.components.card
import com.logix.optiflow.presentation.shared.components.tap
import com.logix.optiflow.presentation.theme.DeepNavy
import com.logix.optiflow.presentation.theme.Electric
import com.logix.optiflow.presentation.theme.Lavender
import com.logix.optiflow.presentation.theme.NavyBlue
import com.logix.optiflow.presentation.theme.PatientHeader
import com.logix.optiflow.presentation.theme.Periwinkle
import com.logix.optiflow.presentation.theme.SkyTint
import com.logix.optiflow.presentation.theme.Slate300
import com.logix.optiflow.presentation.theme.Slate400
import com.logix.optiflow.presentation.theme.Slate500
import com.logix.optiflow.presentation.theme.White
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.i18n.AppText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.logix.optiflow.presentation.shared.components.LanguagePickerDialog
import com.logix.optiflow.presentation.shared.components.currentLanguageName

@Composable
fun ProfileScreen(nav: NavController, accountVm: PatientAccountViewModel = hiltViewModel()) {
    val vm = patientViewModel()
    val state by vm.uiState.collectAsState()
    val account by accountVm.uiState.collectAsState()

    PatientScreen(
        nav = nav,
        tab = PatientTab.PROFILE,
        topBar = {
            PatientLightTopBar(tr(R.string.myProfile), onBack = { nav.popBackStack() }) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE4E9FB)).tap {
                        nav.navigate(Routes.P_SETTINGS)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    LIcon(R.drawable.lucide_ic_settings, PatientHeader, 20.dp)
                }
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(Lavender),
                    contentAlignment = Alignment.Center,
                ) {
                    Txt(state.initials, 24, weight = FontWeight.Bold, color = Electric)
                }
                VSpace(18.dp)
                Txt(state.displayName, 22, weight = FontWeight.Bold, color = DeepNavy)
                VSpace(4.dp)
                Txt(state.email, 13, color = Slate500)
                VSpace(14.dp)
                Row(
                    Modifier
                        .height(34.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(White)
                        .tap { nav.navigate(Routes.P_EDIT_PROFILE) }
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LIcon(R.drawable.lucide_ic_pencil, DeepNavy, 14.dp)
                    HSpace(8.dp)
                    Txt(tr(R.string.editProfile), 13, weight = FontWeight.SemiBold, color = DeepNavy)
                }
            }
            VSpace(22.dp)
            PointsCard(account.points)
            VSpace(22.dp)
            Txt(tr(R.string.myEyeHealth), 15, weight = FontWeight.SemiBold, color = DeepNavy)
            VSpace(10.dp)
            MenuGroup {
                MenuRow(R.drawable.lucide_ic_heart, tr(R.string.clinicalHistory), tr(R.string.followUpsAndMedicalHistory)) { nav.navigate(Routes.P_HISTORY) }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_file_text, tr(R.string.myPrescriptions), prescriptionsLabel(state.prescriptions.size)) {
                    nav.navigate(Routes.P_PRESCRIPTIONS)
                }
            }
            VSpace(18.dp)
            Txt(tr(R.string.account), 15, weight = FontWeight.SemiBold, color = DeepNavy, modifier = Modifier.padding(start = 4.dp))
            VSpace(10.dp)
            MenuGroup {
                MenuRow(R.drawable.lucide_ic_receipt, tr(R.string.myPurchases), purchasesLabel(account.purchases.size, account.isLoading)) {
                    nav.navigate(Routes.P_PURCHASES)
                }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_settings, tr(R.string.settings), null) { nav.navigate(Routes.P_SETTINGS) }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_circle_question_mark, tr(R.string.helpAndSupport), null) { nav.navigate(Routes.info(InfoTopic.HELP.name)) }
            }
            VSpace(18.dp)
            SolidButton(
                tr(R.string.signOut),
                onClick = { vm.clearSession { nav.switchRoot(Routes.AUTH) } },
                background = White,
                contentColor = Electric,
                border = SkyTint,
                height = 46.dp,
                radius = 12.dp,
                fontSize = 15,
            )
            VSpace(14.dp)
            Txt(
                tr(R.string.whatYouViewedLastIsSavedOn2),
                11,
                color = Slate500,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            VSpace(16.dp)
        }
    }
}

@Composable
private fun PointsCard(points: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PatientHeader)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            LIcon(R.drawable.lucide_ic_star, White, 20.dp)
        }
        HSpace(14.dp)
        Column(Modifier.weight(1f)) {
            Txt(tr(R.string.myOptiflowPoints), 13, color = White.copy(alpha = 0.8f))
            Txt(points?.let { tr(R.string.pointsCount, it) } ?: tr(R.string.checking), 20, weight = FontWeight.Bold, color = White)
        }
        Txt(tr(R.string.value100OnYourBirthday), 11, color = White.copy(alpha = 0.8f), align = TextAlign.End)
    }
}

private fun prescriptionsLabel(count: Int): String =
    when (count) {
        0 -> tr(R.string.youHaveNoPrescriptionsYet)
        1 -> tr(R.string.value1PrescriptionAvailable)
        else -> tr(R.string.prescriptionsAvailable, count)
    }

private fun purchasesLabel(count: Int, loading: Boolean): String =
    when {
        loading -> tr(R.string.checking)
        count == 0 -> tr(R.string.youHaveNoPurchasesYet)
        count == 1 -> tr(R.string.onePurchase)
        else -> tr(R.string.purchasesCount, count)
    }

@Composable
fun MenuGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().card(radius = 16.dp, border = Lavender, elevation = 2.dp).padding(horizontal = 16.dp),
        content = content,
    )
}

@Composable
fun MenuRow(icon: Int, title: String, subtitle: String?, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap(onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, Periwinkle, NavyBlue, size = 40.dp, iconSize = 20.dp, radius = 12.dp)
        HSpace(16.dp)
        Column(Modifier.weight(1f)) {
            Txt(title, 14, weight = FontWeight.Bold, color = DeepNavy)
            if (subtitle != null) Txt(subtitle, 12, color = Slate500)
        }
        if (trailing != null) trailing() else LIcon(R.drawable.lucide_ic_chevron_right, Slate500, 20.dp)
    }
}

@Composable
fun ClinicalHistoryScreen(nav: NavController) {
    val vm = patientViewModel()
    val state by vm.uiState.collectAsState()
    val latest = state.history.firstOrNull()

    PatientScreen(
        nav = nav,
        tab = PatientTab.PROFILE,
        topBar = { PatientLightTopBar(tr(R.string.clinicalHistory), onBack = { nav.popBackStack() }) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            VSpace(8.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .card(radius = 20.dp, background = NavyBlue, elevation = 6.dp)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(R.drawable.lucide_ic_eye, White.copy(alpha = 0.15f), White, size = 48.dp, iconSize = 22.dp, radius = 12.dp)
                HSpace(16.dp)
                Column {
                    Txt(tr(R.string.lastCheckUp), 12, color = White.copy(alpha = 0.75f))
                    Txt(
                        latest?.let { prettyDate(it.date) } ?: tr(R.string.noRecordedFollowUps),
                        18,
                        weight = FontWeight.Bold,
                        color = White,
                    )
                    if (latest != null) Txt(tr(R.string.nextFollowUpRecommendedIn9Months), 12, color = White.copy(alpha = 0.8f))
                }
            }
            VSpace(28.dp)
            Txt(tr(R.string.consultations), 18, weight = FontWeight.Bold, color = DeepNavy)
            VSpace(16.dp)
            if (state.history.isEmpty()) {
                Txt(tr(R.string.youHaveNoRecordedConsultationsYet), 14, color = Slate500)
            }
            state.history.forEachIndexed { index, entry ->
                Row(Modifier.tap { nav.navigate(Routes.P_PRESCRIPTION) }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(16.dp)) {
                        Box(
                            Modifier
                                .padding(top = 2.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(White)
                                .border(2.dp, White, CircleShape)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(Electric),
                        )
                        Box(Modifier.width(2.dp).height(if (index == state.history.lastIndex) 84.dp else 118.dp).background(Lavender))
                    }
                    HSpace(12.dp)
                    Column(Modifier.weight(1f)) {
                        Txt(entry.date, 12, weight = FontWeight.Bold, color = Electric, letterSpacing = 0.5.sp)
                        VSpace(6.dp)
                        Txt(entry.title, 17, weight = FontWeight.Bold, color = DeepNavy)
                        VSpace(6.dp)
                        Txt(entry.summary, 14, color = Slate500)
                        VSpace(14.dp)
                        Txt(entry.professional, 12, color = Slate400)
                    }
                    LIcon(R.drawable.lucide_ic_chevron_right, DeepNavy, 20.dp)
                }
            }
        }
    }
}

/** Convierte "05 NOV 1990" (meses en español) en una fecha larga en el idioma elegido. */
private fun prettyDate(upper: String): String {
    val months =
        mapOf(
            "ENE" to 1, "FEB" to 2, "MAR" to 3, "ABR" to 4, "MAY" to 5, "JUN" to 6,
            "JUL" to 7, "AGO" to 8, "SEP" to 9, "SET" to 9, "OCT" to 10, "NOV" to 11, "DIC" to 12,
        )
    val parts = upper.split(" ")
    val day = parts.getOrNull(0)?.toIntOrNull()
    val month = months[parts.getOrNull(1)]
    val year = parts.getOrNull(2)?.toIntOrNull()
    if (parts.size != 3 || day == null || month == null || year == null) return upper
    val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return upper
    return date.format(DateTimeFormatter.ofPattern(tr(R.string.datePatternFullDate), AppText.locale))
}

@Composable
fun SettingsScreen(nav: NavController, staff: Boolean = false) {
    var pickLanguage by remember { mutableStateOf(false) }
    if (pickLanguage) LanguagePickerDialog { pickLanguage = false }

    val content: @Composable ColumnScope.() -> Unit = {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Txt(tr(R.string.preferences), 15, weight = FontWeight.Bold, color = DeepNavy, modifier = Modifier.padding(start = 4.dp))
            VSpace(10.dp)
            MenuGroup {
                MenuRow(R.drawable.lucide_ic_bell, tr(R.string.notifications), tr(R.string.appointmentsOrdersAndReminders)) {
                    if (!staff) nav.navigate(Routes.P_NOTIFICATIONS) else nav.navigate(Routes.S_ALERTS)
                }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_lock, tr(R.string.privacyAndSecurity), null) { nav.navigate(Routes.info(InfoTopic.PRIVACY.name, staff)) }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_circle_question_mark, tr(R.string.helpAndDocumentation), null) { nav.navigate(Routes.info(InfoTopic.HELP.name, staff)) }
            }
            VSpace(22.dp)
            Txt(tr(R.string.application), 15, weight = FontWeight.Bold, color = DeepNavy, modifier = Modifier.padding(start = 4.dp))
            VSpace(10.dp)
            MenuGroup {
                MenuRow(R.drawable.lucide_ic_settings, tr(R.string.language), currentLanguageName()) { pickLanguage = true }
                Divider(Lavender)
                MenuRow(R.drawable.lucide_ic_file_text, tr(R.string.termsAndPrivacy), null) { nav.navigate(Routes.info(InfoTopic.TERMS.name, staff)) }
            }
            VSpace(36.dp)
            Txt(
                tr(R.string.optiflowVersion, BuildConfig.VERSION_NAME),
                12,
                color = Slate300,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (staff) {
        com.logix.optiflow.presentation.shared.components.ScreenFrame(
            topBar = { PatientLightTopBar(tr(R.string.settings), onBack = { nav.popBackStack() }) },
            content = content,
        )
    } else {
        PatientScreen(
            nav = nav,
            tab = PatientTab.PROFILE,
            topBar = { PatientLightTopBar(tr(R.string.settings), onBack = { nav.popBackStack() }) },
            content = content,
        )
    }
}
