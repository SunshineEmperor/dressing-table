package com.example.dressingtable.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Category::class, Product::class],
    version = 2, // 确保这里是 2
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // 定义从版本 1 到版本 2 的迁移规则
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 给 categories 表添加 trackingType 列，默认值为 0
                db.execSQL("ALTER TABLE categories ADD COLUMN trackingType INTEGER NOT NULL DEFAULT 0")
                // 给 categories 表添加 openShelfLifeDays 列，默认值为 0
                db.execSQL("ALTER TABLE categories ADD COLUMN openShelfLifeDays INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dressing_table.db"
                )
                .addMigrations(MIGRATION_1_2) // 注册迁移
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
