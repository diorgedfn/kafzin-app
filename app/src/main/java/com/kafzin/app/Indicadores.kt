package com.kafzin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** Média ponderada de pares (valor, peso). */
private fun media(v: List<Pair<Double, Double>>): Double? {
    val peso = v.sumOf { it.second }
    return if (v.isEmpty() || peso <= 0.0) null else v.sumOf { it.first * it.second } / peso
}

private fun f0(x: Double?): String = if (x == null) "—" else fmt(x, 0)
private fun f1(x: Double?): String = if (x == null) "—" else fmt(x, 1)
private fun f2(x: Double?): String = if (x == null) "—" else fmt(x, 2)

@Composable
private fun Par(t1: String, v1: String, t2: String, v2: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Kpi(t1, v1, Modifier.weight(1f))
        Kpi(t2, v2, Modifier.weight(1f))
    }
}

@Composable
private fun Nota(t: String) {
    Text(t, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Bloco(titulo: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun BarrasPct(dados: List<Pair<String, Double>>) {
    val max = dados.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: return
    dados.forEach { (nome, v) ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(nome, style = MaterialTheme.typography.bodySmall)
                Text(fmt(v, 1) + "%", style = MaterialTheme.typography.bodySmall)
            }
            Box(
                Modifier
                    .fillMaxWidth((v / max).coerceIn(0.02, 1.0).toFloat())
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

private fun selo(ok: Boolean): String = if (ok) "✅ " else "⚠️ "

/**
 * Indicadores de um conjunto de talhões (um talhão, uma propriedade ou todas).
 * Todos os valores por hectare usam a área dos talhões do conjunto.
 * incluiGerais: inclui lotes e custos da propriedade que não estão ligados a um talhão.
 */
@Composable
fun IndicadoresConteudo(talhoes: List<Talhao>, props: List<Propriedade>, safra: Int?, incluiGerais: Boolean) {
    if (talhoes.isEmpty()) {
        EstadoVazio(Icons.Default.Info, "Sem talhões", "Cadastre talhões para ver os indicadores.")
        return
    }
    val anoAtual = LocalDate.now().year
    val ids = talhoes.map { it.id }.toSet()
    val propIds = props.map { it.id }.toSet()
    val area = talhoes.sumOf { it.areaHa }

    // ----- lavoura e produtividade -----
    val comPlantas = talhoes.filter { (it.plantas ?: 0) > 0 && it.areaHa > 0 }
    val densidade = if (comPlantas.isEmpty()) null else comPlantas.sumOf { it.plantas ?: 0 } / comPlantas.sumOf { it.areaHa }
    val idade = media(talhoes.filter { it.anoPlantio != null }.map { (anoAtual - (it.anoPlantio ?: anoAtual)).toDouble() to it.areaHa })
    val faixas = listOf("Até 3 anos" to 0..3, "4 a 10 anos" to 4..10, "11 a 20 anos" to 11..20, "Mais de 20 anos" to 21..200)
    val porIdade = faixas.map { (nome, faixa) ->
        nome to talhoes.filter { t -> t.anoPlantio != null && (anoAtual - (t.anoPlantio ?: anoAtual)) in faixa }.sumOf { it.areaHa }
    }.filter { it.second > 0 }.map { it.first to it.second * 100 / area }

    val prods = Repo.producoes.filter { it.talhaoId in ids && !it.estimativa && (safra == null || it.safra == safra) }
    val sacas = prods.sumOf { it.sacas }
    val tProd = talhoes.filter { t -> prods.any { it.talhaoId == t.id } }
    val areaProd = tProd.sumOf { it.areaHa }
    val produtividade = if (areaProd > 0) sacas / areaProd else null
    val tPl = tProd.filter { (it.plantas ?: 0) > 0 }
    val idsPl = tPl.map { it.id }.toSet()
    val plantasPl = tPl.sumOf { it.plantas ?: 0 }
    val sacasPorPlanta = if (plantasPl > 0) prods.filter { it.talhaoId in idsPl }.sumOf { it.sacas } / plantasPl else null
    val anterior = if (safra == null) emptyList() else Repo.producoes.filter { it.talhaoId in ids && !it.estimativa && it.safra == safra - 1 }
    val sacasAnt = anterior.sumOf { it.sacas }
    val areaAnt = talhoes.filter { t -> anterior.any { it.talhaoId == t.id } }.sumOf { it.areaHa }
    val prodAnt = if (areaAnt > 0 && sacasAnt > 0) sacasAnt / areaAnt else null
    val variacao = if (produtividade != null && prodAnt != null) (produtividade / prodAnt - 1) * 100 else null
    val areaTotalProps = props.sumOf { it.areaTotalHa ?: 0.0 }

    // ----- maturação -----
    val brix = media(prods.filter { it.brix != null }.map { (it.brix ?: 0.0) to it.sacas })
    val cereja = media(prods.filter { it.pctCereja != null }.map { (it.pctCereja ?: 0.0) to it.sacas })

    // ----- solo -----
    val ultimas = talhoes.mapNotNull { t -> Repo.analises.filter { it.talhaoId == t.id }.maxByOrNull { it.data }?.let { a -> Pair(t, a) } }
    fun mSolo(sel: (AnaliseSolo) -> Double?): Double? =
        media(ultimas.mapNotNull { par -> sel(par.second)?.let { v -> v to par.first.areaHa } })
    val dataSolo = ultimas.maxOfOrNull { it.second.data }
    val diasSolo = try {
        if (dataSolo == null) null else java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(dataSolo), LocalDate.now())
    } catch (e: Exception) {
        null
    }

    // ----- ambiente -----
    val altitude = media(talhoes.filter { it.altitudeM != null }.map { (it.altitudeM ?: 0).toDouble() to it.areaHa })
    val sombra = media(talhoes.filter { it.sombraPct != null }.map { (it.sombraPct ?: 0).toDouble() to it.areaHa })
    val areaConsorcio = talhoes.filter { it.consorcio.isNotBlank() }.sumOf { it.areaHa }
    val consorcios = talhoes.map { it.consorcio.trim() }.filter { it.isNotBlank() }.distinct()
    val cidadeRef = props.firstOrNull { it.cidade.isNotBlank() }?.cidade ?: ""
    var agro by remember(cidadeRef) { mutableStateOf<AgroClima?>(null) }
    LaunchedEffect(cidadeRef, Privacidade.climaAtivo) {
        agro = if (cidadeRef.isBlank()) null else try { AgroClimaApi.carregar(cidadeRef) } catch (e: Exception) { null }
    }

    // ----- qualidade e processamento -----
    val lotes = Repo.lotes.filter { l ->
        l.propriedadeId in propIds && (safra == null || l.safra == safra) &&
            (if (l.talhaoId == null) incluiGerais else (l.talhaoId?.let { it in ids } ?: false))
    }
    val sacasLotes = lotes.sumOf { it.sacas }
    val lotesUmid = lotes.filter { it.umidade != null }
    val umid = media(lotesUmid.map { (it.umidade ?: 0.0) to it.sacas })
    val umidOk = lotesUmid.count { (it.umidade ?: 0.0) in 10.0..12.0 }
    val lotesAw = lotes.filter { it.aguaAtividade != null }
    val aw = media(lotesAw.map { (it.aguaAtividade ?: 0.0) to it.sacas })
    val awOk = lotesAw.count { (it.aguaAtividade ?: 1.0) < 0.60 }
    val lotesDef = lotes.filter { it.defeitos != null }
    val defMedio = media(lotesDef.map { (it.defeitos ?: 0).toDouble() to it.sacas })
    val defOk = lotesDef.count { (it.defeitos ?: 99) <= 5 }
    val lotesPen = lotes.filter { it.pctPeneira != null }
    val pctPen = media(lotesPen.map { (it.pctPeneira ?: 0.0) to it.sacas })
    val lotesSca = lotes.filter { it.notaSca != null }
    val sca = media(lotesSca.map { (it.notaSca ?: 0.0) to it.sacas })
    val sacasSca = lotesSca.sumOf { it.sacas }
    val sacasEsp = lotesSca.filter { (it.notaSca ?: 0.0) >= 80.0 }.sumOf { it.sacas }
    val lotesRend = lotes.filter { (it.litrosRoca ?: 0.0) > 0 && it.sacas > 0 }
    val rendimento = if (lotesRend.isEmpty()) null else lotesRend.sumOf { it.litrosRoca ?: 0.0 } / lotesRend.sumOf { it.sacas }
    val diasSec = media(lotes.filter { it.diasSecagem != null }.map { (it.diasSecagem ?: 0).toDouble() to it.sacas })
    val porProcesso = lotes.groupBy { it.processo }.map { (k, l) -> k to l.sumOf { x -> x.sacas } }
        .filter { it.second > 0 }.sortedByDescending { it.second }
        .map { it.first to it.second * 100 / sacasLotes }

    // ----- economia e sustentabilidade -----
    val custos = Repo.custos.filter { c ->
        c.propriedadeId in propIds && (safra == null || anoDe(c.data) == safra) &&
            (if (c.talhaoId == null) incluiGerais else (c.talhaoId?.let { it in ids } ?: false))
    }
    val vendidos = lotes.filter { (it.vendidas ?: 0.0) > 0 && (it.preco ?: 0.0) > 0 }
    val moedas = (totaisPorMoeda(custos).map { it.first } + vendidos.map { it.moeda }).distinct().sorted()
    val rendaCafe = media(props.filter { it.rendaCafePct != null }.map { (it.rendaCafePct ?: 0).toDouble() to 1.0 })
    val certs = props.flatMap { it.certificacoes }.distinct()
    val coops = props.map { it.cooperativa.trim() }.filter { it.isNotBlank() }.distinct()
    val canais = vendidos.filter { it.canal.isNotBlank() }.groupBy { it.canal }
        .map { (k, l) -> k to l.sumOf { x -> x.vendidas ?: 0.0 } }
    val totalCanais = canais.sumOf { it.second }

    // ----- macroeconomia (APIs) -----
    var usd by remember { mutableStateOf<Cotacao?>(null) }
    var juros by remember { mutableStateOf<Pair<Double?, Double?>?>(null) }
    LaunchedEffect(Privacidade.mercadoAtivo) {
        usd = try { CambioApi.dolar() } catch (e: Exception) { null }
        juros = try { MacroApi.indicadores() } catch (e: Exception) { null }
    }

    Text(
        if (safra == null) "Indicadores de todas as safras" else "Indicadores da safra " + safra,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
    )

    // 1. Lavoura e produtividade
    Bloco("Lavoura e produtividade") {
        Par("Área em café", fmt(area, 2) + " ha", "Plantas por hectare", f0(densidade))
        Par("Idade média da lavoura", if (idade == null) "—" else f1(idade) + " anos", "Plantas", fmt(talhoes.sumOf { it.plantas ?: 0 }.toDouble()))
        if (safra != null) {
            Par(
                "Produtividade",
                if (produtividade == null) "—" else f1(produtividade) + " sacas/ha",
                "Quilos por hectare",
                if (produtividade == null) "—" else f0(produtividade * 60),
            )
            Par(
                "Sacas por planta",
                f2(sacasPorPlanta),
                "Variação vs safra anterior",
                if (variacao == null) "—" else (if (variacao >= 0) "+" else "") + f1(variacao) + "%",
            )
        }
        if (areaTotalProps > 0) {
            Par("Área total das propriedades", fmt(areaTotalProps, 1) + " ha", "Ocupada com café", f1(area / areaTotalProps * 100) + "%")
        }
        if (porIdade.isNotEmpty()) {
            Text("Área por idade da lavoura", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            BarrasPct(porIdade)
        }
        Nota("O cafeeiro costuma levar de 3 a 4 anos para começar a produzir; lavouras jovens ainda não mostram a produtividade plena. Em arábica, as safras alternam entre fortes e fracas (bienalidade): compare safras alternadas.")
        props.forEach { p ->
            val posse = if (p.posse.isBlank()) "posse não informada" else p.posse
            val doc = if (p.documentacaoOk) "documentação regular ✅" else "documentação a confirmar ⚠️"
            Nota(p.nome + ": " + posse + " • " + doc)
        }
    }

    // 2. Maturação
    Bloco("Maturação na colheita") {
        if (brix == null && cereja == null) {
            Nota("Sem dados. Informe o Brix e a % de frutos cereja ao registrar a produção.")
        } else {
            Par("Brix médio", if (brix == null) "—" else f1(brix) + " °Brix", "Frutos cereja", if (cereja == null) "—" else f0(cereja) + "%")
            Nota("O Brix mede o açúcar do fruto e, junto com a cor (vermelho ou roxo), ajuda a decidir o ponto de colheita. Compare talhões e safras para ajustar o momento de colher.")
        }
    }

    // 3. Solo
    Bloco("Solo") {
        if (ultimas.isEmpty()) {
            Nota("Sem análises. Registre na aba Solo de cada talhão.")
        } else {
            Nota(
                "Média ponderada pela área das últimas análises de " + ultimas.size + " talhão(ões). Última análise: " +
                    (if (dataSolo == null) "—" else dataBr(dataSolo)) + "."
            )
            Par("pH", f1(mSolo { it.pH }), "Matéria orgânica", f1(mSolo { it.mo }))
            Par("Fósforo (P)", f1(mSolo { it.p }), "Potássio (K)", f1(mSolo { it.k }))
            Par("Cálcio (Ca)", f1(mSolo { it.ca }), "Magnésio (Mg)", f1(mSolo { it.mg }))
            Par("Saturação por bases (V)", if (mSolo { it.v } == null) "—" else f0(mSolo { it.v }) + "%", "Dias desde a análise", if (diasSolo == null) "—" else diasSolo.toString())
            Nota("Use as unidades do laudo e interprete com seu agrônomo: as faixas dependem do método e do tipo de solo. Atividade biológica exige análise específica; registre nas observações da análise.")
        }
    }

    // 4. Ambiente e agroecologia
    Bloco("Ambiente e agroecologia") {
        Par("Altitude média", if (altitude == null) "—" else f0(altitude) + " m", "Sombreamento médio", if (sombra == null) "—" else f0(sombra) + "%")
        Par("Área consorciada", fmt(areaConsorcio, 2) + " ha", "Consórcios", if (consorcios.isEmpty()) "—" else consorcios.joinToString(", "))
        val a = agro
        if (a != null) {
            Nota("Clima de " + a.cidade + " nos últimos 12 meses (referência para " + cidadeRef + "):")
            Par("Chuva acumulada", fmt(a.chuvaMm, 0) + " mm", "Temperatura média", f1(a.tempMedia) + " °C")
            val alt = altitude ?: a.altitudeM
            if (alt != null) Nota(selo(alt in 400.0..1200.0) + "Altitude de " + f0(alt) + " m (referência: 400 a 1.200 m)")
            Nota(selo(a.chuvaMm in 1200.0..1800.0) + "Chuva de " + fmt(a.chuvaMm, 0) + " mm (referência: 1.200 a 1.800 mm por ano)")
            Nota(selo(a.tempMedia in 19.0..21.0) + "Temperatura média de " + f1(a.tempMedia) + " °C (referência: 19 a 21 °C)")
        } else if (cidadeRef.isNotBlank()) {
            Nota(if (Privacidade.climaAtivo) "Carregando o clima de " + cidadeRef + "…" else "Dados de clima desativados em Privacidade e segurança.")
        }
        Nota("Faixas de referência para o arábica: Embrapa (altitude e chuva) e ESALQ/USP (temperatura). Variedades e manejo permitem cultivo fora delas; use como orientação.")
    }

    // 5. Qualidade e processamento
    Bloco("Qualidade do grão e processamento") {
        if (lotes.isEmpty()) {
            Nota("Sem lotes. Registre na aba Pós-colheita.")
        } else {
            Par("Sacas beneficiadas", f1(sacasLotes), "Processamento principal", porProcesso.firstOrNull()?.first ?: "—")
            if (umid != null) {
                Par("Umidade média", f1(umid) + "%", "Lotes entre 10 e 12%", umidOk.toString() + " de " + lotesUmid.size)
                Nota(selo(umid <= 12.0) + "Meta para armazenar: 10 a 12% (ideal 10,5 a 11,5%). Acima de 12,5% cresce o risco de mofo.")
            }
            if (aw != null) {
                Par("Atividade de água (aw)", f2(aw), "Lotes abaixo de 0,60", awOk.toString() + " de " + lotesAw.size)
                Nota(selo(aw < 0.60) + "Abaixo de 0,60 aw o armazenamento é seguro; 0,55 a 0,58 é o alvo para café especial.")
            }
            if (defMedio != null || pctPen != null) {
                Par("Defeitos (média)", f1(defMedio), "Uniformidade da peneira", if (pctPen == null) "—" else f0(pctPen) + "%")
                if (defMedio != null) Nota(selo(lotesDef.size == defOk) + defOk + " de " + lotesDef.size + " lote(s) com até 5 defeitos equivalentes por amostra (limite do café especial pela classificação SCA).")
                if (pctPen != null) Nota("Compradores de café especial costumam esperar 80% ou mais dos grãos na peneira declarada.")
            }
            if (sca != null) {
                Par("Nota de prova (média)", f1(sca) + " pts", "Sacas com 80+ pontos", if (sacasSca > 0) f0(sacasEsp / sacasSca * 100) + "%" else "—")
                Nota("A partir de 80 pontos o café é considerado especial (protocolo SCA).")
            }
            if (rendimento != null || diasSec != null) {
                Par("Rendimento", if (rendimento == null) "—" else f0(rendimento) + " L/saca", "Dias de secagem (média)", f1(diasSec))
                Nota("Rendimento = litros de café da roça por saca beneficiada (referência de pesquisa: 480). Quanto menor, mais sacas por litro colhido.")
            }
            if (porProcesso.isNotEmpty()) {
                Text("Sacas por processamento", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                BarrasPct(porProcesso)
            }
        }
    }

    // 6. Economia e sustentabilidade
    Bloco("Economia e sustentabilidade") {
        if (moedas.isEmpty()) {
            Nota("Sem custos ou vendas registrados.")
        }
        moedas.forEach { m ->
            val custoM = totaisPorMoeda(custos).firstOrNull { it.first == m }?.second
            val vendM = vendidos.filter { it.moeda == m }
            val receita = vendM.sumOf { it.receita }
            val sacasV = vendM.sumOf { it.vendidas ?: 0.0 }
            val preco = if (sacasV > 0) receita / sacasV else null
            val custoHa = if (custoM != null && area > 0) custoM / area else null
            val custoSaca = if (custoM != null && sacas > 0) custoM / sacas else null
            val equilibrio = if (custoHa != null && preco != null && preco > 0) custoHa / preco else null
            Text("Em " + m, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            Par("Custo de produção", if (custoM == null) "—" else dinheiro(custoM, m), "Custo por hectare", if (custoHa == null) "—" else dinheiro(custoHa, m))
            Par("Custo por saca", if (custoSaca == null) "—" else dinheiro(custoSaca, m), "Preço médio de venda", if (preco == null) "—" else dinheiro(preco, m))
            Par(
                "Receita por hectare",
                if (receita > 0 && area > 0) dinheiro(receita / area, m) else "—",
                "Margem por saca",
                if (preco != null && custoSaca != null) dinheiro(preco - custoSaca, m) else "—",
            )
            if (equilibrio != null) {
                Par(
                    "Ponto de equilíbrio",
                    f1(equilibrio) + " sacas/ha",
                    "Folga sobre o equilíbrio",
                    if (produtividade == null) "—" else f1(produtividade - equilibrio) + " sacas/ha",
                )
            }
        }
        if (moedas.isNotEmpty()) {
            Nota("Custo por hectare usa a área em café do conjunto; custo por saca usa a produção colhida. O ponto de equilíbrio é o custo por hectare dividido pelo preço médio de venda.")
        }
        if (rendaCafe != null) Par("Renda da família vinda do café", f0(rendaCafe) + "%", "Cooperativa", if (coops.isEmpty()) "—" else coops.joinToString(", "))
        else if (coops.isNotEmpty()) Nota("Cooperativa ou associação: " + coops.joinToString(", "))
        if (certs.isNotEmpty()) Nota("Certificações: " + certs.joinToString(", "))
        else Nota("Nenhuma certificação informada.")
        if (canais.isNotEmpty() && totalCanais > 0) {
            Text("Sacas vendidas por canal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            BarrasPct(canais.map { it.first to it.second * 100 / totalCanais }.sortedByDescending { it.second })
        }
    }

    // 7. Mercado e macroeconomia
    Bloco("Mercado e macroeconomia") {
        val c = usd
        val j = juros
        if (c == null && j == null) {
            Nota(if (Privacidade.mercadoAtivo) "Carregando dados do dólar, juros e inflação…" else "Dados de mercado desativados em Privacidade e segurança.")
        }
        if (c != null) Par("Dólar", "R$ " + fmt(c.valor, 2), "Variação do dia", (if (c.variacaoPct >= 0) "+" else "") + fmt(c.variacaoPct, 2) + "%")
        if (j != null) Par("Meta Selic", if (j.first == null) "—" else fmt(j.first ?: 0.0, 2) + "% a.a.", "IPCA em 12 meses", if (j.second == null) "—" else fmt(j.second ?: 0.0, 2) + "%")
        Nota("Câmbio, juros e inflação afetam o preço recebido, o custo dos insumos e o custo do crédito. Fontes: AwesomeAPI e Banco Central do Brasil.")
    }

    // 8. Comparativo de talhões
    if (talhoes.size > 1) {
        Text("Talhões (comparativo)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        val linhas = talhoes.map { t ->
            val sc = prods.filter { it.talhaoId == t.id }.sumOf { it.sacas }
            Triple(t, sc, if (t.areaHa > 0 && sc > 0) sc / t.areaHa else null)
        }.sortedByDescending { it.third ?: -1.0 }
        linhas.forEach { (t, sc, prodHa) ->
            val dens = if ((t.plantas ?: 0) > 0 && t.areaHa > 0) (t.plantas ?: 0) / t.areaHa else null
            val idadeT = t.anoPlantio?.let { anoAtual - it }
            val custosT = totaisPorMoeda(Repo.custos.filter { it.talhaoId == t.id && (safra == null || anoDe(it.data) == safra) })
                .joinToString(" + ") { dinheiro(it.second / (if (t.areaHa > 0) t.areaHa else 1.0), it.first) + "/ha" }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t.nome, fontWeight = FontWeight.Bold)
                    Text(
                        fmt(t.areaHa, 2) + " ha • " + (if (prodHa == null) "sem produção" else f1(prodHa) + " sacas/ha (" + f1(sc) + " sacas)"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Densidade " + (if (dens == null) "—" else f0(dens) + " plantas/ha") + " • idade " +
                            (if (idadeT == null) "—" else idadeT.toString() + " anos"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (custosT.isNotBlank()) Text("Custos alocados: " + custosT, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Nota("Custos alocados são os lançados diretamente no talhão; custos gerais da propriedade não entram nesta comparação.")
    }

    // 9. Resumo por propriedade
    if (props.size > 1) {
        Text("Propriedades (resumo)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        props.forEach { p ->
            val tsP = talhoes.filter { it.propriedadeId == p.id }
            val idsP = tsP.map { it.id }.toSet()
            val scP = prods.filter { it.talhaoId in idsP }.sumOf { it.sacas }
            val areaP = tsP.sumOf { it.areaHa }
            val areaProdP = tsP.filter { t -> prods.any { it.talhaoId == t.id } }.sumOf { it.areaHa }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.nome, fontWeight = FontWeight.Bold)
                    Text(
                        tsP.size.toString() + " talhões • " + fmt(areaP, 2) + " ha • " +
                            (if (areaProdP > 0) f1(scP / areaProdP) + " sacas/ha" else "sem produção"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

// ---------- Painel: abas Resumo e Indicadores ----------
@Composable
fun PainelTela() {
    var aba by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Abas(listOf("Resumo", "Indicadores"), aba) { aba = it }
        Box(Modifier.weight(1f)) {
            if (aba == 0) PainelResumo() else IndicadoresTela()
        }
    }
}

@Composable
fun IndicadoresTela() {
    var fProp by remember { mutableStateOf("Todas") }
    var fAno by remember { mutableStateOf("") }
    val propSel = Repo.propriedades.firstOrNull { it.nome == fProp }
    val props = if (propSel == null) Repo.propriedades.toList() else listOf(propSel)
    val talhoes = Repo.talhoes.filter { t -> props.any { it.id == t.propriedadeId } }
    val anos = Repo.producoes.map { it.safra }.distinct().sortedDescending()
    val anoSel = fAno.toIntOrNull() ?: anos.firstOrNull()
    Tela {
        Titulo("Indicadores")
        if (Repo.propriedades.isEmpty()) {
            EstadoVazio(Icons.Default.Info, "Sem dados ainda", "Cadastre propriedades, talhões, produção e lotes para ver os indicadores.")
        } else {
            Text("Propriedade", fontWeight = FontWeight.Bold)
            Opcoes(listOf("Todas") + Repo.propriedades.map { it.nome }, fProp) { fProp = it }
            if (anos.isNotEmpty()) {
                Text("Safra", fontWeight = FontWeight.Bold)
                Opcoes(anos.map { it.toString() }, anoSel?.toString() ?: "") { fAno = it }
            }
            IndicadoresConteudo(talhoes, props, anoSel, true)
        }
    }
}
