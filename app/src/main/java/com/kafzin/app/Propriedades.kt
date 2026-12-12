package com.kafzin.app

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PropriedadesTela(propId: String?, talhaoId: String?, onNav: (String?, String?) -> Unit, onSimular: () -> Unit) {
    val prop = Repo.propriedade(propId)
    val talhao = Repo.talhao(talhaoId)
    if (prop != null && talhao != null && talhao.propriedadeId == prop.id) {
        TalhaoDetalhe(talhao, prop, onVoltar = { onNav(prop.id, null) })
    } else if (prop != null) {
        PropriedadeDetalhe(prop, onVoltar = { onNav(null, null) }, onTalhao = { onNav(prop.id, it) })
    } else {
        ListaPropriedades(onAbrir = { onNav(it, null) }, onSimular = onSimular)
    }
}

@Composable
fun ItemCard(titulo: String, linhas: List<String>, onEditar: () -> Unit, onExcluir: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, fontWeight = FontWeight.Bold)
                linhas.filter { it.isNotBlank() }.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            Column {
                TextButton(onClick = onEditar) { Text("Editar") }
                TextButton(onClick = onExcluir) { Text("Excluir") }
            }
        }
    }
}

@Composable
fun ListaPropriedades(onAbrir: (String) -> Unit, onSimular: () -> Unit) {
    var nova by remember { mutableStateOf(false) }
    Tela {
        Titulo("Minhas propriedades")
        if (Repo.propriedades.isEmpty()) {
            EstadoVazio(
                Icons.Default.Create,
                "Comece pela sua primeira propriedade",
                "Dentro dela você cria os talhões e registra produção, custos e atividades. " +
                    "Também dá para simular uma lavoura na calculadora e salvá-la como talhão.",
            )
        }
        Repo.propriedades.forEach { p ->
            val ts = Repo.talhoesDe(p.id)
            val ids = ts.map { it.id }.toSet()
            val ultima = Repo.producoes.filter { it.talhaoId in ids && !it.estimativa }.maxOfOrNull { it.safra }
            val sacas = Repo.producoes.filter { it.talhaoId in ids && !it.estimativa && it.safra == ultima }.sumOf { it.sacas }
            Card(Modifier.fillMaxWidth().clickable { onAbrir(p.id) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.nome, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(p.cidade + " – " + p.estado, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        ts.size.toString() + " talhões • " + fmt(ts.sumOf { it.areaHa }, 2) + " ha",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (ultima != null) {
                        Text("Safra " + ultima + ": " + fmt(sacas, 0) + " sacas", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Button(onClick = { nova = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Nova propriedade") }
        OutlinedButton(onClick = onSimular, modifier = Modifier.fillMaxWidth()) { Text("Simular na calculadora") }
    }
    if (nova) {
        PropriedadeDialog(null, onSalvar = { Repo.salvarPropriedade(it); nova = false }, onFechar = { nova = false })
    }
}

@Composable
fun PropriedadeDetalhe(p: Propriedade, onVoltar: () -> Unit, onTalhao: (String) -> Unit) {
    val ctx = LocalContext.current
    var editar by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var novoTalhao by remember { mutableStateOf(false) }
    var aba by remember { mutableIntStateOf(0) }
    val ts = Repo.talhoesDe(p.id)
    val custosProp = Repo.custos.filter { it.propriedadeId == p.id }
    val custosTxt = totaisPorMoeda(custosProp).joinToString(" + ") { dinheiro(it.second, it.first) }
    val anoRef = Repo.producoes.filter { pr -> ts.any { it.id == pr.talhaoId } && !pr.estimativa }.maxOfOrNull { it.safra }

    Tela {
        TextButton(onClick = onVoltar) { Text("← Propriedades") }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Titulo(p.nome)
                Text(p.cidade + " – " + p.estado + " – " + p.pais, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { editar = true }) { Text("Editar") }
        }
        if (p.responsavel.isNotBlank()) Text("Responsável: " + p.responsavel, style = MaterialTheme.typography.bodySmall)
        if (p.telefone.isNotBlank()) Text("Telefone: " + p.telefone, style = MaterialTheme.typography.bodySmall)
        if (p.email.isNotBlank()) Text("E-mail: " + p.email, style = MaterialTheme.typography.bodySmall)
        if (p.descricao.isNotBlank()) Text(p.descricao, style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Talhões", ts.size.toString(), Modifier.weight(1f))
            Kpi("Área", fmt(ts.sumOf { it.areaHa }, 2) + " ha", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Plantas", fmt(ts.sumOf { it.plantas ?: 0 }.toDouble()), Modifier.weight(1f))
            Kpi("Custos", if (custosTxt.isBlank()) "—" else custosTxt, Modifier.weight(1f))
        }

        Abas(listOf("Talhões", "Custos", "Atividades", "Pós-colheita", "Indicadores"), aba) { aba = it }
        when (aba) {
            0 -> {
                if (ts.isEmpty()) {
                    EstadoVazio(Icons.Default.Create, "Nenhum talhão ainda", "Crie o primeiro talhão desta propriedade para registrar produção.")
                }
                ts.forEach { t ->
                    Card(Modifier.fillMaxWidth().clickable { onTalhao(t.id) }) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(t.nome, fontWeight = FontWeight.Bold)
                            Text(
                                fmt(t.areaHa, 2) + " ha • " + t.variedades.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                Button(onClick = { novoTalhao = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Novo talhão") }
            }
            1 -> SecaoCustos(p, null)
            2 -> SecaoAtividades(p, null)
            3 -> SecaoPosColheita(p, null)
            else -> IndicadoresConteudo(ts, listOf(p), anoRef, true)
        }

        TextButton(onClick = { excluir = true }) {
            Text("Excluir propriedade", color = MaterialTheme.colorScheme.error)
        }
    }

    if (editar) {
        PropriedadeDialog(p, onSalvar = { Repo.salvarPropriedade(it); editar = false }, onFechar = { editar = false })
    }
    if (novoTalhao) {
        TalhaoDialog(p, null, onSalvar = { Repo.salvarTalhao(it); novoTalhao = false }, onFechar = { novoTalhao = false })
    }
    if (excluir) {
        ConfirmarDialog(
            "Excluir propriedade?",
            "Os custos e atividades desta propriedade também serão apagados. Os talhões precisam ser excluídos antes.",
            onConfirmar = {
                excluir = false
                if (Repo.talhoesDe(p.id).isNotEmpty()) {
                    Toast.makeText(ctx, "Exclua os talhões antes de excluir a propriedade.", Toast.LENGTH_LONG).show()
                } else {
                    onVoltar()
                    Repo.removerPropriedade(p.id)
                }
            },
            onFechar = { excluir = false },
        )
    }
}

@Composable
fun TalhaoDetalhe(t: Talhao, p: Propriedade, onVoltar: () -> Unit) {
    var editar by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var novaProd by remember { mutableStateOf(false) }
    var editProd by remember { mutableStateOf<Producao?>(null) }
    var delProd by remember { mutableStateOf<Producao?>(null) }
    var aba by remember { mutableIntStateOf(0) }
    val prods = Repo.producoes.filter { it.talhaoId == t.id }.sortedByDescending { it.safra }
    val porSafra = prods.filter { !it.estimativa }
        .groupBy { it.safra }
        .map { (ano, l) -> ano to l.sumOf { x -> x.sacas } }
        .sortedByDescending { it.first }
    val irrig = if (t.irrigado) "Irrigado" else "Sem irrigação"
    val ultima = porSafra.firstOrNull()

    Tela {
        TextButton(onClick = onVoltar) { Text("← " + p.nome) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Titulo(t.nome)
                Text(t.cidade + " – " + t.estado, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { editar = true }) { Text("Editar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Área", fmt(t.areaHa, 2) + " ha", Modifier.weight(1f))
            Kpi("Plantas", if (t.plantas == null) "—" else fmt(t.plantas.toDouble()), Modifier.weight(1f))
        }
        if (ultima != null) {
            val pl = t.plantas ?: 0
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Safra " + ultima.first, fmt(ultima.second, 1) + " sacas", Modifier.weight(1f))
                Kpi(
                    "Sacas por hectare",
                    if (t.areaHa > 0) fmt(ultima.second / t.areaHa, 1) else "—",
                    Modifier.weight(1f),
                )
            }
            if (pl > 0) Kpi("Sacas por planta", fmt(ultima.second / pl, 2), Modifier.fillMaxWidth())
        }
        Text(
            "Terreno: " + t.terreno + " • Colheita: " + t.colheita + " • " + irrig,
            style = MaterialTheme.typography.bodySmall,
        )
        Text("Variedades: " + t.variedades.joinToString(", "), style = MaterialTheme.typography.bodySmall)
        t.anoPlantio?.let { Text("Ano de plantio: " + it, style = MaterialTheme.typography.bodySmall) }
        if (t.qualidade.isNotBlank()) Text("Qualidade: " + t.qualidade, style = MaterialTheme.typography.bodySmall)
        if (t.obs.isNotBlank()) Text(t.obs, style = MaterialTheme.typography.bodySmall)

        Abas(listOf("Produção", "Pragas", "Solo", "Custos", "Atividades", "Pós-colheita", "Indicadores"), aba) { aba = it }
        when (aba) {
            0 -> {
                if (prods.isEmpty()) {
                    EstadoVazio(Icons.Default.Create, "Sem produção registrada", "Registre as sacas colhidas de cada variedade e safra.")
                }
                prods.forEach { pr ->
                    val tipo = if (pr.estimativa) "Estimativa" else "Colhida"
                    ItemCard(
                        "Safra " + pr.safra + " • " + pr.variedade,
                        listOf(fmt(pr.sacas, 1) + " sacas (" + fmt(pr.sacas * 60, 0) + " kg)", tipo + " • " + pr.colheita),
                        onEditar = { editProd = pr },
                        onExcluir = { delProd = pr },
                    )
                }
                Button(onClick = { novaProd = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Registrar produção") }
            }
            1 -> SecaoPragas(t)
            2 -> SecaoSolo(t)
            3 -> SecaoCustos(p, t)
            4 -> SecaoAtividades(p, t)
            5 -> SecaoPosColheita(p, t)
            else -> IndicadoresConteudo(listOf(t), listOf(p), ultima?.first, false)
        }

        TextButton(onClick = { excluir = true }) { Text("Excluir talhão", color = MaterialTheme.colorScheme.error) }
    }

    if (editar) TalhaoDialog(p, t, onSalvar = { Repo.salvarTalhao(it); editar = false }, onFechar = { editar = false })
    if (novaProd) ProducaoDialog(t, null, onSalvar = { Repo.salvarProducao(it); novaProd = false }, onFechar = { novaProd = false })
    editProd?.let { pr ->
        ProducaoDialog(t, pr, onSalvar = { Repo.salvarProducao(it); editProd = null }, onFechar = { editProd = null })
    }
    delProd?.let { pr ->
        ConfirmarDialog(
            "Excluir registro de produção?",
            "Safra " + pr.safra + " • " + pr.variedade,
            onConfirmar = { Repo.removerProducao(pr.id); delProd = null },
            onFechar = { delProd = null },
        )
    }
    if (excluir) {
        ConfirmarDialog(
            "Excluir talhão?",
            "A produção deste talhão será apagada. Custos e atividades continuam na propriedade.",
            onConfirmar = {
                excluir = false
                onVoltar()
                Repo.removerTalhao(t.id)
            },
            onFechar = { excluir = false },
        )
    }
}

@Composable
fun SecaoCustos(p: Propriedade, t: Talhao?) {
    var novo by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Custo?>(null) }
    var del by remember { mutableStateOf<Custo?>(null) }
    val lista = Repo.custos
        .filter { it.propriedadeId == p.id && (t == null || it.talhaoId == t.id) }
        .sortedByDescending { it.data }

    totaisPorMoeda(lista).forEach { (m, v) -> Linha("Total (" + m + ")", dinheiro(v, m)) }
    if (lista.isEmpty()) {
        EstadoVazio(Icons.Default.Create, "Nenhum custo registrado", "Registre fertilizantes, mão de obra, combustível e outras despesas.")
    }
    lista.forEach { c ->
        val tal = Repo.talhao(c.talhaoId)?.let { "Talhão: " + it.nome } ?: ""
        ItemCard(
            dataBr(c.data) + " • " + c.categoria,
            listOf(dinheiro(c.valor, c.moeda), c.descricao, tal, c.fornecedor),
            onEditar = { edit = c },
            onExcluir = { del = c },
        )
    }
    Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Adicionar custo") }

    if (novo) CustoDialog(p, t, null, onSalvar = { Repo.salvarCusto(it); novo = false }, onFechar = { novo = false })
    edit?.let { c -> CustoDialog(p, t, c, onSalvar = { Repo.salvarCusto(it); edit = null }, onFechar = { edit = null }) }
    del?.let { c ->
        ConfirmarDialog(
            "Excluir custo?",
            dataBr(c.data) + " • " + c.categoria + " • " + dinheiro(c.valor, c.moeda),
            onConfirmar = { Repo.removerCusto(c.id); del = null },
            onFechar = { del = null },
        )
    }
}

@Composable
fun SecaoAtividades(p: Propriedade, t: Talhao?) {
    var nova by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Atividade?>(null) }
    var del by remember { mutableStateOf<Atividade?>(null) }
    val lista = Repo.atividades
        .filter { it.propriedadeId == p.id && (t == null || it.talhaoId == t.id) }
        .sortedByDescending { it.data }

    if (lista.isEmpty()) {
        EstadoVazio(Icons.Default.Create, "Nenhuma atividade registrada", "Registre adubação, pulverização, poda, colheita e outras operações.")
    }
    lista.forEach { a ->
        val tal = Repo.talhao(a.talhaoId)?.let { "Talhão: " + it.nome } ?: ""
        val prod = if (a.produtos.isBlank()) "" else "Produtos: " + a.produtos + (if (a.quantidade.isBlank()) "" else " (" + a.quantidade + ")")
        val cst = a.custo?.let { "Custo associado: " + fmt(it, 2) } ?: ""
        ItemCard(dataBr(a.data) + " • " + a.tipo, listOf(a.descricao, prod, tal, cst), onEditar = { edit = a }, onExcluir = { del = a })
    }
    Button(onClick = { nova = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Registrar atividade") }

    if (nova) AtividadeDialog(p, t, null, onSalvar = { Repo.salvarAtividade(it); nova = false }, onFechar = { nova = false })
    edit?.let { a -> AtividadeDialog(p, t, a, onSalvar = { Repo.salvarAtividade(it); edit = null }, onFechar = { edit = null }) }
    del?.let { a ->
        ConfirmarDialog(
            "Excluir atividade?",
            dataBr(a.data) + " • " + a.tipo,
            onConfirmar = { Repo.removerAtividade(a.id); del = null },
            onFechar = { del = null },
        )
    }
}
