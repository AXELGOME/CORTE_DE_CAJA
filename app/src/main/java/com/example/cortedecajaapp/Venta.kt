package com.example.cortedecajaapp

data class Venta(
    var id: String = "",
    val total: Double = 0.0,
    val fecha: Long = System.currentTimeMillis()
)