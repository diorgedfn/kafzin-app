package com.kafzin.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun Dialogo(
    titulo: String,
    erro: String?,
    onConfirmar: () -> Unit,
    onFechar: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onFechar, properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = if (Privacidade.bloqueioAtivo) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
        )) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onFechar) { Text("Cancelar") }
                    Text(
                        titulo,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = onConfirmar) { Text("Salvar") }
                }
                HorizontalDivider()
                if (erro != null) {
                    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            erro,
                            Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ConfirmarDialog(titulo: String, texto: String, onConfirmar: () -> Unit, onFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text("Excluir") } },
        dismissButton = { TextButton(onClick = onFechar) { Text("Cancelar") } },
    )
}

// ---------- RF-01 Produtor ----------
@Composable
fun ProdutorDialog(onFechar: () -> Unit) {
    val atual = Repo.produtor
    var nome by remember { mutableStateOf(atual.nome) }
    var telefone by remember { mutableStateOf(atual.telefone) }
    var email by remember { mutableStateOf(atual.email) }
    var pais by remember { mutableStateOf(atual.pais) }
    Dialogo("Meu perfil", null, onConfirmar = {
        Repo.salvarProdutor(Produtor(nome.trim(), telefone.trim(), email.trim(), pais.trim()))
        onFechar()
    }, onFechar = onFechar) {
        Campo("Nome completo", nome, { nome = it }, numerico = false)
        Campo("Telefone", telefone, { telefone = it }, numerico = false)
        Campo("E-mail", email, { email = it }, numerico = false)
        Campo("País", pais, { pais = it }, numerico = false)
    }
}

