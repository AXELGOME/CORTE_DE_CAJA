package com.example.cortedecajaapp

data class Venta(
    var id: String = "",
    val total: Double = 0.0,
    val fecha: Long = System.currentTimeMillis(),
    val metodoPago: String = "Efectivo",
    val vendedor: String = "Desconocido" // Nuevo campo: Quién hizo la venta
)