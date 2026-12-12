package com.kafzin.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

data class EtapaGuia(val titulo: String, val itens: List<String>)

data class MesGuia(val mes: String, val fase: String, val tarefas: List<String>)

/** Conteúdo baseado em Embrapa Café, EPAMIG, Incaper, Procafé e ESALQ/USP (ver "Fontes"). */
val ETAPAS_GUIA = listOf(
    EtapaGuia(
        "1. Antes do plantio",
        listOf(
            "Faça uma análise de solo representativa, de preferência nas camadas de 0 a 20 cm e de 20 a 40 cm.",
            "Corrija a acidez: quando possível, aplique o calcário de 60 a 90 dias antes do plantio e incorpore de 0 a 20 cm.",
            "Doses e fontes de adubo de cova dependem do solo, da cultivar e do sistema: defina com um engenheiro agrônomo.",
        ),
    ),
    EtapaGuia(
        "2. Sementes e mudas",
        listOf(
            "Semente de boa qualidade condiciona a produtividade da lavoura.",
            "A emergência das plântulas ocorre de 4 a 5 semanas depois da semeadura.",
            "O manual da Embrapa Café traz os capítulos de produção de mudas e implantação da lavoura (veja em Fontes).",
        ),
    ),
    EtapaGuia(
        "3. Plantio e formação",
        listOf(
            "O manual da Embrapa Café traz recomendações de adubação logo após o plantio e de adubação de formação; as doses dependem da análise de solo.",
            "Registre no app a área, o número de plantas e o ano de plantio de cada talhão: isso permite calcular a produtividade por planta e por hectare.",
        ),
    ),
    EtapaGuia(
        "4. Lavoura em produção: nutrição",
        listOf(
            "Adube com base em análises de solo e foliar, de forma equilibrada, parcelando em intervalos de cerca de 40 dias no período chuvoso.",
            "Análise foliar: colete 100 folhas em 25 plantas por talhão, no 3º ou 4º par de folhas, entre as fases de chumbinho e chumbão, cerca de 30 dias após a última adubação.",
            "Calagem em lavoura em produção: em área total, conforme a análise de solo, logo após a colheita.",
        ),
    ),
    EtapaGuia(
        "5. Água",
        listOf(
            "A falta de água pesa mais em quatro fases: chumbinho, granação, maturação e abotoamento.",
            "Durante o chumbinho e a granação, déficit hídrico reduz o tamanho dos frutos.",
            "Depois da granação, um período mais seco (maturação e repouso) é desejável, pois é quando se formam as gemas florais da próxima safra.",
        ),
    ),
    EtapaGuia(
        "6. Pragas e doenças",
        listOf(
            "Broca-do-café: monitore em 30 plantas por talhão, de 80 a 90 dias após a 1ª florada, a cada 15 dias até abril. Controle quando 3% ou mais dos frutos estiverem brocados.",
            "Bicho-mineiro: controle quando 20% ou mais das folhas amostradas tiverem minas ativas. O nível varia com a região e a época (no período seco costuma ser maior).",
            "Ferrugem: dá para medir a incidência (50 plantas, 50 folhas do 3º/4º par, % com pústulas), mas a Procafé não usa esse índice para decidir fungicida. A decisão segue o calendário de tratamento indicado pelo agrônomo.",
            "Depois da colheita, frutos que sobram na planta e no chão mantêm a broca na entressafra: faça a repasse.",
        ),
    ),
    EtapaGuia(
        "7. Colheita",
        listOf(
            "Em Minas Gerais, a colheita começa em maio e vai até meados de julho ou agosto.",
            "Mapeie os talhões por estágio de maturação e comece pelos que têm mais frutos maduros.",
            "Procure colher a maior quantidade possível de frutos cereja: frutos secos na planta ficam mais sujeitos a microrganismos indesejados.",
            "Logo após a colheita, faça a poda e a calagem.",
        ),
    ),
    EtapaGuia(
        "8. Pós-colheita",
        listOf(
            "Processamentos mais comuns: natural (via seca), cereja descascado e despolpado/lavado (via úmida).",
            "Lave e separe os frutos por densidade (boias de um lado, cerejas e verdes de outro).",
            "Terreiro: espalhe 7 litros por m² no 1º dia e 14 litros por m² no 2º; leiras de 2 cm, subindo para 4 cm no 4º dia e 5 cm a partir do 6º.",
            "Seque até 11% a 12% de umidade antes de armazenar (e beneficiar).",
            "Armazene em coco ou pergaminho; veja os cuidados no manual do Incaper (em Fontes).",
            "Referência de rendimento: 480 litros de café da roça rendem cerca de uma saca de 60 kg beneficiada. O valor varia com a maturação e a proporção de verdes.",
        ),
    ),
    EtapaGuia(
        "9. Comercialização",
        listOf(
            "Registre cada lote e cada venda (sacas, preço, comprador) no app para comparar o preço de venda com o seu custo por saca.",
            "Acompanhe o indicador CEPEA/ESALQ e o dólar na tela inicial.",
            "O café arábica tem bienalidade: safras fortes e fracas se alternam. Compare safras alternadas ao avaliar o resultado.",
        ),
    ),
)

