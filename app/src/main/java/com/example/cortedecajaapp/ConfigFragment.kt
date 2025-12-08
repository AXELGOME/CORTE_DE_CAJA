package com.example.cortedecajaapp

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.cortedecajaapp.databinding.FragmentConfigBinding

class ConfigFragment : Fragment() {

    private var _binding: FragmentConfigBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentConfigBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Cargar datos guardados al abrir
        cargarDatos()

        // 2. Guardar datos al presionar el botón
        binding.btnGuardarConfig.setOnClickListener {
            guardarDatos()
        }
    }

    private fun cargarDatos() {
        val prefs = requireActivity().getSharedPreferences("MiNegocioConfig", Context.MODE_PRIVATE)

        binding.etNombreTienda.setText(prefs.getString("nombre_tienda", "Mi Tiendita"))
        binding.etDireccionTienda.setText(prefs.getString("direccion_tienda", ""))

        binding.etBancoNombre.setText(prefs.getString("banco_nombre", ""))
        binding.etBancoCuenta.setText(prefs.getString("banco_cuenta", ""))
        binding.etBancoTitular.setText(prefs.getString("banco_titular", ""))
    }

    private fun guardarDatos() {
        val prefs = requireActivity().getSharedPreferences("MiNegocioConfig", Context.MODE_PRIVATE)
        val editor = prefs.edit()

        editor.putString("nombre_tienda", binding.etNombreTienda.text.toString())
        editor.putString("direccion_tienda", binding.etDireccionTienda.text.toString())
        editor.putString("banco_nombre", binding.etBancoNombre.text.toString())
        editor.putString("banco_cuenta", binding.etBancoCuenta.text.toString())
        editor.putString("banco_titular", binding.etBancoTitular.text.toString())

        editor.apply() // Guardar asíncrono

        Toast.makeText(requireContext(), "✅ Configuración Guardada", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}