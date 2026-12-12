package com.kafzin.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CalculadoraTela(cidade: String, onSalva: (String, String) -> Unit) {
    val ctx = LocalContext.current
    var area by rememberSaveable { mutableStateOf("1") }
    var unidade by rememberSaveable { mutableStateOf("ha") }
    var morro by rememberSaveable { mutableStateOf(false) }
    var mecanica by rememberSaveable { mutableStateOf(false) }
    var varIdx by rememberSaveable { mutableIntStateOf(0) }
    var personalizado by rememberSaveable { mutableStateOf(false) }
    var linhaTxt by rememberSaveable { mutableStateOf("") }
    var plantaTxt by rememberSaveable { mutableStateOf("") }
    var muda by rememberSaveable { mutableStateOf("") }
    var adubo by rememberSaveable { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }

    val v = VARIEDADES[varIdx]
    val areaM2 = (area.toNum() ?: 0.0) * (if (unidade == "ha") 10000.0 else 1.0)
    val r = calcular(
        areaM2 = areaM2,
        morro = morro,
        mecanica = mecanica,
        v = v,
        linhaCustom = if (personalizado) linhaTxt.toNum() else null,
        plantaCustom = if (personalizado) plantaTxt.toNum() else null,
        precoMuda = muda.toNum(),
        precoAdubo = adubo.toNum(),
    )

    Tela {
        Titulo("Calculadora de lavoura")
        Text("O resultado atualiza enquanto você preenche.", style = MaterialTheme.typography.bodySmall)

        if (r == null) {
            Card(Modifier.fillMaxWidth()) {
                Text("Informe a área para ver a estimativa.", Modifier.padding(16.dp))
            }
        } else {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resultado estimado", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Linha("Total de pés", fmt(r.pes.toDouble()) + " mudas")
                    Linha("Pés por 1.000 m²", fmt(r.pesPor1000m2))
                    Linha("Espaçamento", fmt(r.linha, 2) + " × " + fmt(r.planta, 2) + " m")
                    Linha("Aproveitamento da área", fmt(r.aproveitamento) + "%")
                    Linha("Adubo anual", fmt(r.aduboKgAno) + " kg")
                    Linha("Adubo por pé", fmt(r.aduboKgPorPe, 2) + " kg")
                    r.custoMudas?.let { Linha("Mudas", brl(it)) }
                    r.custoAdubo?.let { Linha("Adubo (1º ano)", brl(it)) }
                    if (r.custoMudas != null || r.custoAdubo != null) {
                        HorizontalDivider()
                        Linha("Total", brl((r.custoMudas ?: 0.0) + (r.custoAdubo ?: 0.0)))
                    }
                }
            }
            Button(onClick = { salvando = true }, modifier = Modifier.fillMaxWidth()) { Text("Salvar como talhão") }
            OutlinedButton(onClick = { compartilhar(ctx, resumo(r, v.nome)) }, modifier = Modifier.fillMaxWidth()) {
                Text("Compartilhar")
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Secao("Sua área")
                Campo("Área", area, { area = it })
                Opcoes(listOf("ha", "m²"), if (unidade == "ha") "ha" else "m²") { unidade = if (it == "ha") "ha" else "m2" }
                Text("Terreno", fontWeight = FontWeight.Bold)
                Opcoes(listOf("Plano", "Morro"), if (morro) "Morro" else "Plano") { morro = it == "Morro" }
                Text("Colheita", fontWeight = FontWeight.Bold)
                Opcoes(listOf("Manual", "Mecânica"), if (mecanica) "Mecânica" else "Manual") { mecanica = it == "Mecânica" }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Secao("Variedade e espaçamento")
                Opcoes(VARIEDADES.map { it.nome }, v.nome) { n -> varIdx = VARIEDADES.indexOfFirst { it.nome == n } }
                Text(
                    "Sugerido: " + fmt(v.linha, 1) + " m × " + fmt(v.planta, 1) + " m",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = personalizado, onCheckedChange = { personalizado = it })
                    Text("Espaçamento personalizado")
                }
                if (personalizado) {
                    Campo("Entre linhas (m)", linhaTxt, { linhaTxt = it })
                    Campo("Entre plantas (m)", plantaTxt, { plantaTxt = it })
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Secao("Custos (opcional)")
                Campo("Preço por muda (R$)", muda, { muda = it })
                Campo("Preço do adubo (R$/kg)", adubo, { adubo = it })
            }
        }

        Text(
            "⚠️ Estimativas orientativas. Espaçamento, densidade e adubação variam conforme análise de solo, " +
                "altitude e manejo. Consulte sempre um Engenheiro Agrônomo habilitado.",
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (salvando && r != null) {
        SalvarTalhaoDialog(
            nomeInicial = v.nome,
            onFechar = { salvando = false },
            onSalvar = { nomeT, propId, nomeProp ->
                val ids = criarTalhaoDaSimulacao(nomeT, propId, nomeProp, cidade, areaM2, morro, mecanica, v.nome, r.pes)
                salvando = false
                onSalva(ids.first, ids.second)
            },
        )
    }
}
