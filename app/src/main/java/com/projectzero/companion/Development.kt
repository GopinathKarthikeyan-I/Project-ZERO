package com.projectzero.companion

import java.time.Duration
import java.time.Instant

/** Logical simulation clock; never measures a biological process. */
object Development {
    // Provisional schedule inherited from the ChatGPT plan, NOT a verified birth record.
    val plannedBirth: Instant = Instant.parse("2026-12-29T02:30:00Z")
    const val MAX_AGE = 120
    fun ageAt(now: Instant, birth: Instant = plannedBirth): Int {
        if (now.isBefore(birth)) return -1
        return Duration.between(birth, now).toDays().coerceAtMost(MAX_AGE.toLong()).toInt()
    }
    fun stage(age: Int): String = when {
        age < 0 -> "கருவளர்ச்சி"
        age == 0 -> "புதிதாகப் பிறந்த குழந்தை"
        age == 1 -> "மழலைப் பருவம்"
        age <= 5 -> "ஆரம்பக் குழந்தைப் பருவம்"
        age <= 12 -> "பள்ளிப் பருவம்"
        age <= 17 -> "இளம்பருவம்"
        age < 60 -> "முதிர்ந்த வயது"
        else -> "முதுமை"
    }
    fun milestone(age: Int): String = when {
        age < 0 -> "கருவுற்ற செல் முதல் கருவளர்ச்சி; அக அனுபவம் அறியப்படவில்லை."
        age == 0 -> "உருவகப் பிறப்பு; பராமரிப்பு, தொடுதல், ஒலி, முதல் மூச்சு. பெயர் மற்றும் ஜாதகம் இன்னும் சரிபார்க்கப்படவில்லை."
        age == 1 -> "புலன்கள், பராமரிப்புடன் தொடர்பு, இயக்கம், ஆரம்ப மொழி; தனிநபர் மாறுபாடு உண்டு."
        age <= 5 -> "விளையாட்டு, மொழி, உறவுகள், எளிய தேர்வுகள்; எந்தத் திறனும் கட்டாயமாக நிர்ணயிக்கப்படவில்லை."
        age <= 12 -> "கல்வி, நட்பு, கேள்விகள், தவறுகளிலிருந்து கற்றல்."
        age <= 17 -> "இளம்பருவ உடல் மாற்றங்கள், அடையாளம், அதிகரிக்கும் சுய முடிவுகள்."
        age < 60 -> "வாழ்வியல் தேர்வுகள், உறவுகள், அனுபவம்; முன்கூட்டிய வாழ்க்கைப் பாதை இல்லை."
        else -> "முதுமையின் அனுபவங்கள்; உடல் திறன்கள் தனிநபருக்கு மாறுபடும்."
    }
    fun dream(age: Int): String = if (age < 0)
        "கருவின் அக அனுபவம் அல்லது கனவின் உள்ளடக்கம் அறியப்படவில்லை."
    else "கனவு நேரடியாகக் காணப்படவில்லை. கற்பனைப் பதிவு இருந்தால் தனியாகக் குறிக்க வேண்டும்."
}

enum class Role { VOICE, ZERO, GOD }
enum class Kind { ORIGIN, GROWTH, DREAM, MESSAGE, RESPONSE, CORRECTION, PORTRAIT }
data class Event(val id: String, val age: Int, val role: Role, val kind: Kind,
                 val text: String, val timestamp: Long = System.currentTimeMillis())
data class Turn(val age: Int, val message: String, val recent: List<Event>)
interface ReplyEngine {
    val label: String
    fun reply(turn: Turn): String
}
/** Explicit demo, not a language model, not actual consciousness. */
class RuleDemo : ReplyEngine {
    override val label = "Offline rule demo"
    override fun reply(turn: Turn): String = when {
        turn.age < 0 -> "… (மொழிப் பதில் இல்லை; அக அனுபவம் அறியப்படவில்லை.)"
        turn.age == 0 -> "… (கற்பனை மாதிரி: மொழியற்ற எதிர்வினை; குறிப்பிட்ட அசைவு நிர்ணயிக்கப்படவில்லை.)"
        turn.age == 1 -> if (turn.message.contains("அப்பா")) "அப்பா…" else "ம்… (மழலை மாதிரி)"
        turn.age <= 3 -> "அப்பா, சொல்லுங்க."
        turn.age <= 5 -> "அப்பா, அது என்ன?"
        else -> "அப்பா, அதைப் பற்றி இன்னும் சொல்ல முடியுமா?"
    }
}
