package com.example.habittracker.data

import kotlinx.serialization.json.Json
import java.io.File

/**
 * Persists the whole habit store as one JSON document in app-private storage,
 * encrypted at rest with an Android Keystore AES/GCM key ([KeystoreCrypto]).
 * Because the manifest sets allowBackup=true, this encrypted file is what
 * Android Auto Backup carries to the user's Google account.
 *
 * Load migrates legacy plaintext files (pre-encryption versions) by parsing
 * them as plain JSON and re-saving encrypted.
 */
class HabitRepository(private val file: File) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Synchronized
    fun load(): HabitStore {
        if (!file.exists()) return HabitStore()
        val bytes = file.readBytes()
        // Current format: Keystore-encrypted.
        try {
            return json.decodeFromString<HabitStore>(String(KeystoreCrypto.decrypt(bytes)))
        } catch (_: Exception) {
            // Legacy format: plaintext JSON from before encryption was introduced.
        }
        return try {
            json.decodeFromString<HabitStore>(String(bytes)).also { save(it) }
        } catch (e: Exception) {
            // Corrupt file: back it up and start fresh rather than crashing.
            file.renameTo(File(file.parentFile, file.name + ".bak"))
            HabitStore()
        }
    }

    @Synchronized
    fun save(store: HabitStore) {
        file.writeBytes(KeystoreCrypto.encrypt(json.encodeToString(store).toByteArray(Charsets.UTF_8)))
    }

    /** Plain JSON of the current store, for password-encrypted backup export. */
    fun exportJson(store: HabitStore): String = json.encodeToString(store)

    /** Validate and persist imported JSON (saved encrypted at rest). @return false if it doesn't parse. */
    @Synchronized
    fun importJson(text: String): Boolean {
        val store = try {
            json.decodeFromString<HabitStore>(text)
        } catch (_: Exception) {
            return false
        }
        save(store)
        return true
    }
}
