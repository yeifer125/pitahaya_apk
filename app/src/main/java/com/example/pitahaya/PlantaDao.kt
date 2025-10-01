package com.example.pitahaya

import androidx.room.*

@Dao
interface PlantaDao {

    @Insert
    suspend fun insert(planta: Planta): Long

    @Update
    suspend fun update(planta: Planta)

    @Delete
    suspend fun delete(planta: Planta)

    @Query("SELECT * FROM Planta WHERE loteId = :loteId")
    suspend fun getPlantasByLote(loteId: Int): List<Planta>

    @Query("SELECT * FROM Planta WHERE id = :id")
    suspend fun getPlantaById(id: Int): Planta?
}
