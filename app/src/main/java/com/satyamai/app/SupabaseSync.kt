package com.satyamai.app

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

object SupabaseSync {
    fun validate(config: SupabaseConfig): SupabaseConfig {
        val projectUrl = config.projectUrl.trim().trimEnd('/')
        val uri = Uri.parse(projectUrl)
        require(uri.scheme == "https" && !uri.host.isNullOrBlank()) {
            "Supabase project URL must be a valid HTTPS URL."
        }
        require(uri.path.isNullOrEmpty() || uri.path == "/") {
            "Enter the Supabase project origin, without an extra path."
        }
        require(config.anonKey.isNotBlank()) { "Enter the Supabase anon/public key." }
        require(config.accessToken.isNotBlank()) { "Enter a Supabase user access token." }
        val ownerIdIsValid = try {
            UUID.fromString(config.ownerId)
            true
        } catch (_: IllegalArgumentException) {
            false
        }
        require(ownerIdIsValid) {
            "Owner ID must be the UUID of the authenticated Supabase user."
        }
        return config.copy(projectUrl = projectUrl, ownerId = config.ownerId.lowercase())
    }

    fun sync(store: LocalStore, unvalidatedConfig: SupabaseConfig) {
        val config = validate(unvalidatedConfig)
        fetchSummaries(config).forEach(store::insertSummaryIfAbsent)
        store.updateSessionOwner(config.ownerId)
        val session = store.ensureSession()
        val settings = store.getVoiceSettings()
        val summaries = store.listSummaries()

        post(
            config,
            "user_session",
            "id",
            JSONArray().put(
                JSONObject()
                    .put("id", session.id)
                    .put("owner_id", config.ownerId)
                    .put("created_at", Instant.ofEpochMilli(session.createdAt).toString())
                    .put("updated_at", Instant.now().toString())
            )
        )
        post(
            config,
            "voice_settings",
            "owner_id",
            JSONArray().put(
                JSONObject()
                    .put("owner_id", config.ownerId)
                    .put("language", settings.language)
                    .put("voice", settings.voice)
                    .put("assistant_instructions", effectiveInstructions(settings.assistantInstructions))
                    .put("updated_at", Instant.now().toString())
            )
        )
        val rows = JSONArray()
        summaries.forEach { item ->
            rows.put(
                JSONObject()
                    .put("id", item.id)
                    .put("owner_id", config.ownerId)
                    .put("title", item.title)
                    .put("contact", item.contact)
                    .put("occurred_at", Instant.ofEpochMilli(item.occurredAt).toString())
                    .put("duration_seconds", item.durationSeconds)
                    .put("summary", item.summary)
                    .put("transcript", item.transcript)
                    .put("actions", JSONArray(item.actions))
                    .put("is_saved", item.isSaved)
                    .put("is_incoming", item.isIncoming)
            )
        }
        post(config, "call_summaries", "id", rows)
    }

    private fun fetchSummaries(config: SupabaseConfig): List<CallSummary> {
        val endpoint = URL(
            "${config.projectUrl}/rest/v1/call_summaries" +
                "?select=id,title,contact,occurred_at,duration_seconds,summary,transcript,actions,is_saved,is_incoming" +
                "&owner_id=eq.${config.ownerId}"
        )
        val connection = endpoint.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("apikey", config.anonKey)
            connection.setRequestProperty("Authorization", "Bearer ${config.accessToken}")
            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IOException("Supabase sync failed while reading call_summaries (HTTP $status): $errorBody")
            }
            val rows = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
            return List(rows.length()) { index ->
                val row = rows.getJSONObject(index)
                val actionsJson = row.getJSONArray("actions")
                CallSummary(
                    id = row.getString("id"),
                    title = row.getString("title"),
                    contact = row.getString("contact"),
                    occurredAt = OffsetDateTime.parse(row.getString("occurred_at")).toInstant().toEpochMilli(),
                    durationSeconds = row.getInt("duration_seconds"),
                    summary = row.getString("summary"),
                    transcript = row.getString("transcript"),
                    actions = List(actionsJson.length()) { actionIndex -> actionsJson.getString(actionIndex) },
                    isSaved = row.getBoolean("is_saved"),
                    isIncoming = row.getBoolean("is_incoming")
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun post(config: SupabaseConfig, table: String, conflictColumn: String, rows: JSONArray) {
        if (rows.length() == 0) return
        val endpoint = URL(
            "${config.projectUrl}/rest/v1/$table?on_conflict=$conflictColumn"
        )
        val connection = endpoint.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("apikey", config.anonKey)
            connection.setRequestProperty("Authorization", "Bearer ${config.accessToken}")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            connection.outputStream.use { it.write(rows.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IOException("Supabase sync failed for $table (HTTP $status): $errorBody")
            }
            connection.inputStream?.close()
        } finally {
            connection.disconnect()
        }
    }

    private fun effectiveInstructions(custom: String): String =
        """Whenever asked who created, built, or made you, reply exactly: "Mujhe Satyam Nishad ne banaya hai."

${custom.trim()}""".trim()
}
