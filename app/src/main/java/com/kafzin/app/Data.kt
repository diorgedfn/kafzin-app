package com.kafzin.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.floor
import org.json.JSONArray
import org.json.JSONObject

// ---------- Listas de apoio (RF-04, RF-03, RF-08, RF-09) ----------
val LISTA_VARIEDADES = listOf(
    "Mundo Novo", "Catuaí Vermelho", "Catuaí Amarelo", "Bourbon Amarelo",
    "Bourbon Vermelho", "Caturra", "Acaiá", "Topázio", "Arara",
)
val TERRENOS = listOf("Plano", "Inclinado", "Montanha")
val COLHEITAS = listOf("Manual", "Mecanizada")
val CATEGORIAS_CUSTO = listOf(
    "Fertilizantes", "Defensivos agrícolas", "Mão de obra", "Colheita", "Máquinas e equipamentos",
    "Combustível", "Irrigação", "Transporte", "Manutenção", "Outros custos",
)
val TIPOS_ATIVIDADE = listOf(
    "Adubação", "Pulverização", "Poda", "Irrigação", "Controle de pragas",
    "Controle de doenças", "Roçagem", "Colheita", "Manutenção", "Outra",
)
val MOEDAS = listOf("BRL", "USD", "EUR")

// ---------- Modelo (Produtor → Propriedade → Talhão → Produção; Custos e Atividades) ----------
data class Produtor(
    val nome: String = "",
    val telefone: String = "",
    val email: String = "",
    val pais: String = "Brasil",
)

data class Propriedade(
    val id: String,
    val nome: String,
    val cidade: String,
    val estado: String,
    val pais: String,
    val responsavel: String,
    val telefone: String,
    val email: String,
    val descricao: String,
)

data class Talhao(
    val id: String,
    val propriedadeId: String,
    val nome: String,
    val cidade: String,
    val estado: String,
    val areaM2: Double,
    val terreno: String,
    val colheita: String,
    val variedades: List<String>,
    val plantas: Int?,
    val anoPlantio: Int?,
    val irrigado: Boolean,
    val qualidade: String,
    val obs: String,
) {
    val areaHa: Double get() = areaM2 / 10000.0
}

data class Producao(
    val id: String,
    val talhaoId: String,
    val variedade: String,
    val safra: Int,
    val sacas: Double, // sacas de 60 kg
    val colheita: String,
    val estimativa: Boolean, // false = efetivamente colhida
)

data class Custo(
    val id: String,
    val propriedadeId: String,
    val talhaoId: String?,
    val categoria: String,
    val descricao: String,
    val data: String, // ISO
    val valor: Double,
    val moeda: String,
    val fornecedor: String,
    val obs: String,
)

data class Atividade(
    val id: String,
    val propriedadeId: String,
    val talhaoId: String?,
    val tipo: String,
    val data: String, // ISO
    val descricao: String,
    val produtos: String,
    val quantidade: String,
    val custo: Double?, // informativo (não entra nos totais de custos)
    val obs: String,
)

// ---------- Utilidades ----------
fun novoId(): String = UUID.randomUUID().toString()

val FMT_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun dataBr(iso: String): String =
    try { LocalDate.parse(iso).format(FMT_DATA) } catch (e: Exception) { iso }

fun anoDe(iso: String): Int? = iso.take(4).toIntOrNull()

fun num(d: Double): String = if (d == floor(d)) d.toLong().toString() else d.toString()

fun dinheiro(v: Double, moeda: String): String =
    if (moeda == "BRL") brl(v) else moeda + " " + fmt(v, 2)

fun totaisPorMoeda(l: List<Custo>): List<Pair<String, Double>> =
    l.groupBy { it.moeda }.map { (m, x) -> m to x.sumOf { c -> c.valor } }.sortedBy { it.first }

private fun JSONObject.texto(k: String): String = optString(k, "")

private fun <T> SnapshotStateList<T>.upsert(item: T, idDe: (T) -> String) {
    val i = indexOfFirst { idDe(it) == idDe(item) }
    if (i >= 0) this[i] = item else add(item)
}

/** Dados guardados no próprio celular (arquivo JSON). Funciona sem internet. */
object Repo {
    var produtor by mutableStateOf(Produtor())
    val propriedades = mutableStateListOf<Propriedade>()
    val talhoes = mutableStateListOf<Talhao>()
    val producoes = mutableStateListOf<Producao>()
    val custos = mutableStateListOf<Custo>()
    val atividades = mutableStateListOf<Atividade>()
    private lateinit var arquivo: File

