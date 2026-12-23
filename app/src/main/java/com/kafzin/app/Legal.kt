package com.kafzin.app

/**
 * DADOS LEGAIS DO APP. Edite antes de publicar:
 * - CONTROLADOR: nome da empresa ou pessoa responsável pelo app (com CNPJ/CPF, se quiser).
 * - CONTATO_PRIVACIDADE: e-mail para o titular exercer seus direitos (a LGPD exige um canal).
 * Ao mudar o texto do aviso, aumente VERSAO_AVISO: o app pedirá uma nova leitura e escolha.
 */
object Legal {
    const val VERSAO_AVISO = "2026-12"
    const val CONTROLADOR = "Kafzin"
    const val CONTATO_PRIVACIDADE = ""
}

fun contatoPrivacidadeTexto(): String =
    if (Legal.CONTATO_PRIVACIDADE.isBlank()) "⚠ não configurado (defina em Legal.kt antes de publicar)" else Legal.CONTATO_PRIVACIDADE

/** Aviso de privacidade em linguagem simples (LGPD, art. 9): seções com título e parágrafos. */
fun secoesAviso(): List<Pair<String, List<String>>> = listOf(
    "1. Quem é o responsável" to listOf(
        "O Kafzin Café é um aplicativo de apoio à gestão da lavoura de café.",
        "Responsável (controlador): " + Legal.CONTROLADOR + ".",
        "Canal para assuntos de privacidade e para exercer seus direitos: " + contatoPrivacidadeTexto() + ".",
    ),
    "2. Dados que ficam só no seu celular" to listOf(
        "Perfil (nome, telefone, e-mail, país), propriedades (nome, cidade, estado, contatos, descrição, posse da terra, documentação, certificações, cooperativa, % da renda vinda do café), talhões (área, altitude, plantas, sombra, consórcio), produção, custos, atividades, análises de solo, monitoramento de pragas, lotes de pós-colheita e vendas (inclusive o nome do comprador).",
        "Esses dados ficam guardados no seu aparelho, com criptografia. O aplicativo não tem conta de usuário e não envia esses dados para servidores do Kafzin.",
    ),
    "3. Dados enviados a serviços de terceiros" to listOf(
        "Somente se você ativar os recursos online correspondentes:",
        "Clima e alertas: o nome da cidade da propriedade (e as coordenadas dela) vão para o Open-Meteo, que devolve previsão, chuva, temperatura e altitude.",
        "Mercado: o app consulta o dólar (AwesomeAPI), a Selic e a inflação (Banco Central) e mostra o widget de preços do CEPEA/ESALQ. Nenhum dado seu é enviado, mas esses serviços recebem seu endereço IP, como em qualquer conexão com a internet.",
        "Diretório de parceiros: o app baixa uma lista pública de profissionais, lojas e bancos (planilha do Google). O serviço recebe seu endereço IP.",
        "Ao tocar em botões como WhatsApp, e-mail ou mapas, o app abre outro aplicativo, que recebe o número, o e-mail ou o texto que você escolheu enviar.",
    ),
    "4. Para que usamos os dados" to listOf(
        "Gestão da sua lavoura: registrar propriedades, talhões, produção, custos e qualidade, e calcular indicadores.",
        "Alertas e informações de mercado: mostrar previsão do tempo, avisos de geada e chuva, cotações e juros.",
        "Diretório: ajudar você a encontrar agrônomos, lojas e gerentes de crédito.",
        "Não usamos seus dados para publicidade, perfilamento nem venda a terceiros. O app não tem anúncios nem ferramentas de rastreamento.",
    ),
    "5. Base legal" to listOf(
        "Gestão da lavoura: tratamento feito por você, no seu aparelho, para a finalidade que você escolheu ao usar o app.",
        "Recursos online: seu consentimento, dado quando você os ativa e que pode ser revogado a qualquer momento em Privacidade e segurança.",
        "Parceiros do diretório: o consentimento de cada parceiro, dado no formulário de cadastro.",
    ),
    "6. Segurança" to listOf(
        "Dados do app criptografados no aparelho (AES-256, chave no Android Keystore).",
        "Backup do Android desativado para os dados do app, comunicação somente por HTTPS e permissão de acesso apenas à internet.",
        "Bloqueio opcional com PIN, padrão ou biometria do celular e ocultação do conteúdo em capturas de tela.",
        "Nenhum sistema é totalmente seguro. Mantenha o celular atualizado e com bloqueio de tela.",
    ),
    "7. Por quanto tempo guardamos e como apagar" to listOf(
        "Os dados ficam no seu aparelho até você apagá-los. Em Privacidade e segurança há o botão para apagar todos os dados. Desinstalar o app também remove os dados locais.",
        "Arquivos que você exporta (planilha, PDF, JSON) ficam sob seu controle; o app apaga cópias temporárias depois de uma hora.",
    ),
    "8. Seus direitos (LGPD, art. 18)" to listOf(
        "Confirmar que tratamos seus dados e acessá-los: veja o resumo e exporte tudo em Privacidade e segurança.",
        "Corrigir: edite os registros no próprio app.",
        "Eliminar, bloquear ou anonimizar: apague os dados no app ou peça pelo canal de contato.",
        "Portabilidade: exporte seus dados em arquivo JSON.",
        "Saber com quem os dados são compartilhados: seção 3 deste aviso.",
        "Saber as consequências de não consentir: sem os recursos online o app continua funcionando, sem clima, alertas, cotações e diretório.",
        "Revogar o consentimento quando quiser, em Privacidade e segurança.",
    ),
    "9. Crianças e adolescentes" to listOf(
        "O aplicativo é destinado a maiores de 18 anos.",
    ),
    "10. Mudanças neste aviso e autoridade" to listOf(
        "Versão deste aviso: " + Legal.VERSAO_AVISO + ". Quando ele mudar, o app pedirá nova leitura e escolha.",
        "Você também pode apresentar reclamação à Autoridade Nacional de Proteção de Dados (ANPD): gov.br/anpd.",
    ),
)
