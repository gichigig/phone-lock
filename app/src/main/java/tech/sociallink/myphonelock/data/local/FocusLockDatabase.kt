package tech.sociallink.myphonelock.data.local

import android.content.Context
import tech.sociallink.myphonelock.data.local.dao.FocusLockDatabaseHelper
import tech.sociallink.myphonelock.data.local.dao.SQLiteSessionDao
import tech.sociallink.myphonelock.data.local.dao.SessionDao

/**
 * Database provider for Focus Lock.
 * Provides a reliable, zero-reflection SQLite-backed implementation of [SessionDao].
 */
abstract class FocusLockDatabase {

    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: FocusLockDatabase? = null

        fun getInstance(context: Context): FocusLockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: object : FocusLockDatabase() {
                    private val helper = FocusLockDatabaseHelper(context.applicationContext)
                    private val dao = SQLiteSessionDao(helper)

                    override fun sessionDao(): SessionDao = dao
                }.also { INSTANCE = it }
            }
        }
    }
}
