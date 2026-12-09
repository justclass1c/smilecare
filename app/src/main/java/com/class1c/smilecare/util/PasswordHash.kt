package com.class1c.smilecare.util

import java.security.MessageDigest

/** Shared password hashing: UTF-8 bytes → SHA-256 → lowercase hex. */
fun String.sha256(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it) }
