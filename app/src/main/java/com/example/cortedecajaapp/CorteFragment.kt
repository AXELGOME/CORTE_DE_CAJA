package com.example.cortedecajaapp

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.cortedecajaapp.databinding.FragmentCorteBinding // Importa el ViewBinding
import java.text.NumberFormat
import java.util.Locale

class CorteFragment : Fragment() {

    // 1. VIEW BINDING
    private var _binding: FragmentCorteBinding? = null
    private val binding get() = _binding!!

    private lateinit var historialAdapter: HistorialVentasAdapter

    // 2. VIEWMODEL
    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    // 3. FORMATEADOR DE MONEDA
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

    // 4. Variables para guardar los totales
    private var totalVentas = 0.0
    private var totalGastos = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCorteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // CONFIGURAR LA LISTA
        historialAdapter = HistorialVentasAdapter()
        binding.rvMovimientosCorte.adapter = historialAdapter
        binding.rvMovimientosCorte.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())

        setupObservers()
        setupTextWatchers()
    }

    private fun setupObservers() {
        // 6. OBSERVAR VENTAS
        // Observamos el total de ventas del ViewModel
        viewModel.ventasDeHoy.observe(viewLifecycleOwner) { ventas ->
            // Mostramos las ventas ordenadas (la más reciente arriba)
            historialAdapter.submitList(ventas)

            // También calculamos el total numérico como antes
            totalVentas = ventas.sumOf { it.total }
            binding.tvTotalVentasCorte.text = currencyFormat.format(totalVentas)
            calcularTodo()
        }

        // 7. OBSERVAR GASTOS
        // Observamos el total de gastos del ViewModel
        viewModel.totalGastosDeHoy.observe(viewLifecycleOwner) { gastos ->
            totalGastos = gastos ?: 0.0 // Si es null, lo tratamos como 0.0
            binding.tvTotalGastosCorte.text = currencyFormat.format(totalGastos)
            calcularTodo() // Recalculamos todo cada vez que cambien los gastos
        }
    }

    private fun setupTextWatchers() {
        // 8. ESCUCHAR CAMBIOS EN LOS CAMPOS DE TEXTO
        // Creamos un "listener" simple que llama a 'calcularTodo()' cada vez que escribes.
        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                calcularTodo() // Recalculamos todo cada vez que escribes algo
            }
        }

        // Aplicamos el listener a nuestros dos campos de entrada
        binding.etFondoInicial.addTextChangedListener(textWatcher)
        binding.etDineroContado.addTextChangedListener(textWatcher)
    }

    // 9. LA LÓGICA CENTRAL DE CÁLCULO
    private fun calcularTodo() {
        // 9.1. Obtener valores de los campos de texto
        val fondoInicial = binding.etFondoInicial.text.toString().toDoubleOrNull() ?: 0.0
        val dineroContado = binding.etDineroContado.text.toString().toDoubleOrNull() ?: 0.0

        // 9.2. Calcular el Total Esperado
        // (Fondo Inicial + Ventas) - Gastos
        val totalEsperado = (fondoInicial + totalVentas) - totalGastos
        binding.tvTotalEsperadoCorte.text = currencyFormat.format(totalEsperado)

        // 9.3. Calcular la Diferencia
        // Dinero Contado - Total Esperado
        val diferencia = dineroContado - totalEsperado

        // 9.4. Mostrar la Diferencia y darle color
        when {
            diferencia == 0.0 && dineroContado > 0.0 -> {
                // Cuadre perfecto
                binding.tvDiferenciaCorte.text = "$0.00 (Cuadrado)"
                binding.tvDiferenciaCorte.setTextColor(
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                )
            }
            diferencia > 0.0 -> {
                // Sobrante
                binding.tvDiferenciaCorte.text = "${currencyFormat.format(diferencia)} (Sobrante)"
                binding.tvDiferenciaCorte.setTextColor(
                    ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark)
                )
            }
            diferencia < 0.0 -> {
                // Faltante
                binding.tvDiferenciaCorte.text = "${currencyFormat.format(diferencia)} (Faltante)"
                binding.tvDiferenciaCorte.setTextColor(
                    ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark)
                )
            }
            else -> {
                // Estado inicial (todo en 0)
                binding.tvDiferenciaCorte.text = "$0.00"
                binding.tvDiferenciaCorte.setTextColor(
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null // Limpiar la referencia al binding
    }
}