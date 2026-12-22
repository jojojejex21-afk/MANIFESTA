package com.manifesta.app.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalLockStateTest {
    private var now = 1_000L
    private val lock = JournalLockState(graceMillis = 30_000L, clock = { now })

    @Test
    fun startsLocked() {
        assertFalse(lock.unlocked)
    }

    @Test
    fun unlockingOpensAndExplicitLockCloses() {
        lock.onUnlocked()
        assertTrue(lock.unlocked)
        lock.lock()
        assertFalse(lock.unlocked)
    }

    @Test
    fun shortTripToTheBackgroundKeepsItUnlocked() {
        lock.onUnlocked()
        lock.onBackgrounded()
        now += 10_000
        lock.onForegrounded()
        assertTrue(lock.unlocked)
    }

    @Test
    fun longTimeInTheBackgroundLocksAgain() {
        lock.onUnlocked()
        lock.onBackgrounded()
        now += 31_000
        lock.onForegrounded()
        assertFalse(lock.unlocked)
    }

    @Test
    fun exactlyAtTheGraceLimitStillStaysUnlocked() {
        lock.onUnlocked()
        lock.onBackgrounded()
        now += 30_000
        lock.onForegrounded()
        assertTrue(lock.unlocked)
    }

    @Test
    fun backgroundingWhileLockedDoesNothing() {
        lock.onBackgrounded()
        now += 100_000
        lock.onForegrounded()
        assertFalse(lock.unlocked)
        lock.onUnlocked()
        assertTrue(lock.unlocked)
    }

    @Test
    fun eachBackgroundTripIsMeasuredSeparately() {
        lock.onUnlocked()
        lock.onBackgrounded()
        now += 20_000
        lock.onForegrounded()
        now += 60_000 // lama di depan, tidak dihitung
        lock.onBackgrounded()
        now += 20_000
        lock.onForegrounded()
        assertTrue(lock.unlocked)
    }
}

class JournalLockPolicyTest {
    @Test
    fun lockedOnlyWhenEnabledAvailableAndNotYetUnlocked() {
        assertTrue(JournalLockPolicy.isLocked(enabled = true, deviceCanAuthenticate = true, unlocked = false))
        assertFalse(JournalLockPolicy.isLocked(enabled = false, deviceCanAuthenticate = true, unlocked = false))
        assertFalse(JournalLockPolicy.isLocked(enabled = true, deviceCanAuthenticate = true, unlocked = true))
    }

    @Test
    fun neverLocksOutUsersWhoRemovedTheirScreenLock() {
        assertFalse(JournalLockPolicy.isLocked(enabled = true, deviceCanAuthenticate = false, unlocked = false))
    }
}
