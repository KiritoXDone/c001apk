package com.example.c001apk.compose.logic.follow

import com.example.c001apk.compose.LocalFollowTargetRecord

enum class LocalFollowTargetType { TOPIC, PRODUCT }

data class LocalFollowTarget(
    val type: LocalFollowTargetType,
    val id: String,
    val title: String,
) {
    val key: String get() = "${type.name}:$id"

    internal fun toProto(): LocalFollowTargetRecord =
        LocalFollowTargetRecord.newBuilder()
            .setId(id)
            .setTitle(title)
            .setProduct(type == LocalFollowTargetType.PRODUCT)
            .build()

    companion object {
        internal fun fromProto(record: LocalFollowTargetRecord): LocalFollowTarget =
            LocalFollowTarget(
                type = if (record.product) LocalFollowTargetType.PRODUCT else LocalFollowTargetType.TOPIC,
                id = record.id,
                title = record.title,
            )
    }
}
