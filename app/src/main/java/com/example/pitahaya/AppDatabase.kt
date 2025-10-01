package com.example.pitahaya

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Lote::class, Planta::class, Imagen::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun loteDao(): LoteDao
    abstract fun plantaDao(): PlantaDao
    abstract fun loteConPlantasDao(): LoteConPlantasDao
    abstract fun imagenDao(): ImagenDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pitahaya_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }

        // --- Cierra y destruye la instancia de Room ---
        fun destroyInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
