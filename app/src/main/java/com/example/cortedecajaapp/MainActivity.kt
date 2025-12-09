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
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.NavigationUI
import com.example.cortedecajaapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((application as CajaApplication).repository)
    }

    private var cantidadPedidosAnterior = 0
    private var esPrimeraCarga = true

    // Lanzador para pedir permiso de notificación (Android 13+)
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (!isGranted) {
            Toast.makeText(this, "Sin permiso no escucharás los pedidos", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        // 1. Configurar Navegación
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        NavigationUI.setupWithNavController(binding.bottomNavView, navController)

        // 2. Configurar Menú por Rol
        val rol = intent.getStringExtra("ROL_USUARIO") ?: "cliente"
        configurarMenuPorRol(rol)

        // 3. Configurar Notificaciones
        crearCanalDeNotificaciones()

        // Si es personal del negocio, pedimos permiso y escuchamos pedidos
        if (rol == "empleado" || rol == "admin") {

            // ¡ESTO ES LO NUEVO! Pedir permiso apenas arranca la app
            pedirPermisoAlIniciar()

            viewModel.pedidosPendientes.observe(this) { listaPedidos ->
                val cantidadActual = listaPedidos.size

                // Si hay nuevos pedidos (y no es la primera carga), notificar
                if (!esPrimeraCarga && cantidadActual > cantidadPedidosAnterior) {
                    lanzarNotificacionPedido()
                }

                cantidadPedidosAnterior = cantidadActual
                esPrimeraCarga = false
            }
        }
    }

    private fun pedirPermisoAlIniciar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED) {
                // Si no tenemos permiso, lanzamos la ventanita AHORA
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // --- MENÚ INFERIOR (5 Botones) ---
    private fun configurarMenuPorRol(rol: String) {
        val menu = binding.bottomNavView.menu

        // Ocultar todo primero
        menu.findItem(R.id.ventasFragment).isVisible = false
        menu.findItem(R.id.pedidosFragment).isVisible = false
        menu.findItem(R.id.gastosFragment).isVisible = false
        menu.findItem(R.id.corteFragment).isVisible = false
        menu.findItem(R.id.productosFragment).isVisible = false

        when (rol) {
            "admin" -> {
                menu.findItem(R.id.ventasFragment).isVisible = true
                menu.findItem(R.id.pedidosFragment).isVisible = true
                menu.findItem(R.id.gastosFragment).isVisible = true
                menu.findItem(R.id.corteFragment).isVisible = true
                menu.findItem(R.id.productosFragment).isVisible = true
            }
            "empleado" -> {
                menu.findItem(R.id.ventasFragment).isVisible = true
                menu.findItem(R.id.pedidosFragment).isVisible = true
            }
            "cliente" -> {
                menu.findItem(R.id.ventasFragment).isVisible = true
            }
        }
    }

    // --- MENÚ SUPERIOR (Reportes y Ajustes) ---
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        val rol = intent.getStringExtra("ROL_USUARIO")
        if (rol != "admin") {
            menu?.findItem(R.id.action_reportes)?.isVisible = false
            menu?.findItem(R.id.action_config)?.isVisible = false
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val navController = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)?.findNavController()
        return when (item.itemId) {
            R.id.action_reportes -> { navController?.navigate(R.id.reportesFragment); true }
            R.id.action_config -> { navController?.navigate(R.id.configFragment); true }
            R.id.action_logout -> {
                FirebaseAuth.getInstance().signOut()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun crearCanalDeNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("CANAL_PEDIDOS", "Pedidos Cocina", NotificationManager.IMPORTANCE_HIGH)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun lanzarNotificacionPedido() {
        // Verificar permiso antes de enviar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        }

        try {
            val builder = NotificationCompat.Builder(this, "CANAL_PEDIDOS")
                .setSmallIcon(R.drawable.ic_ventas)
                .setContentTitle("¡Nuevo Pedido Recibido! 🔔")
                .setContentText("Revisa la lista de pendientes.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            NotificationManagerCompat.from(this).notify(1001, builder.build())
        } catch (e: Exception) { e.printStackTrace() }
    }
}