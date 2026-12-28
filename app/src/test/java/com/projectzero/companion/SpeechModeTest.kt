package com.projectzero.companion
import org.junit.Assert.*
import org.junit.Test
class SpeechModeTest {
    @Test fun offlineModesNeedNoRemoteConsent(){
        assertTrue(SpeechMode.OFFLINE_TAMIL.offline)
        assertFalse(SpeechMode.OFFLINE_TAMIL.needsConsent)
        assertFalse(SpeechMode.OFFLINE_ENGLISH.needsConsent)
    }
    @Test fun systemModesRequireConsent(){
        assertTrue(SpeechMode.SYSTEM_TAMIL.needsConsent)
        assertTrue(SpeechMode.SYSTEM_ENGLISH.needsConsent)
        assertFalse(SpeechMode.SYSTEM_TAMIL.offline)
    }
    @Test fun error12HasActionableTamilFallback(){
        assertTrue(SpeechStatus.error(12,SpeechMode.OFFLINE_TAMIL).contains("System Tamil"))
        assertTrue(SpeechStatus.error(12,SpeechMode.SYSTEM_TAMIL).contains("keyboard mic"))
    }
}
