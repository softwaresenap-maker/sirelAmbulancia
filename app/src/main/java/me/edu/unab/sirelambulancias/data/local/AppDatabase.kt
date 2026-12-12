package me.edu.unab.sirelambulancias.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RemisionEntity::class, TrasladoEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun remisionDao(): RemisionDao
    abstract fun trasladoDao(): TrasladoDao

    companion object {
        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "crue_traslados.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
