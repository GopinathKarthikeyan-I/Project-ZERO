package com.projectzero.companion

/** Explicit provider policy; never retry a failed offline request through a remote service. */
enum class SpeechMode(val language:String,val offline:Boolean,val display:String) {
    OFFLINE_TAMIL("ta-IN",true,"தமிழ் · Offline"),
    SYSTEM_TAMIL("ta-IN",false,"தமிழ் · System"),
    OFFLINE_ENGLISH("en-IN",true,"English · Offline"),
    SYSTEM_ENGLISH("en-IN",false,"English · System");
    val needsConsent:Boolean get()=!offline
}
object SpeechStatus {
    fun error(code:Int,mode:SpeechMode):String=when(code) {
        12,13 -> if(mode.offline) "Offline ${mode.language} கிடைக்கவில்லை ($code). Voice settings → System Tamil (online may be used), or keyboard mic."
            else "System ${mode.language} unavailable ($code). Try keyboard mic or another installed speech service."
        9 -> "Microphone permission denied. Enable permission in Android Settings."
        6,7 -> "No speech recognized. Tap mic and speak again."
        1,2 -> "Speech service network unavailable. Retry or choose offline voice."
        8 -> "Speech service busy. Wait, then retry."
        else -> "Speech recognition error $code. Try again or use keyboard mic."
    }
}
