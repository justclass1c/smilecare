package com.class1c.smilecare.features.profile.editprofile.presentation

enum class EditProfileField {
    NAME, EMAIL, PHONENO, ALLERGIES, PASSWORD, CONFIRMPASSWORD
}

sealed interface EditProfileEvent {
    data class UpdateFullName(val fullName: String) : EditProfileEvent
    data class UpdateDateOfBirth(val dateOfBirth: String) : EditProfileEvent
    data class UpdateGender(val genderIndex: Int) : EditProfileEvent
    data class UpdateNRIC(val nric: String) : EditProfileEvent
    data class UpdateEmail(val email: String) : EditProfileEvent
    data class UpdatePhoneNo(val phoneNo: String) : EditProfileEvent
    data class UpdatePassword(val password: String) : EditProfileEvent
    data class UpdateConfirmPassword(val confirmPassword: String) : EditProfileEvent
    data class UpdateAllergies(val allergies: String) : EditProfileEvent
    data class UpdateMedicalNotes(val medicalNotes: String) : EditProfileEvent
    data object ToggleHasInsurance : EditProfileEvent
    data class ValidateInput(val field: EditProfileField) : EditProfileEvent
    data object SaveProfile : EditProfileEvent
}
