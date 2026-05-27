package com.eventconcierge.app.data.sync

data class SyncActionPayload(
    val entity: String,
    val entityId: String,
    val action: String,
    val payload: Map<String, Any?>,
    val version: Int,
    val updatedAt: Long,
)

data class PushSyncRequest(
    val deviceId: String,
    val actions: List<SyncActionPayload>,
)

data class SyncConflictPayload(
    val entity: String,
    val entityId: String,
    val localVersion: Int,
    val serverVersion: Int,
    val resolvedPayload: Map<String, Any?> = emptyMap(),
)

data class PushSyncResponse(
    val success: List<String>,
    val conflicts: List<SyncConflictPayload>,
)

data class PullSyncResponse(
    val changes: List<SyncActionPayload>,
)
