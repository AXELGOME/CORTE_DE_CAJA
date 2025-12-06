package com.example.cortedecajaapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

// Este adaptador toma una "función" como parámetro
// Esta función (onProductoClick) se llamará cuando el usuario toque un producto.
class VentaProductosAdapter(
    private val onProductoClick: (Producto) -> Unit
) : ListAdapter<Producto, VentaProductosAdapter.ProductoVentaViewHolder>(ProductosComparator()) {

    // 1. El ViewHolder
    class ProductoVentaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nombreTextView: TextView = itemView.findViewById(R.id.tvNombreProductoBoton)
        // Asegúrate de tener esta línea:
        val layoutBoton: FrameLayout = itemView.findViewById(R.id.layout_producto_boton)

        fun bind(producto: Producto) {
            nombreTextView.text = producto.nombre
        }

        companion object {
            fun create(parent: ViewGroup): ProductoVentaViewHolder {
                val view: View = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_producto_venta, parent, false)
                return ProductoVentaViewHolder(view)
            }
        }
    }

    // 2. onCreateViewHolder
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoVentaViewHolder {
        return ProductoVentaViewHolder.create(parent)
    }

    // 3. onBindViewHolder
    override fun onBindViewHolder(holder: ProductoVentaViewHolder, position: Int) {
        val productoActual = getItem(position)
        holder.bind(productoActual)

        // Asegúrate de que el listener esté en 'holder.layoutBoton'
        holder.layoutBoton.setOnClickListener {
            onProductoClick(productoActual)
        }
    }

    // 4. El Comparator (igual que el de ProductosAdapter)
    class ProductosComparator : DiffUtil.ItemCallback<Producto>() {
        override fun areItemsTheSame(oldItem: Producto, newItem: Producto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Producto, newItem: Producto): Boolean {
            return oldItem == newItem
        }
    }
}