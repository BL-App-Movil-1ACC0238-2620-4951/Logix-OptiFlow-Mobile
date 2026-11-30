package com.logix.optiflow.presentation.staff

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logix.optiflow.domain.model.STORE_ZONE
import com.logix.optiflow.domain.model.clinical.OpticalPrescription
import com.logix.optiflow.domain.model.clinical.SaleStatus
import com.logix.optiflow.data.remote.toUserMessage
import com.logix.optiflow.domain.model.production.WorkOrderStatus
import com.logix.optiflow.domain.repository.searchbooking.AppointmentRepository
import com.logix.optiflow.domain.usecase.clinical.GetPatientClinicalRecordsUseCase
import com.logix.optiflow.domain.usecase.clinical.GetPatientSalesUseCase
import com.logix.optiflow.domain.usecase.clinical.GetQuotationUseCase
import com.logix.optiflow.domain.usecase.production.GetWorkOrdersUseCase
import com.logix.optiflow.domain.usecase.searchbooking.GetPatientAppointmentsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R
import com.logix.optiflow.i18n.AppText

data class StaffPrescriptionUi(
    val dateLabel: String,
    val rightEye: String,
    val rightDetail: String,
    val leftEye: String,
    val leftDetail: String,
    val note: String?,
)

data class StaffNextAppointmentUi(
    val appointmentId: String,
    val date: LocalDate,
    val day: String,
    val month: String,
    val statusLabel: String,
    val timeLabel: String,
    /** La cita es de hoy y todavía no terminó: se puede iniciar la atención. */
    val canStartCare: Boolean,
)

/** Orden de trabajo más reciente del paciente para "Proceso de sus lentes". */
data class StaffLensOrderUi(
    val id: String,
    val code: String,
    val statusLabel: String,
    /** Etapas cumplidas de 1 a 5 (Pendiente … Entregada). */
    val step: Int,
    val detail: String,
    val dueLabel: String,
)

/** Venta del paciente que todavía no se cerró, de cualquiera de sus fichas. */
data class StaffOpenSaleUi(
    val id: String,
    val statusLabel: String,
    val detail: String,
)

data class StaffPatientRecordUiState(
    val isLoading: Boolean = true,
    val lastVisit: String? = null,
    val prescription: StaffPrescriptionUi? = null,
    val nextAppointment: StaffNextAppointmentUi? = null,
    val lensOrder: StaffLensOrderUi? = null,
    val openSales: List<StaffOpenSaleUi> = emptyList(),
    val isCancelling: Boolean = false,
)

/**
 * Ficha del paciente para el personal: la última receta sale de `GET /patients/{id}/clinical-records`
 * y la próxima cita de `GET /patients/{id}/appointments`.
 */