    fun init(ctx: Context) {
        if (::arquivo.isInitialized) return
        arquivo = File(ctx.filesDir, "dados.json")
        try {
            if (!arquivo.exists()) return
            val o = JSONObject(arquivo.readText())
            o.optJSONObject("produtor")?.let { produtor = lerProdutor(it) }
            lista(o, "propriedades").forEach { propriedades.add(lerPropriedade(it)) }
            lista(o, "talhoes").forEach { talhoes.add(lerTalhao(it)) }
            lista(o, "producoes").forEach { producoes.add(lerProducao(it)) }
            lista(o, "custos").forEach { custos.add(lerCusto(it)) }
            lista(o, "atividades").forEach { atividades.add(lerAtividade(it)) }
        } catch (e: Exception) {
            // arquivo ilegível: começa vazio
        }
    }

    private fun salvar() {
        try {
            val o = JSONObject()
            o.put("produtor", jsonDe(produtor))
            o.put("propriedades", arr(propriedades.map { jsonDe(it) }))
            o.put("talhoes", arr(talhoes.map { jsonDe(it) }))
            o.put("producoes", arr(producoes.map { jsonDe(it) }))
            o.put("custos", arr(custos.map { jsonDe(it) }))
            o.put("atividades", arr(atividades.map { jsonDe(it) }))
            arquivo.writeText(o.toString())
        } catch (e: Exception) {
            // falha de gravação: mantém em memória
        }
    }

    // ----- consultas -----
    fun propriedade(id: String?): Propriedade? = propriedades.firstOrNull { it.id == id }
    fun talhao(id: String?): Talhao? = talhoes.firstOrNull { it.id == id }
    fun talhoesDe(propId: String): List<Talhao> = talhoes.filter { it.propriedadeId == propId }

    // ----- alterações -----
    fun salvarProdutor(p: Produtor) {
        produtor = p
        salvar()
    }

    fun salvarPropriedade(p: Propriedade) {
        propriedades.upsert(p) { it.id }
        salvar()
    }

    /** Só exclui se não houver talhões vinculados (RF-02). */
    fun removerPropriedade(id: String): Boolean {
        if (talhoes.any { it.propriedadeId == id }) return false
        propriedades.removeAll { it.id == id }
        custos.removeAll { it.propriedadeId == id }
        atividades.removeAll { it.propriedadeId == id }
        salvar()
        return true
    }

    fun salvarTalhao(t: Talhao) {
        talhoes.upsert(t) { it.id }
        salvar()
    }

    fun removerTalhao(id: String) {
        talhoes.removeAll { it.id == id }
        producoes.removeAll { it.talhaoId == id }
        for (i in custos.indices) if (custos[i].talhaoId == id) custos[i] = custos[i].copy(talhaoId = null)
        for (i in atividades.indices) if (atividades[i].talhaoId == id) atividades[i] = atividades[i].copy(talhaoId = null)
        salvar()
    }

    fun salvarProducao(p: Producao) {
        producoes.upsert(p) { it.id }
        salvar()
    }

    fun removerProducao(id: String) {
        producoes.removeAll { it.id == id }
        salvar()
    }

    fun salvarCusto(c: Custo) {
        custos.upsert(c) { it.id }
        salvar()
    }

    fun removerCusto(id: String) {
        custos.removeAll { it.id == id }
        salvar()
    }

    fun salvarAtividade(a: Atividade) {
        atividades.upsert(a) { it.id }
        salvar()
    }

    fun removerAtividade(id: String) {
        atividades.removeAll { it.id == id }
        salvar()
    }

    // ----- JSON -----
    private fun arr(l: List<JSONObject>): JSONArray {
        val a = JSONArray()
        l.forEach { a.put(it) }
        return a
    }

    private fun lista(o: JSONObject, k: String): List<JSONObject> {
        val a = o.optJSONArray(k) ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun jsonDe(x: Produtor): JSONObject = JSONObject().apply {
        put("nome", x.nome)
        put("telefone", x.telefone)
        put("email", x.email)
        put("pais", x.pais)
    }

    private fun jsonDe(x: Propriedade): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("nome", x.nome)
        put("cidade", x.cidade)
        put("estado", x.estado)
        put("pais", x.pais)
        put("responsavel", x.responsavel)
        put("telefone", x.telefone)
        put("email", x.email)
        put("descricao", x.descricao)
    }

