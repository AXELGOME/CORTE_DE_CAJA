package com.example.cortedecajaapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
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

        // Inicializar Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Verificar si ya hay sesión iniciada
        if (auth.currentUser != null) {
            irALaTienda("admin")
        }

        // Botón INICIAR SESIÓN
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                loginUsuario(email, password)
            } else {
                Toast.makeText(this, "Llena todos los campos", Toast.LENGTH_SHORT).show()
            }
        }

        // Botón REGISTRARSE
        binding.tvRegistrarse.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                registrarUsuario(email, password)
            } else {
                Toast.makeText(this, "Para registrarte, escribe un correo y contraseña", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loginUsuario(email: String, password: String) {
        cargando(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Login correcto. AHORA BUSCAMOS EL ROL EN FIRESTORE.
                    val userId = auth.currentUser?.uid
                    if (userId != null) {
                        db.collection("usuarios").document(userId).get()
                            .addOnSuccessListener { document ->
                                // Obtenemos el rol (si no existe, asumimos "cliente")
                                val rol = document.getString("rol") ?: "cliente"
                                irALaTienda(rol) // ¡Pasamos el rol a la siguiente pantalla!
                            }
                            .addOnFailureListener {
                                cargando(false)
                                Toast.makeText(this, "Error al obtener perfil", Toast.LENGTH_SHORT).show()
                            }
                    }
                } else {
                    cargando(false)
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun registrarUsuario(email: String, password: String) {
        cargando(true)
        // 1. Crear el usuario en Firebase Auth
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid

                    // 2. Guardar sus datos (Rol) en Firestore
                    val usuarioDatos = hashMapOf(
                        "email" to email,
                        "rol" to "admin" // Por defecto, el primero será admin
                    )

                    if (userId != null) {
                        db.collection("usuarios").document(userId)
                            .set(usuarioDatos)
                            .addOnSuccessListener {
                                cargando(false)
                                Toast.makeText(this, "Cuenta creada. ¡Bienvenido!", Toast.LENGTH_SHORT).show()
                                irALaTienda("admin")
                            }
                            .addOnFailureListener {
                                cargando(false)
                                Toast.makeText(this, "Error al guardar datos", Toast.LENGTH_SHORT).show()
                            }
                    }
                } else {
                    cargando(false)
                    Toast.makeText(this, "Error al registrar: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    // Actualizamos esta función para que reciba el rol
    private fun irALaTienda(rol: String) {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("ROL_USUARIO", rol) // Enviamos el rol como un paquete extra
        startActivity(intent)
        finish()
    }

    private fun cargando(estaCargando: Boolean) {
        if (estaCargando) {
            binding.progressBar.visibility = View.VISIBLE
            binding.btnLogin.isEnabled = false
        } else {
            binding.progressBar.visibility = View.GONE
            binding.btnLogin.isEnabled = true
        }
    }
}