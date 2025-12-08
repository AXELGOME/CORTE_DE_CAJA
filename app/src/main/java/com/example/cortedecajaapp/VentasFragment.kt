package com.example.cortedecajaapp

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cortedecajaapp.databinding.FragmentVentasBinding
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale

class VentasFragment : Fragment() {

    private var _binding: FragmentVentasBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    private val auth = FirebaseAuth.getInstance()

    private lateinit var productosAdapter: VentaProductosAdapter
    private lateinit var carritoAdapter: VentaCarritoAdapter
    private val carrito = mutableListOf<CarritoItem>()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

    // --- DATOS BANCARIOS ---
    private val BANCO_NOMBRE = "BBVA Bancomer"
    private val BANCO_CUENTA = "1234 5678 9012 3456"
    private val BANCO_TITULAR = "Clínica Coita S.A."

    // --- VARIABLES PARA EL BUSCADOR Y FOTO ---
    private var listaProductosCompleta = listOf<Producto>()

    // Variables para la foto de evidencia
    private var uriImagenSeleccionada: Uri? = null
    private lateinit var ivPreviewGlobal: ImageView

    // Configurar el selector de fotos moderno de Android
    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uriImagenSeleccionada = uri
            // Mostramos la vista previa en el diálogo si está abierto
            if (::ivPreviewGlobal.isInitialized) {
                ivPreviewGlobal.setImageURI(uri)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVentasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rol = requireActivity().intent.getStringExtra("ROL_USUARIO") ?: "empleado"
        val clienteNombre = requireActivity().intent.getStringExtra("CLIENTE_NOMBRE") ?: "Cliente"
        val clienteTelefono = requireActivity().intent.getStringExtra("CLIENTE_TELEFONO") ?: ""

        // Configuración de botones
        if (rol == "cliente") {
            binding.btnCobrar.text = "CONFIRMAR PEDIDO"
            binding.btnCobrar.setBackgroundColor(resources.getColor(android.R.color.holo_green_dark, null))
        } else {
            binding.btnCobrar.text = "COBRAR"
        }

        // Configurar Adaptadores
        productosAdapter = VentaProductosAdapter { producto -> agregarAlCarrito(producto) }
        binding.rvProductosVenta.adapter = productosAdapter
        binding.rvProductosVenta.layoutManager = GridLayoutManager(requireContext(), 3)

        carritoAdapter = VentaCarritoAdapter()
        binding.rvCarritoVenta.adapter = carritoAdapter
        binding.rvCarritoVenta.layoutManager = LinearLayoutManager(requireContext())

        // --- LÓGICA DEL BUSCADOR ---
        viewModel.todosLosProductos.observe(viewLifecycleOwner) { productos ->
            listaProductosCompleta = productos
            productosAdapter.submitList(productos)
        }

        binding.svBuscador.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                filtrarProductos(newText)
                return true
            }
        })

        // Botón principal
        binding.btnCobrar.setOnClickListener {
            if (carrito.isEmpty()) {
                Toast.makeText(requireContext(), "Carrito vacío", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (rol == "cliente") {
                mostrarDialogoMetodoPagoCliente(clienteNombre, clienteTelefono)
            } else {
                mostrarOpcionesDePagoEmpleado()
            }
        }
        actualizarTotalUI()
    }

    private fun filtrarProductos(texto: String?) {
        if (texto.isNullOrEmpty()) {
            productosAdapter.submitList(listaProductosCompleta)
        } else {
            val textoBusqueda = texto.lowercase()
            val listaFiltrada = listaProductosCompleta.filter { producto ->
                producto.nombre.lowercase().contains(textoBusqueda)
            }
            productosAdapter.submitList(listaFiltrada)
        }
    }

    // --- DIÁLOGOS DE PAGO PARA CLIENTE ---
    private fun mostrarDialogoMetodoPagoCliente(nombre: String, telefono: String) {
        val opciones = arrayOf("💵 Efectivo (Pagar en caja)", "📱 Transferencia Bancaria")
        AlertDialog.Builder(requireContext())
            .setTitle("¿Cómo deseas pagar?")
            .setItems(opciones) { _, which ->
                if (which == 0) {
                    // Pago en efectivo (sin foto)
                    enviarPedidoACocina(nombre, telefono, "Efectivo", "Pendiente en caja", null)
                } else {
                    // Pago transferencia (con opción a foto)
                    mostrarDialogoDatosBancarios(nombre, telefono)
                }
            }
            .show()
    }

    // --- FUNCIÓN ACTUALIZADA: LEER DATOS DE CONFIGURACIÓN ---
    // --- FUNCIÓN ACTUALIZADA: LEER DATOS DE CONFIGURACIÓN ---
    private fun mostrarDialogoDatosBancarios(nombre: String, telefono: String) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_transferencia, null)

        val tvDatos = dialogView.findViewById<TextView>(R.id.tvInstrucciones)
        val etReferencia = dialogView.findViewById<EditText>(R.id.etReferencia)
        val btnFoto = dialogView.findViewById<Button>(R.id.btnSubirFoto)
        ivPreviewGlobal = dialogView.findViewById(R.id.ivComprobantePreview)

        // 1. LEER PREFERENCIAS (Aquí está la magia ✨)
        val prefs = requireActivity().getSharedPreferences("MiNegocioConfig", android.content.Context.MODE_PRIVATE)
        val banco = prefs.getString("banco_nombre", "Sin definir")
        val cuenta = prefs.getString("banco_cuenta", "Sin definir")
        val titular = prefs.getString("banco_titular", "Sin definir")

        // 2. MOSTRAR DATOS REALES
        tvDatos.text = "Realiza tu transferencia a:\n\n" +
                "Banco: $banco\n" +
                "Cuenta: $cuenta\n" +
                "Titular: $titular\n\n" +
                "Total a pagar: ${binding.tvTotalVenta.text}"

        btnFoto.setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Datos de Transferencia")
            .setView(dialogView)
            .setPositiveButton("Enviar Pedido") { _, _ ->
                val referencia = etReferencia.text.toString()
                if (referencia.isNotEmpty()) {
                    enviarPedidoACocina(nombre, telefono, "Transferencia", referencia, uriImagenSeleccionada)
                    uriImagenSeleccionada = null
                } else {
                    Toast.makeText(requireContext(), "Escribe la referencia", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar") { _, _ -> uriImagenSeleccionada = null }
            .show()
    }

    private fun enviarPedidoACocina(
        nombre: String,
        telefono: String,
        metodo: String,
        referencia: String,
        imagenUri: Uri? // Parámetro opcional para la foto
    ) {
        val total = carrito.sumOf { it.subtotal }
        val descripcion = carrito.joinToString(", ") { "${it.cantidad}x ${it.producto.nombre}" }

        // Mostrar alerta de "Cargando..." si hay foto, ya que tarda unos segundos
        val loading = AlertDialog.Builder(requireContext())
            .setTitle("Enviando pedido...")
            .setMessage("Por favor espera, procesando comprobante.")
            .setCancelable(false)
            .create()

        if (imagenUri != null) loading.show()

        // Llamamos al ViewModel (que ahora sabe subir fotos)
        viewModel.crearPedido(nombre, telefono, descripcion, total, metodo, referencia, imagenUri) { turno ->
            if (imagenUri != null) loading.dismiss()

            val mensajeExtra = if (metodo == "Transferencia") "\n\nComprobante enviado correctamente." else "\n\nPasa a caja a pagar."

            AlertDialog.Builder(requireContext())
                .setTitle("✅ Pedido Recibido")
                .setMessage("TU TURNO: #$turno$mensajeExtra")
                .setPositiveButton("Entendido", null)
                .setCancelable(false)
                .show()

            limpiarCarrito()
        }
    }

    // --- LÓGICA DE EMPLEADO (COBRO DIRECTO) ---
    private fun mostrarOpcionesDePagoEmpleado() {
        val opciones = arrayOf("💵 Efectivo", "📱 Transferencia")
        AlertDialog.Builder(requireContext())
            .setTitle("Cobrar como Empleado")
            .setItems(opciones) { _, which ->
                val metodo = if (which == 0) "Efectivo" else "Transferencia"
                realizarVentaCaja(metodo)
            }
            .show()
    }

    private fun realizarVentaCaja(metodo: String) {
        val total = carrito.sumOf { it.subtotal }
        val usuarioActual = auth.currentUser?.email ?: "Empleado"

        viewModel.insertarVenta(total, metodo, usuarioActual)

        carrito.forEach { item -> viewModel.reducirStock(item.producto, item.cantidad) }
        Toast.makeText(requireContext(), "Venta registrada ($metodo)", Toast.LENGTH_SHORT).show()
        limpiarCarrito()
    }

    // --- FUNCIONES AUXILIARES ---
    private fun agregarAlCarrito(producto: Producto) {
        val item = carrito.find { it.producto.id == producto.id }
        if (item != null) item.cantidad++ else carrito.add(CarritoItem(producto, 1))
        carritoAdapter.submitList(carrito.toList())
        carritoAdapter.notifyDataSetChanged()
        actualizarTotalUI()
    }

    private fun actualizarTotalUI() {
        val total = carrito.sumOf { it.subtotal }
        binding.tvTotalVenta.text = currencyFormat.format(total)
    }

    private fun limpiarCarrito() {
        carrito.clear()
        carritoAdapter.submitList(emptyList())
        actualizarTotalUI()
        binding.svBuscador.setQuery("", false)
        binding.svBuscador.clearFocus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}