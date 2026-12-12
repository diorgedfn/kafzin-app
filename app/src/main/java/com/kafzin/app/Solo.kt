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

private fun delta(v: Double, ant: Double?): String {
    if (ant == null) return ""
    val d = v - ant
    return if (d > 0.004) " (▲ +" + fmt(d, 2) + ")" else if (d < -0.004) " (▼ " + fmt(d, 2) + ")" else " (=)"
}

@Composable
fun SecaoSolo(t: Talhao) {
    var novo by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<AnaliseSolo?>(null) }
    var del by remember { mutableStateOf<AnaliseSolo?>(null) }
    val lista = Repo.analises.filter { it.talhaoId == t.id }.sortedByDescending { it.data }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Análise de solo", fontWeight = FontWeight.Bold)
            Text(
                "Registre os valores do laudo do laboratório, nas unidades do laudo, e compare análises ao longo do tempo. " +
                    "A análise orienta a calagem e a adubação. Amostragem usual: 0 a 20 cm sob a projeção da copa. " +
                    "Interprete os resultados com seu agrônomo, pois as faixas dependem do método e do tipo de solo.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    if (lista.isEmpty()) {
        EstadoVazio(Icons.Default.Create, "Nenhuma análise registrada", "Registre pH, matéria orgânica, nutrientes e saturação por bases.")
    }
    lista.forEachIndexed { i, a ->
        val ant = lista.getOrNull(i + 1)
        val linhas = mutableListOf<String>()
        a.pH?.let { linhas.add("pH " + fmt(it, 1) + delta(it, ant?.pH)) }
        a.mo?.let { linhas.add("Matéria orgânica " + fmt(it, 1) + delta(it, ant?.mo)) }
        a.p?.let { linhas.add("Fósforo (P) " + fmt(it, 1) + delta(it, ant?.p)) }
        a.k?.let { linhas.add("Potássio (K) " + fmt(it, 1) + delta(it, ant?.k)) }
        a.ca?.let { linhas.add("Cálcio (Ca) " + fmt(it, 1) + delta(it, ant?.ca)) }
        a.mg?.let { linhas.add("Magnésio (Mg) " + fmt(it, 1) + delta(it, ant?.mg)) }
        a.v?.let { linhas.add("Saturação por bases (V) " + fmt(it, 0) + "%" + delta(it, ant?.v)) }
        if (a.lab.isNotBlank()) linhas.add("Laboratório: " + a.lab)
        if (a.obs.isNotBlank()) linhas.add(a.obs)
        ItemCard(dataBr(a.data) + " • Análise de solo", linhas, onEditar = { edit = a }, onExcluir = { del = a })
    }
    Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Registrar análise") }

    if (novo) AnaliseDialog(t, null, onSalvar = { Repo.salvarAnalise(it); novo = false }, onFechar = { novo = false })
    edit?.let { a -> AnaliseDialog(t, a, onSalvar = { Repo.salvarAnalise(it); edit = null }, onFechar = { edit = null }) }
    del?.let { a ->
        ConfirmarDialog(
            "Excluir análise?",
            dataBr(a.data) + " • " + t.nome,
            onConfirmar = { Repo.removerAnalise(a.id); del = null },
            onFechar = { del = null },
        )
    }
}

@Composable
fun AnaliseDialog(t: Talhao, inicial: AnaliseSolo?, onSalvar: (AnaliseSolo) -> Unit, onFechar: () -> Unit) {
    var data by remember { mutableStateOf(if (inicial != null) dataBr(inicial.data) else LocalDate.now().format(FMT_DATA)) }
    var lab by remember { mutableStateOf(inicial?.lab ?: "") }
    var ph by remember { mutableStateOf(inicial?.pH?.let { num(it) } ?: "") }
    var mo by remember { mutableStateOf(inicial?.mo?.let { num(it) } ?: "") }
    var p by remember { mutableStateOf(inicial?.p?.let { num(it) } ?: "") }
    var k by remember { mutableStateOf(inicial?.k?.let { num(it) } ?: "") }
    var ca by remember { mutableStateOf(inicial?.ca?.let { num(it) } ?: "") }
    var mg by remember { mutableStateOf(inicial?.mg?.let { num(it) } ?: "") }
    var v by remember { mutableStateOf(inicial?.v?.let { num(it) } ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }

    Dialogo(if (inicial == null) "Registrar análise de solo" else "Editar análise de solo", erro, onConfirmar = {
        val d = try { LocalDate.parse(data.trim(), FMT_DATA) } catch (e: Exception) { null }
        val valores = listOf(ph, mo, p, k, ca, mg, v).map { it.toNum() }
        if (d == null) {
            erro = "Data inválida."
        } else if (valores.all { it == null }) {
            erro = "Informe pelo menos um valor do laudo."
        } else if ((ph.toNum() ?: 7.0) !in 0.0..14.0) {
            erro = "O pH deve estar entre 0 e 14."
        } else if ((v.toNum() ?: 0.0) !in 0.0..100.0) {
            erro = "A saturação por bases (V) deve estar entre 0 e 100%."
        } else {
            onSalvar(
                AnaliseSolo(
                    inicial?.id ?: novoId(), t.id, d.toString(), lab.trim(),
                    ph.toNum(), mo.toNum(), p.toNum(), k.toNum(), ca.toNum(), mg.toNum(), v.toNum(), obs.trim(),
                )
            )
        }
    }, onFechar = onFechar) {
        Text("Talhão: " + t.nome, fontWeight = FontWeight.Bold)
        CampoData("Data da análise", data) { data = it }
        Campo("Laboratório (opcional)", lab, { lab = it }, numerico = false)
        Text("Use as unidades do laudo e o mesmo método de um ano para o outro.", style = MaterialTheme.typography.bodySmall)
        Campo("pH", ph, { ph = it })
        Campo("Matéria orgânica", mo, { mo = it })
        Campo("Fósforo (P)", p, { p = it })
        Campo("Potássio (K)", k, { k = it })
        Campo("Cálcio (Ca)", ca, { ca = it })
        Campo("Magnésio (Mg)", mg, { mg = it })
        Campo("Saturação por bases (V, %)", v, { v = it })
        Campo("Observações (ex.: atividade biológica, micronutrientes)", obs, { obs = it }, numerico = false)
    }
}
