package com.kafzin.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------- Tema (claro e escuro) ----------
@Composable
fun KafzinTheme(content: @Composable () -> Unit) {
    val cores = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFF8FD3A0),
            onPrimary = Color(0xFF00391C),
            primaryContainer = Color(0xFF1F4A30),
            onPrimaryContainer = Color(0xFFD7EBD9),
            secondary = Color(0xFFD7B59A),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2E5E3E),
            secondary = Color(0xFF6F4E37),
            primaryContainer = Color(0xFFD7EBD9),
            onPrimaryContainer = Color(0xFF0E2A18),
            tertiaryContainer = Color(0xFFFFE9B5),
            onTertiaryContainer = Color(0xFF3A2A00),
        )
    }
    MaterialTheme(colorScheme = cores, content = content)
}

// ---------- Utilidades ----------
private val ESQUEMAS_PERMITIDOS = setOf("https", "mailto", "geo", "tel")

/** Abre um link em outro app, somente com esquemas seguros (https, mailto, geo, tel). */
fun abrir(ctx: Context, uri: String) {
    val esquema = try { Uri.parse(uri).scheme?.lowercase() } catch (e: Exception) { null }
    if (esquema == null || esquema !in ESQUEMAS_PERMITIDOS) {
        Toast.makeText(ctx, "Link não permitido", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Não foi possível abrir", Toast.LENGTH_SHORT).show()
    }
}

fun compartilhar(ctx: Context, texto: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    ctx.startActivity(Intent.createChooser(i, "Compartilhar"))
}

fun String.toNum(): Double? = trim().replace(',', '.').toDoubleOrNull()

// ---------- Estrutura de tela ----------
@Composable
fun Tela(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun Titulo(t: String) {
    Text(t, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
}

@Composable
fun Secao(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
fun Linha(a: String, b: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(a)
        Text(b, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Campo(label: String, valor: String, onChange: (String) -> Unit, numerico: Boolean = true) {
    OutlinedTextField(
        value = valor,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numerico) KeyboardType.Decimal else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Campo de data com calendário (guarda o texto no formato dd/mm/aaaa). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoData(rotulo: String, valor: String, onChange: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(rotulo) },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable { aberto = true })
    }
    if (aberto) {
        val inicial = try {
            LocalDate.parse(valor, FMT_DATA).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } catch (e: Exception) {
            null
        }
        val estado = rememberDatePickerState(initialSelectedDateMillis = inicial)
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton(onClick = {
                    val m = estado.selectedDateMillis
                    if (m != null) {
                        onChange(Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate().format(FMT_DATA))
                    }
                    aberto = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { aberto = false }) { Text("Cancelar") } },
        ) { DatePicker(state = estado) }
    }
}

// ---------- Seleção por chips (quebram linha, sem rolagem escondida) ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Opcoes(opcoes: List<String>, selecionado: String, onSel: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        opcoes.forEach { o ->
            FilterChip(selected = selecionado == o, onClick = { onSel(o) }, label = { Text(o) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpcoesMulti(opcoes: List<String>, selecionados: Set<String>, onChange: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        opcoes.forEach { o ->
            FilterChip(
                selected = o in selecionados,
                onClick = { onChange(if (o in selecionados) selecionados - o else selecionados + o) },
                label = { Text(o) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeletorTalhao(prop: Propriedade, talhaoId: String?, onSel: (String?) -> Unit) {
    Text("Talhão", fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilterChip(selected = talhaoId == null, onClick = { onSel(null) }, label = { Text("Toda a propriedade") })
        Repo.talhoesDe(prop.id).forEach { t ->
            FilterChip(selected = talhaoId == t.id, onClick = { onSel(t.id) }, label = { Text(t.nome) })
        }
    }
}

@Composable
fun Abas(abas: List<String>, sel: Int, onSel: (Int) -> Unit) {
    ScrollableTabRow(selectedTabIndex = sel, edgePadding = 0.dp) {
        abas.forEachIndexed { i, t ->
            Tab(selected = sel == i, onClick = { onSel(i) }, text = { Text(t, maxLines = 1) })
        }
    }
}

// ---------- Componentes visuais ----------
@Composable
fun EstadoVazio(icone: ImageVector, titulo: String, texto: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
        Text(titulo, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        Text(texto, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Kpi(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                valor,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun Acao(rotulo: String, icone: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.clickable { onClick() }) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icone, null, tint = MaterialTheme.colorScheme.primary)
            Text(rotulo, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AlertaCard(texto: String, grave: Boolean) {
    val fundo = if (grave) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val letra = if (grave) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = fundo)) {
        Text(
            (if (grave) "⚠️ " else "ℹ️ ") + texto,
            Modifier.padding(12.dp),
            color = letra,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
