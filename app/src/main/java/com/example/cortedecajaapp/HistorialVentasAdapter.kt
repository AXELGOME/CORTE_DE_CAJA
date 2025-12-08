package com.example.cortedecajaapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class HistorialVentasAdapter : ListAdapter<Venta, HistorialVentasAdapter.VentaViewHolder>(VentaComparator()) {

    class VentaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvVendedor: TextView = itemView.findViewById(R.id.tvVendedorHistorial)
        val tvMonto: TextView = itemView.findViewById(R.id.tvMontoHistorial)
        val tvMetodo: TextView = itemView.findViewById(R.id.tvMetodoHistorial)
        val tvHora: TextView = itemView.findViewById(R.id.tvHoraHistorial)

        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

        fun bind(venta: Venta) {
            tvVendedor.text = venta.vendedor
            tvMonto.text = currencyFormat.format(venta.total)
            tvMetodo.text = venta.metodoPago
            tvHora.text = timeFormat.format(venta.fecha)
        }

        companion object {
            fun create(parent: ViewGroup): VentaViewHolder {
                val view = LayoutInflater.from(parent.context).inflate(R.layout.item_venta_historial, parent, false)
                return VentaViewHolder(view)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VentaViewHolder {
        return VentaViewHolder.create(parent)
    }

    override fun onBindViewHolder(holder: VentaViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class VentaComparator : DiffUtil.ItemCallback<Venta>() {
        override fun areItemsTheSame(oldItem: Venta, newItem: Venta) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Venta, newItem: Venta) = oldItem == newItem
    }
}