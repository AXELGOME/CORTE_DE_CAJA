package com.example.cortedecajaapp

import android.app.DatePickerDialog
import android.content.ContentValues
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.cortedecajaapp.databinding.FragmentReportesBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

class ReportesFragment : Fragment() {

    private var _binding: FragmentReportesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CajaViewModel by viewModels {
        CajaViewModelFactory((activity?.application as CajaApplication).repository)
    }

    private var fechaInicio: Long = getInicioDia(System.currentTimeMillis())
    private var fechaFin: Long = getFinDia(System.currentTimeMillis())

    private var listaVentas: List<Venta> = emptyList()
    private var listaGastos: List<Gasto> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReportesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarBotonesFecha()

        binding.btnBuscarReporte.setOnClickListener {
            viewModel.establecerRangoFechas(fechaInicio, fechaFin)
            Toast.makeText(requireContext(), "Actualizando...", Toast.LENGTH_SHORT).show()
        }

        binding.btnGenerarPDF.setOnClickListener {
            // Permitimos generar PDF incluso si está vacío para ver el formato
            generarPDFNativo()
        }

        viewModel.ventasPorRango.observe(viewLifecycleOwner) { v ->
            listaVentas = v
            actualizarTextos()
        }
        viewModel.gastosPorRango.observe(viewLifecycleOwner) { g ->
            listaGastos = g
            actualizarTextos()
        }

