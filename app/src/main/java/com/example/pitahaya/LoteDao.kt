package com.example.pitahaya

import androidx.room.*

@Dao
interface LoteDao {

    @Insert
    suspend fun insert(lote: Lote)

    @Update
    suspend fun update(lote: Lote)

    @Delete
    suspend fun delete(lote: Lote)

    @Query("SELECT * FROM Lote")
    suspend fun getAll(): List<Lote>

    @Query("SELECT * FROM Lote WHERE id = :id")
    suspend fun getById(id: Int): Lote?
}
