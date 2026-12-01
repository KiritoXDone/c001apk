package com.example.c001apk.compose.ui.main

import java.util.UUID
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import top.yukonga.miuix.kmp.nav.core.NavKey

// 原生导航按条目类型选择转场，访问身份和保存格式仍由同一个入口维护。
@Serializable(with = AppNavEntrySerializer::class)
sealed class AppNavEntry : NavKey {
    abstract val destination: AppDestination
    abstract val id: String

    fun copy(destination: AppDestination = this.destination, id: String = this.id): AppNavEntry =
        if (this is ExpandedFeedNavEntry && destination is AppDestination.Feed) {
            ExpandedFeedNavEntry(destination, id)
        } else {
            AppNavEntry(destination, id)
        }

    final override fun equals(other: Any?): Boolean =
        other is AppNavEntry && this::class == other::class && destination == other.destination && id == other.id

    final override fun hashCode(): Int = 31 * destination.hashCode() + id.hashCode()

    final override fun toString(): String = "AppNavEntry(destination=$destination, id=$id)"

    companion object {
        operator fun invoke(
            destination: AppDestination,
            id: String = UUID.randomUUID().toString(),
        ): AppNavEntry = DefaultAppNavEntry(destination, id)
    }
}

internal class DefaultAppNavEntry(
    override val destination: AppDestination,
    override val id: String,
) : AppNavEntry()

internal class ExpandedFeedNavEntry(
    override val destination: AppDestination.Feed,
    override val id: String,
) : AppNavEntry()

// 不添加多态类型字段，旧版本保存的 destination / id 可以直接恢复。
@Serializable
@SerialName("com.example.c001apk.compose.ui.main.AppNavEntry")
private data class SavedAppNavEntry(
    val destination: AppDestination,
    val id: String = UUID.randomUUID().toString(),
    val isExpandedFromCard: Boolean = false,
)

object AppNavEntrySerializer : KSerializer<AppNavEntry> {
    override val descriptor: SerialDescriptor = SavedAppNavEntry.serializer().descriptor

    override fun serialize(encoder: Encoder, value: AppNavEntry) {
        encoder.encodeSerializableValue(
            SavedAppNavEntry.serializer(),
            SavedAppNavEntry(value.destination, value.id, value is ExpandedFeedNavEntry),
        )
    }

    override fun deserialize(decoder: Decoder): AppNavEntry {
        val saved = decoder.decodeSerializableValue(SavedAppNavEntry.serializer())
        val destination = saved.destination
        return if (saved.isExpandedFromCard && destination is AppDestination.Feed) {
            ExpandedFeedNavEntry(destination, saved.id)
        } else {
            AppNavEntry(destination, saved.id)
        }
    }
}
