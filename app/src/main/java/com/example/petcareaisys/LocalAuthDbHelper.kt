package com.example.petcareaisys

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.firebase.auth.FirebaseAuth
import java.security.MessageDigest
import java.security.SecureRandom

class LocalAuthDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "petcare_local.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_USERS = "users"
        private const val COL_EMAIL = "email"
        private const val COL_UID = "uid"
        private const val COL_NAME = "name"
        private const val COL_SALT = "salt"
        private const val COL_PASSWORD_HASH = "password_hash"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COL_EMAIL TEXT PRIMARY KEY,
                $COL_UID TEXT NOT NULL,
                $COL_NAME TEXT NOT NULL,
                $COL_SALT TEXT NOT NULL,
                $COL_PASSWORD_HASH TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    fun saveOrUpdateUser(uid: String, name: String, email: String, rawPassword: String) {
        val normalizedEmail = email.trim().lowercase()
        val salt = generateSalt()
        val hash = hashPassword(rawPassword, salt)

        val values = ContentValues().apply {
            put(COL_EMAIL, normalizedEmail)
            put(COL_UID, uid)
            put(COL_NAME, name)
            put(COL_SALT, salt)
            put(COL_PASSWORD_HASH, hash)
        }

        writableDatabase.insertWithOnConflict(
            TABLE_USERS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    data class LocalUser(
        val uid: String,
        val name: String,
        val email: String
    )

    fun verifyUser(email: String, rawPassword: String): LocalUser? {
        val normalizedEmail = email.trim().lowercase()
        val cursor = readableDatabase.query(
            TABLE_USERS,
            arrayOf(COL_UID, COL_NAME, COL_EMAIL, COL_SALT, COL_PASSWORD_HASH),
            "$COL_EMAIL = ?",
            arrayOf(normalizedEmail),
            null,
            null,
            null
        )

        cursor.use {
            if (!it.moveToFirst()) return null
            val uid = it.getString(it.getColumnIndexOrThrow(COL_UID))
            val name = it.getString(it.getColumnIndexOrThrow(COL_NAME))
            val storedEmail = it.getString(it.getColumnIndexOrThrow(COL_EMAIL))
            val salt = it.getString(it.getColumnIndexOrThrow(COL_SALT))
            val storedHash = it.getString(it.getColumnIndexOrThrow(COL_PASSWORD_HASH))

            val computedHash = hashPassword(rawPassword, salt)
            return if (MessageDigest.isEqual(
                    computedHash.toByteArray(Charsets.UTF_8),
                    storedHash.toByteArray(Charsets.UTF_8)
                )
            ) {
                LocalUser(uid, name, storedEmail)
            } else {
                null
            }
        }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object SessionManager {
    private const val PREFS_NAME = "PetCareSessionPrefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_UID = "uid"
    private const val KEY_EMAIL = "email"
    private const val KEY_NAME = "name"

    fun saveSession(context: Context, uid: String, email: String, name: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, name)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_IS_LOGGED_IN, false) &&
            !prefs.getString(KEY_UID, null).isNullOrBlank()
        ) {
            return true
        }
        return FirebaseAuth.getInstance().currentUser != null
    }

    fun getUid(context: Context): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
            ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_UID, null)
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
