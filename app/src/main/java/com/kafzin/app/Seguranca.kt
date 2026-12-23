package com.kafzin.app

import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.security.KeyStore
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Criptografia em repouso: AES-256-GCM com chave guardada no Android Keystore (não sai do aparelho). */
object Cofre {
    const val PREFIXO = "KZ1:"
    private const val ALIAS = "kafzin_dados_v1"

    private fun chave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        val existente = ks.getKey(ALIAS, null)
        if (existente is SecretKey) return existente
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun cifrar(texto: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, chave())
        val iv = c.iv
        val dados = c.doFinal(texto.toByteArray(Charsets.UTF_8))
        return PREFIXO + Base64.encodeToString(iv + dados, Base64.NO_WRAP)
    }

    /** Se o conteúdo não tiver o prefixo, é um arquivo antigo, sem criptografia: devolve como está. */
    fun decifrar(conteudo: String): String {
        if (!conteudo.startsWith(PREFIXO)) return conteudo
        val bytes = Base64.decode(conteudo.removePrefix(PREFIXO), Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val dados = bytes.copyOfRange(12, bytes.size)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(128, iv))
        return String(c.doFinal(dados), Charsets.UTF_8)
    }

    fun removerChave() {
        try {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            ks.deleteEntry(ALIAS)
        } catch (e: Exception) {
            // sem chave: nada a remover
        }
    }
}

/** Estado de segurança da sessão (bloqueio do app). */
object Seguranca {
    var bloqueado by mutableStateOf(false)

    fun dispositivoSeguro(ctx: Context): Boolean =
        try {
            (ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure
        } catch (e: Exception) {
            false
        }

    /** Remove arquivos temporários de exportação com mais de uma hora. */
    fun limparExportacoesAntigas(ctx: Context) {
        try {
            val limite = System.currentTimeMillis() - 60 * 60 * 1000L
            File(ctx.cacheDir, "exports").listFiles()?.forEach { if (it.lastModified() < limite) it.delete() }
        } catch (e: Exception) {
            // ignora
        }
    }
}

/** Lê a resposta de uma conexão com limite de tamanho (protege contra respostas gigantes). */
fun lerLimitado(c: HttpURLConnection, maxBytes: Int): String {
    c.inputStream.use { ins ->
        val saida = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = ins.read(buf)
            if (n < 0) break
            total += n
            if (total > maxBytes) throw IOException("Resposta maior que o limite")
            saida.write(buf, 0, n)
        }
        return String(saida.toByteArray(), Charsets.UTF_8)
    }
}

/**
 * Escolhas de privacidade do usuário (consentimentos) e opções de segurança.
 * Guardadas em preferências privadas do app. Nada é ativado sem uma escolha explícita.
 */
object Privacidade {
    private lateinit var prefs: SharedPreferences

    var aceitou by mutableStateOf(false)
    var aceiteData by mutableStateOf("")
    var climaAtivo by mutableStateOf(false)
    var mercadoAtivo by mutableStateOf(false)
    var diretorioAtivo by mutableStateOf(false)
    var bloqueioAtivo by mutableStateOf(false)
    var criptografiaOk by mutableStateOf(true)

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.getSharedPreferences("kafzin_privacidade", Context.MODE_PRIVATE)
        aceitou = prefs.getString("aceite_versao", "") == Legal.VERSAO_AVISO
        aceiteData = prefs.getString("aceite_data", "") ?: ""
        climaAtivo = prefs.getBoolean("clima", false)
        mercadoAtivo = prefs.getBoolean("mercado", false)
        diretorioAtivo = prefs.getBoolean("diretorio", false)
        bloqueioAtivo = prefs.getBoolean("bloqueio", false)
    }

    fun registrar(clima: Boolean, mercado: Boolean, diretorio: Boolean) {
        prefs.edit()
            .putString("aceite_versao", Legal.VERSAO_AVISO)
            .putString("aceite_data", LocalDate.now().toString())
            .putBoolean("clima", clima)
            .putBoolean("mercado", mercado)
            .putBoolean("diretorio", diretorio)
            .apply()
        aceitou = true
        aceiteData = LocalDate.now().toString()
        climaAtivo = clima
        mercadoAtivo = mercado
        diretorioAtivo = diretorio
        if (!diretorio) Diretorio.limpar()
    }

    fun definirClima(v: Boolean) {
        prefs.edit().putBoolean("clima", v).apply()
        climaAtivo = v
    }

    fun definirMercado(v: Boolean) {
        prefs.edit().putBoolean("mercado", v).apply()
        mercadoAtivo = v
    }

    fun definirDiretorio(v: Boolean) {
        prefs.edit().putBoolean("diretorio", v).apply()
        diretorioAtivo = v
        if (!v) Diretorio.limpar()
    }

    fun definirBloqueio(v: Boolean) {
        prefs.edit().putBoolean("bloqueio", v).apply()
        bloqueioAtivo = v
        if (!v) Seguranca.bloqueado = false
    }

    /** Revoga todos os consentimentos de recursos online (não apaga os dados do app). */
    fun revogarRecursosOnline() {
        definirClima(false)
        definirMercado(false)
        definirDiretorio(false)
    }

    fun limpar() {
        prefs.edit().clear().apply()
        aceitou = false
        aceiteData = ""
        climaAtivo = false
        mercadoAtivo = false
        diretorioAtivo = false
        bloqueioAtivo = false
        Seguranca.bloqueado = false
    }
}
