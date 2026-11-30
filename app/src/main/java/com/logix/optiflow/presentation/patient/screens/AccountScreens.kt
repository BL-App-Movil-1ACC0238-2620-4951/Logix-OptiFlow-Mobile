package com.logix.optiflow.presentation.patient.screens

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.logix.optiflow.presentation.patient.EditProfileViewModel
import com.logix.optiflow.presentation.patient.components.PatientScreen
import com.logix.optiflow.presentation.patient.components.patientViewModel
import com.logix.optiflow.presentation.shared.components.ErrorBanner
import com.logix.optiflow.presentation.shared.components.PatientLightTopBar
import com.logix.optiflow.presentation.shared.components.PatientTab
import com.logix.optiflow.presentation.shared.components.ScreenFrame
import com.logix.optiflow.presentation.shared.components.SolidButton
import com.logix.optiflow.presentation.shared.components.Txt
import com.logix.optiflow.presentation.shared.components.VSpace
import com.logix.optiflow.presentation.shared.components.card
import com.logix.optiflow.presentation.theme.DeepNavy
import com.logix.optiflow.presentation.theme.Electric
import com.logix.optiflow.presentation.theme.Jakarta
import com.logix.optiflow.presentation.theme.Lavender
import com.logix.optiflow.presentation.theme.SkyTint
import com.logix.optiflow.presentation.theme.Slate300
import com.logix.optiflow.presentation.theme.Slate500
import com.logix.optiflow.presentation.theme.Slate700
import com.logix.optiflow.presentation.theme.White
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.BuildConfig
import com.logix.optiflow.R

@Composable
fun EditProfileScreen(nav: NavController, vm: EditProfileViewModel = hiltViewModel()) {
    val patientVm = patientViewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.saved) {
        if (state.saved) {
            Toast.makeText(context, tr(R.string.profileUpdated), Toast.LENGTH_SHORT).show()
            // Inicio y Mi Perfil leen el nombre de la sesión, que ya se actualizó.
            patientVm.refresh()
            nav.popBackStack()
        }
    }

    PatientScreen(
        nav = nav,
        tab = PatientTab.PROFILE,
        topBar = { PatientLightTopBar(tr(R.string.editProfile), onBack = { nav.popBackStack() }) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            VSpace(8.dp)
            if (state.isLoading) {
                Txt(tr(R.string.loadingYourDetails), 14, color = Slate500)
                return@Column
            }
            Column(
                Modifier.fillMaxWidth().card(radius = 16.dp, border = Lavender, elevation = 2.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProfileField(tr(R.string.fullName), state.name, vm::onNameChange, tr(R.string.yourFirstAndLastName))
                ProfileField(tr(R.string.phone2), state.phone, vm::onPhoneChange, "999 888 777", KeyboardType.Phone)
                ProfileField(
                    tr(R.string.dateOfBirthOptional),
                    state.birthDate,
                    vm::onBirthDateChange,
                    "24/05/1990",
                    KeyboardType.Number,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel(tr(R.string.email))
                    Txt(state.email, 13, color = Slate500)
                    Txt(tr(R.string.yourEmailIsYourSignInUsernameAnd), 11, color = Slate500)
                }
            }
            VSpace(14.dp)
            ErrorBanner(state.errorMessage)
            VSpace(10.dp)
            SolidButton(
                if (state.isSaving) tr(R.string.saving) else tr(R.string.saveChanges),
                onClick = vm::save,
                height = 48.dp,
                radius = 12.dp,
            )
            VSpace(16.dp)
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Txt(text, 12, weight = FontWeight.Bold, color = DeepNavy)
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(Electric),
            textStyle = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = DeepNavy),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(shape)
                        .background(White)
                        .border(1.dp, SkyTint, shape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Txt(placeholder, 14, weight = FontWeight.Medium, color = Slate500)
                        inner()
                    }
                }
            },
        )
    }
}

/** Pantallas de texto de Configuración. */
enum class InfoTopic(val title: String) {
    PRIVACY(tr(R.string.privacyAndSecurity)),
    HELP(tr(R.string.helpAndDocumentation)),
    TERMS(tr(R.string.termsAndPrivacy)),
    ;

    companion object {
        fun from(value: String?): InfoTopic = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HELP
    }
}

private class InfoSection(val title: String, val lines: List<String>)

@Composable
fun InfoScreen(nav: NavController, topic: InfoTopic, staff: Boolean) {
    val sections = sectionsFor(topic, staff)
    val content: @Composable ColumnScope.() -> Unit = {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            VSpace(4.dp)
            sections.forEach { section ->
                Column(Modifier.fillMaxWidth().card(radius = 16.dp, border = Lavender, elevation = 2.dp).padding(16.dp)) {
                    Txt(section.title, 15, weight = FontWeight.Bold, color = DeepNavy)
                    section.lines.forEach { line ->
                        VSpace(8.dp)
                        Txt(line, 13, color = Slate700, lineHeight = 19.sp)
                    }
                }
                VSpace(12.dp)
            }
            VSpace(12.dp)
            Txt(
                tr(R.string.optiflowVersion, BuildConfig.VERSION_NAME),
                12,
                color = Slate300,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            VSpace(24.dp)
        }
    }
    val topBar: @Composable () -> Unit = { PatientLightTopBar(topic.title, onBack = { nav.popBackStack() }) }
    if (staff) {
        ScreenFrame(topBar = topBar, content = content)
    } else {
        PatientScreen(nav = nav, tab = PatientTab.PROFILE, topBar = topBar, content = content)
    }
}

