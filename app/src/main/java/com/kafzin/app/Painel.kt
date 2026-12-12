package com.kafzin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun Filtro(titulo: String, opcoes: List<String>, sel: String, onSel: (String) -> Unit) {
    Text(titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
    Opcoes(listOf("Todos") + opcoes, sel, onSel)
}

@Composable
fun Barras(titulo: String, dados: List<Pair<String, Double>>) {
    if (dados.isEmpty()) return
    val max = dados.maxOf { it.second }.coerceAtLeast(1.0)
    Text(titulo, fontWeight = FontWeight.Bold)
    dados.forEach { (nome, v) ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(nome, style = MaterialTheme.typography.bodySmall)
                Text(fmt(v, 1) + " sacas", style = MaterialTheme.typography.bodySmall)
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

@Composable
fun PainelResumo() {
    val ctx = LocalContext.current
    var fProp by remember { mutableStateOf("Todos") }
    var fAno by remember { mutableStateOf("Todos") }
    var fVar by remember { mutableStateOf("Todos") }
    var fCol by remember { mutableStateOf("Todos") }
    var fTer by remember { mutableStateOf("Todos") }
    var fIrr by remember { mutableStateOf("Todos") }
    var fCidade by remember { mutableStateOf("") }
    var mostrarFiltros by remember { mutableStateOf(false) }

    val propSel = Repo.propriedades.firstOrNull { it.nome == fProp }
    val talhoesF = Repo.talhoes.filter { t ->
        (propSel == null || t.propriedadeId == propSel.id) &&
            (fCidade.isBlank() || t.cidade.contains(fCidade.trim(), ignoreCase = true)) &&
            (fTer == "Todos" || t.terreno == fTer) &&
            (fIrr == "Todos" || t.irrigado == (fIrr == "Sim"))
    }
    val ids = talhoesF.map { it.id }.toSet()
    val propIdsF = talhoesF.map { it.propriedadeId }.toSet()

    // produção efetivamente colhida (estimativas ficam fora dos indicadores)
    val base = Repo.producoes.filter {
        it.talhaoId in ids && !it.estimativa &&
            (fVar == "Todos" || it.variedade == fVar) &&
            (fCol == "Todos" || it.colheita == fCol)
    }
    val prodF = base.filter { fAno == "Todos" || it.safra.toString() == fAno }
    val sacas = prodF.sumOf { it.sacas }

    val areaTotal = talhoesF.sumOf { it.areaHa }
    val plantasTotal = talhoesF.sumOf { it.plantas ?: 0 }

    // produtividade: usa uma safra de referência (a selecionada ou a mais recente)
    val anoRef = if (fAno != "Todos") fAno.toIntOrNull() else prodF.maxOfOrNull { it.safra }
    val prodRef = prodF.filter { it.safra == anoRef }
    val tRef = talhoesF.filter { t -> prodRef.any { it.talhaoId == t.id } }
    val areaRef = tRef.sumOf { it.areaHa }
    val sacasRef = prodRef.sumOf { it.sacas }
    val tPl = tRef.filter { (it.plantas ?: 0) > 0 }
    val plantasRef = tPl.sumOf { it.plantas ?: 0 }
    val tPlIds = tPl.map { it.id }.toSet()
    val sacasPl = prodRef.filter { it.talhaoId in tPlIds }.sumOf { it.sacas }

    val custosBase = Repo.custos.filter { c ->
        (c.talhaoId?.let { it in ids } ?: false) || (c.talhaoId == null && c.propriedadeId in propIdsF)
    }
    val custosF = custosBase.filter { fAno == "Todos" || anoDe(it.data)?.toString() == fAno }

    val porVar = prodF.groupBy { it.variedade }.map { (k, l) -> k to l.sumOf { x -> x.sacas } }.sortedByDescending { it.second }
    val porCol = prodF.groupBy { it.colheita }.map { (k, l) -> k to l.sumOf { x -> x.sacas } }.sortedByDescending { it.second }
    val porTer = prodF.groupBy { Repo.talhao(it.talhaoId)?.terreno ?: "—" }.map { (k, l) -> k to l.sumOf { x -> x.sacas } }.sortedByDescending { it.second }
    val porIrr = prodF.groupBy { if (Repo.talhao(it.talhaoId)?.irrigado == true) "Irrigado" else "Sem irrigação" }
        .map { (k, l) -> k to l.sumOf { x -> x.sacas } }.sortedByDescending { it.second }
    val anosBase = base.map { it.safra }.distinct().sortedDescending()
    val lotesF = Repo.lotes.filter { l ->
        (propSel == null || l.propriedadeId == propSel.id) &&
            (fAno == "Todos" || l.safra.toString() == fAno) &&
            (l.talhaoId?.let { it in ids } ?: true)
    }

    val anosOpcoes = Repo.producoes.map { it.safra }.distinct().sortedDescending().map { it.toString() }
    val variedadesOpcoes = Repo.producoes.map { it.variedade }.distinct().sorted()

    Tela {
        Titulo("Resumo da produção")
        if (Repo.talhoes.isEmpty()) {
            Text("Cadastre propriedades, talhões e a produção para ver os indicadores aqui.")
        } else {
            OutlinedButton(onClick = { mostrarFiltros = !mostrarFiltros }, modifier = Modifier.fillMaxWidth()) {
                Text(if (mostrarFiltros) "Ocultar filtros" else "Filtros")
            }
            if (mostrarFiltros) {
                Filtro("Propriedade", Repo.propriedades.map { it.nome }, fProp) { fProp = it }
                Filtro("Safra", anosOpcoes, fAno) { fAno = it }
                Filtro("Variedade", variedadesOpcoes, fVar) { fVar = it }
                Filtro("Colheita", COLHEITAS, fCol) { fCol = it }
                Filtro("Terreno", TERRENOS, fTer) { fTer = it }
                Filtro("Irrigação", listOf("Sim", "Não"), fIrr) { fIrr = it }
                Campo("Cidade", fCidade, { fCidade = it }, numerico = false)
            }

            val visao = if (propSel == null) "Visão consolidada" else propSel.nome
            Text(visao, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Área cultivada", fmt(areaTotal, 2) + " ha", Modifier.weight(1f))
                Kpi("Plantas", fmt(plantasTotal.toDouble()), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Produção (sacas)", fmt(sacas, 1), Modifier.weight(1f))
                Kpi("Produção (kg)", fmt(sacas * 60, 0), Modifier.weight(1f))
            }
            if (anoRef != null && areaRef > 0) {
                Text("Produtividade • safra " + anoRef, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Kpi("Sacas por hectare", fmt(sacasRef / areaRef, 1), Modifier.weight(1f))
                    Kpi("Kg por hectare", fmt(sacasRef * 60 / areaRef, 0), Modifier.weight(1f))
                }
                if (plantasRef > 0) Kpi("Sacas por planta", fmt(sacasPl / plantasRef, 2), Modifier.fillMaxWidth())
            }
            if (custosF.isNotEmpty()) {
                Text("Custos", fontWeight = FontWeight.Bold)
                totaisPorMoeda(custosF).forEach { (m, v) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Kpi("Total (" + m + ")", dinheiro(v, m), Modifier.weight(1f))
                        if (areaTotal > 0) Kpi("Por hectare", dinheiro(v / areaTotal, m), Modifier.weight(1f))
                    }
                    if (sacas > 0) Kpi("Custo por saca (" + m + ")", dinheiro(v / sacas, m), Modifier.fillMaxWidth())
                }
            }

            val vendidos = lotesF.filter { (it.vendidas ?: 0.0) > 0.0 && (it.preco ?: 0.0) > 0.0 }
            if (lotesF.isNotEmpty()) {
                Text("Comercialização", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Kpi("Sacas beneficiadas", fmt(lotesF.sumOf { it.sacas }, 1), Modifier.weight(1f))
                    Kpi("Sacas vendidas", fmt(lotesF.sumOf { it.vendidas ?: 0.0 }, 1), Modifier.weight(1f))
                }
                vendidos.groupBy { it.moeda }.toList().sortedBy { it.first }.forEach { (m, ls) ->
                    val receita = ls.sumOf { it.receita }
                    val sacasVend = ls.sumOf { it.vendidas ?: 0.0 }
                    val custoMoeda = totaisPorMoeda(custosF).firstOrNull { it.first == m }?.second
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Kpi("Receita (" + m + ")", dinheiro(receita, m), Modifier.weight(1f))
                        Kpi("Preço médio por saca", dinheiro(receita / sacasVend, m), Modifier.weight(1f))
                    }
                    if (custoMoeda != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Kpi("Resultado (receita − custos)", dinheiro(receita - custoMoeda, m), Modifier.weight(1f))
                            if (sacas > 0) {
                                Kpi("Margem por saca", dinheiro(receita / sacasVend - custoMoeda / sacas, m), Modifier.weight(1f))
                            }
                        }
                    }
                }
                Text(
                    "O resultado compara a receita dos lotes vendidos com todos os custos do filtro; enquanto houver café sem vender, ele é parcial. " +
                        "A margem por saca compara o preço médio de venda com o custo por saca colhida.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (prodF.isEmpty()) {
                Text("Sem produção colhida para os filtros escolhidos. Registre a produção dentro de cada talhão.")
            }
            Barras("Produção por variedade", porVar)
            Barras("Produção por método de colheita", porCol)
            Barras("Produção por tipo de terreno", porTer)
            Barras("Irrigado × sem irrigação", porIrr)

            if (anosBase.isNotEmpty()) {
                Text("Comparativo entre safras", fontWeight = FontWeight.Bold)
                if (anosBase.size >= 2) {
                    Text(
                        "O café arábica tem bienalidade (safras fortes e fracas se alternam): compare safras alternadas.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                anosBase.forEach { ano ->
                    val pa = base.filter { it.safra == ano }
                    val s = pa.sumOf { it.sacas }
                    val area = talhoesF.filter { t -> pa.any { it.talhaoId == t.id } }.sumOf { it.areaHa }
                    val custosAno = totaisPorMoeda(custosBase.filter { anoDe(it.data) == ano })
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Safra " + ano, fontWeight = FontWeight.Bold)
                            val prodTxt = fmt(s, 1) + " sacas" + if (area > 0) " • " + fmt(s / area, 1) + " sacas/ha" else ""
                            Text(prodTxt, style = MaterialTheme.typography.bodySmall)
                            if (s > 0) {
                                custosAno.forEach { (m, v) ->
                                    Text("Custo: " + dinheiro(v, m) + " • " + dinheiro(v / s, m) + " por saca", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            Text("Exportar e compartilhar", fontWeight = FontWeight.Bold)
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val cab = listOf("Propriedade", "Talhão", "Cidade", "Estado", "Área (ha)", "Terreno", "Irrigado", "Variedade", "Safra", "Sacas (60 kg)", "Kg", "Colheita")
                    val linhas = prodF.map { pr ->
                        val t = Repo.talhao(pr.talhaoId)
                        listOf(
                            Repo.propriedade(t?.propriedadeId)?.nome ?: "", t?.nome ?: "", t?.cidade ?: "", t?.estado ?: "",
                            fmt(t?.areaHa ?: 0.0, 2), t?.terreno ?: "", if (t?.irrigado == true) "Sim" else "Não",
                            pr.variedade, pr.safra.toString(), fmt(pr.sacas, 1), fmt(pr.sacas * 60, 0), pr.colheita,
                        )
                    }
                    Exportador.csv(ctx, listOf(cab) + linhas, "producao_cafe.csv")
                },
            ) { Text("Produção em planilha (CSV, abre no Excel)") }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val cab = listOf("Propriedade", "Talhão", "Safra", "Data", "Variedade", "Processamento", "Secagem", "Umidade (%)", "Armazenamento", "Sacas", "Classificação", "Vendidas", "Preço/saca", "Moeda", "Comprador")
                    val linhas = lotesF.map { l ->
                        listOf(
                            Repo.propriedade(l.propriedadeId)?.nome ?: "", Repo.talhao(l.talhaoId)?.nome ?: "",
                            l.safra.toString(), dataBr(l.data), l.variedade, l.processo, l.secagem,
                            if (l.umidade == null) "" else fmt(l.umidade, 1), l.armazenamento, fmt(l.sacas, 1), l.classificacao,
                            if (l.vendidas == null) "" else fmt(l.vendidas, 1), if (l.preco == null) "" else fmt(l.preco, 2),
                            l.moeda, l.comprador,
                        )
                    }
                    Exportador.csv(ctx, listOf(cab) + linhas, "lotes_pos_colheita.csv")
                },
            ) { Text("Lotes e vendas em planilha (CSV)") }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val r = mutableListOf<String>()
                    r.add("Visão: " + (if (propSel == null) "todas as propriedades" else propSel.nome))
                    r.add("Safra: " + fAno + " • Variedade: " + fVar + " • Colheita: " + fCol + " • Terreno: " + fTer + " • Irrigação: " + fIrr)
                    r.add("")
                    r.add("Área cultivada: " + fmt(areaTotal, 2) + " ha")
                    r.add("Plantas: " + fmt(plantasTotal.toDouble()))
                    r.add("Produção total: " + fmt(sacas, 1) + " sacas (" + fmt(sacas * 60, 0) + " kg)")
                    if (anoRef != null && areaRef > 0) {
                        r.add("Produtividade safra " + anoRef + ": " + fmt(sacasRef / areaRef, 1) + " sacas/ha")
                    }
                    totaisPorMoeda(custosF).forEach { (m, v) ->
                        r.add("Custo total (" + m + "): " + dinheiro(v, m))
                        if (sacas > 0) r.add("Custo por saca (" + m + "): " + dinheiro(v / sacas, m))
                    }
                    r.add("")
                    r.add("Produção por variedade:")
                    porVar.forEach { r.add("  " + it.first + ": " + fmt(it.second, 1) + " sacas") }
                    r.add("Produção por método de colheita:")
                    porCol.forEach { r.add("  " + it.first + ": " + fmt(it.second, 1) + " sacas") }
                    r.add("Produção por terreno:")
                    porTer.forEach { r.add("  " + it.first + ": " + fmt(it.second, 1) + " sacas") }
                    r.add("Irrigado x sem irrigação:")
                    porIrr.forEach { r.add("  " + it.first + ": " + fmt(it.second, 1) + " sacas") }
                    r.add("")
                    r.add("Talhões incluídos:")
                    talhoesF.forEach { r.add("  " + it.nome + " – " + fmt(it.areaHa, 2) + " ha – " + it.variedades.joinToString(", ")) }
                    Exportador.pdf(ctx, "Relatório de produção – Kafzin", r, "relatorio_cafe.pdf")
                },
            ) { Text("Relatório em PDF") }
            Text(
                "Os indicadores usam apenas produção efetivamente colhida. Estimativas não entram nos cálculos.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
