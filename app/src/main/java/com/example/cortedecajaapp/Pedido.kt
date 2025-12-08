package com.example.cortedecajaapp

data class Pedido(
    var id: String = "",
    val clienteNombre: String = "",
    val clienteTelefono: String = "",
    val descripcionProductos: String = "",
    val total: Double = 0.0,
    val fecha: Long = System.currentTimeMillis(),
    val numeroTurno: Int = 0,
    val estado: String = "pendiente",

    // CAMPOS DE PAGO
    val metodoPago: String = "Efectivo",
    val referenciaPago: String = "",
    val urlComprobante: String = "" // NUEVO: Aquí guardaremos el link de la foto
)