private fun sectionsFor(topic: InfoTopic, staff: Boolean): List<InfoSection> =
    when (topic) {
        InfoTopic.PRIVACY -> PRIVACY
        InfoTopic.TERMS -> TERMS
        InfoTopic.HELP -> if (staff) STAFF_HELP else PATIENT_HELP
    }

private val PRIVACY =
    listOf(
        InfoSection(
            tr(R.string.yourAccount),
            listOf(
                tr(R.string.yourPasswordIsStoredEncryptedNeitherTheOptiflow),
                tr(R.string.yourSessionExpiresAfter24HoursYouWill),
                tr(R.string.ifYouShareYourPhoneSignOutFrom),
            ),
        ),
        InfoSection(
            tr(R.string.yourHealthData),
            listOf(
                tr(R.string.onlyYouAndAuthorizedOpticalStoreStaffCan),
                tr(R.string.noOtherPatientCanViewYourInformation),
            ),
        ),
        InfoSection(
            tr(R.string.phonePermissions),
            listOf(
                tr(R.string.locationToShowNearbyOpticalStoresOnThe),
                tr(R.string.cameraForTheVirtualFrameTryOnImages),
                tr(R.string.notificationsToTellYouAboutYourAppointmentsAnd),
            ),
        ),
        InfoSection(
            tr(R.string.payments),
            listOf(tr(R.string.cardAndYapePaymentsTakePlaceOnMercado)),
        ),
        InfoSection(
            tr(R.string.offline),
            listOf(tr(R.string.whatYouViewedLastIsSavedOn)),
        ),
    )

private val PATIENT_HELP =
    listOf(
        InfoSection(
            tr(R.string.howDoIBookAnAppointment),
            listOf(tr(R.string.inAppointmentsTapBookAppointmentChooseTheOptical)),
        ),
        InfoSection(
            tr(R.string.howDoICancelOrRescheduleAnAppointment),
            listOf(tr(R.string.inAppointmentsOpenTheAppointmentAndTapCancel)),
        ),
        InfoSection(
            tr(R.string.whereCanIFindMyPrescription),
            listOf(tr(R.string.inMyProfileMyPrescriptionsTheOptometristRecords)),
        ),
        InfoSection(
            tr(R.string.howDoIKnowWhenMyGlassesAre),
            listOf(tr(R.string.inOrdersTrackYourOrderThroughTheWorkshop)),
        ),
        InfoSection(
            tr(R.string.howDoIPay),
            listOf(tr(R.string.inMyProfileMyPurchasesTapPayBy)),
        ),
        InfoSection(
            tr(R.string.whatAreOptiflowPoints),
            listOf(tr(R.string.youReceive100PointsOnYourBirthdayYour)),
        ),
        InfoSection(
            tr(R.string.howDoIChangeMyDetails),
            listOf(tr(R.string.inMyProfileTapEditProfileToChange)),
        ),
        InfoSection(tr(R.string.needMoreHelp), listOf(tr(R.string.visitYourOpticalStoreAndTheStaffWill))),
    )

private val STAFF_HELP =
    listOf(
        InfoSection(
            tr(R.string.agenda),
            listOf(
                tr(R.string.inAppointmentsYouSeeYourStoreS),
                tr(R.string.useNewAppointmentToSelectAPatientAnd),
            ),
        ),
        InfoSection(
            tr(R.string.patients),
            listOf(tr(R.string.inPatientsSearchForAPatientAndOpen)),
        ),
        InfoSection(
            tr(R.string.quotationsAndSales),
            listOf(tr(R.string.inMoreQuotationsPrepareThePatientSQuotation)),
        ),
        InfoSection(
            tr(R.string.inventory),
            listOf(tr(R.string.inInventoryViewYourOpticalStoreSCatalog)),
        ),
        InfoSection(
            tr(R.string.openingHours),
            listOf(tr(R.string.theAdministratorOpensTimeSlotsInMoreOpening)),
        ),
        InfoSection(
            tr(R.string.yourAccess),
            listOf(tr(R.string.theMenuDependsOnYourRoleIfAn)),
        ),
    )

private val TERMS =
    listOf(
        InfoSection(
            tr(R.string.termsAcceptanceTitle),
            listOf(
                tr(R.string.termsAcceptance1),
                tr(R.string.termsAcceptance2),
            ),
        ),
        InfoSection(
            tr(R.string.termsServiceTitle),
            listOf(
                tr(R.string.termsService1),
                tr(R.string.termsService2),
                tr(R.string.termsService3),
            ),
        ),
        InfoSection(
            tr(R.string.termsAccountTitle),
            listOf(
                tr(R.string.termsAccount1),
                tr(R.string.termsAccount2),
                tr(R.string.termsAccount3),
            ),
        ),
        InfoSection(
            tr(R.string.termsOrdersTitle),
            listOf(
                tr(R.string.termsOrders1),
                tr(R.string.termsOrders2),
                tr(R.string.termsOrders3),
                tr(R.string.termsOrders4),
            ),
        ),
        InfoSection(
            tr(R.string.privacyDataTitle),
            listOf(
                tr(R.string.privacyData1),
                tr(R.string.privacyData2),
                tr(R.string.privacyData3),
            ),
        ),
        InfoSection(
            tr(R.string.privacyUseTitle),
            listOf(
                tr(R.string.privacyUse1),
                tr(R.string.privacyUse2),
                tr(R.string.privacyUse3),
                tr(R.string.privacyUse4),
            ),
        ),
        InfoSection(
            tr(R.string.privacyRightsTitle),
            listOf(
                tr(R.string.privacyRights1),
                tr(R.string.privacyRights2),
                tr(R.string.privacyRights3),
            ),
        ),
        InfoSection(
            tr(R.string.termsChangesTitle),
            listOf(
                tr(R.string.termsChanges1),
            ),
        ),
    )
