package com.example.pitahaya

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SecondActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var listView: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private var plantas = listOf<Planta>()
    private var loteId: Int = -1
    private val fotosUri = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        db = AppDatabase.getDatabase(this)
        listView = findViewById(R.id.lvPlantas)
        val btnAgregar: Button = findViewById(R.id.btnAgregarPlanta)

        loteId = intent.getIntExtra("LOTE_ID", -1)

        cargarPlantas()

        btnAgregar.setOnClickListener {
            mostrarDialogoAgregarPlanta()
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val planta = plantas[position]
            val intent = Intent(this, ThirdActivity::class.java)
            intent.putExtra("PLANTA_ID", planta.id)
            startActivity(intent)
        }

        // Mantener presionado para editar o eliminar planta
        listView.setOnItemLongClickListener { _, _, position, _ ->
            val planta = plantas[position]
            val opciones = arrayOf("Editar", "Eliminar")
            AlertDialog.Builder(this)
                .setTitle(planta.nombre)
                .setItems(opciones) { dialog, which ->
                    when (which) {
                        0 -> mostrarDialogoEditarPlanta(planta)
                        1 -> eliminarPlanta(planta)
                    }
                }
                .show()
            true
        }
    }

    private fun cargarPlantas() {
        lifecycleScope.launch {
            plantas = db.plantaDao().getPlantasByLote(loteId)
            val nombres = plantas.map { it.nombre }
            adapter = ArrayAdapter(this@SecondActivity, android.R.layout.simple_list_item_1, nombres)
            listView.adapter = adapter
        }
    }

    private fun mostrarDialogoAgregarPlanta() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Agregar Planta")

        val view = layoutInflater.inflate(R.layout.dialog_agregar_planta, null)
        builder.setView(view)

        val etNombre = view.findViewById<EditText>(R.id.etNombre)
        val etDescripcion = view.findViewById<EditText>(R.id.etDescripcion)
        val etNotas = view.findViewById<EditText>(R.id.etNotas)
        val btnSeleccionarFotos = view.findViewById<Button>(R.id.btnSeleccionarFotos)

        btnSeleccionarFotos.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.type = "image/*"
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            startActivityForResult(intent, REQUEST_CODE_SELECT_IMAGES)
        }

        builder.setPositiveButton("Guardar") { _, _ ->
            val nombre = etNombre.text.toString()
            val descripcion = etDescripcion.text.toString()
            val notas = etNotas.text.toString()

            if (nombre.isNotEmpty()) {
                val planta = Planta(nombre = nombre, descripcion = descripcion, notas = notas, loteId = loteId)
                lifecycleScope.launch {
                    val plantaId = db.plantaDao().insert(planta).toInt()
                    fotosUri.forEach { uriStr ->
                        val imagen = Imagen(plantaId = plantaId, uri = uriStr)
                        db.imagenDao().insert(imagen)
                    }
                    cargarPlantas()
                    fotosUri.clear()
                }
            }
        }

        builder.setNegativeButton("Cancelar", null)
        builder.show()
    }

    private fun mostrarDialogoEditarPlanta(planta: Planta) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Editar Planta")

        val view = layoutInflater.inflate(R.layout.dialog_agregar_planta, null)
        builder.setView(view)

        val etNombre = view.findViewById<EditText>(R.id.etNombre)
        val etDescripcion = view.findViewById<EditText>(R.id.etDescripcion)
        val etNotas = view.findViewById<EditText>(R.id.etNotas)
        val btnSeleccionarFotos = view.findViewById<Button>(R.id.btnSeleccionarFotos)

        // Rellenar con los datos existentes
        etNombre.setText(planta.nombre)
        etDescripcion.setText(planta.descripcion)
        etNotas.setText(planta.notas)

        btnSeleccionarFotos.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.type = "image/*"
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            startActivityForResult(intent, REQUEST_CODE_SELECT_IMAGES)
        }

        builder.setPositiveButton("Guardar") { _, _ ->
            val nuevoNombre = etNombre.text.toString()
            val nuevaDescripcion = etDescripcion.text.toString()
            val nuevasNotas = etNotas.text.toString()

            if (nuevoNombre.isNotEmpty()) {
                planta.nombre = nuevoNombre
                planta.descripcion = nuevaDescripcion
                planta.notas = nuevasNotas

                lifecycleScope.launch {
                    db.plantaDao().update(planta)
                    fotosUri.forEach { uriStr ->
                        val imagen = Imagen(plantaId = planta.id, uri = uriStr)
                        db.imagenDao().insert(imagen)
                    }
                    fotosUri.clear()
                    cargarPlantas()
                }
            }
        }

        builder.setNegativeButton("Cancelar", null)
        builder.show()
    }

    private fun eliminarPlanta(planta: Planta) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Planta")
            .setMessage("¿Desea eliminar esta planta?")
            .setPositiveButton("Sí") { _, _ ->
                lifecycleScope.launch {
                    db.plantaDao().delete(planta)
                    cargarPlantas()
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_SELECT_IMAGES && resultCode == RESULT_OK) {
            data?.let {
                val clipData = it.clipData
                if (clipData != null) {
                    for (i in 0 until clipData.itemCount) {
                        val uri = clipData.getItemAt(i).uri
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        fotosUri.add(uri.toString())
                    }
                } else if (it.data != null) {
                    val uri = it.data!!
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    fotosUri.add(uri.toString())
                }
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_SELECT_IMAGES = 1001
    }
}