        viewModel.establecerRangoFechas(fechaInicio, fechaFin)
    }

    private fun actualizarTextos() {
        val totalV = listaVentas.sumOf { it.total }
        val totalG = listaGastos.sumOf { it.monto }
        val utilidad = totalV - totalG

        binding.tvResumenRango.text = "Ingresos: $${String.format("%.2f", totalV)}"
        binding.tvGastosRango.text = "Gastos: $${String.format("%.2f", totalG)}"
        binding.tvUtilidadRango.text = "Utilidad: $${String.format("%.2f", utilidad)}"

        val color = if(utilidad >= 0) Color.parseColor("#4CAF50") else Color.RED
        binding.tvUtilidadRango.setTextColor(color)
    }

    // ========================================================================
    // GENERADOR PDF (BLINDADO CONTRA ERRORES)
    // ========================================================================
    private fun generarPDFNativo() {
        val loading = AlertDialog.Builder(requireContext())
            .setTitle("Generando PDF...")
            .setMessage("Por favor espera...")
            .setCancelable(false)
            .create()
        loading.show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
                val paint = Paint()
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                val fechaHoy = sdf.format(Date())

                // ---------------- PÁGINA 1: RESUMEN Y BALANCE ----------------
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas

                dibujarEncabezado(canvas, paint, "REPORTE FINANCIERO", fechaHoy)

                val totalV = listaVentas.sumOf { it.total }
                val totalG = listaGastos.sumOf { it.monto }
                val utilidad = totalV - totalG

                dibujarTablaResumen(canvas, paint, 120f, totalV, totalG, utilidad)

                // Gráfica Balance
                paint.color = Color.BLACK
                paint.textSize = 14f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("BALANCE GENERAL", 297f, 280f, paint)

                val datosBalance = mapOf("Ingresos" to totalV.toFloat(), "Gastos" to totalG.toFloat())
                dibujarBarrasSegura(canvas, paint, datosBalance, 100f, 300f, 400f, 200f, true)

                pdfDocument.finishPage(page)

                // ---------------- PÁGINA 2: TENDENCIA ----------------
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                dibujarEncabezado(canvas, paint, "TENDENCIA DE VENTAS", "")

                val ventasDia = listaVentas.groupBy { SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(it.fecha)) }
                    .mapValues { it.value.sumOf { v -> v.total }.toFloat() }

                dibujarBarrasSegura(canvas, paint, ventasDia, 50f, 150f, 500f, 300f, false)
                pdfDocument.finishPage(page)

                // ---------------- PÁGINA 3: VENDEDORES ----------------
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                dibujarEncabezado(canvas, paint, "RENDIMIENTO VENDEDORES", "")

                val ventasVend = listaVentas.groupBy {
                    if(it.vendedor.contains("@")) it.vendedor.split("@")[0] else it.vendedor
                }.mapValues { it.value.sumOf { v -> v.total }.toFloat() }

                dibujarPastelSeguro(canvas, paint, ventasVend, 297f, 300f, 130f)
                pdfDocument.finishPage(page)

                // ---------------- PÁGINA 4: LISTA ----------------
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                dibujarEncabezado(canvas, paint, "DETALLE DE MOVIMIENTOS", "")

                var yPos = 120f
                paint.textSize = 10f
                paint.color = Color.DKGRAY
                paint.textAlign = Paint.Align.LEFT

                canvas.drawText("FECHA", 50f, yPos, paint)
                canvas.drawText("MÉTODO", 150f, yPos, paint)
                canvas.drawText("MONTO", 300f, yPos, paint)
                canvas.drawText("VENDEDOR", 400f, yPos, paint)
                paint.strokeWidth = 1f
                canvas.drawLine(50f, yPos+5f, 550f, yPos+5f, paint)
                yPos += 20f

                val sdfHora = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                paint.color = Color.BLACK

                if (listaVentas.isEmpty()) {
                    canvas.drawText("No hay movimientos registrados en este periodo.", 50f, yPos + 20f, paint)
                } else {
                    listaVentas.take(35).forEach { v ->
                        canvas.drawText(sdfHora.format(v.fecha), 50f, yPos, paint)
                        canvas.drawText(v.metodoPago, 150f, yPos, paint)
                        canvas.drawText("$${v.total}", 300f, yPos, paint)
                        val vend = if(v.vendedor.contains("@")) v.vendedor.split("@")[0] else v.vendedor
                        canvas.drawText(vend, 400f, yPos, paint)
                        yPos += 15f
                    }
                }
                pdfDocument.finishPage(page)

                guardarArchivo(pdfDocument)
                CoroutineScope(Dispatchers.Main).launch { loading.dismiss() }

            } catch (e: Exception) {
                e.printStackTrace()
                CoroutineScope(Dispatchers.Main).launch {
                    loading.dismiss()
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // ========================================================================
    // FUNCIONES DE DIBUJO "A PRUEBA DE FALLOS" (SAFE MATH)
    // ========================================================================

    private fun dibujarBarrasSegura(c: Canvas, p: Paint, datos: Map<String, Float>, x: Float, y: Float, w: Float, h: Float, esBalance: Boolean) {
        // Marco y Ejes
        p.color = Color.DKGRAY
        p.strokeWidth = 2f
        c.drawLine(x, y + h, x + w, y + h, p) // Eje X
        c.drawLine(x, y, x, y + h, p) // Eje Y

        if (datos.isEmpty()) {
            p.textSize = 12f
            p.textAlign = Paint.Align.CENTER
            c.drawText("(Sin datos para graficar)", x + w/2, y + h/2, p)
            p.textAlign = Paint.Align.LEFT
            return
        }

        // SEGURIDAD: Evitar que maxVal sea 0
        val maxValRaw = datos.values.maxOrNull() ?: 0f
        val maxVal = if (maxValRaw == 0f) 1f else maxValRaw

        val numBarras = datos.size
        // Ancho seguro
        val anchoDisponible = w - 40f
        val anchoBarra = (anchoDisponible / numBarras) * 0.5f
        val espacio = (anchoDisponible / numBarras) * 0.5f

        var currentX = x + 20f

        datos.forEach { (label, valor) ->
            // Cálculo seguro de altura
            val alturaBarra = (valor / maxVal) * (h - 40)

            p.style = Paint.Style.FILL
            if (esBalance) {
                p.color = if (label == "Ingresos") Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
            } else {
                p.color = Color.parseColor("#1976D2")
            }

            // Dibujar Barra
            c.drawRect(currentX, (y + h) - alturaBarra, currentX + anchoBarra, y + h, p)

            // Valores
            p.color = Color.BLACK
            p.textSize = 10f
            p.textAlign = Paint.Align.CENTER
            c.drawText("$${valor.toInt()}", currentX + (anchoBarra / 2), (y + h) - alturaBarra - 5, p)

            // Etiqueta
            val labelCorto = if(label.length > 10) label.substring(0,8)+".." else label
            c.drawText(labelCorto, currentX + (anchoBarra / 2), y + h + 15, p)

            currentX += anchoBarra + espacio
        }
        p.textAlign = Paint.Align.LEFT
    }

    private fun dibujarPastelSeguro(c: Canvas, p: Paint, datos: Map<String, Float>, cx: Float, cy: Float, radio: Float) {
        val total = datos.values.sum()

        // SEGURIDAD: Si total es 0, dibujar círculo gris vacío
        if (total == 0f) {
            p.style = Paint.Style.STROKE
            p.color = Color.LTGRAY
            c.drawCircle(cx, cy, radio, p)
            p.style = Paint.Style.FILL
            p.textAlign = Paint.Align.CENTER
            p.textSize = 12f
            c.drawText("(Sin datos)", cx, cy, p)
            p.textAlign = Paint.Align.LEFT
            return
        }

        var anguloInicio = 0f
        val colores = listOf("#FFC107", "#2196F3", "#8BC34A", "#9C27B0", "#FF5722")
        var indexColor = 0

        val rect = RectF(cx - radio, cy - radio, cx + radio, cy + radio)
        var legendY = cy + radio + 30f // Leyenda abajo

        datos.forEach { (label, valor) ->
            val anguloBarrido = (valor / total) * 360f

            p.style = Paint.Style.FILL
            p.color = Color.parseColor(colores[indexColor % colores.size])
            c.drawArc(rect, anguloInicio, anguloBarrido, true, p)

            // Leyenda
            c.drawRect(cx - 100f, legendY, cx - 80f, legendY + 15f, p)

            p.color = Color.BLACK
            p.textSize = 12f
            p.textAlign = Paint.Align.LEFT
            val porcentaje = (valor / total * 100).toInt()
            c.drawText("$label: $${valor.toInt()} ($porcentaje%)", cx - 70f, legendY + 12f, p)

            anguloInicio += anguloBarrido
            legendY += 20f
            indexColor++
        }
    }

    private fun dibujarTablaResumen(c: Canvas, p: Paint, y: Float, v: Double, g: Double, u: Double) {
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1f
        p.color = Color.GRAY
        c.drawRect(50f, y, 545f, y + 90f, p)

        p.style = Paint.Style.FILL
        p.color = Color.BLACK
        p.textSize = 12f

        c.drawText("Ingresos Totales:", 70f, y + 30f, p)
        p.textAlign = Paint.Align.RIGHT
        p.isFakeBoldText = true
        c.drawText("$${String.format("%.2f", v)}", 200f, y + 30f, p)

        p.textAlign = Paint.Align.LEFT
        p.isFakeBoldText = false
        c.drawText("Gastos Operativos:", 70f, y + 60f, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText("$${String.format("%.2f", g)}", 200f, y + 60f, p)

        p.textAlign = Paint.Align.CENTER
        p.textSize = 14f
        p.isFakeBoldText = true
        c.drawText("UTILIDAD NETA", 400f, y + 35f, p)

        p.textSize = 18f
        p.color = if (u >= 0) Color.parseColor("#2E7D32") else Color.RED
        c.drawText("$${String.format("%.2f", u)}", 400f, y + 65f, p)

        p.textAlign = Paint.Align.LEFT
    }

    private fun dibujarEncabezado(canvas: Canvas, paint: Paint, titulo: String, fecha: String) {
        paint.color = Color.BLACK
        paint.textSize = 22f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(titulo, 297f, 60f, paint)

        if (fecha.isNotEmpty()) {
            paint.textSize = 10f
            paint.isFakeBoldText = false
            canvas.drawText("Fecha de emisión: $fecha", 297f, 80f, paint)
        }
        paint.textAlign = Paint.Align.LEFT
    }

    private fun guardarArchivo(pdfDocument: PdfDocument) {
        val nombreArchivo = "Reporte_${SimpleDateFormat("dd-MM-yyyy_HHmm", Locale.getDefault()).format(Date())}.pdf"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, nombreArchivo)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = requireContext().contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        if (uri != null) {
            val outputStream = requireContext().contentResolver.openOutputStream(uri)
            pdfDocument.writeTo(outputStream)
            outputStream?.close()
            pdfDocument.close()

            CoroutineScope(Dispatchers.Main).launch {
                AlertDialog.Builder(requireContext())
                    .setTitle("✅ Reporte Exitoso")
                    .setMessage("Guardado en Descargas:\n$nombreArchivo")
                    .setPositiveButton("Ok", null).show()
            }
        }
    }

    private fun configurarBotonesFecha() {
        val c = Calendar.getInstance(); val f = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        binding.btnFechaInicio.setOnClickListener { DatePickerDialog(requireContext(), { _, y, m, d -> c.set(y,m,d); fechaInicio=getInicioDia(c.timeInMillis); binding.btnFechaInicio.text=f.format(c.time)}, c.get(1), c.get(2), c.get(5)).show() }
        binding.btnFechaFin.setOnClickListener { DatePickerDialog(requireContext(), { _, y, m, d -> c.set(y,m,d); fechaFin=getFinDia(c.timeInMillis); binding.btnFechaFin.text=f.format(c.time)}, c.get(1), c.get(2), c.get(5)).show() }
    }
    private fun getInicioDia(t: Long): Long { val c = Calendar.getInstance(); c.timeInMillis = t; c.set(11,0); c.set(12,0); c.set(13,0); return c.timeInMillis }
    private fun getFinDia(t: Long): Long { val c = Calendar.getInstance(); c.timeInMillis = t; c.set(11,23); c.set(12,59); c.set(13,59); return c.timeInMillis }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}