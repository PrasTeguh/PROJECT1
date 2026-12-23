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
    val authMethod: String = "Password"
)

class HostStore(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_HOSTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                address TEXT NOT NULL,
                port INTEGER NOT NULL DEFAULT 22,
                username TEXT NOT NULL,
                auth_method TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Add explicit migrations here when the schema changes.
    }

    fun addHost(host: SshHost): SshHost {
        val values = ContentValues().apply {
            put("name", host.name)
            put("address", host.address)
            put("port", host.port)
            put("username", host.username)
            put("auth_method", host.authMethod)
        }
        val id = writableDatabase.insertOrThrow(TABLE_HOSTS, null, values)
        return host.copy(id = id)
    }

    fun getHosts(): List<SshHost> {
        val result = mutableListOf<SshHost>()
        readableDatabase.query(
            TABLE_HOSTS,
            arrayOf("id", "name", "address", "port", "username", "auth_method"),
            null, null, null, null, "name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += SshHost(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    address = cursor.getString(2),
                    port = cursor.getInt(3),
                    username = cursor.getString(4),
                    authMethod = cursor.getString(5)
                )
            }
        }
        return result
    }

    fun deleteHost(id: Long) {
        writableDatabase.delete(TABLE_HOSTS, "id = ?", arrayOf(id.toString()))
    }

    companion object {
        private const val DATABASE_NAME = "netssh.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_HOSTS = "hosts"
    }
}
