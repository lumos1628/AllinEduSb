package com.allinedu.mobile.presentation

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.allinedu.mobile.presentation.theme.AllinColors
import org.json.JSONObject

// App híbrida: la web desplegada dentro de un WebView. La sesión es la misma:
// se copia el token de la app a localStorage antes de mostrar la primera pantalla.
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAppScreen(
    baseUrl: String,
    token: String,
    userName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val baseHost = remember(baseUrl) { Uri.parse(baseUrl).host }
    val holder = remember { WebViewHolder() }

    var loading by remember { mutableStateOf(true) }
    var offline by remember { mutableStateOf(false) }
    var injected by remember { mutableStateOf(false) }

    // Igual que el botón atrás del navegador: primero la web, luego el inicio de la app.
    BackHandler {
        val web = holder.webView
        if (web != null && web.canGoBack()) web.goBack() else onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            holder.webView?.destroy()
            holder.webView = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AllinColors.Background)
            // La app dibuja de borde a borde: la web no debe quedar bajo la barra de estado,
            // la de gestos ni el teclado (el chat de Titus escribe abajo).
            .systemBarsPadding()
            .imePadding(),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // Sin acceso a archivos, sin interfaces JS y sin contenido mixto.
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val url = request?.url ?: return false
                            // Los enlaces a otros dominios salen al navegador del teléfono.
                            if (url.host != null && url.host != baseHost) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, url))
                                } catch (_: ActivityNotFoundException) {
                                    // Si no hay navegador, el enlace simplemente no se abre.
                                }
                                return true
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                            val loadedHost = url?.let { Uri.parse(it).host }
                            // Solo la primera vez: deja la sesión en localStorage y recarga.
                            if (!injected && !offline && view != null && loadedHost == baseHost) {
                                injected = true
                                val script = """
                                    localStorage.setItem('allinedu_token', ${JSONObject.quote(token)});
                                    localStorage.setItem('allinedu_name', ${JSONObject.quote(userName)});
                                    location.reload();
                                """.trimIndent()
                                view.evaluateJavascript(script, null)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                loading = false
                                offline = true
                            }
                        }
                    }

                    holder.webView = this
                    loadUrl(baseUrl)
                }
            },
        )

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = AllinColors.Primary,
                trackColor = AllinColors.Border,
            )
        }

        if (offline) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AllinColors.Background)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "No hay conexión. La planificación necesita internet; el pase de lista no.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AllinColors.Text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        offline = false
                        loading = true
                        holder.webView?.reload()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AllinColors.Primary,
                        contentColor = AllinColors.OnPrimary,
                    ),
                ) {
                    Text("Reintentar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private class WebViewHolder {
    var webView: WebView? = null
}
