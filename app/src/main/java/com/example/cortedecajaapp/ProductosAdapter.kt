package com.example.cortedecajaapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.util.Locale

// ACTUALIZACIÓN: Ahora recibe 'onEditClick' Y 'onDeleteClick'
class ProductosAdapter(
    private val onEditClick: (Producto) -> Unit,
    private val onDeleteClick: (Producto) -> Unit,
    private val esModoSeleccion: Boolean = false // <--- AGREGA ESTA LÍNEA
) : ListAdapter<Producto, ProductosAdapter.ProductoViewHolder>(ProductosComparator()) {

    class ProductoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nombreTextView: TextView = itemView.findViewById(R.id.tvNombreProductoItem)
        private val precioTextView: TextView = itemView.findViewById(R.id.tvPrecioProductoItem)
        val btnBorrar: ImageButton = itemView.findViewById(R.id.btnBorrarProducto)
        // Referencia al botón de editar
        val btnEditar: ImageButton = itemView.findViewById(R.id.btnEditarProducto)

        private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

        fun bind(producto: Producto) {
            nombreTextView.text = producto.nombre
            val precioFormateado = currencyFormat.format(producto.precio)
            precioTextView.text = "$precioFormateado\n(Stock: ${producto.stock})"
        }

        companion object {
            fun create(parent: ViewGroup): ProductoViewHolder {
                val view: View = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_producto, parent, false)
                return ProductoViewHolder(view)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        return ProductoViewHolder.create(parent)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val productoActual = getItem(position)
        holder.bind(productoActual)

        // Clic en Borrar
        holder.btnBorrar.setOnClickListener {
            onDeleteClick(productoActual)
        }

        // Clic en Editar (NUEVO)
        holder.btnEditar.setOnClickListener {
            onEditClick(productoActual)
        }
    }

    class ProductosComparator : DiffUtil.ItemCallback<Producto>() {
        override fun areItemsTheSame(oldItem: Producto, newItem: Producto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Producto, newItem: Producto): Boolean {
            return oldItem == newItem
        }
    }
}