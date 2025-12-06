package com.example.cortedecajaapp

// Ya no usamos @Entity
data class Producto(
    var id: String = "", // Ahora es String y mutable (var) para ponerle el ID de Firebase
    val nombre: String = "",
    val precio: Double = 0.0,
    val stock: Int = 0
)