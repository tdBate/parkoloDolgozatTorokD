package com.example.dolgozat

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ParkingDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "parking.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
                CREATE TABLE parking(
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    plate TEXT NOT NULL,
                    arrival_time INTEGER NOT NULL,
                    departure_time INTEGER,
                    fee INTEGER
                )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS parking")
        onCreate(db)
    }

    fun addParking(plate: String, arrivalTime: Long) {
        val values = ContentValues().apply {
            put("plate", plate)
            put("arrival_time", arrivalTime)
        }

        writableDatabase.insert(
            "parking",
            null,
            values
        )
    }

    fun isParked(plate: String): Boolean {
        val cursor = readableDatabase.rawQuery(
            """
                SELECT * FROM parking
                WHERE plate = ? AND departure_time IS NULL
            """.trimIndent(),
            arrayOf(plate)
        )

        return cursor.use { it.count > 0 }
    }

    fun getActiveParkings(): List<Parking> {
        val parkings = mutableListOf<Parking>()

        val cursor = readableDatabase.rawQuery(
            """
                SELECT * FROM parking
                WHERE departure_time IS NULL
                ORDER BY arrival_time DESC
            """.trimIndent(), null
        )
        cursor.use {
            while (it.moveToNext()) {
                parkings.add(readParking(it))
            }
        }

        return parkings
    }

    fun getHistory(): List<Parking> {
        val parkings = mutableListOf<Parking>()

        val cursor = readableDatabase.rawQuery(
            """
                SELECT * FROM parking
                WHERE departure_time IS NOT NULL
                ORDER BY departure_time DESC
            """.trimIndent(), null
        )
        cursor.use {
            while (it.moveToNext()) {
                parkings.add(readParking(it))
            }
        }

        return parkings
    }

    fun registerDeparture(id: Int, departureTime: Long, fee: Int) {
        val values = ContentValues().apply {
            put("departure_time", departureTime)
            put("fee", fee)
        }

        writableDatabase.update(
            "parking",
            values,
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteHistory(id: Int) {
        writableDatabase.delete(
            "parking",
            "id = ? AND departure_time IS NOT NULL",
            arrayOf(id.toString())
        )
    }

    private fun readParking(cursor: Cursor): Parking {
        return Parking(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
            plate = cursor.getString(cursor.getColumnIndexOrThrow("plate")),
            arrivalTime = cursor.getLong(cursor.getColumnIndexOrThrow("arrival_time")),
            departureTime = if (cursor.isNull(cursor.getColumnIndexOrThrow("departure_time"))) {
                null
            } else {
                cursor.getLong(cursor.getColumnIndexOrThrow("departure_time"))
            },
            fee = if (cursor.isNull(cursor.getColumnIndexOrThrow("fee"))) {
                null
            } else {
                cursor.getInt(cursor.getColumnIndexOrThrow("fee"))
            }
        )
    }
}
