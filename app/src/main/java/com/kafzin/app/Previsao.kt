package com.kafzin.app

import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Limites usados nos alertas do banner de clima. São valores de partida: ajuste conforme a
 * realidade da sua região com a ajuda de um agrônomo.
 */
object Limites {
    const val GEADA_TMIN_C = 4.0 // mínima prevista (a 2 m) igual ou abaixo = risco de geada
    const val CHUVA_FORTE_MM = 30.0 // chuva diária igual ou acima = chuva forte
    const val SECA_7D_MM = 2.0 // soma da semana abaixo disso = semana seca
}

data class DiaPrevisao(val data: String, val tmin: Double, val tmax: Double, val chuvaMm: Double, val probChuva: Int)

data class Previsao(val cidade: String, val dias: List<DiaPrevisao>)

data class Alerta(val texto: String, val grave: Boolean)

private val DIAS_SEMANA = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")

fun diaCurto(iso: String): String =
    try {
        val d = LocalDate.parse(iso)
        DIAS_SEMANA[d.dayOfWeek.value - 1] + " " + d.format(DateTimeFormatter.ofPattern("dd/MM"))
    } catch (e: Exception) {
        iso
    }

object PrevisaoApi {
    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        try {
            return JSONObject(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }

    suspend fun carregar(c: Cidade): Previsao = withContext(Dispatchers.IO) {
        val j = get(
            "https://api.open-meteo.com/v1/forecast?latitude=${c.lat}&longitude=${c.lon}" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max" +
                "&forecast_days=7&timezone=auto"
        )
        val d = j.getJSONObject("daily")
        val t = d.getJSONArray("time")
        val mx = d.getJSONArray("temperature_2m_max")
        val mn = d.getJSONArray("temperature_2m_min")
        val ch = d.getJSONArray("precipitation_sum")
        val pr = d.optJSONArray("precipitation_probability_max")
        val dias = (0 until t.length()).map { i ->
            DiaPrevisao(
                t.getString(i),
                if (mn.isNull(i)) 0.0 else mn.getDouble(i),
                if (mx.isNull(i)) 0.0 else mx.getDouble(i),
                if (ch.isNull(i)) 0.0 else ch.getDouble(i),
                if (pr == null || pr.isNull(i)) 0 else pr.getInt(i),
            )
        }
        Previsao(c.nome, dias)
    }
}

private object PrevisaoCache {
    var cidade: String = ""
    var quando: Long = 0L
    var dado: Previsao? = null
}

/** Previsão de 7 dias da cidade, com cache de 30 minutos. */
suspend fun obterPrevisao(nomeCidade: String): Previsao? {
    if (!Privacidade.climaAtivo) return null
    val agora = System.currentTimeMillis()
    val guardado = PrevisaoCache.dado
    if (guardado != null && PrevisaoCache.cidade == nomeCidade && agora - PrevisaoCache.quando < 30 * 60 * 1000L) {
        return guardado
    }
    val c = ClimaApi.buscarCidade(nomeCidade) ?: return null
    val p = PrevisaoApi.carregar(c)
    PrevisaoCache.cidade = nomeCidade
    PrevisaoCache.quando = agora
    PrevisaoCache.dado = p
    return p
}

fun alertasDe(p: Previsao): List<Alerta> {
    val out = mutableListOf<Alerta>()
    p.dias.firstOrNull { it.tmin <= Limites.GEADA_TMIN_C }?.let {
        out.add(
            Alerta(
                "Risco de geada em " + diaCurto(it.data) + ": mínima prevista de " + fmt(it.tmin, 0) +
                    "°C. Proteja mudas e lavouras jovens.",
                true,
            )
        )
    }
    p.dias.firstOrNull { it.chuvaMm >= Limites.CHUVA_FORTE_MM }?.let {
        out.add(
            Alerta(
                "Chuva forte prevista em " + diaCurto(it.data) + " (" + fmt(it.chuvaMm, 0) +
                    " mm). Atenção à colheita, à secagem e à erosão.",
                true,
            )
        )
    }
    val total = p.dias.sumOf { it.chuvaMm }
    if (p.dias.isNotEmpty() && total < Limites.SECA_7D_MM) {
        out.add(Alerta("Semana seca: só " + fmt(total, 1) + " mm previstos nos próximos 7 dias. Avalie a irrigação.", false))
    }
    return out
}
