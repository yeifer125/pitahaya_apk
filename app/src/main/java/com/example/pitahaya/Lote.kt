package com.example.pitahaya

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Lote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    var nombre: String
)
