package com.example.cortedecajaapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.util.Locale

class VentaCarritoAdapter : ListAdapter<CarritoItem, VentaCarritoAdapter.CarritoViewHolder>(CarritoComparator()) {

    // Formateador de moneda
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

    // 1. El ViewHolder
    class CarritoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nombreTextView: TextView = itemView.findViewById(R.id.tvNombreCarrito)
        private val cantidadTextView: TextView = itemView.findViewById(R.id.tvCantidadCarrito)
        private val precioTextView: TextView = itemView.findViewById(R.id.tvPrecioCarrito)

        // Formateador de moneda (duplicado para acceso en 'bind')
        private val format = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

        fun bind(item: CarritoItem) {
            nombreTextView.text = item.producto.nombre
            // Ej: "2 x $35.00"
            cantidadTextView.text = "${item.cantidad} x ${format.format(item.producto.precio)}"
            // Ej: "$70.00"
            precioTextView.text = format.format(item.subtotal)
        }

        companion object {
            fun create(parent: ViewGroup): CarritoViewHolder {
                val view: View = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_carrito_venta, parent, false)
                return CarritoViewHolder(view)
            }
        }
    }

    // 2. onCreateViewHolder
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarritoViewHolder {
        return CarritoViewHolder.create(parent)
    }

    // 3. onBindViewHolder
    override fun onBindViewHolder(holder: CarritoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // 4. El Comparator
    class CarritoComparator : DiffUtil.ItemCallback<CarritoItem>() {
        override fun areItemsTheSame(oldItem: CarritoItem, newItem: CarritoItem): Boolean {
            // Comparamos por el ID del producto
            return oldItem.producto.id == newItem.producto.id
        }

        override fun areContentsTheSame(oldItem: CarritoItem, newItem: CarritoItem): Boolean {
            return oldItem == newItem
        }
    }
}