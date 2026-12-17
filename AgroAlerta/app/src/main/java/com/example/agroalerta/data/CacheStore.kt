package com.example.agroalerta.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.Gson

/**
 * Caché local (SQLite) de la última respuesta del servidor, por usuario.
 * Permite seguir viendo las últimas lecturas conocidas cuando no hay señal en terreno.
 */
class CacheStore(context: Context) : SQLiteOpenHelper(context, "agroalerta_cache.db", null, 1) {
    private val gson = Gson()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE snapshot_cache (email TEXT PRIMARY KEY, json TEXT NOT NULL, saved_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS snapshot_cache")
        onCreate(db)
    }

    fun save(email: String, snapshot: Snapshot) {
        val values = ContentValues().apply {
            put("email", email.lowercase())
            put("json", gson.toJson(snapshot))
            put("saved_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("snapshot_cache", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun load(email: String): Pair<Snapshot, Long>? {
        readableDatabase.rawQuery(
            "SELECT json, saved_at FROM snapshot_cache WHERE email = ?", arrayOf(email.lowercase())
        ).use { c ->
            if (!c.moveToFirst()) return null
            return try {
                gson.fromJson(c.getString(0), Snapshot::class.java) to c.getLong(1)
            } catch (_: Exception) {
                null
            }
        }
    }
}
