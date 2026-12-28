package com.projectzero.companion

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.time.Instant
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypt event bodies; age, role, timestamps and IDs remain local cleartext metadata. */
private object Vault {
    private const val alias = "project-zero-event-key-v1"
    @Synchronized private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build()) }.generateKey()
    }
    fun seal(text: String, aad: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(c.iv + c.doFinal(text.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }
    fun open(data: String, aad: String): String {
        val b = Base64.decode(data, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b.copyOfRange(0,12)))
        c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return String(c.doFinal(b.copyOfRange(12,b.size)), Charsets.UTF_8)
    }
}

class Archive(context: Context) : SQLiteOpenHelper(context.applicationContext, "zero.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE events(id TEXT PRIMARY KEY, age INTEGER NOT NULL, role TEXT NOT NULL, kind TEXT NOT NULL, body TEXT NOT NULL, ts INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX event_time ON events(ts)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Migration required; never delete the archive.")
    }
    private fun eventKey(e: Event) = "${e.id}|${e.age}|${e.role}|${e.kind}|${e.timestamp}"
    private fun append(db: SQLiteDatabase, e: Event) {
        val exists = db.rawQuery("SELECT 1 FROM events WHERE id=? LIMIT 1", arrayOf(e.id)).use { it.moveToFirst() }
        if (exists) return
        db.insertWithOnConflict("events", null, ContentValues().apply {
            put("id",e.id); put("age",e.age); put("role",e.role.name); put("kind",e.kind.name)
            put("body",Vault.seal(e.text,eventKey(e))); put("ts",e.timestamp)
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }
    /** Idempotent archives, even after delayed jobs or process restart. */
    fun reconcile(now: Instant = Instant.now()): Int {
        val age = Development.ageAt(now)
        val db = writableDatabase
        db.beginTransaction()
        try {
            append(db, Event("origin-000",-1,Role.GOD,Kind.ORIGIN,
                "ஆரம்பப் பதிவு: Homo sapiens, ஆண் வளர்ச்சி மாதிரி; பொதுவான மரபியல் அமைப்பு; உண்மையான genome இல்லை.",
                Development.plannedBirth.minusSeconds(86400).toEpochMilli()))
            for (a in 0..age) {
                val scheduled = Development.plannedBirth.plusSeconds(a * 86400L).toEpochMilli()
                append(db,Event("growth-$a",a,Role.GOD,Kind.GROWTH,
                    Development.milestone(a),scheduled))
                append(db,Event("dream-$a",a,Role.GOD,Kind.DREAM,
                    Development.dream(a),scheduled))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return maxOf(age, lastGrowthAge())
    }
    private fun lastGrowthAge(): Int = readableDatabase.rawQuery(
        "SELECT COALESCE(MAX(age),-1) FROM events WHERE kind='GROWTH'",null
    ).use { it.moveToFirst(); it.getInt(0) }
    fun talk(age: Int, message: String, engine: ReplyEngine): String {
        val clean = message.trim().take(4000)
        require(clean.isNotBlank())
        val answer = engine.reply(Turn(age,clean,recent(24)))
        val db = writableDatabase
        db.beginTransaction()
        try {
            append(db,Event(UUID.randomUUID().toString(),age,Role.VOICE,Kind.MESSAGE,clean))
            append(db,Event(UUID.randomUUID().toString(),age,Role.ZERO,Kind.RESPONSE,
                "[${engine.label}; உருவகப் பதில்] $answer"))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return answer
    }
    /** Export full event history (bounded); missing/decryption failure never erases existing data. */
    fun exportAll(): List<Event> =
        readableDatabase.query("events",null,null,null,null,null,"ts ASC, rowid ASC",
            (MemoryTransfer.MAX_EVENTS+1).toString()).use { c ->
            buildList {
                while(c.moveToNext()) {
                    val e=Event(c.getString(0),c.getInt(1),Role.valueOf(c.getString(2)),
                        Kind.valueOf(c.getString(3)),"",c.getLong(5))
                    add(e.copy(text=Vault.open(c.getString(4),eventKey(e))))
                    require(size<=MemoryTransfer.MAX_EVENTS) {"Archive too large for one backup"}
                }
            }
        }
    /** Merge atomically. Idempotent repeats are skipped; collisions are rejected without overwriting. */
    fun merge(batch:MemoryBatch): Pair<Int,Int> {
        val db=writableDatabase
        val allowedAge=maxOf(Development.ageAt(Instant.now()),lastGrowthAge())
        var added=0;var duplicates=0
        db.beginTransaction()
        try {
            for(e in batch.events) {
                // A patch may not modify the local simulation clock or add future-age events.
                if(batch.patch) require(e.age<=allowedAge) {"Patch contains future-age data"}
                val existing=db.query("events",null,"id=?",arrayOf(e.id),null,null,null,"1").use {c ->
                    if(!c.moveToFirst())null else {
                        val row=Event(c.getString(0),c.getInt(1),Role.valueOf(c.getString(2)),Kind.valueOf(c.getString(3)),"",c.getLong(5))
                        row.copy(text=Vault.open(c.getString(4),eventKey(row)))
                    }
                }
                if(existing!=null) {
                    require(existing==e) {"Conflicting event ID: no records changed"}
                    duplicates++
                } else {append(db,e);added++}
            }
            db.setTransactionSuccessful()
        } finally {db.endTransaction()}
        return added to duplicates
    }
    fun recent(limit: Int = 100, kind: Kind? = null): List<Event> {
        val selection = if (kind == null) "kind!='PORTRAIT'" else "kind=?"
        val args = kind?.let { arrayOf(it.name) }
        return readableDatabase.query("events",null,selection,args,null,null,
            "ts DESC, rowid DESC",limit.coerceIn(1,1000).toString()).use { c ->
            buildList {
                while(c.moveToNext()){
                    val e = Event(c.getString(0),c.getInt(1),Role.valueOf(c.getString(2)),
                        Kind.valueOf(c.getString(3)),"",c.getLong(5))
                    add(e.copy(text=Vault.open(c.getString(4),eventKey(e))))
                }
            }.reversed()
        }
    }
}
