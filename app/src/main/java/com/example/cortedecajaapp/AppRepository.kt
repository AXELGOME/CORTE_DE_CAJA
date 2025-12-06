package com.example.cortedecajaapp

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class AppRepository { // Ya no recibe AppDao, recibe nada o instancia Firestore directo

    private val db = FirebaseFirestore.getInstance()

    // --- Lógica de Fechas (Igual que antes) ---
    private fun getInicioDelDia(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun getFinDelDia(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return calendar.timeInMillis
    }

    // --- PRODUCTOS (En tiempo real desde la Nube) ---
    val todosLosProductos: Flow<List<Producto>> = callbackFlow {
        val collection = db.collection("productos").orderBy("nombre", Query.Direction.ASCENDING)

        // Nos "suscribimos" a cambios en la nube
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error) // Si falla, cerramos el flujo
                return@addSnapshotListener
            }
            if (snapshot != null) {
                // Convertimos los documentos de Firebase a objetos Producto
                val productos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Producto::class.java)?.apply { id = doc.id }
                }
                trySend(productos) // Enviamos la lista nueva a la app
            }
        }
        awaitClose { listener.remove() } // Limpieza cuando salimos de la pantalla
    }

    suspend fun insertarProducto(producto: Producto) {
        // .add() crea un documento nuevo con ID automático
        db.collection("productos").add(producto).await()
    }

    suspend fun actualizarProducto(producto: Producto) {
        // .set() sobrescribe los datos usando el ID
        db.collection("productos").document(producto.id).set(producto).await()
    }

    suspend fun borrarProducto(producto: Producto) {
        db.collection("productos").document(producto.id).delete().await()
    }

    suspend fun actualizarStock(productoId: String, nuevoStock: Int) {
        db.collection("productos").document(productoId)
            .update("stock", nuevoStock).await()
    }

    // --- GASTOS (En tiempo real, filtrados por HOY) ---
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

    // Calculamos el total de gastos manualmente sumando la lista
    fun getTotalGastosDeHoy(): Flow<Double> = callbackFlow {
        val inicio = getInicioDelDia()
        val fin = getFinDelDia()

        val collection = db.collection("gastos")
            .whereGreaterThanOrEqualTo("fecha", inicio)
            .whereLessThanOrEqualTo("fecha", fin)

        val listener = collection.addSnapshotListener { snapshot, _ ->
            val total = snapshot?.documents?.sumOf {
                it.toObject(Gasto::class.java)?.monto ?: 0.0
            } ?: 0.0
            trySend(total)
        }
        awaitClose { listener.remove() }
    }

    suspend fun insertarGasto(gasto: Gasto) {
        db.collection("gastos").add(gasto).await()
    }

    // --- VENTAS (En tiempo real, filtradas por HOY) ---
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
            val total = snapshot?.documents?.sumOf {
                it.toObject(Venta::class.java)?.total ?: 0.0
            } ?: 0.0
            trySend(total)
        }
        awaitClose { listener.remove() }
    }

    suspend fun insertarVenta(venta: Venta) {
        db.collection("ventas").add(venta).await()
    }
}