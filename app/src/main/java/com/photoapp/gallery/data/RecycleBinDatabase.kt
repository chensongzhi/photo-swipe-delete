package com.photoapp.gallery.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class RecycleBinDatabase(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    
    companion object {
        private const val DATABASE_NAME = "recycle_bin.db"
        private const val DATABASE_VERSION = 1
        
        const val TABLE_NAME = "deleted_items"
        const val COLUMN_ID = "id"
        const val COLUMN_PATH = "path"
        const val COLUMN_DISPLAY_NAME = "display_name"
        const val COLUMN_MIME_TYPE = "mime_type"
        const val COLUMN_DATE_ADDED = "date_added"
        const val COLUMN_SIZE = "size"
        const val COLUMN_DURATION = "duration"
        const val COLUMN_DELETED_TIME = "deleted_time"
    }
    
    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_PATH TEXT NOT NULL,
                $COLUMN_DISPLAY_NAME TEXT,
                $COLUMN_MIME_TYPE TEXT,
                $COLUMN_DATE_ADDED INTEGER,
                $COLUMN_SIZE INTEGER,
                $COLUMN_DURATION INTEGER DEFAULT 0,
                $COLUMN_DELETED_TIME INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)
    }
    
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }
    
    fun insertDeletedItem(path: String, displayName: String, mimeType: String, 
                          dateAdded: Long, size: Long, duration: Long): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_PATH, path)
            put(COLUMN_DISPLAY_NAME, displayName)
            put(COLUMN_MIME_TYPE, mimeType)
            put(COLUMN_DATE_ADDED, dateAdded)
            put(COLUMN_SIZE, size)
            put(COLUMN_DURATION, duration)
            put(COLUMN_DELETED_TIME, System.currentTimeMillis())
        }
        return db.insert(TABLE_NAME, null, values)
    }
    
    fun getAllDeletedItems(): List<Map<String, Any>> {
        val items = mutableListOf<Map<String, Any>>()
        val db = readableDatabase
        val cursor = db.query(TABLE_NAME, null, null, null, null, null, "$COLUMN_DELETED_TIME DESC")
        
        while (cursor.moveToNext()) {
            val item: Map<String, Any> = mutableMapOf(
                COLUMN_ID to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                COLUMN_PATH to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PATH)) ?: ""),
                COLUMN_DISPLAY_NAME to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DISPLAY_NAME)) ?: ""),
                COLUMN_MIME_TYPE to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MIME_TYPE)) ?: ""),
                COLUMN_DATE_ADDED to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE_ADDED)),
                COLUMN_SIZE to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SIZE)),
                COLUMN_DURATION to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DURATION)),
                COLUMN_DELETED_TIME to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DELETED_TIME))
            )
            items.add(item)
        }
        cursor.close()
        return items
    }
    
    fun deleteItem(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }
    
    fun getLastDeletedItem(): Map<String, Any>? {
        val db = readableDatabase
        val cursor = db.query(TABLE_NAME, null, null, null, null, null, "$COLUMN_DELETED_TIME DESC", "1")
        
        var item: Map<String, Any>? = null
        if (cursor.moveToFirst()) {
            item = mutableMapOf(
                COLUMN_ID to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                COLUMN_PATH to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PATH)) ?: ""),
                COLUMN_DISPLAY_NAME to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DISPLAY_NAME)) ?: ""),
                COLUMN_MIME_TYPE to (cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MIME_TYPE)) ?: ""),
                COLUMN_DATE_ADDED to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE_ADDED)),
                COLUMN_SIZE to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SIZE)),
                COLUMN_DURATION to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DURATION)),
                COLUMN_DELETED_TIME to cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DELETED_TIME))
            )
        }
        cursor.close()
        return item
    }
    
    fun clearAll(): Int {
        val db = writableDatabase
        return db.delete(TABLE_NAME, null, null)
    }
}