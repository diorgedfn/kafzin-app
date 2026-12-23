package com.kafzin.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// ---------- Banner de clima e alertas (API Open-Meteo) ----------
@Composable
fun BannerClima(cidade: String, onAbrirClima: () -> Unit, onCadastrar: () -> Unit) {
    var previsao by remember(cidade) { mutableStateOf<Previsao?>(null) }
    var carregando by remember(cidade) { mutableStateOf(cidade.isNotBlank()) }
    var falhou by remember(cidade) { mutableStateOf(false) }

    LaunchedEffect(cidade, Privacidade.climaAtivo) {
        if (cidade.isNotBlank() && Privacidade.climaAtivo) {
            carregando = true
            falhou = false
            try {
                val p = obterPrevisao(cidade)
                previsao = p
                if (p == null) falhou = true
            } catch (e: Exception) {
                falhou = true
            }
            carregando = false
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🌦️ Clima da sua propriedade", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            val p = previsao
            if (!Privacidade.climaAtivo) {
                Text("A previsão está desativada. Ative em Privacidade e segurança para ver o clima e os alertas de geada e chuva.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { Privacidade.definirClima(true) }) { Text("Ativar clima e alertas") }
            } else if (cidade.isBlank()) {
                Text("Cadastre uma propriedade para ver a previsão e os alertas de geada e chuva forte aqui.")
                Button(onClick = onCadastrar) { Text("Cadastrar propriedade") }
            } else if (carregando) {
                Text("Carregando a previsão de " + cidade + "…", style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (p == null || falhou) {
                Text("Não foi possível carregar a previsão agora. Verifique a conexão.", style = MaterialTheme.typography.bodySmall)
            } else {
                val hoje = p.dias.firstOrNull()
                Text(p.cidade, style = MaterialTheme.typography.bodySmall)
                if (hoje != null) {
                    Text(
                        "Hoje: " + fmt(hoje.tmin, 0) + "° a " + fmt(hoje.tmax, 0) + "°C • chuva " +
                            fmt(hoje.chuvaMm, 1) + " mm (" + hoje.probChuva + "%)",
                        fontWeight = FontWeight.Bold,
                    )
                }
                alertasDe(p).forEach { AlertaCard(it.texto, it.grave) }
                val proximos = p.dias.drop(1).take(3).joinToString("   •   ") {
                    diaCurto(it.data) + " " + fmt(it.tmin, 0) + "–" + fmt(it.tmax, 0) + "° " + fmt(it.chuvaMm, 0) + " mm"
                }
                if (proximos.isNotBlank()) Text(proximos, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onAbrirClima) { Text("Ver detalhes do clima") }
            }
        }
    }
}

// ---------- Banner do dólar (API AwesomeAPI) ----------
data class Cotacao(val valor: Double, val variacaoPct: Double, val quando: String)

object CambioApi {
    private var cache: Cotacao? = null
    private var quando: Long = 0L

    suspend fun dolar(): Cotacao? = withContext(Dispatchers.IO) {
        if (!Privacidade.mercadoAtivo) return@withContext null
        val agora = System.currentTimeMillis()
        val guardado = cache
        if (guardado != null && agora - quando < 10 * 60 * 1000L) {
            return@withContext guardado
        }
        val con = URL("https://economia.awesomeapi.com.br/json/last/USD-BRL").openConnection() as HttpURLConnection
        con.connectTimeout = 10000
        con.readTimeout = 10000
        try {
            val o = JSONObject(con.inputStream.bufferedReader().readText()).getJSONObject("USDBRL")
            val c = Cotacao(
                o.getString("bid").toDouble(),
                o.optString("pctChange", "0").toDoubleOrNull() ?: 0.0,
                o.optString("create_date", ""),
            )
            cache = c
            quando = agora
            c
        } finally {
            con.disconnect()
        }
    }
}

@Composable
fun BannerCambio() {
    var cot by remember { mutableStateOf<Cotacao?>(null) }
    LaunchedEffect(Privacidade.mercadoAtivo) {
        try {
            cot = CambioApi.dolar()
        } catch (e: Exception) {
            cot = null
        }
    }
    val c = cot
    if (c != null) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("💵 Dólar hoje", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                val seta = if (c.variacaoPct >= 0) "▲" else "▼"
                Text(
                    "R$ " + fmt(c.valor, 2) + "   " + seta + " " + fmt(abs(c.variacaoPct), 2) + "%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "O café é negociado em dólar: o câmbio influencia o preço pago ao produtor.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("Fonte: AwesomeAPI (valor de referência).", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
