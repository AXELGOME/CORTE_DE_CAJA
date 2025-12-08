package com.example.cortedecajaapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cortedecajaapp.databinding.FragmentPedidosBinding

class PedidosFragment : Fragment() {

    private var _binding: FragmentPedidosBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPedidosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Configurar adaptador
        val adapter = PedidosAdapter { pedido ->
            // Acción al dar click en "Entregar"
            viewModel.marcarPedidoEntregado(pedido)
            Toast.makeText(requireContext(), "Pedido #${pedido.numeroTurno} entregado", Toast.LENGTH_SHORT).show()
        }

        binding.rvPedidosPendientes.adapter = adapter
        binding.rvPedidosPendientes.layoutManager = LinearLayoutManager(requireContext())

        // Escuchar cambios en tiempo real
        viewModel.pedidosPendientes.observe(viewLifecycleOwner) { lista ->
            adapter.submitList(lista)

            // Mostrar mensaje si está vacío
            if (lista.isEmpty()) {
                binding.tvSinPedidos.visibility = View.VISIBLE
                binding.rvPedidosPendientes.visibility = View.GONE
            } else {
                binding.tvSinPedidos.visibility = View.GONE
                binding.rvPedidosPendientes.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}