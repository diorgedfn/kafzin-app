package com.kafzin.app

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File

/** Exporta dados em CSV (abre no Excel) ou PDF e abre o compartilhamento (WhatsApp, e-mail...). */
object Exportador {
    private fun arquivo(ctx: Context, nome: String): File {
        val dir = File(ctx.cacheDir, "exports")
        dir.mkdirs()
        return File(dir, nome)
    }

    private fun compartilhar(ctx: Context, f: File, mime: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "Compartilhar"))
    }

    private fun aspas(c: String): String = "\"" + c.replace("\"", "\"\"") + "\""

    fun json(ctx: Context, texto: String, nome: String) {
        val f = arquivo(ctx, nome)
        f.writeText(texto, Charsets.UTF_8)
        compartilhar(ctx, f, "application/json")
    }

    fun limparTodos(ctx: Context) {
        try {
            File(ctx.cacheDir, "exports").listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
            // ignora
        }
    }

    fun csv(ctx: Context, linhas: List<List<String>>, nome: String) {
        val f = arquivo(ctx, nome)
        val txt = linhas.joinToString("\r\n") { l -> l.joinToString(";") { aspas(it) } }
        f.writeText("\uFEFF" + txt, Charsets.UTF_8)
        compartilhar(ctx, f, "text/csv")
    }

    private fun quebrar(linhas: List<String>, max: Int = 90): List<String> {
        val out = mutableListOf<String>()
        for (l in linhas) {
            var resto = l
            if (resto.isEmpty()) {
                out.add("")
                continue
            }
            while (resto.length > max) {
                var corte = resto.lastIndexOf(' ', max)
                if (corte <= 0) corte = max
                out.add(resto.substring(0, corte))
                resto = resto.substring(corte).trimStart()
            }
            out.add(resto)
        }
        return out
    }

    fun pdf(ctx: Context, titulo: String, linhas: List<String>, nome: String) {
        val f = arquivo(ctx, nome)
        val doc = PdfDocument()
        val texto = Paint().apply { textSize = 11f }
        val tit = Paint().apply {
            textSize = 16f
            isFakeBoldText = true
        }
        var numero = 1
        var pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, numero).create())
        var canvas = pagina.canvas
        var y = 50f
        canvas.drawText(titulo, 40f, y, tit)
        y += 28f
        for (l in quebrar(linhas)) {
            if (y > 800f) {
                doc.finishPage(pagina)
                numero++
                pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, numero).create())
                canvas = pagina.canvas
                y = 50f
            }
            canvas.drawText(l, 40f, y, texto)
            y += 15f
        }
        doc.finishPage(pagina)
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        compartilhar(ctx, f, "application/pdf")
    }
}
