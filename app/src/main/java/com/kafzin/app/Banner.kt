package com.kafzin.app

import android.graphics.Color as AndroidColor
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.ByteArrayInputStream

private const val CEPEA_CAFE = "https://cepea.esalq.usp.br/br/indicador/cafe.aspx"
private val HOSTS_CEPEA = listOf("cepea.esalq.usp.br", "cepea.org.br", "esalq.usp.br")

/**
 * WebView endurecido para widgets de terceiros: sem acesso a arquivos, sem geolocalização,
 * sem conteúdo misto e só carrega recursos HTTPS dos domínios permitidos. Links saem para o navegador.
 */
@Composable
fun WebViewSeguro(html: String, baseUrl: String, hostsPermitidos: List<String>, altura: Dp) {
    val ctx = LocalContext.current
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(altura),
        factory = { c ->
            WebView(c).apply {
                settings.javaScriptEnabled = true // exigido pelo widget do Cepea
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.domStorageEnabled = false
                settings.setGeolocationEnabled(false)
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setSupportMultipleWindows(false)
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                setBackgroundColor(AndroidColor.TRANSPARENT)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        abrir(ctx, request.url.toString())
                        return true
                    }

                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        val host = request.url.host ?: ""
                        val permitido = request.url.scheme == "https" &&
                            hostsPermitidos.any { host == it || host.endsWith("." + it) }
                        return if (permitido) null else WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                }
                loadDataWithBaseURL(
                    baseUrl,
                    "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head>" +
                        "<body style='margin:0'>" + html + "</body></html>",
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
    )
}

@Composable
private fun CotacaoLinha(nome: String, desc: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(nome, fontWeight = FontWeight.Bold, modifier = Modifier.width(72.dp))
        Text(desc, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * Banner do topo da tela inicial: preço do dia do café arábica e do café robusta (CEPEA/ESALQ).
 * Os valores vêm do widget oficial do Cepea, colado em Config.CEPEA_WIDGET_HTML.
 */
@Composable
fun BannerPrecoCafe() {
    val ctx = LocalContext.current
    val widget = Config.CEPEA_WIDGET_HTML
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("☕ Café hoje: arábica e robusta", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            if (!Privacidade.mercadoAtivo) {
                Text(
                    "As cotações estão desativadas. Ao ativar, o app mostra o preço do dia do arábica e do robusta (CEPEA/ESALQ); esse serviço recebe seu endereço IP.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = { Privacidade.definirMercado(true) }) { Text("Ativar cotações") }
            } else if (widget.isBlank()) {
                CotacaoLinha("Arábica", "tipo 6, bebida dura para melhor, posto São Paulo")
                CotacaoLinha("Robusta", "tipo 6, peneira 13 acima, Espírito Santo")
                Button(onClick = { abrir(ctx, CEPEA_CAFE) }) { Text("Ver os valores de hoje") }
            } else {
                WebViewSeguro(widget, "https://cepea.esalq.usp.br", HOSTS_CEPEA, 230.dp)
            }
            Text(
                "Fonte: CEPEA/ESALQ/USP. Indicadores diários, em reais por saca de 60 kg.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
