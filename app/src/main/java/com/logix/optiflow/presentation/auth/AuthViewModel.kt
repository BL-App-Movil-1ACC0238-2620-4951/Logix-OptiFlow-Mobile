package com.logix.optiflow.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logix.optiflow.data.remote.toUserMessage
import com.logix.optiflow.domain.model.searchbooking.PatientSession
import com.logix.optiflow.domain.usecase.searchbooking.GetPatientSessionUseCase
import com.logix.optiflow.domain.usecase.searchbooking.LoginUseCase
import com.logix.optiflow.domain.usecase.searchbooking.RegisterPatientUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R

enum class UserRole {
    PATIENT,
    CLINICAL,
}

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val isRegisterMode: Boolean = false,
    val role: UserRole = UserRole.PATIENT,
    val passwordVisible: Boolean = false,
    val acceptedTerms: Boolean = false,
    val session: PatientSession? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val authenticatedAs: UserRole? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val registerPatient: RegisterPatientUseCase,
    private val login: LoginUseCase,
    private val getPatientSession: GetPatientSessionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(session = getPatientSession()) }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, errorMessage = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun onPhoneChange(value: String) = _uiState.update { it.copy(phone = value, errorMessage = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun toggleTerms() = _uiState.update { it.copy(acceptedTerms = !it.acceptedTerms, errorMessage = null) }

    fun setRegisterMode(register: Boolean) =
        _uiState.update { it.copy(isRegisterMode = register, errorMessage = null) }

    fun setRole(role: UserRole) = _uiState.update { it.copy(role = role, errorMessage = null) }

    fun togglePasswordVisibility() = _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun consumeAuthenticated() = _uiState.update { it.copy(authenticatedAs = null) }

    fun submit() {
        val state = _uiState.value
        val error = validate(state)
        if (error != null) {
            _uiState.update { it.copy(errorMessage = error) }
            return
        }
        if (state.isRegisterMode) register() else signIn()
    }

    private fun validate(state: AuthUiState): String? {
        if (state.isRegisterMode && state.role == UserRole.CLINICAL) {
            return tr(R.string.staffAccountsAreCreatedByTheOpticalStore)
        }
        if (state.isRegisterMode && state.name.isBlank()) return tr(R.string.enterYourFullName2)
        if (!state.email.contains('@')) return tr(R.string.enterAValidEmailAddress2)
        if (state.isRegisterMode && state.role == UserRole.PATIENT && state.phone.isBlank()) {
            return tr(R.string.enterYourPhoneNumber2)
        }
        if (state.password.length < MIN_PASSWORD) return tr(R.string.thePasswordMustContainAtLeastCharacters, MIN_PASSWORD)
        if (state.isRegisterMode && !state.acceptedTerms) return tr(R.string.acceptTheTermsOfServiceToContinue)
        return null
    }

    private fun register() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val state = _uiState.value
            val email = state.email.trim()
            registerPatient(
                name = state.name.trim(),
                email = email,
                phone = state.phone.trim(),
                password = state.password,
            ).mapCatching { login(email = email, password = state.password).getOrThrow() }
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(isLoading = false, session = session, authenticatedAs = UserRole.PATIENT)
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.toUserMessage()) }
                }
        }
    }

    /** Abre el inicio del paciente o del personal según el rol de la cuenta. */
    private fun signIn() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            login(email = _uiState.value.email.trim(), password = _uiState.value.password)
                .onSuccess { session ->
                    val role = if (session.isPatient) UserRole.PATIENT else UserRole.CLINICAL
                    _uiState.update {
                        it.copy(isLoading = false, session = session, authenticatedAs = role)
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.toUserMessage()) }
                }
        }
    }

    companion object {
        /** El backend exige 8 caracteres como mínimo para la contraseña del paciente. */
        const val MIN_PASSWORD = 8
    }
}
