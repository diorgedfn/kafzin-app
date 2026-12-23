package com.kafzin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val MESES = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

private fun nomeMes(chave: String): String = MESES[chave.substring(5, 7).toInt() - 1]

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClimaTela(cidade: String, onCidade: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var clima by remember { mutableStateOf<Clima?>(null) }
    var prev by remember { mutableStateOf<Previsao?>(null) }

    suspend fun buscar(nome: String) {
        if (!Privacidade.climaAtivo) {
            erro = "O clima está desativado. Ative em Privacidade e segurança."
            return
        }
        carregando = true
        erro = null
        try {
            val c = ClimaApi.buscarCidade(nome) ?: throw IllegalStateException("Cidade não encontrada.")
            clima = ClimaApi.carregar(c)
            prev = PrevisaoApi.carregar(c)
        } catch (e: Exception) {
            clima = null
            prev = null
            erro = if (e is IllegalStateException) e.message else "Sem conexão ou serviço indisponível."
        } finally {
            carregando = false
        }
    }

    LaunchedEffect(Unit) { if (cidade.isNotBlank()) buscar(cidade) }

    Tela {
        Titulo("Clima")
        val cidades = Repo.propriedades.filter { it.cidade.isNotBlank() }
        if (cidades.isNotEmpty()) {
            Text("Usar a localização de:", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cidades.forEach { pr ->
                    FilterChip(
                        selected = cidade == pr.cidade,
                        onClick = {
                            onCidade(pr.cidade)
                            scope.launch { buscar(pr.cidade) }
                        },
                        label = { Text(pr.nome) },
                    )
                }
            }
        }
        Campo("Cidade (ex.: Machado)", cidade, onCidade, numerico = false)
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !carregando && cidade.isNotBlank(),
            onClick = { scope.launch { buscar(cidade) } },
        ) { Text(if (carregando) "Carregando…" else "Ver clima") }

        if (carregando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        prev?.let { p ->
            Secao("Próximos 7 dias")
            alertasDe(p).forEach { AlertaCard(it.texto, it.grave) }
            p.dias.forEach { d ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(diaCurto(d.data), fontWeight = FontWeight.Bold)
                        Text(fmt(d.tmin, 0) + "° – " + fmt(d.tmax, 0) + "°C")
                        Text(fmt(d.chuvaMm, 1) + " mm (" + d.probChuva + "%)")
                    }
                }
            }
            Text(
                "Previsão de modelo meteorológico (Open-Meteo). Alertas usam limites ajustáveis e não substituem a avaliação local.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        clima?.let { c ->
            val seco = c.mensalMm.minByOrNull { it.second }
            val umido = c.mensalMm.maxByOrNull { it.second }
            Secao("Chuva dos últimos 12 meses")
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(c.cidade, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Linha("Total em 12 meses", fmt(c.totalAnoMm) + " mm")
                    seco?.let { Linha("Mês mais seco", nomeMes(it.first) + " (" + fmt(it.second) + " mm)") }
                    umido?.let { Linha("Mês mais chuvoso", nomeMes(it.first) + " (" + fmt(it.second) + " mm)") }
                    Linha("Próximos 16 dias", fmt(c.previsao16DiasMm) + " mm")
                }
            }
            val max = c.mensalMm.maxOf { it.second }.coerceAtLeast(1.0)
            Row(
                Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                c.mensalMm.forEach { (mes, mm) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .width(16.dp)
                                .height((100.0 * mm / max).dp.coerceAtLeast(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(nomeMes(mes), fontSize = 9.sp)
                    }
                }
            }
            Text("Fonte: Open-Meteo (reanálise ERA5).", style = MaterialTheme.typography.bodySmall)
        }
    }
}
