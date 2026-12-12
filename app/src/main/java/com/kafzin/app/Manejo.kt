package com.kafzin.app

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Valores de referência usados nos avisos. Fontes: Embrapa Café (Circular Técnica 8) e EPAMIG
 * (Circular Técnica 205) para a broca; Embrapa/IAC para o bicho-mineiro; Agência Minas/Incaper para a
 * umidade de armazenamento. Níveis de controle variam por região e época: confirme com seu agrônomo.
 */
object Referencia {
    const val BROCA_NC_PCT = 3.0 // controle quando 3% ou mais dos frutos estão brocados
    const val BICHO_MINEIRO_NC_PCT = 20.0 // período chuvoso; no período seco usa-se nível maior
    const val UMIDADE_MAX_ARMAZENAR = 12.0 // meta de 11% a 12% para armazenar
    const val ANALISE_SOLO_MESES = 12 // sugestão do app (não é norma técnica)
}

data class AvisoManejo(val texto: String, val grave: Boolean)

/** Nível de controle usado nos avisos. Ferrugem não tem: a decisão segue o calendário do agrônomo. */
fun nivelAcao(praga: String): Double? = when (praga) {
    "Broca-do-café" -> Referencia.BROCA_NC_PCT
    "Bicho-mineiro" -> Referencia.BICHO_MINEIRO_NC_PCT
    else -> null
}

private fun dataApos(iso: String, limite: LocalDate): Boolean =
    try { LocalDate.parse(iso).isAfter(limite) } catch (e: Exception) { false }

/** Avisos gerados a partir dos dados cadastrados (pragas, análise de solo e umidade dos lotes). */
fun avisosManejo(): List<AvisoManejo> {
    val out = mutableListOf<AvisoManejo>()
    val hoje = LocalDate.now()

    for (t in Repo.talhoes) {
        for (praga in listOf("Broca-do-café", "Bicho-mineiro")) {
            val ultimo = Repo.monitoramentos
                .filter { it.talhaoId == t.id && it.praga == praga }
                .maxByOrNull { it.data } ?: continue
            val nivel = nivelAcao(praga) ?: continue
            val recente = try {
                ChronoUnit.DAYS.between(LocalDate.parse(ultimo.data), hoje) <= 60
            } catch (e: Exception) {
                false
            }
            if (recente && ultimo.pct >= nivel) {
                out.add(
                    AvisoManejo(
                        praga + " em " + t.nome + ": " + fmt(ultimo.pct, 1) + "% (nível de controle de referência: " +
                            fmt(nivel, 0) + "%). Converse com seu agrônomo sobre o controle.",
                        true,
                    )
                )
            }
        }
    }

    val limite = hoje.minusMonths(Referencia.ANALISE_SOLO_MESES.toLong())
    val semAnalise = Repo.talhoes.filter { t ->
        Repo.analises.none { an -> an.talhaoId == t.id && dataApos(an.data, limite) } &&
        Repo.atividades.none { a ->
            a.tipo == "Análise de solo" &&
                (a.talhaoId == t.id || (a.talhaoId == null && a.propriedadeId == t.propriedadeId)) &&
                dataApos(a.data, limite)
        }
    }
    if (semAnalise.isNotEmpty()) {
        out.add(
            AvisoManejo(
                semAnalise.size.toString() + " talhão(ões) sem análise de solo registrada nos últimos " +
                    Referencia.ANALISE_SOLO_MESES + " meses. A análise orienta calagem e adubação. " +
                    "Registre na aba Solo do talhão.",
                false,
            )
        )
    }

    Repo.lotes
        .filter { (it.umidade ?: 0.0) > Referencia.UMIDADE_MAX_ARMAZENAR && (it.vendidas ?: 0.0) < it.sacas }
        .take(2)
        .forEach {
            out.add(
                AvisoManejo(
                    "Lote da safra " + it.safra + " com umidade de " + fmt(it.umidade ?: 0.0, 1) +
                        "%: acima da meta de 11% a 12% para armazenar.",
                    false,
                )
            )
        }
    return out
}

