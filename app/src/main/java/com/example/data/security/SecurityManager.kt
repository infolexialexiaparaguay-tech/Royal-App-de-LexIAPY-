package com.example.data.security

import java.security.MessageDigest

object SecurityManager {

    var isMfaEnabled: Boolean = true
    var isBiometricPinActive: Boolean = false
    var userPinCode: String = "1234"
    var currentTotpSecret: String = "RPT-7842-PY-SEC"

    fun generateSha256Checksum(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(content.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun generateMfaCode(): String {
        val randomNum = 100000 + (System.currentTimeMillis() % 900000).toInt()
        return randomNum.toString()
    }

    fun verifyMfaCode(inputCode: String, expectedCode: String): Boolean {
        val cleanInput = inputCode.trim()
        val cleanExpected = expectedCode.trim()
        return cleanInput.length == 6 && cleanInput == cleanExpected
    }

    fun verifyPin(inputPin: String): Boolean {
        return inputPin.trim() == userPinCode
    }

    fun verifySha256Integrity(content: String, expectedSha256: String): Boolean {
        if (expectedSha256.isBlank()) return false
        return generateSha256Checksum(content).equals(expectedSha256.trim(), ignoreCase = true)
    }
}

