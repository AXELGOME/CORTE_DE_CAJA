package com.example.cortedecajaapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class CajaViewModel(private val repository: AppRepository) : ViewModel() {

    // --- PRODUCTOS ---
    val todosLosProductos = repository.todosLosProductos.asLiveData()

    fun insertarProducto(nombre: String, precio: Double, stock: Int) = viewModelScope.launch {
        // ID se genera automático en la nube, enviamos vacío o dejamos que el modelo lo maneje
        val nuevoProducto = Producto(nombre = nombre, precio = precio, stock = stock)
        repository.insertarProducto(nuevoProducto)
    }

    fun actualizarProducto(producto: Producto) = viewModelScope.launch {
        repository.actualizarProducto(producto)
    }

    fun borrarProducto(producto: Producto) = viewModelScope.launch {
        repository.borrarProducto(producto)
    }

    // --- GASTOS ---
    val gastosDeHoy = repository.gastosDeHoy.asLiveData()
    // OJO: Ahora llamamos a la función getTotalGastosDeHoy()
    val totalGastosDeHoy = repository.getTotalGastosDeHoy().asLiveData()

    fun insertarGasto(concepto: String, monto: Double) = viewModelScope.launch {
        val nuevoGasto = Gasto(concepto = concepto, monto = monto)
        repository.insertarGasto(nuevoGasto)
    }

    // --- VENTAS ---
    val ventasDeHoy = repository.ventasDeHoy.asLiveData()
    val totalVentasDeHoy = repository.getTotalVentasDeHoy().asLiveData()

    fun insertarVenta(total: Double) = viewModelScope.launch {
        val nuevaVenta = Venta(total = total)
        repository.insertarVenta(nuevaVenta)
    }

    // --- STOCK ---
    fun reducirStock(producto: Producto, cantidadVendida: Int) = viewModelScope.launch {
        val nuevoStock = producto.stock - cantidadVendida
        if (nuevoStock >= 0) {
            // Usamos el ID del producto (que ahora es String)
            repository.actualizarStock(producto.id, nuevoStock)
        }
    }
}