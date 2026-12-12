package com.kafzin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(applicationContext)
        Diretorio.init(applicationContext)
        setContent { KafzinTheme { App() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var verCalc by rememberSaveable { mutableStateOf(false) }
    var verGuia by rememberSaveable { mutableStateOf(false) }
    var cidade by rememberSaveable { mutableStateOf("") }
    var propAberta by rememberSaveable { mutableStateOf<String?>(null) }
    var talhaoAberto by rememberSaveable { mutableStateOf<String?>(null) }
    var apoioSub by rememberSaveable { mutableIntStateOf(0) }
    val snack = remember { SnackbarHostState() }

    // Mensagem de confirmação (ex.: "Talhão salvo") depois de salvar ou excluir
    LaunchedEffect(Aviso.msg) {
        val m = Aviso.msg
        if (m != null) {
            Aviso.msg = null
            snack.showSnackbar(m)
        }
    }

    // Botão "voltar" do celular navega dentro do app antes de sair
    BackHandler(enabled = verCalc || verGuia || tab != 0) {
        if (verCalc) {
            verCalc = false
        } else if (verGuia) {
            verGuia = false
        } else if (tab == 1 && talhaoAberto != null) {
            talhaoAberto = null
        } else if (tab == 1 && propAberta != null) {
            propAberta = null
        } else {
            tab = 0
        }
    }

    val itens = listOf(
        "Início" to Icons.Default.Home,
        "Propriedades" to Icons.Default.Create,
        "Painel" to Icons.Default.Info,
        "Clima" to Icons.Default.DateRange,
        "Apoio" to Icons.Default.Person,
    )
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kafzin • Café", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar {
                itens.forEachIndexed { i, (nome, icone) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = {
                            tab = i
                            verCalc = false
                            verGuia = false
                        },
                        icon = { Icon(icone, nome) },
                        label = { Text(nome, maxLines = 1, fontSize = 10.sp) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (verCalc) {
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { verCalc = false }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("← Voltar")
                    }
                    Box(Modifier.weight(1f)) {
                        CalculadoraTela(cidade) { pid, tid ->
                            propAberta = pid
                            talhaoAberto = tid
                            verCalc = false
                            tab = 1
                        }
                    }
                }
            } else if (verGuia) {
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { verGuia = false }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("← Voltar")
                    }
                    Box(Modifier.weight(1f)) { GuiaTela() }
                }
            } else {
                when (tab) {
                    0 -> InicioTela(
                        onIr = { tab = it },
                        onApoio = { apoioSub = it; tab = 4 },
                        onCalc = { verCalc = true },
                        onGuia = { verGuia = true },
                    )
                    1 -> PropriedadesTela(propAberta, talhaoAberto, { p, t -> propAberta = p; talhaoAberto = t }) {
                        tab = 0
                        verCalc = true
                    }
                    2 -> PainelTela()
                    3 -> ClimaTela(cidade) { cidade = it }
                    else -> ApoioTela(apoioSub, { apoioSub = it }, cidade) { cidade = it }
                }
            }
        }
    }
}
