package com.resq.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.resq.model.User

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "resq.db"
        private const val DATABASE_VERSION = 1

        // Table: users
        const val TABLE_USERS = "users"
        const val COL_ID = "id"
        const val COL_NAME = "name"
        const val COL_USERNAME = "username"
        const val COL_PASSWORD = "password"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_USERS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_USERNAME TEXT NOT NULL UNIQUE,
                $COL_PASSWORD TEXT NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    /**
     * Register a new user.
     * @return true if success, false if username already exists
     */
    fun registerUser(user: User): Boolean {
        if (isUsernameExists(user.username)) return false
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAME, user.name)
            put(COL_USERNAME, user.username)
            put(COL_PASSWORD, user.password) // In production, use hashing!
        }
        val result = db.insert(TABLE_USERS, null, values)
        db.close()
        return result != -1L
    }

    /**
     * Check login credentials.
     * @return User if valid, null otherwise
     */
    fun loginUser(username: String, password: String): User? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_USERNAME = ? AND $COL_PASSWORD = ?",
            arrayOf(username, password),
            null, null, null
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
            )
        }
        cursor.close()
        db.close()
        return user
    }

    /**
     * Check if a username is already taken.
     */
    fun isUsernameExists(username: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COL_ID),
            "$COL_USERNAME = ?",
            arrayOf(username),
            null, null, null
        )
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    /**
     * Get all users (for admin purposes).
     */
    fun getAllUsers(): List<User> {
        val users = mutableListOf<User>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_USERS", null)
        if (cursor.moveToFirst()) {
            do {
                users.add(
                    User(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                        name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                        username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                        password = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return users
    }
}
