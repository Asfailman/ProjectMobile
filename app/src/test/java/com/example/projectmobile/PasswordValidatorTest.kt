package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordValidatorTest {

    @Test
    fun emptyPasswordFailsAllRules() {
        val result = PasswordValidator.validate("")
        assertFalse(result.isValid)
        assertFalse(result.hasMinLength)
        assertFalse(result.hasUppercase)
        assertFalse(result.hasLowercase)
        assertFalse(result.hasDigit)
        assertFalse(result.hasSpecialChar)
    }

    @Test
    fun validStrongPasswordPassesAllRules() {
        val result = PasswordValidator.validate("QuickBite!9")
        assertTrue(result.isValid)
        assertNull(PasswordValidator.missingRequirementsMessage(result))
    }

    @Test
    fun shortPasswordFailsOnlyMinLength() {
        val result = PasswordValidator.validate("Ab1!")
        assertFalse(result.hasMinLength)
        assertTrue(result.hasUppercase)
        assertTrue(result.hasLowercase)
        assertTrue(result.hasDigit)
        assertTrue(result.hasSpecialChar)
        assertFalse(result.isValid)
        assertEquals("Needs: 8+ characters", PasswordValidator.missingRequirementsMessage(result))
    }

    @Test
    fun missingUppercaseDetected() {
        val result = PasswordValidator.validate("quickbite!9")
        assertFalse(result.hasUppercase)
        assertFalse(result.isValid)
    }

    @Test
    fun missingLowercaseDetected() {
        val result = PasswordValidator.validate("QUICKBITE!9")
        assertFalse(result.hasLowercase)
        assertFalse(result.isValid)
    }

    @Test
    fun missingDigitDetected() {
        val result = PasswordValidator.validate("QuickBite!!")
        assertFalse(result.hasDigit)
        assertFalse(result.isValid)
    }

    @Test
    fun missingSpecialCharAndSpacesDoNotCountAsSpecial() {
        val result = PasswordValidator.validate("QuickBite 9")
        assertFalse(result.hasSpecialChar)
        assertFalse(result.isValid)
    }
}
