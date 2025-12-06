package com.example.cortedecajaapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cortedecajaapp.databinding.FragmentGastosBinding // Importa el ViewBinding de esta pantalla

class GastosFragment : Fragment() {

    // 1. VIEW BINDING
    private var _binding: FragmentGastosBinding? = null
    private val binding get() = _binding!!

    // 2. VIEWMODEL
    // Obtenemos el MISMO ViewModel que usan las otras pantallas
    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    // 3. ADAPTER
    private lateinit var gastosAdapter: GastosAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // 4. INFLAR LA VISTA
        _binding = FragmentGastosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 5. CONFIGURAR EL ADAPTER Y EL RECYCLERVIEW
        gastosAdapter = GastosAdapter()
        binding.rvGastos.adapter = gastosAdapter
        binding.rvGastos.layoutManager = LinearLayoutManager(requireContext())

        // 6. OBSERVAR LOS DATOS (LA MAGIA)
        // Le decimos al ViewModel: "Oye, observa 'gastosDeHoy'.
        // Cada vez que cambien, avísame y dame la nueva lista".
        viewModel.gastosDeHoy.observe(viewLifecycleOwner) { listaDeGastos ->
            // Cuando la lista cambia, se la entregamos al adaptador.
            // .reversed() hace que el gasto MÁS NUEVO aparezca ARRIBA.
            gastosAdapter.submitList(listaDeGastos.reversed())
        }

        // 7. CONFIGURAR EL BOTÓN
        binding.btnAgregarGasto.setOnClickListener {
            agregarNuevoGasto()
        }
    }

    private fun agregarNuevoGasto() {
        // 8. OBTENER DATOS DE LA UI
        val concepto = binding.etConceptoGasto.text.toString()
        val montoStr = binding.etMontoGasto.text.toString()

        // 9. VALIDAR DATOS
        if (concepto.isBlank() || montoStr.isBlank()) {
            Toast.makeText(requireContext(), "Llena todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        val monto = try {
            montoStr.toDouble() // Intentamos convertir el texto a número
        } catch (e: NumberFormatException) {
            Toast.makeText(requireContext(), "El monto no es válido", Toast.LENGTH_SHORT).show()
            null // Si falla, el monto es null
        }

        // 10. INSERTAR EN LA BASE DE DATOS
        if (monto != null) {
            // Si todo está bien, le decimos al ViewModel que inserte el gasto
            viewModel.insertarGasto(concepto, monto)

            // Limpiamos los campos para el siguiente gasto
            binding.etConceptoGasto.text?.clear()
            binding.etMontoGasto.text?.clear()

            Toast.makeText(requireContext(), "$concepto agregado", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Limpiamos la referencia al binding para evitar fugas de memoria
        _binding = null
    }
}