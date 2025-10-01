package com.example.pitahaya

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface LoteConPlantasDao {

    @Transaction
    @Query("SELECT * FROM Lote WHERE id = :loteId")
    suspend fun getLoteConPlantas(loteId: Int): LoteConPlantas?
}
