package com.kafzin.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private fun baixarTexto(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 15000
    c.readTimeout = 20000
    try {
        return c.inputStream.bufferedReader().readText()
    } finally {
        c.disconnect()
    }
}

// ---------- Juros e inflação (API do Banco Central, séries SGS) ----------
object MacroApi {
    private var selic: Double? = null // meta Selic (% a.a.), série 432
    private var ipca12: Double? = null // IPCA acumulado em 12 meses (%), série 13522
    private var quando: Long = 0L

    private fun ultimo(codigo: Int): Double? {
        val txt = baixarTexto("https://api.bcb.gov.br/dados/serie/bcdata.sgs." + codigo + "/dados/ultimos/1?formato=json")
        val arr = JSONArray(txt)
        if (arr.length() == 0) return null
        return arr.getJSONObject(arr.length() - 1).getString("valor").toDoubleOrNull()
    }

    /** Retorna (Selic meta, IPCA 12 meses), com cache de 6 horas. */
    suspend fun indicadores(): Pair<Double?, Double?> = withContext(Dispatchers.IO) {
        if (!Privacidade.mercadoAtivo) return@withContext Pair(null, null)
        val agora = System.currentTimeMillis()
        if ((selic != null || ipca12 != null) && agora - quando < 6 * 60 * 60 * 1000L) {
            return@withContext Pair(selic, ipca12)
        }
        val s = try { ultimo(432) } catch (e: Exception) { null }
        val i = try { ultimo(13522) } catch (e: Exception) { null }
        selic = s
        ipca12 = i
        quando = agora
        Pair(s, i)
    }
}

@Composable
fun BannerMacro() {
    var dados by remember { mutableStateOf<Pair<Double?, Double?>?>(null) }
    LaunchedEffect(Privacidade.mercadoAtivo) {
        dados = try { MacroApi.indicadores() } catch (e: Exception) { null }
    }
    val d = dados
    if (d != null && (d.first != null || d.second != null)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("🏦 Juros e inflação", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                d.first?.let { Text("Meta Selic: " + fmt(it, 2) + "% ao ano", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                d.second?.let { Text("IPCA em 12 meses: " + fmt(it, 2) + "%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                Text(
                    "Juros e inflação influenciam o custo do crédito e dos insumos.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("Fonte: Banco Central do Brasil (SGS).", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ---------- Altitude e clima do último ano (Open-Meteo) ----------
data class AgroClima(val cidade: String, val altitudeM: Double?, val chuvaMm: Double, val tempMedia: Double)

private fun buscarLocal(nome: String): Triple<String, Pair<Double, Double>, Double?>? {
    val q = URLEncoder.encode(nome, "UTF-8")
    val j = JSONObject(baixarTexto("https://geocoding-api.open-meteo.com/v1/search?name=" + q + "&count=1&language=pt&format=json"))
    val r = j.optJSONArray("results") ?: return null
    if (r.length() == 0) return null
    val o = r.getJSONObject(0)
    val elev = if (o.has("elevation")) o.getDouble("elevation") else null
    return Triple(o.getString("name"), Pair(o.getDouble("latitude"), o.getDouble("longitude")), elev)
}

/** Altitude aproximada da cidade (do serviço de geocodificação), em metros. */
suspend fun altitudeDaCidade(nome: String): Int? = withContext(Dispatchers.IO) {
    if (!Privacidade.climaAtivo) return@withContext null
    try { buscarLocal(nome)?.third?.let { Math.round(it).toInt() } } catch (e: Exception) { null }
}

object AgroClimaApi {
    suspend fun carregar(nome: String): AgroClima? = withContext(Dispatchers.IO) {
        if (!Privacidade.climaAtivo) return@withContext null
        val local = buscarLocal(nome) ?: return@withContext null
        val lat = local.second.first
        val lon = local.second.second
        val ref = LocalDate.now().minusDays(7)
        val fim = ref.withDayOfMonth(1).minusDays(1)
        val ini = fim.withDayOfMonth(1).minusMonths(11)
        val j = JSONObject(
            baixarTexto(
                "https://archive-api.open-meteo.com/v1/archive?latitude=" + lat + "&longitude=" + lon +
                    "&start_date=" + ini + "&end_date=" + fim + "&daily=precipitation_sum,temperature_2m_mean&timezone=auto"
            )
        )
        val d = j.getJSONObject("daily")
        val chuva = d.getJSONArray("precipitation_sum")
        val temp = d.getJSONArray("temperature_2m_mean")
        var totalChuva = 0.0
        var somaTemp = 0.0
        var nTemp = 0
        for (i in 0 until chuva.length()) if (!chuva.isNull(i)) totalChuva += chuva.getDouble(i)
        for (i in 0 until temp.length()) {
            if (!temp.isNull(i)) {
                somaTemp += temp.getDouble(i)
                nTemp++
            }
        }
        AgroClima(local.first, local.third, totalChuva, if (nTemp > 0) somaTemp / nTemp else 0.0)
    }
}
