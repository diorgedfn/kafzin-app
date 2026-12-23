package com.kafzin.app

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

private val LINKS = listOf(
    "Embrapa Café" to "https://www.embrapa.br/cafe",
    "Fundação Procafé" to "https://fundacaoprocafe.com.br",
    "Indicador de preço – CEPEA/ESALQ" to "https://www.cepea.esalq.usp.br",
    "Safra de café – Conab" to "https://www.conab.gov.br",
)

@Composable
fun InicioTela(onIr: (Int) -> Unit, onApoio: (Int) -> Unit, onCalc: () -> Unit, onGuia: () -> Unit, onPriv: () -> Unit) {
    val ctx = LocalContext.current
    var editarPerfil by remember { mutableStateOf(false) }
    var mostrarBiblioteca by remember { mutableStateOf(false) }
    val nome = Repo.produtor.nome
    val cidadeClima = Repo.propriedades.firstOrNull { it.cidade.isNotBlank() }?.cidade ?: ""
    val avisos = avisosManejo()
    val passos = listOf(
        "Cadastrar uma propriedade" to Repo.propriedades.isNotEmpty(),
        "Cadastrar um talhão" to Repo.talhoes.isNotEmpty(),
        "Registrar uma produção" to Repo.producoes.isNotEmpty(),
        "Registrar um custo" to Repo.custos.isNotEmpty(),
    )
    val feitos = passos.count { it.second }

    Tela {
        Titulo(if (nome.isBlank()) "Olá, produtor! ☕" else "Olá, " + nome + "! ☕")

        BannerPrecoCafe()

        BannerClima(cidadeClima, onAbrirClima = { onIr(3) }, onCadastrar = { onIr(1) })

        if (avisos.isNotEmpty()) {
            Secao("Atenção")
            avisos.forEach { AlertaCard(it.texto, it.grave) }
        }

        MesNoCafezal(onGuia)

        if (feitos < passos.size) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Primeiros passos (" + feitos + "/" + passos.size + ")", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { feitos / passos.size.toFloat() }, modifier = Modifier.fillMaxWidth())
                    passos.forEach { (texto, ok) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onIr(1) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(if (ok) "✅" else "⬜")
                            Text(texto)
                        }
                    }
                }
            }
        }

        if (Repo.talhoes.isNotEmpty()) {
            val ultima = Repo.producoes.filter { !it.estimativa }.maxOfOrNull { it.safra }
            val sacasUltima = Repo.producoes.filter { !it.estimativa && it.safra == ultima }.sumOf { it.sacas }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Propriedades", Repo.propriedades.size.toString(), Modifier.weight(1f))
                Kpi("Talhões", Repo.talhoes.size.toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Área total", fmt(Repo.talhoes.sumOf { it.areaHa }, 1) + " ha", Modifier.weight(1f))
                Kpi(
                    if (ultima == null) "Última safra" else "Safra " + ultima,
                    if (ultima == null) "—" else fmt(sacasUltima, 0) + " sacas",
                    Modifier.weight(1f),
                )
            }
        }

        Secao("Atalhos")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Acao("Guia do café", Icons.Default.Info, Modifier.weight(1f)) { onGuia() }
            Acao("Calculadora", Icons.Default.Build, Modifier.weight(1f)) { onCalc() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Acao("Painel", Icons.Default.Info, Modifier.weight(1f)) { onIr(2) }
            Acao("Clima", Icons.Default.DateRange, Modifier.weight(1f)) { onIr(3) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Acao("Agrônomos", Icons.Default.Person, Modifier.weight(1f)) { onApoio(0) }
            Acao("Lojas de insumos", Icons.Default.ShoppingCart, Modifier.weight(1f)) { onApoio(1) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Acao("Financiamento", Icons.Default.Info, Modifier.weight(1f)) { onApoio(2) }
            Acao("Meu perfil", Icons.Default.Person, Modifier.weight(1f)) { editarPerfil = true }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Acao("Privacidade e segurança", Icons.Default.Info, Modifier.weight(1f)) { onPriv() }
            Spacer(Modifier.weight(1f))
        }

        Secao("Mercado")
        BannerCambio()
        BannerMacro()

        OutlinedButton(onClick = { mostrarBiblioteca = !mostrarBiblioteca }, modifier = Modifier.fillMaxWidth()) {
            Text(if (mostrarBiblioteca) "Ocultar links úteis" else "Links úteis")
        }
        if (mostrarBiblioteca) {
            LINKS.forEach { (t, u) ->
                OutlinedButton(onClick = { abrir(ctx, u) }, modifier = Modifier.fillMaxWidth()) { Text(t) }
            }
        }
    }
    if (editarPerfil) ProdutorDialog(onFechar = { editarPerfil = false })
}
