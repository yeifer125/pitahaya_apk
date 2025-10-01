package com.example.pitahaya

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Imagen(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val plantaId: Int,
    val uri: String
)