// ---------- Pragas e doenças (monitoramento) ----------
@Composable
fun SecaoPragas(t: Talhao) {
    var novo by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Monitoramento?>(null) }
    var del by remember { mutableStateOf<Monitoramento?>(null) }
    val lista = Repo.monitoramentos.filter { it.talhaoId == t.id }.sortedByDescending { it.data }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Como monitorar", fontWeight = FontWeight.Bold)
            Text(
                "Broca: conte frutos brocados em 30 plantas por talhão, a cada 15 dias, a partir de 80 a 90 dias " +
                    "após a 1ª florada e até abril. Controle com 3% ou mais de frutos brocados.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Bicho-mineiro: controle com 20% ou mais de folhas com minas ativas (o nível varia com a região e a época).",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Ferrugem: registre a incidência para acompanhar a evolução. A Procafé não usa o índice de infecção " +
                    "para decidir fungicida; siga o calendário de tratamento do seu agrônomo.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (lista.isEmpty()) {
        EstadoVazio(Icons.Default.Create, "Nenhum monitoramento", "Registre as contagens de broca, bicho-mineiro e ferrugem para acompanhar a lavoura.")
    }
    lista.forEach { m ->
        val nivel = nivelAcao(m.praga)
        val status = if (nivel == null) {
            "Sem nível de ação definido: siga a orientação do agrônomo."
        } else if (m.pct >= nivel) {
            "⚠️ Acima do nível de controle de referência (" + fmt(nivel, 0) + "%)."
        } else {
            "Abaixo do nível de controle de referência (" + fmt(nivel, 0) + "%)."
        }
        ItemCard(
            dataBr(m.data) + " • " + m.praga,
            listOf(fmt(m.pct, 1) + "% (" + m.afetados + " de " + m.examinados + ")", status, m.obs),
            onEditar = { edit = m },
            onExcluir = { del = m },
        )
    }
    Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Registrar monitoramento") }

    if (novo) MonitoramentoDialog(t, null, onSalvar = { Repo.salvarMonitoramento(it); novo = false }, onFechar = { novo = false })
    edit?.let { m -> MonitoramentoDialog(t, m, onSalvar = { Repo.salvarMonitoramento(it); edit = null }, onFechar = { edit = null }) }
    del?.let { m ->
        ConfirmarDialog(
            "Excluir monitoramento?",
            dataBr(m.data) + " • " + m.praga,
            onConfirmar = { Repo.removerMonitoramento(m.id); del = null },
            onFechar = { del = null },
        )
    }
}