val MESES_GUIA = listOf(
    MesGuia("Janeiro", "Expansão e granação dos frutos", listOf(
        "Monitore a broca a cada 15 dias (até abril).",
        "Atenção ao bicho-mineiro no período chuvoso.",
        "Mantenha a adubação parcelada (cerca de 40 dias entre parcelas no período chuvoso).",
        "Análise foliar: entre as fases de chumbinho e chumbão. Muitas cooperativas recebem amostras de dezembro a fevereiro.",
    )),
    MesGuia("Fevereiro", "Granação dos frutos", listOf(
        "Adubação e pulverizações foliares são decisivas na granação.",
        "Monitore broca e bicho-mineiro.",
        "Falta de água na granação prejudica o enchimento dos grãos.",
    )),
    MesGuia("Março", "Granação dos frutos", listOf(
        "Continue o monitoramento da broca.",
        "Acompanhe a umidade do solo e a previsão de chuva.",
        "Planeje mão de obra, equipamentos e terreiros para a colheita.",
    )),
    MesGuia("Abril", "Fim da granação e início da maturação", listOf(
        "Último mês do monitoramento da broca na safra.",
        "Mês comum para amostragem de solo (algumas cooperativas fazem campanha em abril e maio).",
        "Revise secadores, terreiros e sacaria.",
    )),
    MesGuia("Maio", "Início da colheita", listOf(
        "Mapeie os talhões por maturação e comece pelos mais maduros.",
        "Colha o máximo de cereja possível.",
        "Um período seco entre maio e agosto favorece uma florada uniforme.",
    )),
    MesGuia("Junho", "Colheita e pós-colheita", listOf(
        "Lave e separe os frutos; inicie a secagem (7 L/m² no 1º dia, 14 L/m² no 2º).",
        "Meça a umidade: meta de 11% a 12% para armazenar.",
        "Registre produção e lotes no app.",
    )),
    MesGuia("Julho", "Colheita e pós-colheita", listOf(
        "A colheita vai até meados de julho ou agosto.",
        "Nos talhões já colhidos: poda e calagem logo após a colheita.",
        "Faça a repasse para reduzir a broca na entressafra.",
    )),
    MesGuia("Agosto", "Fim da colheita e repouso", listOf(
        "Finalize poda e calagem conforme a análise de solo.",
        "Beneficie e armazene os lotes; registre classificação e venda.",
        "Acompanhe sinais de florada, que pode vir antes em anos atípicos.",
    )),
    MesGuia("Setembro", "Florada (retorno das chuvas)", listOf(
        "A florada principal costuma ocorrer em setembro e outubro.",
        "Adubação parcelada ao retomar as chuvas, conforme análise de solo.",
        "Atenção ao clima: eventos como granizo na florada afetam a safra.",
    )),
    MesGuia("Outubro", "Florada e pegamento", listOf(
        "Continue a adubação parcelada.",
        "Registre a data da florada: ela marca o início do monitoramento da broca (80 a 90 dias depois).",
    )),
    MesGuia("Novembro", "Chumbinho (frutos em expansão)", listOf(
        "Fase crítica para a água: déficit reduz o tamanho dos frutos.",
        "Adubação parcelada em dia.",
        "Prepare o monitoramento da broca.",
    )),
    MesGuia("Dezembro", "Chumbinho e chumbão", listOf(
        "Inicie o monitoramento da broca de 80 a 90 dias após a 1ª florada.",
        "Bicho-mineiro: nível de controle de 20% no período chuvoso.",
        "Análise foliar entre chumbinho e chumbão.",
    )),
)

