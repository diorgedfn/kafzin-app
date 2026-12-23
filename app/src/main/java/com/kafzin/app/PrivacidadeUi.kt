package com.kafzin.app

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val DESC_CLIMA =
    "Envia o nome da cidade da propriedade (e as coordenadas) ao Open-Meteo para trazer previsão, alertas de geada e chuva, histórico de chuva, temperatura e altitude."
private const val DESC_MERCADO =
    "Consulta o dólar (AwesomeAPI), a Selic e a inflação (Banco Central) e mostra os preços do café arábica e robusta do CEPEA/ESALQ. Esses serviços recebem seu endereço IP."
private const val DESC_DIRETORIO =
    "Baixa a lista de profissionais, lojas e bancos cadastrados (planilha pública do Google). O serviço recebe seu endereço IP."

@Composable
fun AvisoConteudo() {
    secoesAviso().forEach { (titulo, paragrafos) ->
        Secao(titulo)
        paragrafos.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun SwitchLinha(titulo: String, descricao: String, marcado: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold)
            Text(descricao, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = marcado, onCheckedChange = onChange)
    }
}

@Composable
private fun Status(ok: Boolean, texto: String) {
    Text((if (ok) "✅ " else "⚠️ ") + texto, style = MaterialTheme.typography.bodyMedium)
}

