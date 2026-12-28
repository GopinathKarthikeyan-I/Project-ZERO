package com.projectzero.companion

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class DevelopmentTest {
    private val birth=Development.plannedBirth
    @Test fun beforeBirth() { assertEquals(-1,Development.ageAt(birth.minusSeconds(1))) }
    @Test fun exactBirth() { assertEquals(0,Development.ageAt(birth)) }
    @Test fun nearBirthday() { assertEquals(0,Development.ageAt(birth.plusSeconds(86399))) }
    @Test fun dayIsYear() { assertEquals(1,Development.ageAt(birth.plusSeconds(86400))) }
    @Test fun threeYears() { assertEquals(3,Development.ageAt(birth.plusSeconds(259200))) }
    @Test fun ageMaximum() { assertEquals(120,Development.ageAt(birth.plusSeconds(1000L*86400))) }
    @Test fun newbornNoLanguage() {
        assertTrue(RuleDemo().reply(Turn(0,"Hello",emptyList())).contains("மொழியற்ற"))
    }
    @Test fun prenatalDreamUnknown() { assertTrue(Development.dream(-1).contains("அறியப்படவில்லை")) }
}
