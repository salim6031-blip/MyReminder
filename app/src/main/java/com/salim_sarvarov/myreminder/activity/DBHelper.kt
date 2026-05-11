package com.salim_sarvarov.myreminder.activity

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context?) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "create table " + TABLE_EVENTS + "(" +
                    KEY_ID + " integer primary key," +
                    KEY_CODE + " text," +
                    KEY_TITLE + " text," +
                    KEY_DATE + " text," +
                    KEY_FIO + " text," +
                    KEY_DESCRIPTION + " text," +
                    KEY_PHOTO + " text" + ")"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("drop table if exists $TABLE_EVENTS")
        onCreate(db)
    }

    companion object {
        const val DATABASE_VERSION = 1
        const val DATABASE_NAME = "eventsDb"
        const val TABLE_EVENTS = "events"
        const val KEY_ID = "_id"
        const val KEY_CODE = "code"
        const val KEY_TITLE = "title"
        const val KEY_DATE = "date"
        const val KEY_FIO = "fio"
        const val KEY_DESCRIPTION = "description"
        const val KEY_PHOTO = "photo"
    }
}
