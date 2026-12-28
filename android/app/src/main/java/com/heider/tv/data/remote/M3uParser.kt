package com.heider.tv.data.remote

import com.heider.tv.data.local.ChannelEntity

object M3uParser {
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")
    private val idRegex = Regex("""tvg-id="([^"]*)"""")
    private val countryRegex = Regex("""tvg-country="([^"]*)"""")

    fun parse(content: String): List<ChannelEntity> {
        val channels = mutableListOf<ChannelEntity>()
        val lines = content.lines()
        var currentName = ""
        var currentLogo = ""
        var currentCategory = "Entretenimiento"
        var currentCountry = "Otros países"
        var currentEpgId = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.startsWith("#EXTINF:")) {
                currentLogo = logoRegex.find(line)?.groupValues?.get(1).orEmpty()
                currentCategory = mapCategory(groupRegex.find(line)?.groupValues?.get(1).orEmpty())
                currentCountry = mapCountry(countryRegex.find(line)?.groupValues?.get(1).orEmpty())
                currentEpgId = idRegex.find(line)?.groupValues?.get(1).orEmpty()
                currentName = line.substringAfterLast(",").trim().ifEmpty { "Canal sin nombre" }
            } else if (line.startsWith("http://") || line.startsWith("https://")) {
                channels.add(
                    ChannelEntity(
                        streamUrl = line,
                        name = currentName,
                        logoUrl = currentLogo,
                        country = currentCountry,
                        category = currentCategory,
                        epgId = currentEpgId
                    )
                )
            }
        }
        return channels
    }

    fun buildXtreamM3uUrl(serverUrl: String, username: String, password: String): String {
        val base = serverUrl.trimEnd('/')
        return "$base/get.php?username=$username&password=$password&type=m3u_plus&output=ts"
    }

    private fun mapCountry(code: String): String = when (code.uppercase()) {
        "CO" -> "Colombia"
        "ES" -> "España"
        "US" -> "Estados Unidos"
        "MX", "AR", "PE", "CL", "EC", "VE", "PA", "DO", "UY", "PY", "BO", "CR", "GT" -> "Latinoamérica"
        else -> "Otros países"
    }

    private fun mapCategory(raw: String): String = when {
        raw.contains("news", true) || raw.contains("noticia", true) -> "Noticias"
        raw.contains("sport", true) || raw.contains("deporte", true) -> "Deportes"
        raw.contains("movie", true) || raw.contains("cine", true) -> "Películas"
        raw.contains("music", true) || raw.contains("música", true) -> "Música"
        raw.contains("kid", true) || raw.contains("infantil", true) -> "Infantil"
        raw.contains("relig", true) -> "Religión"
        raw.contains("edu", true) || raw.contains("cultur", true) -> "Cultura y educación"
        else -> "Entretenimiento"
    }
}