// ---------- RF-02 Propriedade ----------
@Composable
fun PropriedadeDialog(inicial: Propriedade?, onSalvar: (Propriedade) -> Unit, onFechar: () -> Unit) {
    var nome by remember { mutableStateOf(inicial?.nome ?: "") }
    var cidade by remember { mutableStateOf(inicial?.cidade ?: "") }
    var estado by remember { mutableStateOf(inicial?.estado ?: "") }
    var pais by remember { mutableStateOf(inicial?.pais ?: Repo.produtor.pais) }
    var responsavel by remember { mutableStateOf(inicial?.responsavel ?: Repo.produtor.nome) }
    var telefone by remember { mutableStateOf(inicial?.telefone ?: Repo.produtor.telefone) }
    var email by remember { mutableStateOf(inicial?.email ?: Repo.produtor.email) }
    var areaTotal by remember { mutableStateOf(inicial?.areaTotalHa?.let { num(it) } ?: "") }
    var posse by remember { mutableStateOf(inicial?.posse ?: "") }
    var docOk by remember { mutableStateOf(inicial?.documentacaoOk ?: false) }
    var certs by remember { mutableStateOf((inicial?.certificacoes ?: emptyList()).toSet()) }
    var coop by remember { mutableStateOf(inicial?.cooperativa ?: "") }
    var rendaPct by remember { mutableStateOf(inicial?.rendaCafePct?.toString() ?: "") }
    var descricao by remember { mutableStateOf(inicial?.descricao ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    Dialogo(if (inicial == null) "Nova propriedade" else "Editar propriedade", erro, onConfirmar = {
        if (nome.isBlank() || cidade.isBlank() || estado.isBlank()) {
            erro = "Informe nome, cidade e estado."
        } else {
            onSalvar(
                Propriedade(
                    inicial?.id ?: novoId(), nome.trim(), cidade.trim(), estado.trim(), pais.trim(),
                    responsavel.trim(), telefone.trim(), email.trim(), descricao.trim(),
                    areaTotalHa = areaTotal.toNum(),
                    posse = posse,
                    documentacaoOk = docOk,
                    certificacoes = certs.toList(),
                    cooperativa = coop.trim(),
                    rendaCafePct = rendaPct.trim().toIntOrNull()?.coerceIn(0, 100),
                )
            )
        }
    }, onFechar = onFechar) {
        Campo("Nome da propriedade (ex.: Sítio Alegria)", nome, { nome = it }, numerico = false)
        Campo("Cidade", cidade, { cidade = it }, numerico = false)
        Campo("Estado", estado, { estado = it }, numerico = false)
        Campo("País", pais, { pais = it }, numerico = false)
        Campo("Responsável", responsavel, { responsavel = it }, numerico = false)
        Campo("Telefone", telefone, { telefone = it }, numerico = false)
        Campo("E-mail", email, { email = it }, numerico = false)
        Campo("Descrição (opcional)", descricao, { descricao = it }, numerico = false)
        Secao("Terra, certificações e mercado")
        Campo("Área total da propriedade (ha)", areaTotal, { areaTotal = it })
        Text("Posse da terra", fontWeight = FontWeight.Bold)
        Opcoes(POSSES, posse) { posse = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = docOk, onCheckedChange = { docOk = it })
            Text("Documentação da terra regularizada (matrícula, CAR)")
        }
        Text("Certificações", fontWeight = FontWeight.Bold)
        OpcoesMulti(CERTIFICACOES, certs) { certs = it }
        Campo("Cooperativa ou associação de produtores", coop, { coop = it }, numerico = false)
        Campo("% da renda da família que vem do café", rendaPct, { rendaPct = it })
    }
}

// ---------- RF-03 / RF-04 Talhão ----------
@Composable
fun TalhaoDialog(prop: Propriedade, inicial: Talhao?, onSalvar: (Talhao) -> Unit, onFechar: () -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var nome by remember { mutableStateOf(inicial?.nome ?: "") }
    var cidade by remember { mutableStateOf(inicial?.cidade ?: prop.cidade) }
    var estado by remember { mutableStateOf(inicial?.estado ?: prop.estado) }
    var area by remember { mutableStateOf(if (inicial != null) num(inicial.areaHa) else "") }
    var unidade by remember { mutableStateOf("ha") }
    var terreno by remember { mutableStateOf(inicial?.terreno ?: TERRENOS[0]) }
    var colheita by remember { mutableStateOf(inicial?.colheita ?: COLHEITAS[0]) }
    val atuais = inicial?.variedades ?: emptyList()
    var variedades by remember { mutableStateOf(atuais.filter { it in LISTA_VARIEDADES }.toSet()) }
    var outra by remember { mutableStateOf(atuais.filter { it !in LISTA_VARIEDADES }.joinToString(", ")) }
    var plantas by remember { mutableStateOf(inicial?.plantas?.toString() ?: "") }
    var ano by remember { mutableStateOf(inicial?.anoPlantio?.toString() ?: "") }
    var irrigado by remember { mutableStateOf(inicial?.irrigado ?: false) }
    var qualidade by remember { mutableStateOf(inicial?.qualidade ?: "") }
    var altitude by remember { mutableStateOf(inicial?.altitudeM?.toString() ?: "") }
    var sombra by remember { mutableStateOf(inicial?.sombraPct?.toString() ?: "") }
    var consorcio by remember { mutableStateOf(inicial?.consorcio ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }

    Dialogo(if (inicial == null) "Novo talhão" else "Editar talhão", erro, onConfirmar = {
        val a = area.toNum() ?: 0.0
        val todas = variedades.toList() + outra.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (nome.isBlank() || cidade.isBlank() || estado.isBlank()) {
            erro = "Informe nome, cidade e estado."
        } else if (a <= 0.0) {
            erro = "Informe a área."
        } else if (todas.isEmpty()) {
            erro = "Escolha pelo menos uma variedade."
        } else {
            onSalvar(
                Talhao(
                    id = inicial?.id ?: novoId(),
                    propriedadeId = prop.id,
                    nome = nome.trim(),
                    cidade = cidade.trim(),
                    estado = estado.trim(),
                    areaM2 = if (unidade == "ha") a * 10000.0 else a,
                    terreno = terreno,
                    colheita = colheita,
                    variedades = todas,
                    plantas = plantas.trim().toIntOrNull(),
                    anoPlantio = ano.trim().toIntOrNull(),
                    irrigado = irrigado,
                    qualidade = qualidade.trim(),
                    obs = obs.trim(),
                    altitudeM = altitude.trim().toIntOrNull(),
                    sombraPct = sombra.trim().toIntOrNull()?.coerceIn(0, 100),
                    consorcio = consorcio.trim(),
                )
            )
        }
    }, onFechar = onFechar) {
        Campo("Nome do talhão (ex.: Talhão 01)", nome, { nome = it }, numerico = false)
        Campo("Cidade", cidade, { cidade = it }, numerico = false)
        Campo("Estado", estado, { estado = it }, numerico = false)
        Campo("Área", area, { area = it })
        Opcoes(listOf("ha", "m²"), if (unidade == "ha") "ha" else "m²") { unidade = if (it == "ha") "ha" else "m2" }
        Text("Tipo de terreno", fontWeight = FontWeight.Bold)
        Opcoes(TERRENOS, terreno) { terreno = it }
        Text("Método de colheita", fontWeight = FontWeight.Bold)
        Opcoes(COLHEITAS, colheita) { colheita = it }
        Text("Variedades", fontWeight = FontWeight.Bold)
        OpcoesMulti(LISTA_VARIEDADES, variedades) { variedades = it }
        Campo("Outra variedade (separe por vírgula)", outra, { outra = it }, numerico = false)
        Campo("Quantidade de plantas (opcional)", plantas, { plantas = it })
        Campo("Ano de plantio (opcional)", ano, { ano = it })
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = irrigado, onCheckedChange = { irrigado = it })
            Text("Irrigado")
        }
        Campo("Qualidade / classificação (opcional)", qualidade, { qualidade = it }, numerico = false)
        Secao("Ambiente")
        Campo("Altitude (m)", altitude, { altitude = it })
        OutlinedButton(onClick = {
            scope.launch {
                val a = altitudeDaCidade(cidade)
                if (a != null) {
                    altitude = a.toString()
                } else {
                    Toast.makeText(ctx, "Não foi possível obter a altitude.", Toast.LENGTH_SHORT).show()
                }
            }
        }) { Text("Usar a altitude da cidade (aproximada)") }
        Campo("Sombreamento (% de cobertura)", sombra, { sombra = it })
        Campo("Cultivos consorciados ou árvores de sombra (ex.: banana)", consorcio, { consorcio = it }, numerico = false)
        Campo("Observações (opcional)", obs, { obs = it }, numerico = false)
    }
}