@HiltViewModel
class StaffPatientRecordViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPatientRecords: GetPatientClinicalRecordsUseCase,
    private val getPatientAppointments: GetPatientAppointmentsUseCase,
    private val getWorkOrders: GetWorkOrdersUseCase,
    private val getPatientSales: GetPatientSalesUseCase,
    private val getQuotation: GetQuotationUseCase,
    private val appointmentRepository: AppointmentRepository,
) : ViewModel() {

    private val patientId: UUID? =
        savedStateHandle.get<String>("id")?.let { runCatching { UUID.fromString(it) }.getOrNull() }

    private val _uiState = MutableStateFlow(StaffPatientRecordUiState())
    val uiState: StateFlow<StaffPatientRecordUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val id = patientId ?: run {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        viewModelScope.launch {
            val recordsCall = async { getPatientRecords(id) }
            val appointmentsCall = async { getPatientAppointments(id) }
            val ordersCall = async { getWorkOrders() }
            val records = recordsCall.await().getOrDefault(emptyList())
            val appointments = appointmentsCall.await().getOrDefault(emptyList())
            val now = Instant.now()
            // La orden en curso; si todas se entregaron, la última.
            val orders = ordersCall.await().getOrDefault(emptyList()).filter { it.patientId == id }
            val order =
                orders.filter { it.status != WorkOrderStatus.DELIVERED }.maxByOrNull { it.createdAt ?: Instant.EPOCH }
                    ?: orders.maxByOrNull { it.createdAt ?: Instant.EPOCH }

            val examined = records.filter { it.status != "PENDING" && it.examinationDate != null }
            val lastVisit = examined.maxByOrNull { it.examinationDate!! }?.examinationDate
            val latest =
                records.filter { it.prescription != null }.maxByOrNull { it.examinationDate ?: Instant.EPOCH }
            val next =
                appointments
                    .filter { (it.status == "CONFIRMED" || it.status == "PENDING") && it.endDateTime.isAfter(now) }
                    .minByOrNull { it.startDateTime }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    lastVisit = lastVisit?.let { date -> DATE_FORMAT.format(date.atZone(STORE_ZONE)) },
                    lensOrder = order?.let { o ->
                        StaffLensOrderUi(
                            id = o.id.toString(),
                            code = "OT-" + o.id.toString().take(4).uppercase(Locale.US),
                            statusLabel = workOrderStatusLabel(o.status),
                            step = WorkOrderStatus.ORDER.indexOf(o.status) + 1,
                            detail = o.lenses.firstOrNull()?.specifications?.substringAfter("| ", "")?.ifBlank { null }
                                ?.let { t -> tr(R.string.lensesCountDetail, o.lenses.size, t) } ?: tr(R.string.lensesCount, o.lenses.size),
                            dueLabel =
                                if (o.status == WorkOrderStatus.DELIVERED) tr(R.string.delivered)
                                else tr(R.string.estimatedDelivery2, workOrderDate(o.estimatedDeliveryDate) ?: tr(R.string.noDate2)) +
                                    if (o.delayed) " (" + tr(R.string.delayedLower) + ")" else "",
                        )
                    },
                    prescription = latest?.let { record ->
                        record.prescription!!.toUi(record.examinationDate)
                    },
                    nextAppointment = next?.let { appointment ->
                        val start = appointment.startDateTime.atZone(STORE_ZONE)
                        StaffNextAppointmentUi(
                            appointmentId = appointment.id.toString(),
                            date = start.toLocalDate(),
                            day = start.dayOfMonth.toString(),
                            month = MONTH_FORMAT.format(start).replace(".", "").uppercase(ES),
                            statusLabel = if (appointment.status == "PENDING") tr(R.string.pending) else tr(R.string.confirmed),
                            timeLabel = TIME_FORMAT.format(start) + tr(R.string.visualAssessment),
                            canStartCare = start.toLocalDate() == LocalDate.now(STORE_ZONE),
                        )
                    },
                )
            }
        }
    }

    /** Cancela la próxima cita con `PATCH /appointments/{id}/status` y libera su horario. */
    fun cancelNextAppointment(onResult: (date: LocalDate?, error: String?) -> Unit) {
        val next = _uiState.value.nextAppointment ?: return
        if (_uiState.value.isCancelling) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true) }
            appointmentRepository.cancelAppointment(UUID.fromString(next.appointmentId))
                .onSuccess {
                    _uiState.update { it.copy(isCancelling = false) }
                    refresh()
                    onResult(next.date, null)
                }.onFailure { e ->
                    _uiState.update { it.copy(isCancelling = false) }
                    onResult(null, e.toUserMessage())
                }
        }
    }

    /**
     * Ventas sin cerrar del paciente (`GET /patients/{id}/sales`), para cobrarlas o cerrarlas aunque
     * sean de una ficha anterior. Solo la usan los roles que venden.
     */
    fun loadOpenSales() {
        val id = patientId ?: return
        viewModelScope.launch {
            val sales = getPatientSales(id).getOrNull()?.filter { it.status != SaleStatus.CLOSED } ?: return@launch
            // Sin pago el backend no manda el monto: se toma el total de la cotización.
            val totals = sales.map { sale ->
                async { sale.amount ?: sale.quotationId?.let { getQuotation(it).getOrNull()?.total } }
            }.map { it.await() }
            _uiState.update { state ->
                state.copy(
                    openSales = sales.mapIndexed { index, sale ->
                        StaffOpenSaleUi(
                            id = sale.id.toString(),
                            statusLabel = if (sale.status == SaleStatus.PAID) tr(R.string.paidAwaitingClosure) else tr(R.string.awaitingPayment),
                            detail = listOfNotNull(
                                sale.date?.let { DATE_FORMAT.format(it.atZone(STORE_ZONE)) },
                                totals[index]?.let { String.format(Locale.US, "S/ %.2f", it) },
                            ).joinToString(" · ").ifBlank { tr(R.string.saleRecorded) },
                        )
                    },
                )
            }
        }
    }

    private fun OpticalPrescription.toUi(date: Instant?): StaffPrescriptionUi =
        StaffPrescriptionUi(
            dateLabel = date?.let { DATE_FORMAT.format(it.atZone(STORE_ZONE)) } ?: tr(R.string.noDate),
            rightEye = "${sphereOD.diopters()} / ${cylinderOD.diopters()}",
            rightDetail = tr(R.string.axis2, axisOD ?: 0),
            leftEye = "${sphereOS.diopters()} / ${cylinderOS.diopters()}",
            leftDetail = tr(R.string.axis2, axisOS ?: 0),
            note =
                listOfNotNull(
                    addition?.let { tr(R.string.addition2, String.format(Locale.US, "%.2f", it)) },
                    treatment,
                    recommendedFrameType?.let { tr(R.string.frame3, it) },
                ).joinToString(" · ").ifBlank { null },
        )

    private fun Double?.diopters(): String {
        val value = this ?: 0.0
        return (if (value > 0) "+" else "") + String.format(Locale.US, "%.2f", value)
    }

    private companion object {
        val ES = AppText.locale
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", ES)
        val MONTH_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", ES)
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
