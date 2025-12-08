package com.example.cortedecajaapp

import android.net.Uri
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap // <--- Importante para que funcione .switchMap {}
import androidx.lifecycle.viewModelScope
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CajaViewModel(private val repository: AppRepository) : ViewModel() {

    // -----------------------------------------------------------
    // 1. OBSERVABLES (Datos en tiempo real)
    // -----------------------------------------------------------
    val todosLosProductos = repository.todosLosProductos.asLiveData()

    // Datos de HOY
    val ventasDeHoy = repository.ventasDeHoy.asLiveData()
    val gastosDeHoy = repository.gastosDeHoy.asLiveData()
    val totalVentasDeHoy = repository.getTotalVentasDeHoy().asLiveData()
    val totalGastosDeHoy = repository.getTotalGastosDeHoy().asLiveData()

    // Monitor de Cocina
    val pedidosPendientes = repository.pedidosPendientes.asLiveData()


    // -----------------------------------------------------------
    // 2. REPORTES POR RANGO DE FECHAS (El bloque que te daba error)
    // -----------------------------------------------------------
    private val _rangoFechas = MutableLiveData<Pair<Long, Long>>()

    // Al cambiar la fecha en _rangoFechas, estas dos variables se actualizan solas
    val ventasPorRango = _rangoFechas.switchMap { rango ->
        repository.getVentasPorRango(rango.first, rango.second).asLiveData()
    }

    val gastosPorRango = _rangoFechas.switchMap { rango ->
        repository.getGastosPorRango(rango.first, rango.second).asLiveData()
    }

    fun establecerRangoFechas(inicio: Long, fin: Long) {
        _rangoFechas.value = Pair(inicio, fin)
    }


    // -----------------------------------------------------------
    // 3. GESTIÓN DE PRODUCTOS (INVENTARIO)
    // -----------------------------------------------------------
    fun insertarProducto(nombre: String, precio: Double, stock: Int) = viewModelScope.launch {
        val nuevoProducto = Producto(nombre = nombre, precio = precio, stock = stock)
        repository.insertarProducto(nuevoProducto)
    }

    fun actualizarProducto(producto: Producto) = viewModelScope.launch {
        repository.actualizarProducto(producto)
    }

    fun borrarProducto(producto: Producto) = viewModelScope.launch {
        repository.borrarProducto(producto)
    }

    fun reducirStock(producto: Producto, cantidadVendida: Int) = viewModelScope.launch {
        val nuevoStock = producto.stock - cantidadVendida
        if (nuevoStock >= 0) {
            repository.actualizarStock(producto.id, nuevoStock)
        }
    }


    // -----------------------------------------------------------
    // 4. VENTAS Y GASTOS (CAJA)
    // -----------------------------------------------------------
    fun insertarVenta(total: Double, metodoPago: String, vendedor: String) = viewModelScope.launch {
        val nuevaVenta = Venta(
            total = total,
            metodoPago = metodoPago,
            vendedor = vendedor
        )
        repository.insertarVenta(nuevaVenta)
    }

    fun insertarGasto(concepto: String, monto: Double) = viewModelScope.launch {
        val nuevoGasto = Gasto(concepto = concepto, monto = monto)
        repository.insertarGasto(nuevoGasto)
    }


    // -----------------------------------------------------------
    // 5. SISTEMA DE PEDIDOS (CON FOTOS Y PAGOS)
    // -----------------------------------------------------------

    // Función A: Crear Pedido (Cliente)
    fun crearPedido(
        nombre: String,
        telefono: String,
        descProductos: String,
        total: Double,
        metodoPago: String,
        referenciaPago: String,
        imagenUri: Uri?,
        onPedidoCreado: (Int) -> Unit
    ) = viewModelScope.launch {

        var urlFoto = ""

        // 1. Subir Foto a Firebase Storage (si existe)
        if (imagenUri != null) {
            try {
                val nombreArchivo = "comprobantes/${UUID.randomUUID()}.jpg"
                val storageRef = FirebaseStorage.getInstance().reference.child(nombreArchivo)

                storageRef.putFile(imagenUri).await()
                urlFoto = storageRef.downloadUrl.await().toString()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Guardar Pedido en Firestore
        val nuevoPedido = Pedido(
            clienteNombre = nombre,
            clienteTelefono = telefono,
            descripcionProductos = descProductos,
            total = total,
            metodoPago = metodoPago,
            referenciaPago = referenciaPago,
            urlComprobante = urlFoto
        )

        val turno = repository.crearPedidoNuevo(nuevoPedido)
        onPedidoCreado(turno)
    }

    // Función B: Entregar Pedido (Empleado/Cocina)
    fun marcarPedidoEntregado(pedido: Pedido) = viewModelScope.launch {
        repository.marcarPedidoEntregado(pedido)

        // Si viene de cocina, registramos la venta automáticamente
        if (pedido.estado != "entregado") {
            val nuevaVenta = Venta(
                total = pedido.total,
                metodoPago = "Mostrador (Pedido)",
                vendedor = "Cocina"
            )
            repository.insertarVenta(nuevaVenta)
        }
    }
}