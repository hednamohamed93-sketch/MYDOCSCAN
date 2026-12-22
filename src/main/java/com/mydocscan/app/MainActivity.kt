package com.mydocscan.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val green = 0xFF20C879.toInt()
    private val bg = 0xFF0B100D.toInt()
    private val card = 0xFF151E18.toInt()
    private val textColor = 0xFFF4FFF7.toInt()
    private val pages = mutableListOf<Bitmap>()
    private lateinit var root: LinearLayout
    private lateinit var list: LinearLayout
    private val docsDir by lazy { File(filesDir, "documents").apply { mkdirs() } }
    private val cameraCode = 41
    private val galleryCode = 42

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun base(): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 18)
            setBackgroundColor(bg)
        }
        return root
    }

    private fun label(s: String, size: Float = 16f): TextView =
        TextView(this).apply { text = s; textSize = size; setTextColor(textColor); setPadding(0, 8, 0, 8) }

    private fun button(s: String, action: () -> Unit): Button =
        Button(this).apply {
            text = s; setTextColor(0xFF07120B.toInt()); setBackgroundColor(green)
            textSize = 15f; isAllCaps = false; setOnClickListener { action() }
        }

    private fun add(v: View, top: Int = 8) {
        root.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = top })
    }

    private fun showHome() {
        base()
        add(label("MYDOCSCAN", 28f), 4)
        add(label("Vos documents, simplement.", 14f), 0)
        add(button("＋  Scanner avec la caméra") { takePhoto() }, 24)
        add(button("▣  Importer des images") { pickImages() }, 10)
        add(label("MES DOCUMENTS", 13f), 24)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(list, 0)
        refreshDocs()
        setContentView(root)
    }

    private fun takePhoto() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) startActivityForResult(intent, cameraCode)
        else toast("Caméra indisponible")
    }

    private fun pickImages() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"; putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true); addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(i, galleryCode)
    }

    @Deprecated("Legacy result API kept for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        if (requestCode == cameraCode) {
            val bmp = data.extras?.get("data") as? Bitmap
            if (bmp != null) pages.add(bmp)
        } else if (requestCode == galleryCode) {
            val clip = data.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) loadUri(clip.getItemAt(i).uri)
            } else data.data?.let { loadUri(it) }
        }
        if (pages.isNotEmpty()) showEditor()
    }

    private fun loadUri(uri: Uri) {
        try { contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it)?.let(pages::add) } }
        catch (_: Exception) { toast("Impossible d'ouvrir cette image") }
    }

    private fun showEditor() {
        base()
        add(label("Nouveau document", 25f))
        add(label("${pages.size} page(s) sélectionnée(s)"))
        add(button("＋ Ajouter une page (caméra)") { takePhoto() }, 16)
        add(button("＋ Importer d'autres images") { pickImages() })
        add(button("↻ Tourner la dernière page") {
            if (pages.isNotEmpty()) {
                val m = android.graphics.Matrix().apply { postRotate(90f) }
                val old = pages.removeAt(pages.lastIndex)
                pages.add(Bitmap.createBitmap(old, 0, 0, old.width, old.height, m, true))
                showEditor()
            }
        })
        add(button("Supprimer la dernière page") { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex); showEditor() })
        add(button("Enregistrer en PDF") { savePdf() }, 24)
        add(button("Annuler") { pages.clear(); showHome() }, 8)
        setContentView(root)
    }

    private fun savePdf() {
        if (pages.isEmpty()) { toast("Ajoute au moins une page"); return }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        val file = File(docsDir, "Document_$stamp.pdf")
        try {
            val pdf = PdfDocument()
            pages.forEachIndexed { index, bitmap ->
                val w = 595; val h = 842
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, index + 1).create())
                val canvas = page.canvas
                val scale = minOf(w.toFloat() / bitmap.width, h.toFloat() / bitmap.height)
                val bw = bitmap.width * scale; val bh = bitmap.height * scale
                val left = (w - bw) / 2f; val top = (h - bh) / 2f
                canvas.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + bw, top + bh), Paint(Paint.ANTI_ALIAS_FLAG))
                pdf.finishPage(page)
            }
            FileOutputStream(file).use { pdf.writeTo(it) }; pdf.close()
            pages.clear()
            toast("PDF enregistré")
            showHome()
        } catch (e: Exception) { toast("Erreur PDF : ${e.message}") }
    }

    private fun refreshDocs() {
        list.removeAllViews()
        val files = docsDir.listFiles()?.filter { it.extension.equals("pdf", true) }?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) list.addView(label("Aucun document pour le moment.", 14f))
        files.forEach { f ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(14, 8, 14, 8); setBackgroundColor(card)
            }
            row.addView(label(f.name, 15f))
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
            actions.addView(Button(this).apply { text = "Partager"; isAllCaps = false; setOnClickListener { share(f) } })
            actions.addView(Button(this).apply { text = "Renommer"; isAllCaps = false; setOnClickListener { rename(f) } })
            actions.addView(Button(this).apply { text = "Supprimer"; isAllCaps = false; setOnClickListener { f.delete(); refreshDocs() } })
            row.addView(actions)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
        }
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "Partager le PDF"))
    }

    private fun rename(file: File) {
        val input = EditText(this).apply { setText(file.nameWithoutExtension) }
        android.app.AlertDialog.Builder(this).setTitle("Renommer le document").setView(input)
            .setPositiveButton("Enregistrer") { _, _ ->
                val name = input.text.toString().trim().replace(Regex("[^A-Za-z0-9 _-]"), "")
                if (name.isNotBlank()) file.renameTo(File(docsDir, "$name.pdf"))
                refreshDocs()
            }.setNegativeButton("Annuler", null).show()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
