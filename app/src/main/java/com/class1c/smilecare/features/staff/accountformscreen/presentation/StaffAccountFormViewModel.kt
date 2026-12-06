package com.class1c.smilecare.features.staff.accountformscreen.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.savedState
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.domain.repository.StaffSecurityRepository
import com.class1c.smilecare.util.validateConfirmPassword
import com.class1c.smilecare.util.validateDateOfBirth
import com.class1c.smilecare.util.validateEmail
import com.class1c.smilecare.util.validateGender
import com.class1c.smilecare.util.validateName
import com.class1c.smilecare.util.validateNric
import com.class1c.smilecare.util.validatePassword
import com.class1c.smilecare.util.validatePhoneNo
import com.class1c.smilecare.util.validateSpecialization
import com.class1c.smilecare.features.auth.register.presentation.RegisterEvent
import com.class1c.smilecare.features.auth.register.presentation.RegisterField
import com.class1c.smilecare.features.auth.register.presentation.RegisterUIState
import com.class1c.smilecare.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.String

@HiltViewModel
class StaffAccountFormViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val staffSecurityRepository: StaffSecurityRepository,
    private val userSession: UserSession,
    savedStateHandle: SavedStateHandle
): ViewModel() {
    // private one ensures only ViewModel can modify it// private one ensures only ViewModel can modify it. holds current state
    private val _uiState = MutableStateFlow(StaffAccountFormUIState())
    // readonly StateFlow. UI can only see this and render what is in here.
    val uiState: StateFlow<StaffAccountFormUIState> = _uiState.asStateFlow()

    init {
        val userId = savedStateHandle.get<String>(Route.StaffAccountForm.ID_ARG).orEmpty()

        if (userId.isBlank() || userId == "new") {
            _uiState.update { it.copy(userId = "new", isLoading = false) }
        } else {
            _uiState.update { it.copy(userId = userId, isLoading = true) }
            viewModelScope.launch {
                runCatching { userRepository.getUserById(userId) }
                .onSuccess { user ->
                if (user == null) _uiState.update { it.copy(isLoading = false, error = "User not found.") }
                else when(user) {
                    is Patient -> _uiState.update {
                        it.copy(
                            fullName = user.name,
                            dateOfBirth = user.dateOfBirth,
                            genderIndex = if (user.gender == 'M') 1 else 0,
                            nric = user.nric,
                            email = user.email,
                            phoneNo = user.phoneNo,
                            roleIndex = 0,
                            allergies = user.allergies ?: "",
                            medicalNotes = user.medicalNotes ?: "",
                            hasInsurance = user.hasInsurance,

                            isLoading = false,
                            error = null
                        )
                    }

                    is Dentist -> _uiState.update {
                        it.copy(
                            fullName = user.name,
                            dateOfBirth = user.dateOfBirth,
                            genderIndex = if (user.gender == 'M') 1 else 0,
                            nric = user.nric,
                            email = user.email,
                            phoneNo = user.phoneNo,
                            roleIndex = 1,
                            specialization = user.specialty,

                            isLoading = false,
                            error = null
                        )
                    }

                    is Nurse -> _uiState.update {
                        it.copy(
                            fullName = user.name,
                            dateOfBirth = user.dateOfBirth,
                            genderIndex = if (user.gender == 'M') 1 else 0,
                            nric = user.nric,
                            email = user.email,
                            phoneNo = user.phoneNo,
                            roleIndex = 2,

                            isLoading = false,
                            error = null
                        )
                    }
                }
            }
            .onFailure { _uiState.update { it.copy(isLoading = false, error = "Failed to fetch user's current information. Please try again.") } } }
        }
    }

    fun onEvent(event: StaffAccountFormEvent) = when(event) {
        StaffAccountFormEvent.ToggleHasInsurance -> _uiState.update { it.copy(hasInsurance = !it.hasInsurance)}
        is StaffAccountFormEvent.UpdateAllergies -> _uiState.update { it.copy(allergies = event.allergies) }
        is StaffAccountFormEvent.UpdateConfirmPassword -> _uiState.update { it.copy(confirmPassword = event.confirmPassword) }
        is StaffAccountFormEvent.UpdateDateOfBirth -> _uiState.update { if (isEditing()) it else it.copy(dateOfBirth = event.dateOfBirth) }
        is StaffAccountFormEvent.UpdateEmail -> _uiState.update { it.copy(email = event.email) }
        is StaffAccountFormEvent.UpdateFullName -> _uiState.update { it.copy(fullName = event.fullName) }
        is StaffAccountFormEvent.UpdateGender -> _uiState.update { if (isEditing()) it else it.copy(genderIndex = event.genderIndex) }
        is StaffAccountFormEvent.UpdateNRIC -> _uiState.update { if (isEditing()) it else it.copy(nric = event.nric) }
        is StaffAccountFormEvent.UpdatePassword -> _uiState.update { it.copy(password = event.password) }
        is StaffAccountFormEvent.UpdatePhoneNo -> _uiState.update { it.copy(phoneNo = event.phoneNo) }
        is StaffAccountFormEvent.UpdateSpecialization -> _uiState.update { it.copy(specialization = event.specialization) }
        is StaffAccountFormEvent.UpdateRoleIndex -> _uiState.update { if (isEditing()) it else it.copy(roleIndex = event.roleIndex)}
        is StaffAccountFormEvent.UpdateEncryptionKey -> _uiState.update { it.copy(encryptionKey = event.key, invalidEncryptionKey = null, error = null) }
        is StaffAccountFormEvent.ValidateInput -> _uiState.update {
            when(event.field) {
                 StaffAccountFormField.NAME             -> it.copy(invalidName             = validateName(it.fullName))
                 StaffAccountFormField.DATEOFBIRTH      -> it.copy(invalidDateOfBirth      = validateDateOfBirth(it.dateOfBirth))
                 StaffAccountFormField.GENDER           -> it.copy(invalidGender           = validateGender(it.genderIndex))
                 StaffAccountFormField.NRIC             -> it.copy(invalidNric             = validateNric(it.nric))
                 StaffAccountFormField.EMAIL            -> it.copy(invalidEmail            = validateEmail(it.email))
                 StaffAccountFormField.PHONENO          -> it.copy(invalidPhoneNo          = validatePhoneNo(it.phoneNo))
                 StaffAccountFormField.PASSWORD         -> it.copy(invalidPassword         = validatePassword(it.password))
                 StaffAccountFormField.CONFIRMPASSWORD  -> it.copy(invalidConfirmPassword   = validateConfirmPassword(it.password, it.confirmPassword))
                 StaffAccountFormField.SPECIALTY -> it.copy(invalidSpecialization = validateSpecialization(it.specialization))
            }
        }
        StaffAccountFormEvent.DismissSuccess -> { _uiState.value = StaffAccountFormUIState() }
        StaffAccountFormEvent.RegisterAccount -> {
            val user = _uiState.value
            // run the validation check again
            val nameErr = validateName(user.fullName)
            val dateOfBirthErr = validateDateOfBirth(user.dateOfBirth)
            val nricErr = validateNric(user.nric)
            val emailErr = validateEmail(user.email)
            val phoneNoErr = validatePhoneNo(user.phoneNo)
            val passwordErr = validatePassword(user.password)
            val confirmPasswordErr = validateConfirmPassword(user.password, user.confirmPassword)

            val allValid = nameErr == null && dateOfBirthErr == null && nricErr == null && emailErr == null && phoneNoErr == null && passwordErr == null && confirmPasswordErr == null

            // if not valid, update ui state to display
            if (!allValid) {
                _uiState.update { it.copy(
                    invalidName = nameErr,
                    invalidDateOfBirth = dateOfBirthErr,
                    invalidNric = nricErr,
                    invalidEmail = emailErr,
                    invalidPhoneNo = phoneNoErr,
                    invalidPassword = passwordErr,
                    invalidConfirmPassword = confirmPasswordErr
                )}
            } else {
                val registeredUser = when (user.roleIndex) {
                    0 ->
                        Patient(
                            id = UUID.randomUUID().toString(),
                            name = user.fullName,
                            email = user.email,
                            password = user.password,
                            nric = user.nric,
                            phoneNo = user.phoneNo,
                            dateOfBirth = user.dateOfBirth,
                            hasInsurance = user.hasInsurance,
                            gender = if (user.genderIndex == 0) 'F' else 'M',
                            allergies = user.allergies,
                            medicalNotes = user.medicalNotes,
                        )

                    1 ->
                        Dentist(
                            id = UUID.randomUUID().toString(),
                            name = user.fullName,
                            email = user.email,
                            password = user.password,
                            nric = user.nric,
                            phoneNo = user.phoneNo,
                            dateOfBirth = user.dateOfBirth,
                            gender = if (user.genderIndex == 0) 'F' else 'M',
                            dentistId = user.dentistId,
                            specialty = user.specialization,
                        )

                    2 ->
                        Nurse(
                            id = UUID.randomUUID().toString(),
                            name = user.fullName,
                            email = user.email,
                            password = user.password,
                            nric = user.nric,
                            phoneNo = user.phoneNo,
                            dateOfBirth = user.dateOfBirth,
                            gender = if (user.genderIndex == 0) 'F' else 'M',
                            nurseId = user.nurseId,
                        )

                    else -> error("Unknown role")
                }

                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true) }
                    runCatching { userRepository.registerUser(registeredUser) }
                        .onSuccess { _uiState.update { it.copy(isLoading = false, successTitle = "Registration Successful!", successMessage = "Registration successful.") } }
                        .onFailure { _uiState.update { it.copy(isLoading = false, registerError = "Registration failed. Ensure stable network connection and try again.") } }
                }
            }
        }
        StaffAccountFormEvent.SaveAccountChanges -> {
            val state = _uiState.value
            if (state.userId.isBlank() || state.userId == "new") {
                _uiState.update { it.copy(error = "No account selected to edit.") }
            } else {
                val errors = listOf(
                    validateName(state.fullName),
                    validateEmail(state.email),
                    validatePhoneNo(state.phoneNo),
                    if (state.roleIndex == 1) validateSpecialization(state.specialization) else null
                )
                // edit mode reuses the password fields as authorization, not new-password fields
                val passwordErr = if (state.password.isBlank()) "Enter your password to confirm." else null
                val confirmErr = if (state.confirmPassword != state.password) "Passwords do not match." else null
                val keyErr = if (state.encryptionKey.isBlank()) "Enter your encryption key." else null

                if (errors.any { it != null } || passwordErr != null || confirmErr != null || keyErr != null) {
                    _uiState.update {
                        it.copy(
                            invalidName = errors[0],
                            invalidEmail = errors[1],
                            invalidPhoneNo = errors[2],
                            invalidSpecialization = errors[3],
                            invalidPassword = passwordErr,
                            invalidConfirmPassword = confirmErr,
                            invalidEncryptionKey = keyErr
                        )
                    }
                } else {
                    val nurse = userSession.currentUser.value
                    if (nurse == null) {
                        _uiState.update { it.copy(error = "No logged-in account found") }
                    } else {
                    val updated = when (state.roleIndex) {
                        0 -> Patient(
                            id = state.userId,
                            name = state.fullName,
                            email = state.email,
                            password = "",   // blank = keep the same password
                            nric = state.nric,
                            phoneNo = state.phoneNo,
                            dateOfBirth = state.dateOfBirth,
                            gender = if (state.genderIndex == 0) 'F' else 'M',
                            hasInsurance = state.hasInsurance,
                            allergies = state.allergies,
                            medicalNotes = state.medicalNotes,
                        )
                        1 -> Dentist(
                            id = state.userId,
                            name = state.fullName,
                            email = state.email,
                            password = "",
                            nric = state.nric,
                            phoneNo = state.phoneNo,
                            dateOfBirth = state.dateOfBirth,
                            gender = if (state.genderIndex == 0) 'F' else 'M',
                            dentistId = "",   // system-generated, untouched by updateUser
                            specialty = state.specialization,
                        )
                        2 -> Nurse(
                            id = state.userId,
                            name = state.fullName,
                            email = state.email,
                            password = "",
                            nric = state.nric,
                            phoneNo = state.phoneNo,
                            dateOfBirth = state.dateOfBirth,
                            gender = if (state.genderIndex == 0) 'F' else 'M',
                            nurseId = "",     // system-generated, untouched by updateUser
                        )
                        else -> error("Unknown role")
                    }

                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoading = true, error = null) }
                        runCatching { userRepository.loginUser(nurse.email, state.password) }
                            .onSuccess { match ->
                                if (match?.id != nurse.id) {
                                    _uiState.update { it.copy(isLoading = false, invalidPassword = "Your password is incorrect.") }
                                } else {
                                    runCatching { staffSecurityRepository.verifyEncryptionKey(state.encryptionKey) }
                                        .onSuccess { valid ->
                                            if (!valid) {
                                                _uiState.update { it.copy(isLoading = false, invalidEncryptionKey = "Invalid encryption key.") }
                                            } else {
                                                runCatching { userRepository.updateUser(updated) }
                                                    .onSuccess {
                                                        _uiState.update {
                                                            it.copy(
                                                                isLoading = false,
                                                                isRegistered = true,
                                                                password = "",
                                                                confirmPassword = "",
                                                                encryptionKey = ""
                                                            )
                                                        }
                                                    }
                                                    .onFailure {
                                                        _uiState.update {
                                                            it.copy(isLoading = false, error = "Failed to save changes. Check your connection and try again.")
                                                        }
                                                    }
                                            }
                                        }
                                        .onFailure {
                                            _uiState.update {
                                                it.copy(isLoading = false, error = "Could not verify encryption key. Check your connection and try again.")
                                            }
                                        }
                                }
                            }
                            .onFailure {
                                _uiState.update {
                                    it.copy(isLoading = false, error = "Could not verify your password. Check your connection and try again.")
                                }
                            }
                    }
                    }
                }
            }
        }
    }

    private fun isEditing(): Boolean {
        val id = _uiState.value.userId
        return id.isNotBlank() && id != "new"
    }

    // validation uses the shared functions in util/Validation.kt
}