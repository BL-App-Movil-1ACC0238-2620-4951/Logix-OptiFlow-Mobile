package com.logix.optiflow.presentation.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logix.optiflow.data.demo.AgendaItem
import com.logix.optiflow.data.demo.AgendaStatus
import com.logix.optiflow.data.demo.ProductionOrder
import com.logix.optiflow.data.demo.ProductionStage
import com.logix.optiflow.data.demo.StaffPatient
import com.logix.optiflow.data.remote.SessionEvents
import com.logix.optiflow.data.remote.toUserMessage
import com.logix.optiflow.domain.model.STORE_ZONE
import com.logix.optiflow.domain.model.production.WorkOrder
import com.logix.optiflow.domain.model.searchbooking.Appointment
import com.logix.optiflow.domain.model.searchbooking.Patient
import com.logix.optiflow.domain.model.searchbooking.StaffRole
import com.logix.optiflow.domain.repository.clinical.ClinicalRecordRepository
import com.logix.optiflow.domain.repository.production.WorkOrderRepository
import com.logix.optiflow.domain.repository.searchbooking.AppointmentRepository
import com.logix.optiflow.domain.repository.searchbooking.OpticalStoreRepository
import com.logix.optiflow.domain.repository.searchbooking.PatientRepository
import com.logix.optiflow.domain.repository.searchbooking.StaffMemberRepository
import com.logix.optiflow.domain.usecase.searchbooking.GetPatientSessionUseCase
import com.logix.optiflow.domain.usecase.searchbooking.RegisterPatientByStaffUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R
import com.logix.optiflow.i18n.AppText

data class StaffUiState(
    val role: StaffRole? = null,
    val staffName: String = "",
    val storeName: String = "",
    /** Óptica del usuario; la cotización la usa para mostrar el stock. */
    val storeId: UUID? = null,
    /** Id del usuario del personal; el admin no puede cambiarse el rol ni desactivarse. */
    val staffId: UUID? = null,
    val patients: List<StaffPatient> = emptyList(),
    val patientsFromApi: Boolean = false,
    val newPatientsThisMonth: Int = 0,
    val patientsWithRecords: Long = 0,
    val workshopPatientIds: Set<String> = emptySet(),
    val agenda: List<AgendaItem> = emptyList(),
    val agendaDate: LocalDate = LocalDate.now(STORE_ZONE),
    val agendaFromApi: Boolean = false,
    val productionOrders: List<ProductionOrder> = emptyList(),
    val productionFromApi: Boolean = false,
) {
    val firstName: String get() = staffName.trim().substringBefore(' ')
    val initials: String
        get() = staffName.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    val isToday: Boolean get() = agendaDate == LocalDate.now(STORE_ZONE)
    val agendaDateLabel: String get() = DAY_LABEL.format(agendaDate).uppercase(ES).replace(".", "")

    /** Lunes a sábado de la semana de la agenda. */
    val agendaWeek: List<LocalDate>
        get() = agendaDate.with(java.time.DayOfWeek.MONDAY).let { monday -> (0L..5L).map { monday.plusDays(it) } }
}

private val ES = AppText.locale
private val DAY_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMM", ES)

/**
 * Estado del personal clínico. El directorio viene de `GET /patients`, las órdenes de trabajo de
 * `GET /work-orders` y la agenda del día de `GET /appointments` de la óptica del usuario.
 */
