package com.class1c.smilecare.domain.repository

interface StaffSecurityRepository {
    /** Verifies a nurse's encryption/staff key on the server. */
    suspend fun verifyEncryptionKey(key: String): Boolean
}
