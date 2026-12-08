package com.bibgg.stream.extractor

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Android HTTP transport used by NewPipeExtractor.
 *
 * Extractor providers are contacted directly; this is not a proxy or hosted backend.
 */
class AndroidDownloader : Downloader() {
    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            request.headers().forEach { (name, values) ->
                values.forEach { value -> addRequestProperty(name, value) }
            }
        }

        try {
            val body = request.dataToSend()
            if (body != null && request.httpMethod() !in listOf("GET", "HEAD")) {
                connection.doOutput = true
                connection.outputStream.use { it.write(body) }
            }

            val code = connection.responseCode
            val message = connection.responseMessage ?: ""
            val headers = connection.headerFields
                .filterKeys { it != null }
                .mapKeys { it.key!! }
                .mapValues { it.value ?: emptyList() }
            val responseBody = if (request.httpMethod() == "HEAD") {
                ""
            } else {
                val stream = if (code >= 400) connection.errorStream else connection.inputStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            }

            return Response(code, message, headers, responseBody, connection.url.toString())
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
    }
}
