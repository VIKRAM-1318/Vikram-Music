package echo.music.iad1tya.vikram.plugins

/**
 * Plugin API for Vikram Music.
 *
 * Senior-dev move: split the app into swappable pieces so a new music
 * source, lyric provider, or AI model can be added WITHOUT touching the
 * core player. This file is the interface + registry only. It does not
 * refactor the existing core, and it does not load code dynamically —
 * plugins are registered in code (see [PluginRegistry.register]).
 * Dynamic / downloaded plugins are deliberately OUT of scope: loading
 * untrusted code at runtime would be a security risk.
 */
interface AudioSource {
    val id: String
    val label: String
    fun canPlay(trackId: String): Boolean
    fun streamUrl(trackId: String): String?
}

interface LyricsProvider {
    val id: String
    val label: String
    fun supports(trackId: String): Boolean
    fun fetchLyrics(trackId: String): String?
}

interface AiModel {
    val id: String
    val label: String
    fun recommend(seedTrackIds: List<String>, limit: Int): List<String>
}

/** A plugin bundles one of each capability; any may be null. */
data class VikramPlugin(
    val id: String,
    val label: String,
    val audioSource: AudioSource? = null,
    val lyricsProvider: LyricsProvider? = null,
    val aiModel: AiModel? = null,
)

object PluginRegistry {
    private val plugins = mutableListOf<VikramPlugin>()

    fun register(plugin: VikramPlugin) {
        plugins.removeAll { it.id == plugin.id }
        plugins.add(plugin)
    }

    fun unregister(pluginId: String) {
        plugins.removeAll { it.id == pluginId }
    }

    fun all(): List<VikramPlugin> = plugins.toList()

    fun audioSources(): List<AudioSource> = plugins.mapNotNull { it.audioSource }

    fun lyricsProviders(): List<LyricsProvider> = plugins.mapNotNull { it.lyricsProvider }

    fun aiModels(): List<AiModel> = plugins.mapNotNull { it.aiModel }

    fun firstAudioSourceFor(trackId: String): AudioSource? =
        audioSources().firstOrNull { it.canPlay(trackId) }
}

/** Example stub plugin — shows the shape; it plays nothing by itself. */
object ExampleStubPlugin {
    val plugin = VikramPlugin(
        id = "example-stub",
        label = "Example plugin (stub)",
        audioSource = object : AudioSource {
            override val id: String = "example-stub"
            override val label: String = "Example audio source"
            override fun canPlay(trackId: String): Boolean = false
            override fun streamUrl(trackId: String): String? = null
        },
        lyricsProvider = null,
        aiModel = null,
    )
}