// ---------- RF-05 Produção ----------
@Composable
fun ProducaoDialog(talhao: Talhao, inicial: Producao?, onSalvar: (Producao) -> Unit, onFechar: () -> Unit) {
    var variedade by remember { mutableStateOf(inicial?.variedade ?: talhao.variedades.firstOrNull() ?: "") }
    var safra by remember { mutableStateOf((inicial?.safra ?: LocalDate.now().year).toString()) }
    var sacas by remember { mutableStateOf(if (inicial != null) num(inicial.sacas) else "") }
    var colheita by remember { mutableStateOf(inicial?.colheita ?: talhao.colheita) }
    var estimativa by remember { mutableStateOf(inicial?.estimativa ?: false) }
    var brix by remember { mutableStateOf(inicial?.brix?.let { num(it) } ?: "") }
    var cereja by remember { mutableStateOf(inicial?.pctCereja?.let { num(it) } ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    Dialogo(if (inicial == null) "Registrar produção" else "Editar produção", erro, onConfirmar = {
        val s = sacas.toNum() ?: 0.0
        val ano = safra.trim().toIntOrNull() ?: 0
        if (variedade.isBlank()) {
            erro = "Escolha a variedade."
        } else if (ano < 1990 || ano > 2100) {
            erro = "Informe um ano de safra válido."
        } else if (s <= 0.0) {
            erro = "Informe a quantidade em sacas."
        } else if ((cereja.toNum() ?: 0.0) !in 0.0..100.0) {
            erro = "A porcentagem de frutos cereja deve estar entre 0 e 100."
        } else {
            onSalvar(Producao(inicial?.id ?: novoId(), talhao.id, variedade, ano, s, colheita, estimativa, brix.toNum(), cereja.toNum()))
        }
    }, onFechar = onFechar) {
        Text("Variedade", fontWeight = FontWeight.Bold)
        Opcoes(talhao.variedades, variedade) { variedade = it }
        Campo("Ano da safra", safra, { safra = it })
        Campo("Quantidade (sacas de 60 kg)", sacas, { sacas = it })
        Text("Método de colheita", fontWeight = FontWeight.Bold)
        Opcoes(COLHEITAS, colheita) { colheita = it }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = estimativa, onCheckedChange = { estimativa = it })
            Text("É estimativa (ainda não colhido)")
        }
        Secao("Maturação na colheita (opcional)")
        Campo("Brix médio dos frutos (°Brix)", brix, { brix = it })
        Campo("Frutos cereja (%)", cereja, { cereja = it })
    }
}