@Composable
fun MonitoramentoDialog(t: Talhao, inicial: Monitoramento?, onSalvar: (Monitoramento) -> Unit, onFechar: () -> Unit) {
    var praga by remember { mutableStateOf(inicial?.praga ?: PRAGAS[0]) }
    var data by remember { mutableStateOf(if (inicial != null) dataBr(inicial.data) else LocalDate.now().format(FMT_DATA)) }
    var examinados by remember { mutableStateOf(inicial?.examinados?.toString() ?: "") }
    var afetados by remember { mutableStateOf(inicial?.afetados?.toString() ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    val ex = examinados.trim().toIntOrNull() ?: 0
    val af = afetados.trim().toIntOrNull() ?: 0
    val pct = if (ex > 0) af * 100.0 / ex else 0.0
    val unidade = if (praga == "Broca-do-café") "frutos" else "folhas"

    Dialogo(if (inicial == null) "Registrar monitoramento" else "Editar monitoramento", erro, onConfirmar = {
        val d = try { LocalDate.parse(data.trim(), FMT_DATA) } catch (e: Exception) { null }
        if (d == null) {
            erro = "Data inválida."
        } else if (ex <= 0) {
            erro = "Informe quantos " + unidade + " foram examinados."
        } else if (af < 0 || af > ex) {
            erro = "Os afetados precisam estar entre 0 e o total examinado."
        } else {
            onSalvar(Monitoramento(inicial?.id ?: novoId(), t.id, d.toString(), praga, ex, af, obs.trim()))
        }
    }, onFechar = onFechar) {
        Text("Talhão: " + t.nome, fontWeight = FontWeight.Bold)
        Text("Praga ou doença", fontWeight = FontWeight.Bold)
        Opcoes(PRAGAS, praga) { praga = it }
        CampoData("Data", data) { data = it }
        Campo("Total examinado (" + unidade + ")", examinados, { examinados = it })
        Campo("Afetados (" + unidade + " com a praga ou doença)", afetados, { afetados = it })
        if (ex > 0) {
            val nivel = nivelAcao(praga)
            val sufixo = if (nivel == null) "" else " (nível de controle de referência: " + fmt(nivel, 0) + "%)"
            Text("Incidência: " + fmt(pct, 1) + "%" + sufixo, fontWeight = FontWeight.Bold)
        }
        Campo("Observações (opcional)", obs, { obs = it }, numerico = false)
    }
}

// ---------- Pós-colheita (lotes, rendimento e venda) ----------
@Composable
fun CalculadoraRendimento() {
    var litros by remember { mutableStateOf("") }
    var fator by remember { mutableStateOf("480") }
    val l = litros.toNum() ?: 0.0
    val f = fator.toNum() ?: 0.0
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Secao("Rendimento: da roça ao beneficiado")
            Campo("Café colhido (litros de café da roça)", litros, { litros = it })
            Campo("Litros de café da roça por saca de 60 kg", fator, { fator = it })
            if (l > 0 && f > 0) {
                Linha("Sacas beneficiadas estimadas", fmt(l / f, 1))
                Linha("Quilos beneficiados", fmt(l / f * 60, 0))
            }
            Text(
                "480 litros por saca é a conversão usada como referência em pesquisas da Embrapa. O rendimento real " +
                    "varia com a maturação e a proporção de frutos verdes (há estudos com valores menores, perto de " +
                    "380 litros). Para conhecer o seu, seque e beneficie uma amostra medida.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun SecaoPosColheita(p: Propriedade, t: Talhao?) {
    var novo by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Lote?>(null) }
    var del by remember { mutableStateOf<Lote?>(null) }
    val lista = Repo.lotes
        .filter { it.propriedadeId == p.id && (t == null || it.talhaoId == t.id) }
        .sortedByDescending { it.data }

    CalculadoraRendimento()
    if (lista.isEmpty()) {
        EstadoVazio(Icons.Default.Create, "Nenhum lote registrado", "Registre processo, secagem, umidade, armazenamento e venda de cada lote.")
    }
    lista.forEach { l ->
        val linhas = mutableListOf<String>()
        linhas.add(fmt(l.sacas, 1) + " sacas beneficiadas • " + l.armazenamento)
        linhas.add(l.secagem + if (l.umidade != null) " • umidade " + fmt(l.umidade, 1) + "%" else "")
        if (l.classificacao.isNotBlank()) linhas.add("Classificação: " + l.classificacao)
        val tec = mutableListOf<String>()
        l.aguaAtividade?.let { tec.add("aw " + fmt(it, 2)) }
        l.peneira?.let { tec.add("peneira " + it + (if (l.pctPeneira != null) " (" + fmt(l.pctPeneira, 0) + "%)" else "")) }
        l.defeitos?.let { tec.add(it.toString() + " defeitos") }
        l.notaSca?.let { tec.add(fmt(it, 1) + " pts") }
        if (tec.isNotEmpty()) linhas.add(tec.joinToString(" • "))
        if (l.canal.isNotBlank()) linhas.add("Canal: " + l.canal)
        val v = l.vendidas
        val pr = l.preco
        if (v != null && pr != null) {
            linhas.add("Vendidas: " + fmt(v, 1) + " sacas a " + dinheiro(pr, l.moeda) + " = " + dinheiro(l.receita, l.moeda))
            if (l.comprador.isNotBlank()) linhas.add("Comprador: " + l.comprador)
        } else {
            linhas.add("Ainda não vendido")
        }
        ItemCard("Safra " + l.safra + " • " + l.processo, linhas, onEditar = { edit = l }, onExcluir = { del = l })
    }
    Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Novo lote") }

    if (novo) LoteDialog(p, t, null, onSalvar = { Repo.salvarLote(it); novo = false }, onFechar = { novo = false })
    edit?.let { l -> LoteDialog(p, t, l, onSalvar = { Repo.salvarLote(it); edit = null }, onFechar = { edit = null }) }
    del?.let { l ->
        ConfirmarDialog(
            "Excluir lote?",
            "Safra " + l.safra + " • " + l.processo + " • " + fmt(l.sacas, 1) + " sacas",
            onConfirmar = { Repo.removerLote(l.id); del = null },
            onFechar = { del = null },
        )
    }
}

@Composable
fun LoteDialog(p: Propriedade, talhaoFixo: Talhao?, inicial: Lote?, onSalvar: (Lote) -> Unit, onFechar: () -> Unit) {
    var safra by remember { mutableStateOf((inicial?.safra ?: LocalDate.now().year).toString()) }
    var data by remember { mutableStateOf(if (inicial != null) dataBr(inicial.data) else LocalDate.now().format(FMT_DATA)) }
    var talhaoId by remember { mutableStateOf(inicial?.talhaoId ?: talhaoFixo?.id) }
    var variedade by remember { mutableStateOf(inicial?.variedade ?: "") }
    var processo by remember { mutableStateOf(inicial?.processo ?: PROCESSOS[0]) }
    var secagem by remember { mutableStateOf(inicial?.secagem ?: SECAGENS[0]) }
    var umidade by remember { mutableStateOf(inicial?.umidade?.let { num(it) } ?: "") }
    var armazenamento by remember { mutableStateOf(inicial?.armazenamento ?: ARMAZENAMENTOS[0]) }
    var sacas by remember { mutableStateOf(if (inicial != null) num(inicial.sacas) else "") }
    var classificacao by remember { mutableStateOf(inicial?.classificacao ?: "") }
    var vendidas by remember { mutableStateOf(inicial?.vendidas?.let { num(it) } ?: "") }
    var preco by remember { mutableStateOf(inicial?.preco?.let { num(it) } ?: "") }
    var moeda by remember { mutableStateOf(inicial?.moeda ?: MOEDAS[0]) }
    var comprador by remember { mutableStateOf(inicial?.comprador ?: "") }
    var aw by remember { mutableStateOf(inicial?.aguaAtividade?.let { num(it) } ?: "") }
    var diasSec by remember { mutableStateOf(inicial?.diasSecagem?.toString() ?: "") }
    var litros by remember { mutableStateOf(inicial?.litrosRoca?.let { num(it) } ?: "") }
    var peneira by remember { mutableStateOf(inicial?.peneira?.toString() ?: "") }
    var pctPen by remember { mutableStateOf(inicial?.pctPeneira?.let { num(it) } ?: "") }
    var defeitos by remember { mutableStateOf(inicial?.defeitos?.toString() ?: "") }
    var notaSca by remember { mutableStateOf(inicial?.notaSca?.let { num(it) } ?: "") }
    var canal by remember { mutableStateOf(inicial?.canal ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }

    Dialogo(if (inicial == null) "Novo lote" else "Editar lote", erro, onConfirmar = {
        val d = try { LocalDate.parse(data.trim(), FMT_DATA) } catch (e: Exception) { null }
        val ano = safra.trim().toIntOrNull() ?: 0
        val sc = sacas.toNum() ?: 0.0
        val vd = vendidas.toNum()
        val pr = preco.toNum()
        if (d == null) {
            erro = "Data inválida."
        } else if (ano < 1990 || ano > 2100) {
            erro = "Informe um ano de safra válido."
        } else if (sc <= 0.0) {
            erro = "Informe as sacas beneficiadas."
        } else if (vd != null && vd > sc) {
            erro = "As sacas vendidas não podem passar das sacas do lote."
        } else if (vd != null && vd > 0.0 && (pr == null || pr <= 0.0)) {
            erro = "Informe o preço por saca da venda."
        } else if ((aw.toNum() ?: 0.0) !in 0.0..1.0) {
            erro = "A atividade de água (aw) deve estar entre 0 e 1."
        } else if ((pctPen.toNum() ?: 0.0) !in 0.0..100.0) {
            erro = "A porcentagem na peneira deve estar entre 0 e 100."
        } else if ((notaSca.toNum() ?: 0.0) !in 0.0..100.0) {
            erro = "A nota de prova deve estar entre 0 e 100."
        } else {
            onSalvar(
                Lote(
                    id = inicial?.id ?: novoId(),
                    propriedadeId = p.id,
                    talhaoId = talhaoId,
                    safra = ano,
                    data = d.toString(),
                    variedade = variedade.trim(),
                    processo = processo,
                    secagem = secagem,
                    umidade = umidade.toNum(),
                    armazenamento = armazenamento,
                    sacas = sc,
                    classificacao = classificacao.trim(),
                    vendidas = vd,
                    preco = pr,
                    moeda = moeda,
                    comprador = comprador.trim(),
                    obs = obs.trim(),
                    aguaAtividade = aw.toNum(),
                    defeitos = defeitos.trim().toIntOrNull(),
                    peneira = peneira.trim().toIntOrNull(),
                    pctPeneira = pctPen.toNum(),
                    notaSca = notaSca.toNum(),
                    litrosRoca = litros.toNum(),
                    diasSecagem = diasSec.trim().toIntOrNull(),
                    canal = canal,
                )
            )
        }
    }, onFechar = onFechar) {
        Campo("Ano da safra", safra, { safra = it })
        CampoData("Data de beneficiamento / entrada no armazém", data) { data = it }
        if (talhaoFixo == null) SeletorTalhao(p, talhaoId) { talhaoId = it }
        Campo("Variedade (opcional)", variedade, { variedade = it }, numerico = false)
        Text("Processamento", fontWeight = FontWeight.Bold)
        Opcoes(PROCESSOS, processo) { processo = it }
        Text("Secagem", fontWeight = FontWeight.Bold)
        Opcoes(SECAGENS, secagem) { secagem = it }
        Campo("Umidade do grão (%) – meta de 11 a 12% para armazenar", umidade, { umidade = it })
        Text("Armazenamento", fontWeight = FontWeight.Bold)
        Opcoes(ARMAZENAMENTOS, armazenamento) { armazenamento = it }
        Campo("Sacas beneficiadas (60 kg)", sacas, { sacas = it })
        Campo("Classificação (ex.: bebida dura, tipo 4)", classificacao, { classificacao = it }, numerico = false)
        Campo("Atividade de água (aw) – abaixo de 0,60 é seguro", aw, { aw = it })
        Campo("Dias de secagem (opcional)", diasSec, { diasSec = it })
        Campo("Litros de café da roça que originaram o lote (opcional)", litros, { litros = it })
        Secao("Qualidade física e sensorial (opcional)")
        Campo("Peneira predominante (ex.: 17)", peneira, { peneira = it })
        Campo("% do lote na peneira declarada", pctPen, { pctPen = it })
        Campo("Defeitos equivalentes na amostra (café especial: até 5)", defeitos, { defeitos = it })
        Campo("Nota de prova (0 a 100; especial a partir de 80)", notaSca, { notaSca = it })
        Secao("Venda (opcional)")
        Campo("Sacas vendidas", vendidas, { vendidas = it })
        Campo("Preço por saca", preco, { preco = it })
        Opcoes(MOEDAS, moeda) { moeda = it }
        Text("Canal de venda", fontWeight = FontWeight.Bold)
        Opcoes(CANAIS, canal) { canal = it }
        Campo("Comprador", comprador, { comprador = it }, numerico = false)
        Campo("Observações (opcional)", obs, { obs = it }, numerico = false)
    }
}
