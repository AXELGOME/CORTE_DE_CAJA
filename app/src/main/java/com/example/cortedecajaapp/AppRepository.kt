package com.example.cortedecajaapp

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class AppRepository {

    private val db = FirebaseFirestore.getInstance()

    // -----------------------------------------------------------
    // 1. PRODUCTOS
    // -----------------------------------------------------------
    val todosLosProductos: Flow<List<Producto>> = callbackFlow {
        val collection = db.collection("productos").orderBy("nombre")
        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val productos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Producto::class.java)?.apply { id = doc.id }
                }
                trySend(productos)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun insertarProducto(producto: Producto) {
        if (producto.id.isEmpty()) {
            db.collection("productos").add(producto).await()
        } else {
            db.collection("productos").document(producto.id).set(producto).await()
        }
    }

    suspend fun actualizarProducto(producto: Producto) {
        db.collection("productos").document(producto.id).set(producto).await()
    }

    suspend fun borrarProducto(producto: Producto) {
        db.collection("productos").document(producto.id).delete().await()
    }

    suspend fun actualizarStock(productoId: String, nuevoStock: Int) {
        db.collection("productos").document(productoId).update("stock", nuevoStock).await()
    }

    // -----------------------------------------------------------
    // 2. VENTAS Y GASTOS (HOY)
    // -----------------------------------------------------------
    private fun getInicioDelDia(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun getFinDelDia(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    val ventasDeHoy: Flow<List<Venta>> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val collection = db.collection("ventas")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .orderBy("fecha", Query.Direction.DESCENDING)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val ventas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Venta::class.java)?.apply { id = doc.id }
                }
                trySend(ventas)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getTotalVentasDeHoy(): Flow<Double> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val collection = db.collection("ventas")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val total = snapshot.documents.sumOf { it.toObject(Venta::class.java)?.total ?: 0.0 }
                trySend(total)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun insertarVenta(venta: Venta) {
        db.collection("ventas").add(venta).await()
    }

    val gastosDeHoy: Flow<List<Gasto>> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val collection = db.collection("gastos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .orderBy("fecha", Query.Direction.DESCENDING)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val gastos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Gasto::class.java)?.apply { id = doc.id }
                }
                trySend(gastos)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getTotalGastosDeHoy(): Flow<Double> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val collection = db.collection("gastos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val total = snapshot.documents.sumOf { it.toObject(Gasto::class.java)?.monto ?: 0.0 }
                trySend(total)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun insertarGasto(gasto: Gasto) {
        db.collection("gastos").add(gasto).await()
    }

    // -----------------------------------------------------------
    // 3. PEDIDOS
    // -----------------------------------------------------------
    val pedidosPendientes: Flow<List<Pedido>> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val collection = db.collection("pedidos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .orderBy("fecha", Query.Direction.ASCENDING)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val pedidos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Pedido::class.java)?.apply { id = doc.id }
                }
                trySend(pedidos)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun crearPedidoNuevo(pedido: Pedido): Int {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()
        val snapshot = db.collection("pedidos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .get()
            .await()

        val turnoToca = snapshot.size() + 1
        val pedidoFinal = pedido.copy(numeroTurno = turnoToca)
        db.collection("pedidos").add(pedidoFinal).await()
        return turnoToca
    }

    suspend fun marcarPedidoEntregado(pedido: Pedido) {
        db.collection("pedidos").document(pedido.id).update("estado", "entregado").await()
    }

    // -----------------------------------------------------------
    // 4. REPORTES POR RANGO (ESTO ES CRUCIAL) 🚨
    // -----------------------------------------------------------

    fun getVentasPorRango(inicio: Long, fin: Long): Flow<List<Venta>> = callbackFlow {
        val collection = db.collection("ventas")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .orderBy("fecha", Query.Direction.ASCENDING)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val ventas = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Venta::class.java)
                }
                trySend(ventas)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getGastosPorRango(inicio: Long, fin: Long): Flow<List<Gasto>> = callbackFlow {
        val collection = db.collection("gastos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)
            .orderBy("fecha", Query.Direction.ASCENDING)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val gastos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Gasto::class.java)
                }
                trySend(gastos)
            }
        }
        awaitClose { listener.remove() }
    }
}