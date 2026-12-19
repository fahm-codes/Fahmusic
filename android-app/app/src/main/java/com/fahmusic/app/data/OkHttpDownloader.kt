package com.fahmusic.app.data

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

class OkHttpDownloader private constructor(
    val client: OkHttpClient,
) : Downloader() {

    companion object {
        private const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .readTimeout(30, TimeUnit.SECONDS)
                .connectTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        val instance: OkHttpDownloader by lazy {
            OkHttpDownloader(httpClient)
        }
    }

    override fun execute(request: Request): Response {
        val method = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val bodyBytes = request.dataToSend()

        val builder = okhttp3.Request.Builder().url(url)
        var hasUserAgent = false
        var contentType: String? = null

        for ((name, values) in headers) {
            if (name.equals("User-Agent", ignoreCase = true)) hasUserAgent = true
            if (name.equals("Content-Type", ignoreCase = true) && values.isNotEmpty()) {
                contentType = values.first()
            }
            builder.removeHeader(name)
            for (value in values) {
                builder.addHeader(name, value)
            }
        }
        if (!hasUserAgent) {
            builder.header("User-Agent", DEFAULT_USER_AGENT)
        }

        val requestBody = when {
            bodyBytes != null -> bodyBytes.toRequestBody(contentType?.toMediaTypeOrNull())
            method.equals("POST", ignoreCase = true) -> ByteArray(0).toRequestBody(null)
            else -> null
        }

        builder.method(method, requestBody)

        client.newCall(builder.build()).execute().use { resp ->
            if (resp.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", url)
            }
            val bodyString = resp.body?.string() ?: ""
            val latestUrl = resp.request.url.toString()
            return Response(
                resp.code,
                resp.message,
                resp.headers.toMultimap(),
                bodyString,
                latestUrl,
            )
        }
    }
}
