package com.example.data

/**
 * Kendi müzik arama/indirme API'nizi veya kütüphanenizi buraya bağlayabilirsiniz.
 *
 * Uygulama içi kullanım için [ExternalMusicProvider] arayüzünü uygulayıp
 * [MusicSearchRepository] yapıcısına vermeniz yeterlidir.
 */
interface ExternalMusicProvider {
    val isConfigured: Boolean
        get() = true

    suspend fun search(query: String): Result<List<OnlineSearchResult>>
    suspend fun resolveStreamUrl(item: OnlineSearchResult): Result<OnlineSearchResult> =
        Result.success(item)
}

/**
 * Varsayılan boş sağlayıcı: dış arama/indirme altyapısı kullanıcının kendi
 * API veya kütüphanesini eklemesi için bilinçli olarak boş bırakılmıştır.
 */
class EmptyExternalMusicProvider : ExternalMusicProvider {
    override val isConfigured: Boolean = false

    override suspend fun search(query: String): Result<List<OnlineSearchResult>> =
        Result.success(emptyList())
}

class MusicSearchRepository(
    private val provider: ExternalMusicProvider = EmptyExternalMusicProvider()
) {
    val isExternalProviderConfigured: Boolean
        get() = provider.isConfigured

    suspend fun searchOnline(query: String): Result<List<OnlineSearchResult>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return provider.search(trimmed)
    }

    suspend fun resolvePlayable(item: OnlineSearchResult): Result<OnlineSearchResult> =
        provider.resolveStreamUrl(item)
}
