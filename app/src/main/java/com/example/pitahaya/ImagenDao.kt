package com.example.pitahaya

import androidx.room.*

@Dao
interface ImagenDao {

    @Insert
    suspend fun insert(imagen: Imagen): Long

    @Delete
    suspend fun delete(imagen: Imagen)

    @Query("SELECT * FROM Imagen WHERE plantaId = :plantaId")
    suspend fun getFotosByPlanta(plantaId: Int): List<Imagen>

    // <- Este es el método que faltaba
    @Query("SELECT * FROM Imagen WHERE uri = :uri LIMIT 1")
    suspend fun getFotoByUri(uri: String): Imagen?
}
