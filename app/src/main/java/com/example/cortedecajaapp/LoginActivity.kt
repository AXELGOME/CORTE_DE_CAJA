package com.example.cortedecajaapp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.cortedecajaapp.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser != null) {
            checkUserRole(auth.currentUser!!.uid)
        }

        binding.btnLoginStaff.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()
            if (email.isNotEmpty() && password.isNotEmpty()) {
                loginPersonal(email, password)
            } else {
                Toast.makeText(this, "Ingresa correo y contraseña", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSoyCliente.setOnClickListener {
            mostrarDialogoCliente()
        }
    }

    private fun loginPersonal(email: String, password: String) {
        cargando(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid
                    if (userId != null) checkUserRole(userId)
                } else {
                    cargando(false)
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun checkUserRole(userId: String) {
        db.collection("usuarios").document(userId).get()
            .addOnSuccessListener { document ->
                val rol = document.getString("rol") ?: "empleado"
                irALaTienda(rol, null, null)
            }
            .addOnFailureListener {
                cargando(false)
                Toast.makeText(this, "Error de conexión", Toast.LENGTH_SHORT).show()
            }
    }

    private fun mostrarDialogoCliente() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Bienvenido Cliente")
        builder.setMessage("Ingresa tus datos para tu turno:")

        val view = LayoutInflater.from(this).inflate(R.layout.dialog_datos_cliente, null)
        val etNombre = view.findViewById<EditText>(R.id.etClienteNombre)
        val etTelefono = view.findViewById<EditText>(R.id.etClienteTelefono)

        builder.setView(view)
        builder.setPositiveButton("Comenzar Pedido") { _, _ ->
            val nombre = etNombre.text.toString()
            val telefono = etTelefono.text.toString()
            if (nombre.isNotBlank() && telefono.isNotBlank()) {
                irALaTienda("cliente", nombre, telefono)
            } else {
                Toast.makeText(this, "Debes poner tu nombre y teléfono", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancelar", null)
        builder.show()
    }

    private fun irALaTienda(rol: String, nombreCliente: String?, telefonoCliente: String?) {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("ROL_USUARIO", rol)
        if (nombreCliente != null) {
            intent.putExtra("CLIENTE_NOMBRE", nombreCliente)
            intent.putExtra("CLIENTE_TELEFONO", telefonoCliente)
        }
        startActivity(intent)
        finish()
    }

    private fun cargando(estaCargando: Boolean) {
        binding.progressBar.visibility = if (estaCargando) View.VISIBLE else View.GONE
        binding.btnLoginStaff.isEnabled = !estaCargando
        binding.btnSoyCliente.isEnabled = !estaCargando
    }
}