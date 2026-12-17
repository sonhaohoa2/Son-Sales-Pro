package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MasterCustomerEntity::class, SellOutOrderEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun masterCustomerDao(): MasterCustomerDao
    abstract fun sellOutHistoryDao(): SellOutHistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE sell_out_history ADD COLUMN ten_loai_hinh_kd TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE master_kh ADD COLUMN ma_m3 TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE master_kh ADD COLUMN ten_m3 TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE sell_out_history ADD COLUMN ma_m3 TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE sell_out_history ADD COLUMN ten_m3 TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "son_sales_pro.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
