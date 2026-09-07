package com.mekarsari.kasir.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mekarsari.kasir.data.local.dao.ProductDao
import com.mekarsari.kasir.data.local.dao.SettingDao
import com.mekarsari.kasir.data.local.dao.TransactionDao
import com.mekarsari.kasir.data.local.entity.Product
import com.mekarsari.kasir.data.local.entity.SettingEntry
import com.mekarsari.kasir.data.local.entity.Transaction
import com.mekarsari.kasir.data.local.entity.TransactionItem
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

@Database(
    entities = [Product::class, Transaction::class, TransactionItem::class, SettingEntry::class],
    version = 13,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao
    abstract fun transactionDao(): TransactionDao
    abstract fun settingDao(): SettingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `products_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `harga` INTEGER NOT NULL, `kategori` TEXT)")
                database.execSQL("INSERT INTO `products_new` (`id`, `nama`, `harga`, `kategori`) SELECT `id`, `nama`, `harga`, `kategori` FROM `products`")
                database.execSQL("DROP TABLE `products`")
                database.execSQL("ALTER TABLE `products_new` RENAME TO `products`")
            }
        }

        val MIGRATION_12_13 = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `transactions` ADD COLUMN `nama_pelanggan` TEXT")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mekarsari_kasir_db"
                )
                    .addMigrations(MIGRATION_11_12, MIGRATION_12_13)
                    .fallbackToDestructiveMigration()
                    .addCallback(AppDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback : RoomDatabase.Callback() {

        // onOpen dipanggil setiap kali app dibuka.
        // Seed data hanya diinsert jika tabel masih kosong,
        // sehingga aman untuk update tanpa uninstall.
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            seedIfEmpty(db)
        }

        // onCreate tetap ada sebagai fallback saat DB pertama kali dibuat
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            seedIfEmpty(db)
        }

        private fun seedIfEmpty(db: SupportSQLiteDatabase) {
            db.beginTransaction()
            try {
                insertSettingIfNotExists(db, "nama_toko", "RM. Mekar Sari")
                insertSettingIfNotExists(db, "alamat_toko", "Jl. Gatot Subroto No. 31, Cilacap")
                insertSettingIfNotExists(db, "alamat_toko2", "HP  088 200 750 6424\nTelp. 0282 532487")
                insertSettingIfNotExists(db, "receipt_header", "Selamat Datang!")
                insertSettingIfNotExists(db, "receipt_footer1", "Terima Kasih!")
                insertSettingIfNotExists(db, "receipt_footer2", "RM. Mekar Sari Cilacap")
                insertSettingIfNotExists(db, "receipt_spacing_top", "1")
                insertSettingIfNotExists(db, "receipt_spacing_bottom", "4")
                insertSettingIfNotExists(db, "nama_kasir", "Kasir 1")
                insertSettingIfNotExists(db, "printer_mac", "")
                insertSettingIfNotExists(db, "show_logo", "true")
                insertSettingIfNotExists(db, "image_print_mode", "A")
                insertSettingIfNotExists(db, "logo_width_char", "12")
                insertSettingIfNotExists(db, "show_receipt_code", "false")
                insertSettingIfNotExists(db, "show_seq_number", "false")
                insertSettingIfNotExists(db, "show_unit_qty", "false")
                insertSettingIfNotExists(db, "show_nomor_meja", "true")
                insertSettingIfNotExists(db, "show_receipt_number", "true")
                insertSettingIfNotExists(db, "show_total_qty", "false")
                insertSettingIfNotExists(db, "show_signature_section", "false")
                insertSettingIfNotExists(db, "seed_prompt_shown", "false")
                insertSettingIfNotExists(db, "pajak_persen", "10")

                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        // Pakai CONFLICT_IGNORE agar setting yang sudah diubah user tidak tertimpa
        private fun insertSettingIfNotExists(db: SupportSQLiteDatabase, key: String, value: String) {
            val values = ContentValues().apply {
                put("key", key)
                put("value", value)
            }
            db.insert("settings", SQLiteDatabase.CONFLICT_IGNORE, values)
        }

        private fun insertProduct(db: SupportSQLiteDatabase, nama: String, harga: Long, stok: Int, kategori: String) {
            val values = ContentValues().apply {
                put("nama", nama)
                put("harga", harga)
                put("kategori", kategori)
            }
            db.insert("products", SQLiteDatabase.CONFLICT_REPLACE, values)
        }
    }
}
