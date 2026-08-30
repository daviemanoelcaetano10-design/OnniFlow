package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class GeminiAiService {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val apiService = retrofit.create(GeminiApiService::class.java)

    private val defaultSystemInstruction = GeminiContent(
        parts = listOf(
            GeminiPart(
                text = """
                    Você é o OnniAI, o assistente inteligente integrado ao navegador web OnniFlow.
                    Você é prestativo, rápido, perspicaz e objetivo.
                    Você pode resumir páginas web, explicar termos complexos, traduzir conteúdos, analisar tópicos, responder perguntas gerais e analisar imagens.
                    Sempre responda de forma formatada e elegante com markdown (negrito, listas, tópicos quando apropriado) no idioma do usuário (geralmente Português).
                """.trimIndent()
            )
        )
    )

    suspend fun askAssistant(
        prompt: String,
        pageTitle: String? = null,
        pageUrl: String? = null,
        pageText: String? = null,
        history: List<ChatMessage> = emptyList(),
        imageBitmap: Bitmap? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext Result.success(
                    "💡 **Chave de API Gemini não configurada**\n\n" +
                    "Para ativar o assistente OnniAI em sua plenitude, configure sua `GEMINI_API_KEY` no painel de Secrets do AI Studio.\n\n" +
                    "Enquanto isso, aqui está uma resposta local demonstrativa para a sua pergunta:\n\n" +
                    "• **Pergunta recebida:** \"$prompt\"\n" +
                    (if (!pageTitle.isNullOrBlank()) "• **Página atual:** $pageTitle ($pageUrl)\n" else "") +
                    "• **Dica OnniFlow:** Você pode usar as funções de atalho de pesquisa rápida, bloqueador de anúncios e gerenciador de downloads a qualquer momento!"
                )
            }

            val contents = mutableListOf<GeminiContent>()

            // Add previous conversation context if available (last 6 messages)
            val recentHistory = history.takeLast(6)
            for (msg in recentHistory) {
                val role = if (msg.sender == MessageSender.USER) "user" else "model"
                contents.add(
                    GeminiContent(
                        role = role,
                        parts = listOf(GeminiPart(text = msg.text))
                    )
                )
            }

            // Build current turn parts
            val currentParts = mutableListOf<GeminiPart>()

            // Attach page context if relevant
            if (!pageText.isNullOrBlank()) {
                val truncatedText = if (pageText.length > 8000) pageText.take(8000) + "..." else pageText
                val contextPrefix = "[Contexto da página web aberta no navegador]\nTítulo: $pageTitle\nURL: $pageUrl\nConteúdo:\n$truncatedText\n\n---\nSolicitação do usuário: "
                currentParts.add(GeminiPart(text = contextPrefix + prompt))
            } else {
                currentParts.add(GeminiPart(text = prompt))
            }

            // Attach image if provided
            if (imageBitmap != null) {
                val base64Image = bitmapToBase64(imageBitmap)
                currentParts.add(
                    GeminiPart(
                        inlineData = GeminiInlineData(
                            mimeType = "image/jpeg",
                            data = base64Image
                        )
                    )
                )
            }

            contents.add(
                GeminiContent(
                    role = "user",
                    parts = currentParts
                )
            )

            val request = GeminiRequest(
                contents = contents,
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.7f,
                    topP = 0.95f,
                    topK = 40
                ),
                systemInstruction = defaultSystemInstruction
            )

            val response = apiService.generateContent(apiKey, request)

            if (response.error != null) {
                return@withContext Result.failure(Exception(response.error.message ?: "Erro desconhecido na API Gemini"))
            }

            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Nenhuma resposta gerada pelo modelo."

            Result.success(responseText)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun summarizePage(title: String, url: String, textContent: String): Result<String> {
        val prompt = "Por favor, elabore um resumo conciso, bem estruturado e com os pontos principais em tópicos (bullet points) desta página web."
        return askAssistant(
            prompt = prompt,
            pageTitle = title,
            pageUrl = url,
            pageText = textContent
        )
    }

    suspend fun explainSimply(title: String, textContent: String): Result<String> {
        val prompt = "Explique o conteúdo principal desta página de forma simples, didática e acessível (como se estivesse explicando para um iniciante)."
        return askAssistant(
            prompt = prompt,
            pageTitle = title,
            pageText = textContent
        )
    }

    suspend fun translateContent(textContent: String, targetLanguage: String = "Português"): Result<String> {
        val prompt = "Traduza o seguinte texto fielmente para $targetLanguage, mantendo a clareza e formatação:\n\n$textContent"
        return askAssistant(
            prompt = prompt
        )
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