// ---------- RF-08 Custos ----------
@Composable
fun CustoDialog(prop: Propriedade, talhaoFixo: Talhao?, inicial: Custo?, onSalvar: (Custo) -> Unit, onFechar: () -> Unit) {
    var categoria by remember { mutableStateOf(inicial?.categoria ?: CATEGORIAS_CUSTO[0]) }
    var talhaoId by remember { mutableStateOf(inicial?.talhaoId ?: talhaoFixo?.id) }
    var descricao by remember { mutableStateOf(inicial?.descricao ?: "") }
    var data by remember { mutableStateOf(if (inicial != null) dataBr(inicial.data) else LocalDate.now().format(FMT_DATA)) }
    var valor by remember { mutableStateOf(if (inicial != null) num(inicial.valor) else "") }
    var moeda by remember { mutableStateOf(inicial?.moeda ?: MOEDAS[0]) }
    var fornecedor by remember { mutableStateOf(inicial?.fornecedor ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    Dialogo(if (inicial == null) "Novo custo" else "Editar custo", erro, onConfirmar = {
        val d = try { LocalDate.parse(data.trim(), FMT_DATA) } catch (e: Exception) { null }
        val v = valor.toNum() ?: 0.0
        if (d == null) {
            erro = "Data inválida. Use dd/mm/aaaa."
        } else if (v <= 0.0) {
            erro = "Informe o valor."
        } else {
            onSalvar(
                Custo(
                    inicial?.id ?: novoId(), prop.id, talhaoId, categoria, descricao.trim(),
                    d.toString(), v, moeda, fornecedor.trim(), obs.trim(),
                )
            )
        }
    }, onFechar = onFechar) {
        Text("Categoria", fontWeight = FontWeight.Bold)
        Opcoes(CATEGORIAS_CUSTO, categoria) { categoria = it }
        if (talhaoFixo == null) SeletorTalhao(prop, talhaoId) { talhaoId = it }
        Campo("Descrição", descricao, { descricao = it }, numerico = false)
        CampoData("Data", data) { data = it }
        Campo("Valor", valor, { valor = it })
        Text("Moeda", fontWeight = FontWeight.Bold)
        Opcoes(MOEDAS, moeda) { moeda = it }
        Campo("Fornecedor (opcional)", fornecedor, { fornecedor = it }, numerico = false)
        Campo("Observações (opcional)", obs, { obs = it }, numerico = false)
    }
}

// ---------- RF-09 Atividades ----------
@Composable
fun AtividadeDialog(prop: Propriedade, talhaoFixo: Talhao?, inicial: Atividade?, onSalvar: (Atividade) -> Unit, onFechar: () -> Unit) {
    var tipo by remember { mutableStateOf(inicial?.tipo ?: TIPOS_ATIVIDADE[0]) }
    var talhaoId by remember { mutableStateOf(inicial?.talhaoId ?: talhaoFixo?.id) }
    var data by remember { mutableStateOf(if (inicial != null) dataBr(inicial.data) else LocalDate.now().format(FMT_DATA)) }
    var descricao by remember { mutableStateOf(inicial?.descricao ?: "") }
    var produtos by remember { mutableStateOf(inicial?.produtos ?: "") }
    var quantidade by remember { mutableStateOf(inicial?.quantidade ?: "") }
    var custo by remember { mutableStateOf(inicial?.custo?.let { num(it) } ?: "") }
    var obs by remember { mutableStateOf(inicial?.obs ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }
    Dialogo(if (inicial == null) "Nova atividade" else "Editar atividade", erro, onConfirmar = {
        val d = try { LocalDate.parse(data.trim(), FMT_DATA) } catch (e: Exception) { null }
        if (d == null) {
            erro = "Data inválida. Use dd/mm/aaaa."
        } else {
            onSalvar(
                Atividade(
                    inicial?.id ?: novoId(), prop.id, talhaoId, tipo, d.toString(), descricao.trim(),
                    produtos.trim(), quantidade.trim(), custo.toNum(), obs.trim(),
                )
            )
        }
    }, onFechar = onFechar) {
        Text("Tipo de atividade", fontWeight = FontWeight.Bold)
        Opcoes(TIPOS_ATIVIDADE, tipo) { tipo = it }
        if (talhaoFixo == null) SeletorTalhao(prop, talhaoId) { talhaoId = it }
        CampoData("Data", data) { data = it }
        Campo("Descrição", descricao, { descricao = it }, numerico = false)
        Campo("Produtos utilizados (opcional)", produtos, { produtos = it }, numerico = false)
        Campo("Quantidade aplicada (opcional)", quantidade, { quantidade = it }, numerico = false)
        Campo("Custo associado (opcional, informativo)", custo, { custo = it })
        Campo("Observações (opcional)", obs, { obs = it }, numerico = false)
    }
}

// ---------- Calculadora → Talhão ----------
@Composable
fun SalvarTalhaoDialog(nomeInicial: String, onFechar: () -> Unit, onSalvar: (String, String?, String) -> Unit) {
    var nome by remember { mutableStateOf(nomeInicial) }
    var propId by remember { mutableStateOf(Repo.propriedades.firstOrNull()?.id) }
    var nomeProp by remember { mutableStateOf("Minha propriedade") }
    var erro by remember { mutableStateOf<String?>(null) }
    Dialogo("Salvar como talhão", erro, onConfirmar = {
        if (nome.isBlank()) {
            erro = "Dê um nome ao talhão."
        } else if (propId == null && nomeProp.isBlank()) {
            erro = "Informe o nome da propriedade."
        } else {
            onSalvar(nome.trim(), propId, nomeProp.trim())
        }
    }, onFechar = onFechar) {
        Text("A simulação vira o ponto de partida do talhão. Depois você registra produção, custos e atividades.")
        Campo("Nome do talhão", nome, { nome = it }, numerico = false)
        Text("Propriedade", fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Repo.propriedades.forEach { p ->
                FilterChip(selected = propId == p.id, onClick = { propId = p.id }, label = { Text(p.nome) })
            }
            FilterChip(selected = propId == null, onClick = { propId = null }, label = { Text("+ Nova propriedade") })
        }
        if (propId == null) Campo("Nome da nova propriedade", nomeProp, { nomeProp = it }, numerico = false)
    }
}

fun criarTalhaoDaSimulacao(
    nome: String,
    propriedadeId: String?,
    nomePropNova: String,
    cidade: String,
    areaM2: Double,
    morro: Boolean,
    mecanica: Boolean,
    variedade: String,
    pes: Int,
): Pair<String, String> {
    var prop = Repo.propriedade(propriedadeId)
    if (prop == null) {
        val nova = Propriedade(
            novoId(), nomePropNova, cidade, "", Repo.produtor.pais,
            Repo.produtor.nome, Repo.produtor.telefone, Repo.produtor.email, "",
        )
        Repo.salvarPropriedade(nova)
        prop = nova
    }
    val t = Talhao(
        id = novoId(),
        propriedadeId = prop.id,
        nome = nome,
        cidade = if (cidade.isBlank()) prop.cidade else cidade,
        estado = prop.estado,
        areaM2 = areaM2,
        terreno = if (morro) "Montanha" else "Plano",
        colheita = if (mecanica) "Mecanizada" else "Manual",
        variedades = listOf(variedade),
        plantas = pes,
        anoPlantio = null,
        irrigado = false,
        qualidade = "",
        obs = "Criado a partir da simulação",
    )
    Repo.salvarTalhao(t)
    return Pair(prop.id, t.id)
}
