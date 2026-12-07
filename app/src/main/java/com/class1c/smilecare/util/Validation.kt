package com.class1c.smilecare.util

import android.util.Patterns

private val PASSWORD_REGEX = Regex("""^(?=.*[0-9])(?=.*[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]).{8,}$""")
private val NRIC_REGEX = Regex("""^\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])-\d{2}-\d{4}$""")
private val PHONE_REGEX = Regex("""^01\d-\d{7,8}$""")
private val DOB_REGEX = Regex("""^(?:(?:0[1-9]|[12]\d|3[01])/(?:0[13578]|1[02])|(?:0[1-9]|[12]\d|30)/(?:0[469]|11)|(?:0[1-9]|1\d|2[0-8])/02)/\d{4}$|^(?:29/02/(?:[02468][048]|[13579][26]))$""")

fun validateName(value: String, maxLength: Int = 50): String? = when {
    value.isBlank() -> "Name cannot be empty."
    value.length > maxLength -> "Name cannot be longer than $maxLength characters."
    else -> null
}

fun validateDateOfBirth(value: String): String? = when {
    value.isEmpty() -> "Date of Birth cannot be empty."
    value.matches(DOB_REGEX) -> null
    else -> "Invalid date. Apply the format. Example: 24/12/2000"
}

fun validateNric(value: String): String? = when {
    value.isEmpty() -> "NRIC cannot be empty."
    value.matches(NRIC_REGEX) -> null
    else -> "Invalid NRIC. Apply the format. Example: 950321-12-0011"
}

fun validateEmail(value: String): String? = when {
    value.isEmpty() -> "Email cannot be empty."
    value.length > 70 -> "Email cannot be longer than 70 characters."
    Patterns.EMAIL_ADDRESS.matcher(value).matches() -> null
    else -> "Invalid Email."
}

fun validatePhoneNo(value: String): String? = when {
    value.isEmpty() -> "Phone number cannot be empty."
    value.matches(PHONE_REGEX) -> null
    else -> "Invalid phone number."
}

/** Regex rule (digit + explicit special character, min 8) with per-rule messages. */
fun validatePassword(value: String): String? = when {
    value.isBlank() -> "Password must not be empty."
    value.length < 8 -> "Password must be at least 8 characters."
    value.length > 50 -> "Password must not exceed 50 characters."
    !value.any { it.isDigit() } -> "Password must contain a number."
    !PASSWORD_REGEX.matches(value) -> "Password must contain a special character."
    else -> null
}

fun validateConfirmPassword(password: String, confirmPassword: String): String? =
    if (password == confirmPassword) null else "Passwords do not match."

fun validateSpecialization(value: String): String? =
    if (value.isEmpty()) "Specify specialization." else null

fun validateGender(@Suppress("UNUSED_PARAMETER") genderIndex: Int): String? = null

fun validateAllergies(value: String): String? =
    if (value.length > 50) "Cannot be longer than 50 characters." else null

fun validateMedicalNotes(value: String): String? =
    if (value.length > 50) "Cannot be longer than 50 characters." else null
