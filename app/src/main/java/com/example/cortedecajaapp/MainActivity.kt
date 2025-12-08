package com.example.cortedecajaapp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.NavigationUI
import com.example.cortedecajaapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Instanciamos el ViewModel aquí para escuchar los pedidos
    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((application as CajaApplication).repository)
    }

    // Variable para saber cuántos pedidos teníamos antes (para detectar nuevos)
    private var cantidadPedidosAnterior = 0
    private var esPrimeraCarga = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        // 1. CONFIGURAR CANAL DE NOTIFICACIONES (Obligatorio en Android nuevo)
        crearCanalDeNotificaciones()

        // 2. CONFIGURAR NAVEGACIÓN
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        NavigationUI.setupWithNavController(binding.bottomNavView, navController)

        // 3. OBTENER EL ROL Y CONFIGURAR VISTA
        val rol = intent.getStringExtra("ROL_USUARIO") ?: "cliente"
        configurarMenuPorRol(rol)

        // 4. SI ES EMPLEADO O ADMIN: ESCUCHAR PEDIDOS PARA NOTIFICAR
        if (rol == "empleado" || rol == "admin") {
            viewModel.pedidosPendientes.observe(this) { listaPedidos ->
                val cantidadActual = listaPedidos.size

                // Si hay más pedidos que antes, y no es la primera vez que abrimos la app...
                if (!esPrimeraCarga && cantidadActual > cantidadPedidosAnterior) {
                    lanzarNotificacionPedido()
                }

                cantidadPedidosAnterior = cantidadActual
                esPrimeraCarga = false
            }
        }
    }

    private fun configurarMenuPorRol(rol: String) {
        val menu = binding.bottomNavView.menu
        val navController = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)?.findNavController()

        when (rol) {
            "admin" -> {
                // Admin ve todo
                menu.findItem(R.id.ventasFragment).isVisible = true
                menu.findItem(R.id.pedidosFragment)?.isVisible = true
                menu.findItem(R.id.gastosFragment).isVisible = true
                menu.findItem(R.id.corteFragment).isVisible = true
                menu.findItem(R.id.productosFragment).isVisible = true
                menu.findItem(R.id.reportesFragment)?.isVisible = true

                // NUEVO: Habilitar botón de Ajustes
                menu.findItem(R.id.configFragment)?.isVisible = true
            }

            "cliente" -> {
                // Cliente solo ve Ventas (Menú)
                menu.findItem(R.id.ventasFragment).isVisible = true

                // Ocultar todo lo administrativo
                menu.findItem(R.id.gastosFragment).isVisible = false
                menu.findItem(R.id.corteFragment).isVisible = false
                menu.findItem(R.id.productosFragment).isVisible = false
                menu.findItem(R.id.pedidosFragment)?.isVisible = false
                menu.findItem(R.id.reportesFragment)?.isVisible = false

                navController?.navigate(R.id.ventasFragment)
            }

            "admin" -> {
                // Admin ve todo
            }
        }
    }

    // --- LÓGICA DE NOTIFICACIONES ---

    private fun crearCanalDeNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Pedidos Cocina"
            val descriptionText = "Notificaciones de nuevos pedidos"
            val importance = NotificationManager.IMPORTANCE_HIGH // Importancia Alta para que suene
            val channel = NotificationChannel("CANAL_PEDIDOS", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun lanzarNotificacionPedido() {
        // Verificar permiso en Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                // Si no hay permiso, lo pedimos y salimos (la primera vez no sonará)
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                return
            }
        }

        val builder = NotificationCompat.Builder(this, "CANAL_PEDIDOS")
            .setSmallIcon(R.drawable.ic_ventas) // Asegúrate de tener un icono aquí
            .setContentTitle("¡Nuevo Pedido en Cocina! 🔔")
            .setContentText("Hay una nueva orden esperando preparación.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            notify(1001, builder.build())
        }
    }

    // --- MENÚ SUPERIOR ---
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}