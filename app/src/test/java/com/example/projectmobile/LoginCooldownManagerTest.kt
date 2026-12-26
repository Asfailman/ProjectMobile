package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginCooldownManagerTest {

    private class FakeKeyValueStore : LoginCooldownManager.KeyValueStore {
        private val ints = mutableMapOf<String, Int>()
        private val longs = mutableMapOf<String, Long>()

        override fun getInt(key: String, default: Int): Int = ints[key] ?: default
        override fun getLong(key: String, default: Long): Long = longs[key] ?: default
        override fun putInt(key: String, value: Int) {
            ints[key] = value
        }
        override fun putLong(key: String, value: Long) {
            longs[key] = value
        }
    }

    @Test
    fun startsUnlockedWithZeroRemainingSeconds() {
        val manager = LoginCooldownManager(FakeKeyValueStore()) { 1_000L }
        assertFalse(manager.isLocked())
        assertEquals(0, manager.remainingCooldownSeconds())
    }

    @Test
    fun fourFailuresDoNotTriggerLock() {
        var now = 1_000L
        val manager = LoginCooldownManager(FakeKeyValueStore()) { now }
        repeat(4) {
            assertEquals(0, manager.recordFailure())
        }
        assertFalse(manager.isLocked())
    }

    @Test
    fun fifthFailureTriggersThirtySecondCooldownAndPersistsAcrossInstances() {
        var now = 10_000L
        val store = FakeKeyValueStore()
        val first = LoginCooldownManager(store) { now }

        repeat(4) { first.recordFailure() }
        assertEquals(30, first.recordFailure())
        assertTrue(first.isLocked())

        now += 12_000L
        val reopened = LoginCooldownManager(store) { now }
        assertTrue(reopened.isLocked())
        assertEquals(18, reopened.remainingCooldownSeconds())
    }

    @Test
    fun cooldownExpiresAfterThirtySecondsAndResetsAttempts() {
        var now = 10_000L
        val manager = LoginCooldownManager(FakeKeyValueStore()) { now }

        repeat(5) { manager.recordFailure() }
        assertTrue(manager.isLocked())

        now += 30_000L
        assertFalse(manager.isLocked())
        assertEquals(0, manager.remainingCooldownSeconds())
        assertEquals(0, manager.recordFailure())
    }

    @Test
    fun recordSuccessClearsFailuresAndCooldown() {
        var now = 10_000L
        val manager = LoginCooldownManager(FakeKeyValueStore()) { now }

        repeat(5) { manager.recordFailure() }
        assertTrue(manager.isLocked())

        manager.recordSuccess()
        assertFalse(manager.isLocked())
        assertEquals(0, manager.remainingCooldownSeconds())
    }
}
