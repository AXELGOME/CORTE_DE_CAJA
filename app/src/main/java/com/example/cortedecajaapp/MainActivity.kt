package com.example.cortedecajaapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import com.example.cortedecajaapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- NUEVO: ACTIVAR LA BARRA SUPERIOR ---
        // Esta línea es OBLIGATORIA para que se vea el menú de 3 puntos (Cerrar Sesión)
        setSupportActionBar(binding.toolbar)

        // 1. CONFIGURAR NAVEGACIÓN
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        NavigationUI.setupWithNavController(binding.bottomNavView, navController)

        // 2. RECIBIR EL ROL
        val rol = intent.getStringExtra("ROL_USUARIO") ?: "cliente"

        // 3. APLICAR PERMISOS (Ocultar pestañas según el rol)
        val menu = binding.bottomNavView.menu

        when (rol) {
            "empleado" -> {
                // Empleado: Vende y Gasta. NO ve Corte ni edita Productos.
                menu.findItem(R.id.corteFragment).isVisible = false
                menu.findItem(R.id.productosFragment).isVisible = false
            }

            "cliente" -> {
                // Cliente: Solo ve Productos (como menú). NO vende, NO gasta, NO corte.
                menu.findItem(R.id.ventasFragment).isVisible = false
                menu.findItem(R.id.gastosFragment).isVisible = false
                menu.findItem(R.id.corteFragment).isVisible = false

                // Forzamos que inicie en la pantalla de Productos (ya que Ventas está oculta)
                navController.navigate(R.id.productosFragment)
            }

            "admin" -> {
                // Admin: Ve todo. No ocultamos nada.
            }
        }
    }

    // --- MENÚ DE OPCIONES (Cerrar Sesión) ---

    // 1. Mostrar el menú arriba a la derecha (inflar menu_main.xml)
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    // 2. Qué hacer cuando tocan una opción del menú
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            cerrarSesion()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // 3. Lógica para salir
    private fun cerrarSesion() {
        // A. Cerrar sesión en Firebase
        FirebaseAuth.getInstance().signOut()

        // B. Volver a la pantalla de Login
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)

        // C. Cerrar esta pantalla para que no puedan volver atrás
        finish()
    }
}