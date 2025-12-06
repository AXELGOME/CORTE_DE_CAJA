package com.example.cortedecajaapp

data class Gasto(
    var id: String = "",
    val concepto: String = "",
    val monto: Double = 0.0,
    val fecha: Long = System.currentTimeMillis()
)