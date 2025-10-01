package com.example.pitahaya

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream

class MainActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var lotesListView: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private var lotes = listOf<Lote>()

    private val REQUEST_CODE_IMPORT_DB = 2001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Mapa Pitahaya"

        db = AppDatabase.getDatabase(this)
        lotesListView = findViewById(R.id.lvLotes)

        cargarLotes()

        // Click normal → abrir SecondActivity
        lotesListView.setOnItemClickListener { _, _, position, _ ->
            val lote = lotes[position]
            val intent = Intent(this, SecondActivity::class.java)
            intent.putExtra("LOTE_ID", lote.id)
            startActivity(intent)
        }

        // Click largo → Editar/Borrar lote
        lotesListView.setOnItemLongClickListener { _, _, position, _ ->
            val lote = lotes[position]
            mostrarDialogoEditarBorrarLote(lote)
            true
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                mostrarMenuConfiguracion(findViewById(R.id.topAppBar))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun mostrarMenuConfiguracion(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.menu_configuracion, popup.menu)

        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_agregar_lote -> {
                    mostrarDialogoAgregarLote()
                    true
                }
                R.id.action_exportar -> {
                    exportDatabase()
                    true
                }
                R.id.action_importar -> {
                    importarDatabase()
                    true
                }
                R.id.action_exportar_pdf -> {
                    exportarListaAPdf()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun cargarLotes() {
        lifecycleScope.launch {
            lotes = db.loteDao().getAll()
            val nombres = lotes.map { it.nombre }
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_1, nombres)
            lotesListView.adapter = adapter
        }

        lifecycleScope.launch {
            val lotesTest = db.loteDao().getAll()
            Toast.makeText(this@MainActivity, "Lotes cargados: ${lotesTest.size}", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarDialogoAgregarLote() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Agregar Lote")
        val input = EditText(this)
        builder.setView(input)

        builder.setPositiveButton("Guardar") { _, _ ->
            val nombre = input.text.toString()
            if (nombre.isNotEmpty()) {
                val lote = Lote(nombre = nombre)
                lifecycleScope.launch {
                    db.loteDao().insert(lote)
                    cargarLotes()
                }
            }
        }
        builder.setNegativeButton("Cancelar", null)
        builder.show()
    }

    private fun mostrarDialogoEditarBorrarLote(lote: Lote) {
        val options = arrayOf("Editar nombre", "Eliminar lote")
        AlertDialog.Builder(this)
            .setTitle("Opciones para '${lote.nombre}'")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> { // Editar
                        val input = EditText(this)
                        input.setText(lote.nombre)
                        AlertDialog.Builder(this)
                            .setTitle("Editar nombre")
                            .setView(input)
                            .setPositiveButton("Guardar") { _, _ ->
                                val nuevoNombre = input.text.toString()
                                if (nuevoNombre.isNotEmpty()) {
                                    lifecycleScope.launch {
                                        db.loteDao().update(lote.copy(nombre = nuevoNombre))
                                        cargarLotes()
                                    }
                                }
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                    1 -> { // Borrar
                        AlertDialog.Builder(this)
                            .setTitle("Eliminar lote")
                            .setMessage("¿Desea eliminar este lote y todas sus plantas e imágenes?")
                            .setPositiveButton("Sí") { _, _ ->
                                lifecycleScope.launch {
                                    val plantas = db.plantaDao().getPlantasByLote(lote.id)
                                    for (planta in plantas) {
                                        val imagenes = db.imagenDao().getFotosByPlanta(planta.id)
                                        for (img in imagenes) {
                                            db.imagenDao().delete(img)
                                        }
                                        db.plantaDao().delete(planta)
                                    }
                                    db.loteDao().delete(lote)
                                    cargarLotes()
                                }
                            }
                            .setNegativeButton("No", null)
                            .show()
                    }
                }
            }
            .show()
    }

    // --- Exportar base de datos ---
    private fun exportDatabase() {
        try {
            val dbFile = getDatabasePath("pitahaya_db")
            if (!dbFile.exists()) {
                Toast.makeText(this, "No se encontró la base de datos", Toast.LENGTH_SHORT).show()
                return
            }
            val exportFile = File(getExternalFilesDir(null), "pitahaya_export.db")
            dbFile.copyTo(exportFile, overwrite = true)

            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.provider",
                exportFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Compartir base de datos"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al exportar la base de datos", Toast.LENGTH_LONG).show()
        }
    }

    // --- Importar base de datos robusta ---
    private fun importarDatabase() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.type = "*/*"
        startActivityForResult(intent, REQUEST_CODE_IMPORT_DB)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_IMPORT_DB && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                try {
                    val inputStream: InputStream? = contentResolver.openInputStream(uri)
                    inputStream?.use { stream ->
                        val dbFile = getDatabasePath("pitahaya_db")
                        stream.copyTo(dbFile.outputStream())

                        // Destruir instancia actual de Room y abrir nueva
                        AppDatabase.destroyInstance()
                        db = AppDatabase.getDatabase(this@MainActivity)

                        lifecycleScope.launch {
                            try {
                                val testLotes = db.loteDao().getAll()
                                Toast.makeText(
                                    this@MainActivity,
                                    "Base de datos importada correctamente. Lotes: ${testLotes.size}",
                                    Toast.LENGTH_SHORT
                                ).show()
                                cargarLotes()
                            } catch (e: Exception) {
                                e.printStackTrace()
                                Toast.makeText(
                                    this@MainActivity,
                                    "El archivo importado no tiene la estructura correcta",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error al importar la base de datos", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // --- Exportar lista a PDF ---
    private fun exportarListaAPdf() {
        lifecycleScope.launch {
            if (lotes.isEmpty()) {
                Toast.makeText(this@MainActivity, "No hay lotes para exportar", Toast.LENGTH_SHORT).show()
                return@launch
            }
            try {
                val pageWidth = 595
                val pageHeight = 842
                val pdfDocument = PdfDocument()
                val paint = Paint().apply { textSize = 14f }

                var pageNumber = 1
                var y = 40

                fun newPage(): PdfDocument.Page {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    val page = pdfDocument.startPage(pageInfo)
                    pageNumber++
                    y = 40
                    page.canvas.drawText("Lista de Lotes", 20f, y.toFloat(), paint)
                    y += 30
                    return page
                }

                var page = newPage()

                for (lote in lotes) {
                    if (y > pageHeight - 50) {
                        pdfDocument.finishPage(page)
                        page = newPage()
                    }
                    page.canvas.drawText("Lote: ${lote.nombre}", 20f, y.toFloat(), paint)
                    y += 25

                    val plantas = db.plantaDao().getPlantasByLote(lote.id)
                    for (planta in plantas) {
                        if (y > pageHeight - 200) {
                            pdfDocument.finishPage(page)
                            page = newPage()
                        }

                        page.canvas.drawText("  Planta: ${planta.nombre}", 40f, y.toFloat(), paint)
                        y += 20
                        planta.descripcion?.let {
                            page.canvas.drawText("    Descripción: $it", 60f, y.toFloat(), paint)
                            y += 20
                        }
                        planta.notas?.let {
                            page.canvas.drawText("    Notas: $it", 60f, y.toFloat(), paint)
                            y += 20
                        }

                        val imagenes = db.imagenDao().getFotosByPlanta(planta.id)
                        for (imagen in imagenes) {
                            if (y > pageHeight - 200) {
                                pdfDocument.finishPage(page)
                                page = newPage()
                            }
                            try {
                                val uri = Uri.parse(imagen.uri)
                                contentResolver.openInputStream(uri)?.use { input ->
                                    val bitmap = BitmapFactory.decodeStream(input)
                                    bitmap?.let {
                                        val maxWidth = 150f
                                        val scaleHeight = (it.height.toFloat() / it.width) * maxWidth
                                        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(it, maxWidth.toInt(), scaleHeight.toInt(), true)
                                        page.canvas.drawBitmap(scaledBitmap, 60f, y.toFloat(), null)
                                        y += scaleHeight.toInt() + 10
                                    } ?: run {
                                        page.canvas.drawText("    Imagen inválida", 60f, y.toFloat(), paint)
                                        y += 20
                                    }
                                } ?: run {
                                    page.canvas.drawText("    Error al abrir imagen", 60f, y.toFloat(), paint)
                                    y += 20
                                }
                            } catch (e: Exception) {
                                page.canvas.drawText("    Error al abrir imagen", 60f, y.toFloat(), paint)
                                y += 20
                            }
                        }
                        y += 10
                    }
                    y += 15
                }

                pdfDocument.finishPage(page)

                val pdfFile = File(getExternalFilesDir(null), "lotes.pdf")
                pdfDocument.writeTo(pdfFile.outputStream())
                pdfDocument.close()

                val uri = FileProvider.getUriForFile(
                    this@MainActivity,
                    "${packageName}.provider",
                    pdfFile
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Compartir PDF"))

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@MainActivity, "Error al generar PDF", Toast.LENGTH_LONG).show()
            }
        }
    }
}
