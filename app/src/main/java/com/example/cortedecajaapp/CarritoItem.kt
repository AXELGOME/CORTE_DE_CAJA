package com.example.cortedecajaapp

// Molde para un item en el carrito
data class CarritoItem(
    val producto: Producto,
    var cantidad: Int = 1
) {
    // Propiedad calculada para saber el subtotal
    val subtotal: Double
        get() = producto.precio * cantidad
}