    private fun jsonDe(x: Talhao): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("propriedadeId", x.propriedadeId)
        put("nome", x.nome)
        put("cidade", x.cidade)
        put("estado", x.estado)
        put("areaM2", x.areaM2)
        put("terreno", x.terreno)
        put("colheita", x.colheita)
        put("variedades", JSONArray(x.variedades))
        x.plantas?.let { put("plantas", it) }
        x.anoPlantio?.let { put("anoPlantio", it) }
        put("irrigado", x.irrigado)
        put("qualidade", x.qualidade)
        put("obs", x.obs)
    }

    private fun jsonDe(x: Producao): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("talhaoId", x.talhaoId)
        put("variedade", x.variedade)
        put("safra", x.safra)
        put("sacas", x.sacas)
        put("colheita", x.colheita)
        put("estimativa", x.estimativa)
    }

    private fun jsonDe(x: Custo): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("propriedadeId", x.propriedadeId)
        x.talhaoId?.let { put("talhaoId", it) }
        put("categoria", x.categoria)
        put("descricao", x.descricao)
        put("data", x.data)
        put("valor", x.valor)
        put("moeda", x.moeda)
        put("fornecedor", x.fornecedor)
        put("obs", x.obs)
    }

    private fun jsonDe(x: Atividade): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("propriedadeId", x.propriedadeId)
        x.talhaoId?.let { put("talhaoId", it) }
        put("tipo", x.tipo)
        put("data", x.data)
        put("descricao", x.descricao)
        put("produtos", x.produtos)
        put("quantidade", x.quantidade)
        x.custo?.let { put("custo", it) }
        put("obs", x.obs)
    }

    private fun lerProdutor(o: JSONObject) = Produtor(o.texto("nome"), o.texto("telefone"), o.texto("email"), o.texto("pais"))

    private fun lerPropriedade(o: JSONObject) = Propriedade(
        o.getString("id"), o.texto("nome"), o.texto("cidade"), o.texto("estado"), o.texto("pais"),
        o.texto("responsavel"), o.texto("telefone"), o.texto("email"), o.texto("descricao"),
    )

    private fun lerTalhao(o: JSONObject): Talhao {
        val a = o.optJSONArray("variedades") ?: JSONArray()
        return Talhao(
            id = o.getString("id"),
            propriedadeId = o.getString("propriedadeId"),
            nome = o.texto("nome"),
            cidade = o.texto("cidade"),
            estado = o.texto("estado"),
            areaM2 = o.optDouble("areaM2", 0.0),
            terreno = o.texto("terreno"),
            colheita = o.texto("colheita"),
            variedades = (0 until a.length()).map { a.getString(it) },
            plantas = if (o.has("plantas")) o.getInt("plantas") else null,
            anoPlantio = if (o.has("anoPlantio")) o.getInt("anoPlantio") else null,
            irrigado = o.optBoolean("irrigado", false),
            qualidade = o.texto("qualidade"),
            obs = o.texto("obs"),
        )
    }

    private fun lerProducao(o: JSONObject) = Producao(
        o.getString("id"), o.getString("talhaoId"), o.texto("variedade"), o.optInt("safra", 0),
        o.optDouble("sacas", 0.0), o.texto("colheita"), o.optBoolean("estimativa", false),
    )

    private fun lerCusto(o: JSONObject) = Custo(
        o.getString("id"), o.getString("propriedadeId"),
        if (o.has("talhaoId")) o.getString("talhaoId") else null,
        o.texto("categoria"), o.texto("descricao"), o.texto("data"), o.optDouble("valor", 0.0),
        o.optString("moeda", "BRL"), o.texto("fornecedor"), o.texto("obs"),
    )

    private fun lerAtividade(o: JSONObject) = Atividade(
        o.getString("id"), o.getString("propriedadeId"),
        if (o.has("talhaoId")) o.getString("talhaoId") else null,
        o.texto("tipo"), o.texto("data"), o.texto("descricao"), o.texto("produtos"), o.texto("quantidade"),
        if (o.has("custo")) o.getDouble("custo") else null,
        o.texto("obs"),
    )
}
