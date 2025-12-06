package com.example.cortedecajaapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cortedecajaapp.databinding.FragmentProductosBinding

class ProductosFragment : Fragment() {

    private var _binding: FragmentProductosBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    private lateinit var productosAdapter: ProductosAdapter

    // NUEVO: Variable para guardar el producto que estamos editando actualmente
    // Si es null, significa que estamos en modo "Agregar nuevo".
    private var productoAEditar: Producto? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Configurar el adaptador con DOS acciones: Editar y Borrar
        productosAdapter = ProductosAdapter(
            onEditClick = { producto -> cargarDatosParaEditar(producto) },
            onDeleteClick = { producto -> eliminarProducto(producto) }
        )

        binding.rvProductos.adapter = productosAdapter
        binding.rvProductos.layoutManager = LinearLayoutManager(requireContext())

        viewModel.todosLosProductos.observe(viewLifecycleOwner) { listaDeProductos ->
            productosAdapter.submitList(listaDeProductos)
        }

        binding.btnAgregarProducto.setOnClickListener {
            guardarProducto() // Ahora la función decide si crea o actualiza
        }
    }

    // NUEVO: Función que llena el formulario con los datos del producto seleccionado
    private fun cargarDatosParaEditar(producto: Producto) {
        productoAEditar = producto // Guardamos el producto en la variable

        // Llenamos los campos de texto
        binding.etNombreProducto.setText(producto.nombre)
        binding.etPrecioProducto.setText(producto.precio.toString())
        binding.etStockProducto.setText(producto.stock.toString())

        // Cambiamos el texto del botón para que el usuario sepa que está editando
        binding.btnAgregarProducto.text = "Guardar Cambios"
    }

    // Función unificada para guardar (Crear o Actualizar)
    private fun guardarProducto() {
        val nombre = binding.etNombreProducto.text.toString()
        val precioStr = binding.etPrecioProducto.text.toString()
        val stockStr = binding.etStockProducto.text.toString()

        if (nombre.isBlank() || precioStr.isBlank()) {
            Toast.makeText(requireContext(), "Llena nombre y precio", Toast.LENGTH_SHORT).show()
            return
        }

        val precio = try { precioStr.toDouble() } catch (e: NumberFormatException) { 0.0 }
        val stock = try { if (stockStr.isBlank()) 0 else stockStr.toInt() } catch (e: NumberFormatException) { 0 }

        if (productoAEditar == null) {
            // MODO AGREGAR: No estamos editando nada, así que creamos uno nuevo
            viewModel.insertarProducto(nombre, precio, stock)
            Toast.makeText(requireContext(), "$nombre agregado", Toast.LENGTH_SHORT).show()
        } else {
            // MODO EDITAR: Estamos editando un producto existente
            // Creamos una copia del producto pero manteniendo su ID original
            val productoActualizado = productoAEditar!!.copy(
                nombre = nombre,
                precio = precio,
                stock = stock
            )
            viewModel.actualizarProducto(productoActualizado)
            Toast.makeText(requireContext(), "Producto actualizado", Toast.LENGTH_SHORT).show()

            // Regresamos al modo normal
            productoAEditar = null
            binding.btnAgregarProducto.text = "Agregar Producto"
        }

        // Limpiamos los campos
        binding.etNombreProducto.text?.clear()
        binding.etPrecioProducto.text?.clear()
        binding.etStockProducto.text?.clear()

        // Quitamos el foco para cerrar el teclado (opcional, pero se ve mejor)
        binding.etStockProducto.clearFocus()
    }

    private fun eliminarProducto(producto: Producto) {
        viewModel.borrarProducto(producto)
        Toast.makeText(requireContext(), "${producto.nombre} eliminado", Toast.LENGTH_SHORT).show()

        // Si estábamos editando justo el producto que borramos, limpiamos el formulario
        if (productoAEditar?.id == producto.id) {
            productoAEditar = null
            binding.btnAgregarProducto.text = "Agregar Producto"
            binding.etNombreProducto.text?.clear()
            binding.etPrecioProducto.text?.clear()
            binding.etStockProducto.text?.clear()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}