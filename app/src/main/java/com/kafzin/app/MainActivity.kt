package com.kafzin.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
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
    private var ultimoFundo = 0L

    private val credencial = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) Seguranca.bloqueado = false
    }

    /** Pede PIN, padrão ou biometria do celular (tela de bloqueio do Android). */
    private fun pedirCredencial() {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val intent = if (km.isDeviceSecure) {
            km.createConfirmDeviceCredentialIntent("Kafzin Café", "Confirme sua identidade para abrir o app")
        } else {
            null
        }
        if (intent == null) Seguranca.bloqueado = false else credencial.launch(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Privacidade.init(applicationContext)
        Repo.init(applicationContext)
        Diretorio.init(applicationContext)
        Seguranca.limparExportacoesAntigas(applicationContext)
        if (Privacidade.bloqueioAtivo) Seguranca.bloqueado = true
        setContent {
            val protegido = Privacidade.bloqueioAtivo
            LaunchedEffect(protegido) {
                if (protegido) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            KafzinTheme { App(onDesbloquear = { pedirCredencial() }) }
        }
    }

    override fun onStart() {
        super.onStart()
        if (Privacidade.bloqueioAtivo && ultimoFundo > 0L && SystemClock.elapsedRealtime() - ultimoFundo > 60_000L) {
            Seguranca.bloqueado = true
        }
    }

    override fun onStop() {
        ultimoFundo = SystemClock.elapsedRealtime()
        super.onStop()
    }
}

@Composable
fun App(onDesbloquear: () -> Unit) {
    if (!Privacidade.aceitou) {
        PrimeiroUsoTela()
    } else if (Seguranca.bloqueado) {
        TelaBloqueio(onDesbloquear)
    } else {
        AppPrincipal()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPrincipal() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var verCalc by rememberSaveable { mutableStateOf(false) }
    var verGuia by rememberSaveable { mutableStateOf(false) }
    var verPriv by rememberSaveable { mutableStateOf(false) }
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
    BackHandler(enabled = verCalc || verGuia || verPriv || tab != 0) {
        if (verCalc) {
            verCalc = false
        } else if (verGuia) {
            verGuia = false
        } else if (verPriv) {
            verPriv = false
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
                            verPriv = false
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
            } else if (verPriv) {
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { verPriv = false }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("← Voltar")
                    }
                    Box(Modifier.weight(1f)) { PrivacidadeTela() }
                }
            } else {
                when (tab) {
                    0 -> InicioTela(
                        onIr = { tab = it },
                        onApoio = { apoioSub = it; tab = 4 },
                        onCalc = { verCalc = true },
                        onGuia = { verGuia = true },
                        onPriv = { verPriv = true },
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
