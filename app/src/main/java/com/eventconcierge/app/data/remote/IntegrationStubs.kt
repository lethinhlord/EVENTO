package com.eventconcierge.app.data.remote

import com.eventconcierge.app.BuildConfig
import io.socket.client.IO
import io.socket.client.Socket
import java.net.URISyntaxException

// Module Lời mời: gateway mẫu cho Gmail khi backend thật chưa được cấu hình trong môi trường demo.
class GmailInvitationGateway {
    // Trả về dispatch giả lập để UI có thể kiểm thử trạng thái gửi lời mời mà không cần credential Gmail thật.
    suspend fun send(eventId: String, guestIds: List<String>): InvitationDispatchResponse {
        return InvitationDispatchResponse(
            queued = true,
            message = "Stubbed Gmail dispatch for $eventId to ${guestIds.size} guests.",
        )
    }
}

// Module Lời mời: gateway mẫu cho Zalo OA khi tài khoản OA/access token chưa được duyệt.
class ZaloInvitationGateway {
    // Trả về dispatch giả lập để luồng gửi Zalo vẫn được thể hiện trong báo cáo/demo.
    suspend fun send(eventId: String, guestIds: List<String>): InvitationDispatchResponse {
        return InvitationDispatchResponse(
            queued = true,
            message = "Stubbed Zalo dispatch for $eventId to ${guestIds.size} guests.",
        )
    }
}

// Module realtime sync: kết nối Socket.IO backend để nhận thay đổi event/guest/vendor/invitation/feedback.
class RealtimeSyncGateway(
    private val socketBaseUrl: String = BuildConfig.SOCKET_BASE_URL,
) {
    private var socket: Socket? = null

    // Đăng ký các event realtime; callback chỉ truyền tên event để repository quyết định reload/sync dữ liệu.
    fun connect(onRealtimeEvent: (String) -> Unit) {
        if (socket?.connected() == true) return
        val createdSocket = try {
            IO.socket(
                socketBaseUrl,
                IO.Options.builder()
                    .setReconnection(true)
                    .setForceNew(false)
                    .build(),
            )
        } catch (_: URISyntaxException) {
            return
        }
        val events = arrayOf(
            "event.created",
            "event.updated",
            "event.deleted",
            "guest.created",
            "guest.updated",
            "guest.deleted",
            "vendor.created",
            "vendor.updated",
            "vendor.deleted",
            "invitation.updated",
            "feedback.updated",
        )
        events.forEach { eventName ->
            createdSocket.on(eventName) { onRealtimeEvent(eventName) }
        }
        createdSocket.connect()
        socket = createdSocket
    }

    // Ngắt socket khi ViewModel/repository không còn cần realtime để tránh rò rỉ kết nối.
    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
    }
}