@HiltViewModel
class StaffViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    private val appointmentRepository: AppointmentRepository,
    private val staffMemberRepository: StaffMemberRepository,
    private val workOrderRepository: WorkOrderRepository,
    private val clinicalRecordRepository: ClinicalRecordRepository,
    private val opticalStoreRepository: OpticalStoreRepository,
    private val getSession: GetPatientSessionUseCase,
    private val registerPatientByStaff: RegisterPatientByStaffUseCase,
    sessionEvents: SessionEvents,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    // Nombres ya consultados con `GET /patients/{id}`, compartidos por la agenda y las órdenes.
    private val patientNames = mutableMapOf<UUID, String>()

    // El ViewModel vive en la Activity: se vuelve a cargar cuando otra cuenta inicia sesión.
    private var loaded = false

    init {
        loadIfNeeded()
        viewModelScope.launch { sessionEvents.expired.collect { reset() } }
    }

    fun loadIfNeeded() {
        if (loaded) return
        loaded = true
        viewModelScope.launch {
            val session = getSession()
            val role = session?.staffRole
            _uiState.update { it.copy(role = role) }
            if (session != null && role != null) loadProfile(session.patientId)
            // Solo se piden los datos que el rol puede ver; el resto respondería 403.
            if (role.can(StaffFeature.PATIENTS)) refreshPatients()
            if (role.can(StaffFeature.PRODUCTION)) refreshProduction()
            if (role.can(StaffFeature.AGENDA)) refreshAgenda()
        }
    }

    /** Nombre del usuario y de su óptica para la cabecera. */
    private fun loadProfile(staffId: UUID) {
        viewModelScope.launch {
            val member = staffMemberRepository.getStaffMember(staffId).getOrNull() ?: return@launch
            _uiState.update { it.copy(staffName = member.name, storeId = member.opticalStoreId, staffId = member.id) }
            opticalStoreRepository.getOpticalStores().getOrNull()
                ?.firstOrNull { it.id == member.opticalStoreId }
                ?.let { store -> _uiState.update { it.copy(storeName = store.name) } }
        }
    }

    fun clearSession(onDone: () -> Unit) {
        viewModelScope.launch {
            patientRepository.clearSession()
            reset()
            onDone()
        }
    }

    private fun reset() {
        loaded = false
        patientNames.clear()
        _uiState.value = StaffUiState()
    }

    fun refreshPatients() {
        viewModelScope.launch {
            patientRepository.searchPatients().onSuccess { patients ->
                patients.forEach { patientNames[it.id] = it.name }
                val thisMonth = YearMonth.now(STORE_ZONE)
                val newThisMonth =
                    patients.count { p -> p.createdAt?.let { YearMonth.from(it.atZone(STORE_ZONE)) } == thisMonth }
                _uiState.update {
                    it.copy(
                        patients = patients.map(::toStaffPatient),
                        patientsFromApi = true,
                        newPatientsThisMonth = newThisMonth,
                    )
                }
                clinicalRecordRepository.countPatientsWithRecords().onSuccess { count ->
                    _uiState.update { it.copy(patientsWithRecords = count) }
                }
            }
        }
    }

    private suspend fun patientName(id: UUID): String =
        patientNames[id]
            ?: patientRepository.getPatient(id).getOrNull()?.name?.also { patientNames[id] = it }
            ?: tr(R.string.patient)

    private fun toStaffPatient(dto: Patient): StaffPatient {
        val words = dto.name.trim().split(' ').filter { it.isNotBlank() }
        val age =
            dto.birthDate
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.let { Period.between(it, LocalDate.now(STORE_ZONE)).years } ?: 0
        val since = dto.createdAt?.let { DATE_FORMAT.format(it) }
        return StaffPatient(
            id = dto.id.toString(),
            initials = words.take(2).joinToString("") { it.first().uppercase() },
            name = words.take(2).joinToString(" "),
            fullName = dto.name,
            rut = "—",
            note = since?.let { tr(R.string.registeredOn1, it) } ?: tr(R.string.registeredPatient),
            phone = dto.phone,
            lastVisit = "—",
            ficha = dto.id.toString().take(8).uppercase(Locale.US),
            age = age,
            email = dto.email,
        )
    }

    fun refreshAgenda(date: LocalDate = _uiState.value.agendaDate) {
        _uiState.update { it.copy(agendaDate = date) }
        viewModelScope.launch {
            runCatching { loadAgenda(date) }.onSuccess { items ->
                _uiState.update { it.copy(agenda = items, agendaFromApi = true) }
            }
        }
    }

    private suspend fun loadAgenda(date: LocalDate): List<AgendaItem> {
        val session = getSession() ?: return emptyList()
        if (session.isPatient) return emptyList()
        val storeId = staffMemberRepository.getStaffMember(session.patientId).getOrThrow().opticalStoreId
        val now = Instant.now()
        return appointmentRepository.getStoreAgenda(storeId, date).getOrThrow()
            .filter { it.status != "CANCELLED" }
            .map { appointment ->
                toAgendaItem(appointment, patientName(appointment.patientId), now)
            }
    }

    /**
     * Una cita confirmada que empieza en los próximos [WAITING_WINDOW_MINUTES] minutos (o ya empezó)
     * se muestra en la sala de espera; el backend no tiene un estado aparte para eso.
     */
    private fun toAgendaItem(dto: Appointment, name: String, now: Instant): AgendaItem {
        val inWaitingWindow =
            !now.isBefore(dto.startDateTime.minus(Duration.ofMinutes(WAITING_WINDOW_MINUTES))) &&
                now.isBefore(dto.endDateTime)
        val status =
            when (dto.status) {
                "COMPLETED" -> AgendaStatus.DONE
                "PENDING" -> AgendaStatus.PENDING
                else -> if (inWaitingWindow) AgendaStatus.WAITING else AgendaStatus.CONFIRMED
            }
        val minutes = Duration.between(dto.startDateTime, dto.endDateTime).toMinutes()
        return AgendaItem(
            time = TIME_FORMAT.format(dto.startDateTime),
            duration = "$minutes min",
            patientId = dto.patientId.toString(),
            name = name,
            service = tr(R.string.eyeExamination),
            status = status,
            appointmentId = dto.id.toString(),
        )
    }

    fun refreshProduction() {
        viewModelScope.launch {
            workOrderRepository.getWorkOrders().onSuccess { orders ->
                val items = orders.map { order -> toProductionOrder(order, order.patientId?.let { patientName(it) } ?: tr(R.string.patient)) }
                val inWorkshop =
                    orders.filter { it.status != "DELIVERED" }.mapNotNull { it.patientId?.toString() }.toSet()
                _uiState.update {
                    it.copy(productionOrders = items, productionFromApi = true, workshopPatientIds = inWorkshop)
                }
            }
        }
    }

    /** US02: el personal registra al paciente con `POST /patients`; el DNI queda como contraseña temporal. */
    fun registerPatient(
        name: String,
        email: String,
        phone: String,
        dni: String,
        birthDate: String?,
        onDone: (patientId: String?, error: String?) -> Unit,
    ) {
        viewModelScope.launch {
            registerPatientByStaff(name, email, phone, dni, birthDate)
                .onSuccess { patient ->
                    patientNames[patient.id] = patient.name
                    _uiState.update { it.copy(patients = listOf(toStaffPatient(patient)) + it.patients) }
                    onDone(patient.id.toString(), null)
                    refreshPatients()
                }
                .onFailure { error -> onDone(null, error.toUserMessage()) }
        }
    }

    private companion object {
        const val WAITING_WINDOW_MINUTES = 15L
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(STORE_ZONE)
        val DATE_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("d MMM yyyy", AppText.locale).withZone(STORE_ZONE)
    }

    private fun toProductionOrder(dto: WorkOrder, patientName: String): ProductionOrder {
        val stage =
            runCatching { ProductionStage.valueOf(dto.status.uppercase(Locale.US)) }
                .getOrDefault(ProductionStage.PENDING)
        val due =
            dto.estimatedDeliveryDate
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.let { date ->
                    when {
                        dto.delayed -> tr(R.string.delayed)
                        date == LocalDate.now(STORE_ZONE) -> tr(R.string.deliveryToday)
                        else -> tr(R.string.delivery) + date.format(DateTimeFormatter.ofPattern("d MMM", AppText.locale)).replace(".", "")
                    }
                } ?: tr(R.string.noDate)
        return ProductionOrder(
            code = "OT-" + dto.id.toString().take(4).uppercase(Locale.US),
            patient = patientName,
            detail = dto.lenses.firstOrNull()?.specifications ?: tr(R.string.noLenses),
            stage = stage,
            due = due,
            needsAttention = dto.delayed,
            id = dto.id.toString(),
        )
    }
}
