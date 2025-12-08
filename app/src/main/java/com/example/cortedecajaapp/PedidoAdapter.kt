package com.example.cortedecajaapp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class PedidosAdapter(
    private val onEntregarClick: (Pedido) -> Unit
) : ListAdapter<Pedido, PedidosAdapter.PedidoViewHolder>(PedidosComparator()) {

    class PedidoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTurno: TextView = itemView.findViewById(R.id.tvTurno)
        val tvNombre: TextView = itemView.findViewById(R.id.tvClienteNombre)
        val tvDescripcion: TextView = itemView.findViewById(R.id.tvDescripcionPedido)
        val btnEntregar: Button = itemView.findViewById(R.id.btnEntregar)

        fun bind(pedido: Pedido) {
            tvTurno.text = "#${pedido.numeroTurno}"
            tvNombre.text = pedido.clienteNombre
            tvDescripcion.text = pedido.descripcionProductos

            // --- LÓGICA DEL BOTÓN (CAMBIO VISUAL) ---
            if (pedido.estado == "entregado") {
                // Si ya se entregó: Botón Gris, texto cambiado y deshabilitado
                btnEntregar.text = "ENTREGADO ✅"
                btnEntregar.isEnabled = false // Ya no se puede clickear
                btnEntregar.setBackgroundColor(Color.GRAY)
            } else {
                // Si está pendiente: Botón Azul original
                btnEntregar.text = "Marcar como Entregado"
                btnEntregar.isEnabled = true
                // (Opcional) Restaurar color azul si usas colores personalizados
                btnEntregar.setBackgroundColor(Color.parseColor("#FF6200EE")) // O tu color primario
            }
        }

        companion object {
            fun create(parent: ViewGroup): PedidoViewHolder {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_pedido, parent, false)
                return PedidoViewHolder(view)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PedidoViewHolder {
        return PedidoViewHolder.create(parent)
    }

    override fun onBindViewHolder(holder: PedidoViewHolder, position: Int) {
        val pedido = getItem(position)
        holder.bind(pedido)
        holder.btnEntregar.setOnClickListener { onEntregarClick(pedido) }
    }
}

class PedidosComparator : DiffUtil.ItemCallback<Pedido>() {
    override fun areItemsTheSame(oldItem: Pedido, newItem: Pedido) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Pedido, newItem: Pedido) = oldItem == newItem
}