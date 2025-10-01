package com.example.pitahaya

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Planta(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    var nombre: String,
    var descripcion: String? = null,
    var notas: String? = null,
    val loteId: Int
)
