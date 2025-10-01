package com.example.pitahaya

import androidx.room.Embedded
import androidx.room.Relation

data class LoteConPlantas(
    @Embedded val lote: Lote,
    @Relation(
        parentColumn = "id",
        entityColumn = "loteId"
    )
    val plantas: List<Planta>
)
