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

// Usamos ListAdapter de nuevo por eficiencia
class GastosAdapter : ListAdapter<Gasto, GastosAdapter.GastoViewHolder>(GastosComparator()) {

    // 1. El ViewHolder: "Sostiene" las vistas de cada fila individual
    class GastoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val conceptoTextView: TextView = itemView.findViewById(R.id.tvConceptoGastoItem)
        private val montoTextView: TextView = itemView.findViewById(R.id.tvMontoGastoItem)

        // Formateador de moneda (para que $50.0 se vea como $50.00)
        private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

        fun bind(gasto: Gasto) {
            conceptoTextView.text = gasto.concepto
            montoTextView.text = currencyFormat.format(gasto.monto)
        }

        companion object {
            fun create(parent: ViewGroup): GastoViewHolder {
                val view: View = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_gasto, parent, false)
                return GastoViewHolder(view)
            }
        }
    }

    // 2. onCreateViewHolder: Crea una nueva "fila" (ViewHolder) inflando el XML
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GastoViewHolder {
        return GastoViewHolder.create(parent)
    }

    // 3. onBindViewHolder: Toma los datos del gasto y los pone en la fila
    override fun onBindViewHolder(holder: GastoViewHolder, position: Int) {
        val gastoActual = getItem(position)
        holder.bind(gastoActual)
    }

    // 4. El Comparator: Le dice al ListAdapter qué cambió
    class GastosComparator : DiffUtil.ItemCallback<Gasto>() {
        override fun areItemsTheSame(oldItem: Gasto, newItem: Gasto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Gasto, newItem: Gasto): Boolean {
            return oldItem == newItem // Data class se encarga de esto
        }
    }
}