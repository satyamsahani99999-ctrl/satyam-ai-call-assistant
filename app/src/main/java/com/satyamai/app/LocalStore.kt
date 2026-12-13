package com.satyamai.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import java.util.UUID

data class CallSummary(
    val id: String,
    val title: String,
    val contact: String,
    val occurredAt: Long,
    val durationSeconds: Int,
    val summary: String,
    val transcript: String,
    val actions: List<String>,
    val isSaved: Boolean,
    val isIncoming: Boolean
)

data class VoiceSettings(
    val language: String,
    val voice: String,
    val assistantInstructions: String
)

data class UserSession(
    val id: String,
    val ownerId: String?,
    val createdAt: Long,
    val updatedAt: Long
)

class LocalStore(context: Context) : SQLiteOpenHelper(context, "satyamai.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE user_session (
                id TEXT PRIMARY KEY NOT NULL,
                owner_id TEXT,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE voice_settings (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                language TEXT NOT NULL,
                voice TEXT NOT NULL,
                assistant_instructions TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE call_summaries (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                contact TEXT NOT NULL,
                occurred_at INTEGER NOT NULL,
                duration_seconds INTEGER NOT NULL DEFAULT 0,
                summary TEXT NOT NULL DEFAULT '',
                transcript TEXT NOT NULL DEFAULT '',
                actions TEXT NOT NULL DEFAULT '[]',
                is_saved INTEGER NOT NULL DEFAULT 0,
                is_incoming INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.insertOrThrow(
            "voice_settings",
            null,
            ContentValues().apply {
                put("id", 1)
                put("language", "Hindi")
                put("voice", "Soft & caring")
                put("assistant_instructions", "")
                put("updated_at", System.currentTimeMillis())
            }
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun ensureSession(): UserSession {
        readableDatabase.rawQuery(
            "SELECT id, owner_id, created_at, updated_at FROM user_session LIMIT 1",
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return UserSession(
                    id = cursor.getString(0),
                    ownerId = cursor.getString(1),
                    createdAt = cursor.getLong(2),
                    updatedAt = cursor.getLong(3)
                )
            }
        }
        val now = System.currentTimeMillis()
        val session = UserSession(UUID.randomUUID().toString(), null, now, now)
        writableDatabase.insertOrThrow(
            "user_session",
            null,
            ContentValues().apply {
                put("id", session.id)
                put("created_at", now)
                put("updated_at", now)
            }
        )
        return session
    }

    fun updateSessionOwner(ownerId: String) {
        val session = ensureSession()
        writableDatabase.update(
            "user_session",
            ContentValues().apply {
                put("owner_id", ownerId)
                put("updated_at", System.currentTimeMillis())
            },
            "id = ?",
            arrayOf(session.id)
        )
    }

    fun getVoiceSettings(): VoiceSettings {
        readableDatabase.rawQuery(
            "SELECT language, voice, assistant_instructions FROM voice_settings WHERE id = 1",
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return VoiceSettings(cursor.getString(0), cursor.getString(1), cursor.getString(2))
            }
        }
        return VoiceSettings("Hindi", "Soft & caring", "")
    }

    fun saveVoiceSettings(settings: VoiceSettings) {
        writableDatabase.update(
            "voice_settings",
            ContentValues().apply {
                put("language", settings.language)
                put("voice", settings.voice)
                put("assistant_instructions", settings.assistantInstructions)
                put("updated_at", System.currentTimeMillis())
            },
            "id = 1",
            null
        )
    }

    fun listSummaries(): List<CallSummary> {
        val summaries = mutableListOf<CallSummary>()
        readableDatabase.rawQuery(
            """SELECT id, title, contact, occurred_at, duration_seconds, summary,
                transcript, actions, is_saved, is_incoming
                FROM call_summaries ORDER BY occurred_at DESC""",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val actionJson = JSONArray(cursor.getString(7))
                val actions = List(actionJson.length()) { index -> actionJson.getString(index) }
                summaries += CallSummary(
                    id = cursor.getString(0),
                    title = cursor.getString(1),
                    contact = cursor.getString(2),
                    occurredAt = cursor.getLong(3),
                    durationSeconds = cursor.getInt(4),
                    summary = cursor.getString(5),
                    transcript = cursor.getString(6),
                    actions = actions,
                    isSaved = cursor.getInt(8) != 0,
                    isIncoming = cursor.getInt(9) != 0
                )
            }
        }
        return summaries
    }

    fun createSummary(contact: String, summary: String, isIncoming: Boolean): CallSummary {
        val now = System.currentTimeMillis()
        val normalizedContact = contact.trim()
        val item = CallSummary(
            id = UUID.randomUUID().toString(),
            title = "Call with $normalizedContact",
            contact = normalizedContact,
            occurredAt = now,
            durationSeconds = 0,
            summary = summary.trim(),
            transcript = "",
            actions = emptyList(),
            isSaved = false,
            isIncoming = isIncoming
        )
        writableDatabase.insertOrThrow(
            "call_summaries",
            null,
            ContentValues().apply {
                put("id", item.id)
                put("title", item.title)
                put("contact", item.contact)
                put("occurred_at", item.occurredAt)
                put("duration_seconds", item.durationSeconds)
                put("summary", item.summary)
                put("transcript", item.transcript)
                put("actions", JSONArray(item.actions).toString())
                put("is_saved", 0)
                put("is_incoming", if (isIncoming) 1 else 0)
            }
        )
        return item
    }

    fun insertSummaryIfAbsent(item: CallSummary) {
        writableDatabase.insertWithOnConflict(
            "call_summaries",
            null,
            ContentValues().apply {
                put("id", item.id)
                put("title", item.title)
                put("contact", item.contact)
                put("occurred_at", item.occurredAt)
                put("duration_seconds", item.durationSeconds)
                put("summary", item.summary)
                put("transcript", item.transcript)
                put("actions", JSONArray(item.actions).toString())
                put("is_saved", if (item.isSaved) 1 else 0)
                put("is_incoming", if (item.isIncoming) 1 else 0)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    fun updateSummary(item: CallSummary) {
        writableDatabase.update(
            "call_summaries",
            ContentValues().apply {
                put("title", item.title)
                put("contact", item.contact)
                put("occurred_at", item.occurredAt)
                put("duration_seconds", item.durationSeconds)
                put("summary", item.summary)
                put("transcript", item.transcript)
                put("actions", JSONArray(item.actions).toString())
                put("is_saved", if (item.isSaved) 1 else 0)
                put("is_incoming", if (item.isIncoming) 1 else 0)
            },
            "id = ?",
            arrayOf(item.id)
        )
    }

    fun deleteSummary(id: String) {
        writableDatabase.delete("call_summaries", "id = ?", arrayOf(id))
    }
}