private val FONTES = listOf(
    "Embrapa Café – Boas práticas para MG (Sistemas de Produção 1)" to "https://www.infoteca.cnptia.embrapa.br/infoteca/bitstream/doc/1148365/1/Sistemas-de-Producao-1-Cafe.pdf",
    "Embrapa – Manejo integrado de pragas e doenças (Circular Técnica 8)" to "https://ainfo.cnptia.embrapa.br/digital/bitstream/doc/1167902/1/Circular-Tecnica-8-Manejo-integrado-de-pragas.pdf",
    "EPAMIG – Broca-do-café (Circular Técnica 205)" to "https://livrariaepamig.com.br/wp-content/uploads/2023/03/CT-205.pdf",
    "Incaper – Café arábica especial: colheita, secagem e armazenamento" to "https://biblioteca.incaper.es.gov.br/digital/bitstream/item/4110/1/Doc-287-cafe-arabica-cafe-especial-Incaper.pdf",
    "Incaper – Cafeicultura sustentável: cronograma de atividades" to "https://biblioteca.incaper.es.gov.br/digital/bitstream/123456789/4156/1/Doc-270-cafeicultura-sustentavel-Incaper.pdf",
)

@Composable
fun GuiaTela() {
    val ctx = LocalContext.current
    var aba by remember { mutableIntStateOf(0) }
    val mesAtual = LocalDate.now().monthValue - 1
    Tela {
        Titulo("Guia do café")
        Text(
            "Da semente à comercialização, com base em publicações da Embrapa, EPAMIG, Incaper e Procafé. " +
                "As datas são aproximadas para o arábica no Sul de Minas e mudam com altitude, clima e cultivar.",
            style = MaterialTheme.typography.bodySmall,
        )
        Abas(listOf("Etapas", "Calendário", "Fontes"), aba) { aba = it }
        when (aba) {
            0 -> ETAPAS_GUIA.forEach { e ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(e.titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        e.itens.forEach { Text("• " + it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            1 -> MESES_GUIA.forEachIndexed { i, m ->
                val atual = i == mesAtual
                Card(
                    Modifier.fillMaxWidth(),
                    colors = if (atual) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(m.mes + if (atual) "  (este mês)" else "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(m.fase, fontWeight = FontWeight.Medium)
                        m.tarefas.forEach { Text("• " + it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            else -> {
                FONTES.forEach { (t, u) ->
                    OutlinedButton(onClick = { abrir(ctx, u) }, modifier = Modifier.fillMaxWidth()) { Text(t) }
                }
                Text(
                    "Este guia é um resumo de apoio e não substitui a recomendação de um engenheiro agrônomo. " +
                        "Níveis de controle, doses e épocas dependem da região, do talhão e da legislação em vigor.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Cartão da tela inicial: o que costuma acontecer no cafezal neste mês. */
@Composable
fun MesNoCafezal(onGuia: () -> Unit) {
    val m = MESES_GUIA[LocalDate.now().monthValue - 1]
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("📅 Neste mês no cafezal: " + m.mes, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(m.fase, fontWeight = FontWeight.Medium)
            m.tarefas.take(3).forEach { Text("• " + it, style = MaterialTheme.typography.bodySmall) }
            OutlinedButton(onClick = onGuia) { Text("Abrir o guia do café") }
        }
    }
}
