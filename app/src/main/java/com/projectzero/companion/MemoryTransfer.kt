package com.projectzero.companion

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable encrypted backup. The password never leaves the user's device. */
object PortableVault {
    private val magic = "ZERO-ENC-1".toByteArray(Charsets.US_ASCII)
    private const val iterations = 210_000
    private fun cipher(mode: Int, pass: CharArray, salt: ByteArray, iv: ByteArray): Cipher {
        require(pass.size >= 8) { "Password must contain at least 8 characters." }
        val spec = PBEKeySpec(pass,salt,iterations,256)
        val raw = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally {spec.clearPassword()}
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode,SecretKeySpec(raw,"AES"),GCMParameterSpec(128,iv));updateAAD(magic)
            }
        } finally {raw.fill(0)}
    }
    fun encrypted(data: ByteArray): Boolean =
        data.size >= magic.size && data.copyOfRange(0,magic.size).contentEquals(magic)
    fun seal(data: ByteArray, pass: CharArray): ByteArray {
        val random=SecureRandom()
        val salt=ByteArray(16).also(random::nextBytes)
        val iv=ByteArray(12).also(random::nextBytes)
        return magic+salt+iv+cipher(Cipher.ENCRYPT_MODE,pass,salt,iv).doFinal(data)
    }
    fun open(data: ByteArray, pass: CharArray): ByteArray {
        require(encrypted(data) && data.size >= magic.size+16+12+16) { "Invalid backup format" }
        val n=magic.size
        return cipher(Cipher.DECRYPT_MODE,pass,data.copyOfRange(n,n+16),data.copyOfRange(n+16,n+28))
            .doFinal(data.copyOfRange(n+28,data.size))
    }
}

data class MemoryBatch(val events: List<Event>, val patch: Boolean)
object MemoryTransfer {
    const val MAX_BYTES=10*1024*1024
    const val MAX_EVENTS=20_000
    fun readLimited(input: InputStream): ByteArray {
        val out=java.io.ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=input.read(buffer)
            if(n<0)break
            require(out.size()+n<=MAX_BYTES) {"File is larger than 10 MB"}
            out.write(buffer,0,n)
        }
        return out.toByteArray()
    }
    fun backup(events:List<Event>): ByteArray {
        require(events.size<=MAX_EVENTS)
        val arr=JSONArray()
        events.forEach {e -> arr.put(JSONObject().put("id",e.id).put("age",e.age)
            .put("role",e.role.name).put("kind",e.kind.name).put("text",e.text).put("timestamp",e.timestamp))}
        return JSONObject().put("schema",1).put("fictional",true).put("mode","backup")
            .put("events",arr).toString().toByteArray(Charsets.UTF_8).also{require(it.size<=MAX_BYTES-64)}
    }
    /** Patches are untrusted data, never executable instructions. */
    fun parse(data: ByteArray, wasEncrypted: Boolean): MemoryBatch {
        require(data.size<=MAX_BYTES)
        val root=JSONObject(String(data,Charsets.UTF_8))
        require(root.getInt("schema")==1 && root.getBoolean("fictional")) { "Invalid fictional snapshot schema" }
        val mode=root.getString("mode")
        require(mode=="patch" || (mode=="backup" && wasEncrypted)) {"Use a patch or password-encrypted backup"}
        val patch=mode=="patch"
        val arr=root.getJSONArray("events")
        require(arr.length()<=MAX_EVENTS)
        val ids=HashSet<String>()
        val events=(0 until arr.length()).map {i ->
            val e=arr.getJSONObject(i)
            val id=e.getString("id")
            require(id.matches(Regex("[A-Za-z0-9._:-]{1,120}")) && ids.add(id)) {"Invalid or duplicate event ID"}
            if(patch)require(id.startsWith("remote-")) {"Patch IDs must begin remote-"}
            val age=e.getInt("age");require(age in -1..Development.MAX_AGE)
            val role=Role.valueOf(e.getString("role"))
            val kind=Kind.valueOf(e.getString("kind"))
            require(when(kind){Kind.MESSAGE->role==Role.VOICE;Kind.RESPONSE->role==Role.ZERO;else->role==Role.GOD}) {"Invalid event role"}
            val t=e.getLong("timestamp");require(t in 0L..4102444800000L) {"Invalid timestamp"}
            val text=e.getString("text")
            require(text.isNotBlank() && text.length<= (if(kind==Kind.PORTRAIT)Portrait.MAX_TEXT+300 else if(patch)19_000 else 20_000))
            if(kind==Kind.PORTRAIT){if(patch)require(!text.contains('\n'));Portrait.bytes(text)}
            val body=if(patch) {
                val source=e.getString("source");require(source.isNotBlank() && source.length<=200 && !source.contains('\n'))
                "[உருவகப் பதிவு · $source]\n$text"
            } else text
            Event(id,age,role,kind,body,t)
        }
        return MemoryBatch(events,patch)
    }
}
