package com.example.cortedecajaapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.cortedecajaapp.databinding.FragmentVentasBinding
import java.text.NumberFormat
import java.util.Locale

class VentasFragment : Fragment() {

    private var _binding: FragmentVentasBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    private lateinit var productosAdapter: VentaProductosAdapter
    private lateinit var carritoAdapter: VentaCarritoAdapter

    private val carrito = mutableListOf<CarritoItem>()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVentasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAdapters()
        setupObservers()
        setupClickListeners()
        actualizarTotal()
    }

    private fun setupAdapters() {
        // Al hacer clic en un producto, intentamos agregarlo
        productosAdapter = VentaProductosAdapter { productoClickeado ->
            agregarAlCarrito(productoClickeado)
        }
        binding.rvProductosVenta.adapter = productosAdapter

        carritoAdapter = VentaCarritoAdapter()
        binding.rvCarritoVenta.adapter = carritoAdapter
    }

    private fun setupObservers() {
        viewModel.todosLosProductos.observe(viewLifecycleOwner) { listaDeProductos ->
            productosAdapter.submitList(listaDeProductos)
        }
    }

    private fun setupClickListeners() {
        binding.btnCobrar.setOnClickListener {
            realizarCobro()
        }
    }

    private fun agregarAlCarrito(producto: Producto) {
        // --- VALIDACIÓN DE STOCK (OPCIONAL PERO RECOMENDADA) ---
        // Verificamos si hay stock suficiente antes de agregar
        /*
        val cantidadActualEnCarrito = carrito.find { it.producto.id == producto.id }?.cantidad ?: 0
        if (producto.stock <= cantidadActualEnCarrito) {
            Toast.makeText(requireContext(), "No hay suficiente stock de ${producto.nombre}", Toast.LENGTH_SHORT).show()
            return
        }
        */
        // (He dejado esto comentado por ahora para que no te bloquee si tienes stock en 0,
        // pero puedes descomentarlo cuando ya tengas tu inventario lleno).

        val itemExistente = carrito.find { it.producto.id == producto.id }

        if (itemExistente != null) {
            val itemActualizado = itemExistente.copy(cantidad = itemExistente.cantidad + 1)
            val index = carrito.indexOf(itemExistente)
            carrito[index] = itemActualizado
        } else {
            carrito.add(CarritoItem(producto = producto, cantidad = 1))
        }

        carritoAdapter.submitList(carrito.toList())
        actualizarTotal()
    }

    private fun actualizarTotal() {
        val total = carrito.sumOf { it.subtotal }
        binding.tvTotalVenta.text = currencyFormat.format(total)
    }

    private fun realizarCobro() {
        val total = carrito.sumOf { it.subtotal }

        if (total == 0.0) {
            Toast.makeText(requireContext(), "El carrito está vacío", Toast.LENGTH_SHORT).show()
            return
        }

        // 1. Guardar la Venta (Dinero)
        viewModel.insertarVenta(total)

        // 2. ACTUALIZAR EL ALMACÉN (Restar Stock) <--- ¡ESTO ES LO NUEVO!
        for (item in carrito) {
            // item.producto es el objeto
            // item.cantidad es cuántos se vendieron
            viewModel.reducirStock(item.producto, item.cantidad)
        }

        // 3. Limpiar todo
        carrito.clear()
        carritoAdapter.submitList(emptyList())
        actualizarTotal()

        Toast.makeText(
            requireContext(),
            "Venta registrada por ${currencyFormat.format(total)}",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}