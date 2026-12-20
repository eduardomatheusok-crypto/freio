package com.eduardo.freio

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db(context: Context) : SQLiteOpenHelper(context, "freio.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, " +
                "pkg TEXT, type TEXT NOT NULL, extra TEXT)"
        )
        db.execSQL("CREATE INDEX idx_events_ts ON events(ts)")
        db.execSQL(
            "CREATE TABLE sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, pkg TEXT NOT NULL, " +
                "start_ts INTEGER NOT NULL, end_ts INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_sessions_start ON sessions(start_ts)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun log(type: String, pkg: String? = null, extra: String? = null) {
        val cv = ContentValues()
        cv.put("ts", System.currentTimeMillis())
        cv.put("pkg", pkg)
        cv.put("type", type)
        cv.put("extra", extra)
        writableDatabase.insert("events", null, cv)
    }

    fun addSession(pkg: String, start: Long, end: Long) {
        val cv = ContentValues()
        cv.put("pkg", pkg)
        cv.put("start_ts", start)
        cv.put("end_ts", end)
        writableDatabase.insert("sessions", null, cv)
    }

    fun count(type: String, from: Long, to: Long): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM events WHERE type = ? AND ts >= ? AND ts < ?",
            arrayOf(type, from.toString(), to.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun longestSession(from: Long, to: Long): Long =
        readableDatabase.rawQuery(
            "SELECT COALESCE(MAX(end_ts - start_ts), 0) FROM sessions WHERE start_ts >= ? AND start_ts < ?",
            arrayOf(from.toString(), to.toString())
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    fun totalSession(from: Long, to: Long): Long =
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(end_ts - start_ts), 0) FROM sessions WHERE start_ts >= ? AND start_ts < ?",
            arrayOf(from.toString(), to.toString())
        ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    fun topReason(from: Long, to: Long): String? =
        readableDatabase.rawQuery(
            "SELECT extra, COUNT(*) AS n FROM events WHERE type = ? AND ts >= ? AND ts < ? " +
                "AND extra IS NOT NULL GROUP BY extra ORDER BY n DESC LIMIT 1",
            arrayOf(Events.OPENED, from.toString(), to.toString())
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    /** Quantas vezes cada motivo foi escolhido no período (maior primeiro). */
    fun reasonCounts(from: Long, to: Long): List<Pair<String, Int>> =
        readableDatabase.rawQuery(
            "SELECT extra, COUNT(*) AS n FROM events WHERE type = ? AND ts >= ? AND ts < ? " +
                "AND extra IS NOT NULL GROUP BY extra ORDER BY n DESC",
            arrayOf(Events.OPENED, from.toString(), to.toString())
        ).use { c ->
            val out = mutableListOf<Pair<String, Int>>()
            while (c.moveToNext()) out += c.getString(0) to c.getInt(1)
            out
        }
}