/** Primeira abertura: aviso de privacidade e escolha explícita dos recursos online. */
@Composable
fun PrimeiroUsoTela() {
    var escolher by remember { mutableStateOf(false) }
    var lerAviso by remember { mutableStateOf(false) }
    var clima by remember { mutableStateOf(false) }
    var mercado by remember { mutableStateOf(false) }
    var diretorio by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Tela {
            Titulo("Bem-vindo ao Kafzin Café ☕")
            Text("Seus dados de lavoura ficam guardados só no seu celular, com criptografia. O app não tem conta de usuário e não envia esses dados ao Kafzin.")
            Text("Alguns recursos usam serviços de terceiros pela internet. Escolha o que quer ativar; você pode mudar a qualquer momento em Privacidade e segurança.")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Secao("Recursos online")
                    if (escolher) {
                        SwitchLinha("Clima e alertas", DESC_CLIMA, clima) { clima = it }
                        SwitchLinha("Cotações e mercado", DESC_MERCADO, mercado) { mercado = it }
                        SwitchLinha("Diretório de parceiros", DESC_DIRETORIO, diretorio) { diretorio = it }
                    } else {
                        Text("• Clima e alertas: " + DESC_CLIMA, style = MaterialTheme.typography.bodySmall)
                        Text("• Cotações e mercado: " + DESC_MERCADO, style = MaterialTheme.typography.bodySmall)
                        Text("• Diretório de parceiros: " + DESC_DIRETORIO, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (escolher) {
                Button(onClick = { Privacidade.registrar(clima, mercado, diretorio) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Confirmar minhas escolhas")
                }
                TextButton(onClick = { escolher = false }, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
            } else {
                Button(onClick = { Privacidade.registrar(true, true, true) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Aceitar e ativar os recursos online")
                }
                OutlinedButton(onClick = { Privacidade.registrar(false, false, false) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Usar somente offline")
                }
                TextButton(onClick = { escolher = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Escolher recurso por recurso")
                }
            }
            OutlinedButton(onClick = { lerAviso = !lerAviso }, modifier = Modifier.fillMaxWidth()) {
                Text(if (lerAviso) "Ocultar o aviso de privacidade" else "Ler o aviso de privacidade completo")
            }
            if (lerAviso) AvisoConteudo()
            Text("Este aplicativo é destinado a maiores de 18 anos.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Tela mostrada quando o bloqueio do app está ativo. */
@Composable
fun TelaBloqueio(onDesbloquear: () -> Unit) {
    LaunchedEffect(Unit) { onDesbloquear() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🔒", style = MaterialTheme.typography.displayMedium)
            Titulo("Kafzin Café bloqueado")
            Text("Confirme sua identidade para abrir o aplicativo.")
            Button(onClick = onDesbloquear) { Text("Desbloquear") }
        }
    }
}

@Composable
fun PrivacidadeTela() {
    val ctx = LocalContext.current
    var aba by remember { mutableIntStateOf(0) }
    var confirmarApagar by remember { mutableStateOf(false) }

    Tela {
        Titulo("Privacidade e segurança")
        Abas(listOf("Meus dados", "Segurança", "Aviso"), aba) { aba = it }
        when (aba) {
            0 -> {
                Secao("Recursos online (consentimento)")
                Text(
                    "Aviso aceito em " + (if (Privacidade.aceiteData.isBlank()) "—" else dataBr(Privacidade.aceiteData)) +
                        " (versão " + Legal.VERSAO_AVISO + ").",
                    style = MaterialTheme.typography.bodySmall,
                )
                SwitchLinha("Clima e alertas", DESC_CLIMA, Privacidade.climaAtivo) { Privacidade.definirClima(it) }
                SwitchLinha("Cotações e mercado", DESC_MERCADO, Privacidade.mercadoAtivo) { Privacidade.definirMercado(it) }
                SwitchLinha("Diretório de parceiros", DESC_DIRETORIO, Privacidade.diretorioAtivo) { Privacidade.definirDiretorio(it) }

                Secao("Resumo dos dados guardados no celular")
                val perfil = Repo.produtor.nome.isNotBlank() || Repo.produtor.telefone.isNotBlank() || Repo.produtor.email.isNotBlank()
                Linha("Perfil", if (perfil) "preenchido" else "vazio")
                Linha("Propriedades", Repo.propriedades.size.toString())
                Linha("Talhões", Repo.talhoes.size.toString())
                Linha("Registros de produção", Repo.producoes.size.toString())
                Linha("Custos", Repo.custos.size.toString())
                Linha("Atividades", Repo.atividades.size.toString())
                Linha("Análises de solo", Repo.analises.size.toString())
                Linha("Monitoramentos de pragas", Repo.monitoramentos.size.toString())
                Linha("Lotes de pós-colheita", Repo.lotes.size.toString())

                Secao("Seus direitos")
                Text("Corrigir: edite os registros no próprio app.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = { Exportador.json(ctx, Repo.exportarJson(), "meus_dados_kafzin.json") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Exportar todos os meus dados (JSON)") }
                Text(
                    "O arquivo exportado não é criptografado e contém seus dados e contatos: compartilhe só com quem você confia.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = {
                        Privacidade.revogarRecursosOnline()
                        Toast.makeText(ctx, "Recursos online desativados", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Revogar o consentimento dos recursos online") }
                Button(
                    onClick = { confirmarApagar = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Apagar todos os meus dados") }

                Secao("Canal do titular")
                Text(contatoPrivacidadeTexto())
                if (Legal.CONTATO_PRIVACIDADE.isNotBlank()) {
                    OutlinedButton(
                        onClick = { abrir(ctx, "mailto:" + Legal.CONTATO_PRIVACIDADE) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Escrever para o canal de privacidade") }
                }
            }
            1 -> {
                val seguro = Seguranca.dispositivoSeguro(ctx)
                Secao("Proteção dos dados")
                Status(
                    Privacidade.criptografiaOk,
                    if (Privacidade.criptografiaOk) "Dados criptografados no aparelho (AES-256, Android Keystore)"
                    else "Criptografia indisponível neste aparelho: os dados estão sem a criptografia do app",
                )
                Status(true, "Backup do Android desativado para os dados do app")
                Status(true, "Conexões somente por HTTPS")
                Status(true, "Apenas a permissão de internet: o app não acessa contatos, localização, câmera nem arquivos")
                Status(true, "Sem anúncios nem ferramentas de rastreamento")

                Secao("Bloqueio do app")
                SwitchLinha(
                    "Bloquear com a tela de bloqueio do celular",
                    "Pede PIN, padrão ou biometria ao abrir o app e depois de 1 minuto em segundo plano. Também oculta o conteúdo em capturas de tela e na lista de apps recentes.",
                    Privacidade.bloqueioAtivo,
                ) { novo ->
                    if (novo && !seguro) {
                        Toast.makeText(ctx, "Defina antes um PIN, padrão ou biometria nas configurações do celular.", Toast.LENGTH_LONG).show()
                    } else {
                        Privacidade.definirBloqueio(novo)
                    }
                }
                if (!seguro) {
                    Text(
                        "Seu celular ainda não tem bloqueio de tela. Defina um nas configurações do Android para usar esta opção.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Secao("Boas práticas")
                Text("• Mantenha o Android e o app atualizados.", style = MaterialTheme.typography.bodyMedium)
                Text("• Use bloqueio de tela no celular.", style = MaterialTheme.typography.bodyMedium)
                Text("• Compartilhe arquivos exportados somente com quem precisa.", style = MaterialTheme.typography.bodyMedium)
                Text("• Instale o app apenas pelo canal indicado pelo Kafzin.", style = MaterialTheme.typography.bodyMedium)
            }
            else -> AvisoConteudo()
        }
    }

    if (confirmarApagar) {
        ConfirmarDialog(
            "Apagar todos os dados?",
            "Isso apaga do celular o perfil, propriedades, talhões, produção, custos, atividades, análises, monitoramentos, lotes e as suas escolhas de privacidade. Não pode ser desfeito.",
            onConfirmar = {
                confirmarApagar = false
                Repo.apagarTudo(ctx)
            },
            onFechar = { confirmarApagar = false },
        )
    }
}
