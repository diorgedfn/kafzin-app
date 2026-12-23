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
    "Mudas e plantio", "Calcário e corretivos", "Fertilizantes", "Defensivos agrícolas", "Mão de obra",
    "Colheita", "Secagem e beneficiamento", "Embalagem e armazenamento", "Análises (solo e folha)",
    "Máquinas e equipamentos", "Combustível", "Irrigação", "Transporte", "Manutenção", "Certificação",
    "Outros custos",
)
val TIPOS_ATIVIDADE = listOf(
    "Plantio", "Calagem", "Adubação", "Análise de solo", "Análise foliar", "Pulverização",
    "Controle de pragas", "Controle de doenças", "Poda", "Roçagem", "Irrigação", "Colheita",
    "Secagem", "Beneficiamento", "Manutenção", "Outra",
)
val PRAGAS = listOf("Broca-do-café", "Bicho-mineiro", "Ferrugem", "Cercosporiose", "Outra")
val PROCESSOS = listOf("Natural (via seca)", "Cereja descascado", "Despolpado / lavado", "Outro")
val SECAGENS = listOf("Terreiro", "Secador mecânico", "Terreiro + secador", "Outro")
val ARMAZENAMENTOS = listOf("Em coco", "Pergaminho", "Beneficiado", "Outro")
val POSSES = listOf("Própria", "Arrendada", "Parceria / meação", "Comodato", "Outra")
val CERTIFICACOES = listOf(
    "Orgânico", "Rainforest Alliance", "Fair Trade", "4C", "Certifica Minas Café", "Indicação Geográfica (IG)", "Outra",
)
val CANAIS = listOf(
    "Cooperativa", "Corretor / armazém", "Exportação direta", "Torrefadora (venda direta)", "Varejo / venda online", "Outro",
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
    val areaTotalHa: Double? = null, // área total da propriedade
    val posse: String = "", // própria, arrendada, parceria...
    val documentacaoOk: Boolean = false, // matrícula, CAR etc.
    val certificacoes: List<String> = emptyList(),
    val cooperativa: String = "", // cooperativa ou associação de produtores
    val rendaCafePct: Int? = null, // % da renda da família que vem do café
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
    val altitudeM: Int? = null,
    val sombraPct: Int? = null, // % de cobertura de sombra
    val consorcio: String = "", // culturas ou árvores consorciadas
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
    val brix: Double? = null, // °Brix dos frutos na colheita
    val pctCereja: Double? = null, // % de frutos cereja na colheita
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

data class Monitoramento(
    val id: String,
    val talhaoId: String,
    val data: String, // ISO
    val praga: String,
    val examinados: Int, // frutos ou folhas examinados
    val afetados: Int, // frutos brocados / folhas afetadas
    val obs: String,
) {
    val pct: Double get() = if (examinados > 0) afetados * 100.0 / examinados else 0.0
}

/** Lote de pós-colheita (secagem, armazenamento, classificação e venda). */
data class Lote(
    val id: String,
    val propriedadeId: String,
    val talhaoId: String?,
    val safra: Int,
    val data: String, // ISO
    val variedade: String,
    val processo: String,
    val secagem: String,
    val umidade: Double?, // % de umidade do grão
    val armazenamento: String,
    val sacas: Double, // sacas beneficiadas de 60 kg
    val classificacao: String, // bebida, peneira, pontuação...
    val vendidas: Double?,
    val preco: Double?, // preço por saca
    val moeda: String,
    val comprador: String,
    val obs: String,
    val aguaAtividade: Double? = null, // aw do grão
    val defeitos: Int? = null, // defeitos equivalentes na amostra
    val peneira: Int? = null, // peneira predominante
    val pctPeneira: Double? = null, // % do lote na peneira declarada
    val notaSca: Double? = null, // nota de prova (0 a 100)
    val litrosRoca: Double? = null, // litros de café da roça que originaram o lote
    val diasSecagem: Int? = null,
    val canal: String = "", // canal de venda
) {
    val receita: Double get() = (vendidas ?: 0.0) * (preco ?: 0.0)
}

/** Resultado de análise de solo de um talhão (valores nas unidades do laudo do laboratório). */
data class AnaliseSolo(
    val id: String,
    val talhaoId: String,
    val data: String, // ISO
    val lab: String,
    val pH: Double?,
    val mo: Double?, // matéria orgânica
    val p: Double?, // fósforo
    val k: Double?, // potássio
    val ca: Double?, // cálcio
    val mg: Double?, // magnésio
    val v: Double?, // saturação por bases (%)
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
    val monitoramentos = mutableStateListOf<Monitoramento>()
    val lotes = mutableStateListOf<Lote>()
    val analises = mutableStateListOf<AnaliseSolo>()
    private lateinit var arquivo: File

    fun init(ctx: Context) {
        if (::arquivo.isInitialized) return
        arquivo = File(ctx.filesDir, "dados.json")
        try {
            if (!arquivo.exists()) return
            val bruto = arquivo.readText()
            val o = JSONObject(Cofre.decifrar(bruto))
            o.optJSONObject("produtor")?.let { produtor = lerProdutor(it) }
            lista(o, "propriedades").forEach { propriedades.add(lerPropriedade(it)) }
            lista(o, "talhoes").forEach { talhoes.add(lerTalhao(it)) }
            lista(o, "producoes").forEach { producoes.add(lerProducao(it)) }
            lista(o, "custos").forEach { custos.add(lerCusto(it)) }
            lista(o, "atividades").forEach { atividades.add(lerAtividade(it)) }
            lista(o, "monitoramentos").forEach { monitoramentos.add(lerMonitoramento(it)) }
            lista(o, "lotes").forEach { lotes.add(lerLote(it)) }
            lista(o, "analises").forEach { analises.add(lerAnalise(it)) }
            if (!bruto.startsWith(Cofre.PREFIXO)) salvar() // migra arquivo antigo para o formato criptografado
        } catch (e: Exception) {
            // Não conseguiu ler (ex.: chave perdida): guarda o arquivo para análise e começa vazio
            try {
                if (arquivo.exists()) arquivo.renameTo(File(arquivo.parentFile, "dados.json.ilegivel"))
            } catch (e2: Exception) {
                // ignora
            }
            Aviso.msg = "Não foi possível ler os dados salvos."
        }
    }

    private fun montar(): JSONObject {
        val o = JSONObject()
        o.put("versao", 2)
        o.put("produtor", jsonDe(produtor))
        o.put("propriedades", arr(propriedades.map { jsonDe(it) }))
        o.put("talhoes", arr(talhoes.map { jsonDe(it) }))
        o.put("producoes", arr(producoes.map { jsonDe(it) }))
        o.put("custos", arr(custos.map { jsonDe(it) }))
        o.put("atividades", arr(atividades.map { jsonDe(it) }))
        o.put("monitoramentos", arr(monitoramentos.map { jsonDe(it) }))
        o.put("lotes", arr(lotes.map { jsonDe(it) }))
        o.put("analises", arr(analises.map { jsonDe(it) }))
        return o
    }

    /** Todos os dados do usuário em JSON (direito de acesso e portabilidade, LGPD art. 18). */
    fun exportarJson(): String = montar().toString(2)

    private fun salvar(msg: String = "") {
        try {
            val texto = montar().toString()
            val conteudo = try {
                Cofre.cifrar(texto).also { Privacidade.criptografiaOk = true }
            } catch (e: Exception) {
                Privacidade.criptografiaOk = false
                texto
            }
            val tmp = File(arquivo.parentFile, "dados.tmp")
            tmp.writeText(conteudo)
            if (!tmp.renameTo(arquivo)) {
                arquivo.writeText(conteudo)
                tmp.delete()
            }
            if (msg.isNotBlank()) Aviso.msg = msg
        } catch (e: Exception) {
            // falha de gravação: mantém em memória
        }
    }

    /** Apaga tudo o que o app guarda no aparelho (direito de eliminação). */
    fun apagarTudo(ctx: Context) {
        propriedades.clear()
        talhoes.clear()
        producoes.clear()
        custos.clear()
        atividades.clear()
        monitoramentos.clear()
        lotes.clear()
        analises.clear()
        produtor = Produtor()
        try {
            arquivo.delete()
            File(arquivo.parentFile, "dados.tmp").delete()
            File(arquivo.parentFile, "dados.json.ilegivel").delete()
        } catch (e: Exception) {
            // ignora
        }
        Diretorio.limpar()
        Exportador.limparTodos(ctx)
        Cofre.removerChave()
        Privacidade.limpar()
        Aviso.msg = "Dados apagados"
    }

    // ----- consultas -----
    fun propriedade(id: String?): Propriedade? = propriedades.firstOrNull { it.id == id }
    fun talhao(id: String?): Talhao? = talhoes.firstOrNull { it.id == id }
    fun talhoesDe(propId: String): List<Talhao> = talhoes.filter { it.propriedadeId == propId }

    // ----- alterações -----
    fun salvarProdutor(p: Produtor) {
        produtor = p
        salvar("Perfil salvo")
    }

    fun salvarPropriedade(p: Propriedade) {
        propriedades.upsert(p) { it.id }
        salvar("Propriedade salva")
    }

    /** Só exclui se não houver talhões vinculados (RF-02). */
    fun removerPropriedade(id: String): Boolean {
        if (talhoes.any { it.propriedadeId == id }) return false
        propriedades.removeAll { it.id == id }
        custos.removeAll { it.propriedadeId == id }
        atividades.removeAll { it.propriedadeId == id }
        lotes.removeAll { it.propriedadeId == id }
        salvar("Propriedade excluída")
        return true
    }

    fun salvarTalhao(t: Talhao) {
        talhoes.upsert(t) { it.id }
        salvar("Talhão salvo")
    }

    fun removerTalhao(id: String) {
        talhoes.removeAll { it.id == id }
        producoes.removeAll { it.talhaoId == id }
        monitoramentos.removeAll { it.talhaoId == id }
        analises.removeAll { it.talhaoId == id }
        for (i in lotes.indices) if (lotes[i].talhaoId == id) lotes[i] = lotes[i].copy(talhaoId = null)
        for (i in custos.indices) if (custos[i].talhaoId == id) custos[i] = custos[i].copy(talhaoId = null)
        for (i in atividades.indices) if (atividades[i].talhaoId == id) atividades[i] = atividades[i].copy(talhaoId = null)
        salvar("Talhão excluído")
    }

    fun salvarProducao(p: Producao) {
        producoes.upsert(p) { it.id }
        salvar("Produção salva")
    }

    fun removerProducao(id: String) {
        producoes.removeAll { it.id == id }
        salvar("Produção excluída")
    }

    fun salvarCusto(c: Custo) {
        custos.upsert(c) { it.id }
        salvar("Custo salvo")
    }

    fun removerCusto(id: String) {
        custos.removeAll { it.id == id }
        salvar("Custo excluído")
    }

    fun salvarAtividade(a: Atividade) {
        atividades.upsert(a) { it.id }
        salvar("Atividade salva")
    }

    fun removerAtividade(id: String) {
        atividades.removeAll { it.id == id }
        salvar("Atividade excluída")
    }

    fun salvarMonitoramento(m: Monitoramento) {
        monitoramentos.upsert(m) { it.id }
        salvar("Monitoramento salvo")
    }

    fun removerMonitoramento(id: String) {
        monitoramentos.removeAll { it.id == id }
        salvar("Monitoramento excluído")
    }

    fun salvarLote(l: Lote) {
        lotes.upsert(l) { it.id }
        salvar("Lote salvo")
    }

    fun removerLote(id: String) {
        lotes.removeAll { it.id == id }
        salvar("Lote excluído")
    }

    fun salvarAnalise(a: AnaliseSolo) {
        analises.upsert(a) { it.id }
        salvar("Análise de solo salva")
    }

    fun removerAnalise(id: String) {
        analises.removeAll { it.id == id }
        salvar("Análise de solo excluída")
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
        x.areaTotalHa?.let { put("areaTotalHa", it) }
        put("posse", x.posse)
        put("documentacaoOk", x.documentacaoOk)
        put("certificacoes", JSONArray(x.certificacoes))
        put("cooperativa", x.cooperativa)
        x.rendaCafePct?.let { put("rendaCafePct", it) }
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
        x.altitudeM?.let { put("altitudeM", it) }
        x.sombraPct?.let { put("sombraPct", it) }
        put("consorcio", x.consorcio)
    }

    private fun jsonDe(x: Producao): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("talhaoId", x.talhaoId)
        put("variedade", x.variedade)
        put("safra", x.safra)
        put("sacas", x.sacas)
        put("colheita", x.colheita)
        put("estimativa", x.estimativa)
        x.brix?.let { put("brix", it) }
        x.pctCereja?.let { put("pctCereja", it) }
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

    private fun jsonDe(x: Monitoramento): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("talhaoId", x.talhaoId)
        put("data", x.data)
        put("praga", x.praga)
        put("examinados", x.examinados)
        put("afetados", x.afetados)
        put("obs", x.obs)
    }

    private fun jsonDe(x: Lote): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("propriedadeId", x.propriedadeId)
        x.talhaoId?.let { put("talhaoId", it) }
        put("safra", x.safra)
        put("data", x.data)
        put("variedade", x.variedade)
        put("processo", x.processo)
        put("secagem", x.secagem)
        x.umidade?.let { put("umidade", it) }
        put("armazenamento", x.armazenamento)
        put("sacas", x.sacas)
        put("classificacao", x.classificacao)
        x.vendidas?.let { put("vendidas", it) }
        x.preco?.let { put("preco", it) }
        put("moeda", x.moeda)
        put("comprador", x.comprador)
        put("obs", x.obs)
        x.aguaAtividade?.let { put("aguaAtividade", it) }
        x.defeitos?.let { put("defeitos", it) }
        x.peneira?.let { put("peneira", it) }
        x.pctPeneira?.let { put("pctPeneira", it) }
        x.notaSca?.let { put("notaSca", it) }
        x.litrosRoca?.let { put("litrosRoca", it) }
        x.diasSecagem?.let { put("diasSecagem", it) }
        put("canal", x.canal)
    }

    private fun lerMonitoramento(o: JSONObject) = Monitoramento(
        o.getString("id"), o.getString("talhaoId"), o.texto("data"), o.texto("praga"),
        o.optInt("examinados", 0), o.optInt("afetados", 0), o.texto("obs"),
    )

    private fun lerLote(o: JSONObject) = Lote(
        id = o.getString("id"),
        propriedadeId = o.getString("propriedadeId"),
        talhaoId = if (o.has("talhaoId")) o.getString("talhaoId") else null,
        safra = o.optInt("safra", 0),
        data = o.texto("data"),
        variedade = o.texto("variedade"),
        processo = o.texto("processo"),
        secagem = o.texto("secagem"),
        umidade = if (o.has("umidade")) o.getDouble("umidade") else null,
        armazenamento = o.texto("armazenamento"),
        sacas = o.optDouble("sacas", 0.0),
        classificacao = o.texto("classificacao"),
        vendidas = if (o.has("vendidas")) o.getDouble("vendidas") else null,
        preco = if (o.has("preco")) o.getDouble("preco") else null,
        moeda = o.optString("moeda", "BRL"),
        comprador = o.texto("comprador"),
        obs = o.texto("obs"),
        aguaAtividade = if (o.has("aguaAtividade")) o.getDouble("aguaAtividade") else null,
        defeitos = if (o.has("defeitos")) o.getInt("defeitos") else null,
        peneira = if (o.has("peneira")) o.getInt("peneira") else null,
        pctPeneira = if (o.has("pctPeneira")) o.getDouble("pctPeneira") else null,
        notaSca = if (o.has("notaSca")) o.getDouble("notaSca") else null,
        litrosRoca = if (o.has("litrosRoca")) o.getDouble("litrosRoca") else null,
        diasSecagem = if (o.has("diasSecagem")) o.getInt("diasSecagem") else null,
        canal = o.texto("canal"),
    )

    private fun jsonDe(x: AnaliseSolo): JSONObject = JSONObject().apply {
        put("id", x.id)
        put("talhaoId", x.talhaoId)
        put("data", x.data)
        put("lab", x.lab)
        x.pH?.let { put("pH", it) }
        x.mo?.let { put("mo", it) }
        x.p?.let { put("p", it) }
        x.k?.let { put("k", it) }
        x.ca?.let { put("ca", it) }
        x.mg?.let { put("mg", it) }
        x.v?.let { put("v", it) }
        put("obs", x.obs)
    }

    private fun lerAnalise(o: JSONObject) = AnaliseSolo(
        o.getString("id"), o.getString("talhaoId"), o.texto("data"), o.texto("lab"),
        if (o.has("pH")) o.getDouble("pH") else null,
        if (o.has("mo")) o.getDouble("mo") else null,
        if (o.has("p")) o.getDouble("p") else null,
        if (o.has("k")) o.getDouble("k") else null,
        if (o.has("ca")) o.getDouble("ca") else null,
        if (o.has("mg")) o.getDouble("mg") else null,
        if (o.has("v")) o.getDouble("v") else null,
        o.texto("obs"),
    )

    private fun lerProdutor(o: JSONObject) = Produtor(o.texto("nome"), o.texto("telefone"), o.texto("email"), o.texto("pais"))

    private fun lerPropriedade(o: JSONObject): Propriedade {
        val c = o.optJSONArray("certificacoes") ?: JSONArray()
        return Propriedade(
            id = o.getString("id"),
            nome = o.texto("nome"),
            cidade = o.texto("cidade"),
            estado = o.texto("estado"),
            pais = o.texto("pais"),
            responsavel = o.texto("responsavel"),
            telefone = o.texto("telefone"),
            email = o.texto("email"),
            descricao = o.texto("descricao"),
            areaTotalHa = if (o.has("areaTotalHa")) o.getDouble("areaTotalHa") else null,
            posse = o.texto("posse"),
            documentacaoOk = o.optBoolean("documentacaoOk", false),
            certificacoes = (0 until c.length()).map { c.getString(it) },
            cooperativa = o.texto("cooperativa"),
            rendaCafePct = if (o.has("rendaCafePct")) o.getInt("rendaCafePct") else null,
        )
    }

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
            altitudeM = if (o.has("altitudeM")) o.getInt("altitudeM") else null,
            sombraPct = if (o.has("sombraPct")) o.getInt("sombraPct") else null,
            consorcio = o.texto("consorcio"),
        )
    }

    private fun lerProducao(o: JSONObject) = Producao(
        o.getString("id"), o.getString("talhaoId"), o.texto("variedade"), o.optInt("safra", 0),
        o.optDouble("sacas", 0.0), o.texto("colheita"), o.optBoolean("estimativa", false),
        if (o.has("brix")) o.getDouble("brix") else null,
        if (o.has("pctCereja")) o.getDouble("pctCereja") else null,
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

/** Mensagem curta de confirmação mostrada na tela (ex.: "Talhão salvo"). */
object Aviso {
    var msg by mutableStateOf<String?>(null)
}
