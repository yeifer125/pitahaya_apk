package com.example.pitahaya

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class ThirdActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private var plantaId: Int = -1
    private lateinit var imagenAdapter: ImagenAdapter
    private val listaFotos = mutableListOf<String>()

    private lateinit var rvFotos: RecyclerView
    private lateinit var etNuevaNota: EditText
    private lateinit var btnAgregarNota: Button
    private lateinit var llNotas: LinearLayout

    private val PICK_IMAGE_REQUEST = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_third)

        db = AppDatabase.getDatabase(this)
        plantaId = intent.getIntExtra("PLANTA_ID", -1)
        if (plantaId < 0) {
            finish()
            return
        }

        val tvNombre: TextView = findViewById(R.id.tvNombre)
        val tvDescripcion: TextView = findViewById(R.id.tvDescripcion)
        rvFotos = findViewById(R.id.rvFotos)
        etNuevaNota = findViewById(R.id.etNuevaNota)
        btnAgregarNota = findViewById(R.id.btnAgregarNota)
        llNotas = findViewById(R.id.llNotas)

        // Configuración del RecyclerView
        rvFotos.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        imagenAdapter = ImagenAdapter(listaFotos) { position ->
            eliminarFoto(position)
        }
        rvFotos.adapter = imagenAdapter

        // Cargar datos de planta
        lifecycleScope.launch {
            val planta = db.plantaDao().getPlantaById(plantaId)
            planta?.let {
                tvNombre.text = it.nombre
                tvDescripcion.text = it.descripcion ?: ""

                // Cargar fotos
                val fotos = db.imagenDao().getFotosByPlanta(plantaId)
                listaFotos.clear()
                listaFotos.addAll(fotos.map { foto -> foto.uri })
                imagenAdapter.notifyDataSetChanged()

                // Mostrar notas (la inicial y las nuevas)
                mostrarNotas(it.notas ?: "")
            }
        }

        // Agregar nueva nota
        btnAgregarNota.setOnClickListener {
            val nuevaNota = etNuevaNota.text.toString().trim()
            if (nuevaNota.isNotEmpty()) {
                lifecycleScope.launch {
                    val planta = db.plantaDao().getPlantaById(plantaId)
                    planta?.let {
                        val notasActualizadas =
                            if (it.notas.isNullOrEmpty()) nuevaNota
                            else "${it.notas}\n- $nuevaNota"
                        it.notas = notasActualizadas
                        db.plantaDao().update(it)

                        etNuevaNota.text.clear()
                        mostrarNotas(notasActualizadas)
                    }
                }
            }
        }

        // Agregar nueva foto
        val btnAgregarFoto: Button = findViewById(R.id.btnAgregarFoto)
        btnAgregarFoto.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.type = "image/*"
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }
    }

    private fun mostrarNotas(notas: String) {
        llNotas.removeAllViews()
        if (notas.isNotEmpty()) {
            val notasSeparadas = notas.split("\n")
            for (nota in notasSeparadas) {
                val tv = TextView(this)
                tv.text = nota
                llNotas.addView(tv)
            }
        }
    }

    private fun eliminarFoto(position: Int) {
        val fotoUri = listaFotos[position]
        AlertDialog.Builder(this)
            .setTitle("Eliminar foto")
            .setMessage("¿Desea eliminar esta foto?")
            .setPositiveButton("Sí") { _, _ ->
                lifecycleScope.launch {
                    val foto = db.imagenDao().getFotosByPlanta(plantaId)
                        .firstOrNull { it.uri == fotoUri }
                    foto?.let {
                        db.imagenDao().delete(it)
                        listaFotos.removeAt(position)
                        imagenAdapter.notifyDataSetChanged()
                    }
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {

            data?.let {
                val uris = mutableListOf<Uri>()
                // Multiples imágenes
                if (it.clipData != null) {
                    for (i in 0 until it.clipData!!.itemCount) {
                        uris.add(it.clipData!!.getItemAt(i).uri)
                    }
                } else if (it.data != null) {
                    uris.add(it.data!!)
                }

                for (uri in uris) {
                    try {
                        // Tomar permiso persistente para que se pueda usar en PDF
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )

                        lifecycleScope.launch {
                            db.imagenDao().insert(Imagen(plantaId = plantaId, uri = uri.toString()))
                            listaFotos.add(uri.toString())
                            imagenAdapter.notifyDataSetChanged()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this, "Error al agregar imagen", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
