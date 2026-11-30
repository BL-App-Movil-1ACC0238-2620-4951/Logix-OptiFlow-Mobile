package com.logix.optiflow.presentation.staff.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.logix.optiflow.R
import com.logix.optiflow.domain.model.clinical.SaleStatus
import com.logix.optiflow.presentation.shared.components.StaffTab
import com.logix.optiflow.presentation.navigation.goStaffTab
import com.logix.optiflow.presentation.shared.components.Divider
import com.logix.optiflow.presentation.shared.components.HSpace
import com.logix.optiflow.presentation.shared.components.LIcon
import com.logix.optiflow.presentation.shared.components.StaffBackTopBar
import com.logix.optiflow.presentation.shared.components.Txt
import com.logix.optiflow.presentation.shared.components.VSpace
import com.logix.optiflow.presentation.staff.SaleViewModel
import com.logix.optiflow.presentation.staff.components.KeyValueRow
import com.logix.optiflow.presentation.staff.components.StaffButton
import com.logix.optiflow.presentation.staff.components.StaffInitials
import com.logix.optiflow.presentation.staff.components.StaffScreen
import com.logix.optiflow.presentation.staff.components.StaffSoft
import com.logix.optiflow.presentation.staff.components.staffCard
import com.logix.optiflow.presentation.staff.components.staffViewModel
import com.logix.optiflow.presentation.staff.soles
import com.logix.optiflow.presentation.theme.Electric
import com.logix.optiflow.presentation.theme.Emerald50
import com.logix.optiflow.presentation.theme.Emerald700
import com.logix.optiflow.presentation.theme.ErrorBg
import com.logix.optiflow.presentation.theme.ErrorRed
import com.logix.optiflow.presentation.theme.Inter
import com.logix.optiflow.presentation.theme.Lavender
import com.logix.optiflow.presentation.theme.Slate400
import com.logix.optiflow.presentation.theme.StaffAccent
import com.logix.optiflow.presentation.theme.StaffBorder
import com.logix.optiflow.presentation.theme.StaffInk
import com.logix.optiflow.presentation.theme.White
import com.logix.optiflow.i18n.tr

private fun methodLabel(raw: String?): String =
    when (raw) {
        "CASH" -> tr(R.string.cash)
        "CARD" -> tr(R.string.card)
        "YAPE" -> tr(R.string.yape)
        null -> "—"
        else -> raw
    }

@Composable
fun SaleScreen(nav: NavController, patientId: String) {
    val vm: SaleViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    val staff by staffViewModel().uiState.collectAsState()
    val patient = staff.patients.firstOrNull { it.id == patientId }
    val sale = state.sale
    val quotation = state.quotation

    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(if (sale?.status == SaleStatus.CLOSED) tr(R.string.saleConfirmed) else tr(R.string.sale), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(16.dp)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(StaffSoft).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StaffInitials(patient?.initials ?: "—", size = 42.dp, fontSize = 13)
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Txt(tr(R.string.patient), 9, color = StaffInk, family = Inter)
                Txt(patient?.name ?: tr(R.string.patient), 12, color = StaffInk, family = Inter)
            }
        }
        VSpace(20.dp)
        if (state.isLoading) {
            Txt(tr(R.string.loading), 12, color = Slate400, family = Inter)
        } else if (sale != null) {
            if (sale.status == SaleStatus.CLOSED) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(80.dp).clip(CircleShape).background(Electric), contentAlignment = Alignment.Center) {
                        LIcon(R.drawable.lucide_ic_check, White, 34.dp)
                    }
                    VSpace(12.dp)
                    Txt(tr(R.string.saleConfirmed), 22, color = StaffInk, family = Inter)
                    VSpace(6.dp)
                    Txt(tr(R.string.theReceiptWasIssuedAndTheWorkOrder), 12, color = Slate400, family = Inter)
                }
                VSpace(20.dp)
                Column(Modifier.fillMaxWidth().staffCard(radius = 20.dp, border = Lavender).padding(horizontal = 16.dp, vertical = 4.dp)) {
                    KeyValueRow(tr(R.string.receipt), sale.receiptNumber ?: "—", 11, 11)
                    Divider(Lavender)
                    KeyValueRow(tr(R.string.total), soles(sale.amount ?: quotation?.total ?: 0.0), 11, 11)
                    Divider(Lavender)
                    KeyValueRow(tr(R.string.payment), methodLabel(sale.paymentMethod), 11, 11)
                }
                VSpace(24.dp)
                StaffButton(tr(R.string.backToHome), { nav.goStaffTab(StaffTab.HOME) })
            } else {
                Txt(tr(R.string.summary), 15, weight = FontWeight.Bold, color = StaffInk, family = Inter)
                VSpace(10.dp)
                Column(Modifier.fillMaxWidth().staffCard().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    quotation?.items?.forEach { KeyValueRow(it.description, soles(it.unitPrice * it.quantity), 11, 11) }
                    quotation?.discount?.let { KeyValueRow(tr(R.string.discount), "-${soles(it.amount)}", 11, 11) }
                    Divider(Lavender, thickness = 2.dp)
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Txt(tr(R.string.total), 16, color = StaffInk, family = Inter, modifier = Modifier.weight(1f))
                        Txt(quotation?.let { soles(it.total) } ?: "—", 16, color = StaffInk, family = Inter)
                    }
                }
                VSpace(18.dp)
                if (sale.status == SaleStatus.PAID) {
                    SaleNotice(tr(R.string.paidWithCloseTheSaleToIssueThe, methodLabel(sale.paymentMethod).lowercase()), Emerald50, Emerald700)
                    VSpace(16.dp)
                    StaffButton(if (state.isSaving) tr(R.string.closing) else tr(R.string.closeSaleAndIssueReceipt), { vm.closePaidSale() })
                } else {
                    if (sale.paymentStatus == "REJECTED") {
                        SaleNotice(tr(R.string.theLastCardOrYapePaymentWasDeclined), ErrorBg, ErrorRed)
                        VSpace(12.dp)
                    }
                    Txt(tr(R.string.awaitingPayment), 13, color = StaffAccent, family = Inter)
                    VSpace(12.dp)
                    StaffButton(
                        if (state.isSaving) tr(R.string.registering) else tr(R.string.collectInCash, quotation?.let { soles(it.total) } ?: ""),
                        { vm.payCashAndClose() },
                        R.drawable.lucide_ic_credit_card,
                    )
                    VSpace(12.dp)
                    Txt(
                        tr(R.string.toPayByCardOrYapeThePatient),
                        11,
                        color = Slate400,
                        family = Inter,
                    )
                    VSpace(12.dp)
                    StaffButton(tr(R.string.refreshPaymentStatus), { vm.refresh() }, background = White, contentColor = StaffInk, border = StaffBorder)
                }
            }
        }
        state.errorMessage?.let {
            VSpace(12.dp)
            SaleNotice(it, ErrorBg, ErrorRed)
        }
        VSpace(28.dp)
    }
}

@Composable
private fun SaleNotice(text: String, background: Color, color: Color) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(background).padding(12.dp)) {
        Txt(text, 12, color = color, family = Inter, modifier = Modifier.weight(1f))
    }
}
