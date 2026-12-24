package com.prasteguh.netssh

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SshHost(
    val id: Long = 0,
    val name: String,
    val address: String,
    val port: Int = 22,
    val username: String,
    val authMethod: String = "Password",
    val legacySshCompatibility: Boolean = false
)

class HostStore(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION), TrustedHostKeyStore {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_HOSTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                address TEXT NOT NULL,
                port INTEGER NOT NULL DEFAULT 22,
                username TEXT NOT NULL,
                auth_method TEXT NOT NULL,
                legacy_ssh_compatibility INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        createTrustedHostKeysTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createTrustedHostKeysTable(db)
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE $TABLE_HOSTS ADD COLUMN legacy_ssh_compatibility INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun createTrustedHostKeysTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TRUSTED_KEYS (
                host_key_address TEXT NOT NULL,
                key_type TEXT NOT NULL,
                public_key_base64 TEXT NOT NULL,
                fingerprint_sha256 TEXT NOT NULL,
                added_at INTEGER NOT NULL,
                PRIMARY KEY (host_key_address, key_type)
            )
            """.trimIndent()
        )
    }

    fun addHost(host: SshHost): SshHost {
        val values = ContentValues().apply {
            put("name", host.name)
            put("address", host.address)
            put("port", host.port)
            put("username", host.username)
            put("auth_method", host.authMethod)
            put("legacy_ssh_compatibility", if (host.legacySshCompatibility) 1 else 0)
        }
        val id = writableDatabase.insertOrThrow(TABLE_HOSTS, null, values)
        return host.copy(id = id)
    }

    fun getHosts(): List<SshHost> {
        val result = mutableListOf<SshHost>()
        readableDatabase.query(
            TABLE_HOSTS,
            arrayOf("id", "name", "address", "port", "username", "auth_method", "legacy_ssh_compatibility"),
            null, null, null, null, "name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += SshHost(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    address = cursor.getString(2),
                    port = cursor.getInt(3),
                    username = cursor.getString(4),
                    authMethod = cursor.getString(5),
                    legacySshCompatibility = cursor.getInt(6) == 1
                )
            }
        }
        return result
    }

    fun deleteHost(id: Long) {
        writableDatabase.delete(TABLE_HOSTS, "id = ?", arrayOf(id.toString()))
    }

    override fun getTrustedHostKeys(hostKeyAddress: String): List<TrustedHostKey> =
        queryTrustedHostKeys("host_key_address = ?", arrayOf(hostKeyAddress))

    override fun getAllTrustedHostKeys(): List<TrustedHostKey> =
        queryTrustedHostKeys(null, null)

    private fun queryTrustedHostKeys(selection: String?, args: Array<String>?): List<TrustedHostKey> {
        val result = mutableListOf<TrustedHostKey>()
        readableDatabase.query(
            TABLE_TRUSTED_KEYS,
            arrayOf("host_key_address", "key_type", "public_key_base64", "fingerprint_sha256", "added_at"),
            selection, args, null, null, "host_key_address ASC, key_type ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += TrustedHostKey(
                    hostKeyAddress = cursor.getString(0),
                    keyType = cursor.getString(1),
                    publicKeyBase64 = cursor.getString(2),
                    fingerprintSha256 = cursor.getString(3),
                    addedAt = cursor.getLong(4)
                )
            }
        }
        return result
    }

    override fun saveTrustedHostKey(key: TrustedHostKey) {
        val values = ContentValues().apply {
            put("host_key_address", key.hostKeyAddress)
            put("key_type", key.keyType)
            put("public_key_base64", key.publicKeyBase64)
            put("fingerprint_sha256", key.fingerprintSha256)
            put("added_at", key.addedAt)
        }
        writableDatabase.insertOrThrow(TABLE_TRUSTED_KEYS, null, values)
    }

    override fun deleteTrustedHostKeys(hostKeyAddress: String) {
        writableDatabase.delete(
            TABLE_TRUSTED_KEYS,
            "host_key_address = ?",
            arrayOf(hostKeyAddress)
        )
    }

    companion object {
        private const val DATABASE_NAME = "netssh.db"
        private const val DATABASE_VERSION = 3
        private const val TABLE_HOSTS = "hosts"
        private const val TABLE_TRUSTED_KEYS = "trusted_host_keys"
    }
}
