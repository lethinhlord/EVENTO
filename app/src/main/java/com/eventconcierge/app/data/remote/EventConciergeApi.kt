package com.eventconcierge.app.data.remote

import com.eventconcierge.app.data.sync.PullSyncResponse
import com.eventconcierge.app.data.sync.PushSyncRequest
import com.eventconcierge.app.data.sync.PushSyncResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Module API ngoài: định nghĩa toàn bộ REST endpoint mà Android gọi sang NestJS backend.
// Các hàm suspend được Retrofit chạy trong coroutine để UI Compose không bị khóa luồng chính.
interface EventConciergeApi {
    // Đồng bộ offline-first: đẩy các pending action từ Room lên backend.
    @POST("sync/push")
    suspend fun pushSync(@Body request: PushSyncRequest): PushSyncResponse

    // Đồng bộ offline-first: kéo dữ liệu thay đổi sau mốc `since` về app.
    @GET("sync/pull")
    suspend fun pullSync(@Query("since") since: Long): PullSyncResponse

    // Tích hợp Gmail Contacts: backend đổi server auth code sang Google People API.
    @POST("invitations/google-contacts/import")
    suspend fun importGoogleContacts(
        @Body request: GoogleContactsImportRequest,
    ): GoogleContactsImportResponse

    // Tích hợp địa điểm: backend tìm Google Places và trả placeId, địa chỉ, lat/lng, Maps URL.
    @GET("venues/search")
    suspend fun searchVenues(@Query("q") query: String): List<VenueSuggestionDto>

    // Quản lý sự kiện: tải danh sách sự kiện đã đồng bộ theo người dùng hiện tại.
    @GET("events")
    suspend fun getEvents(): List<EventResponseDto>

    // Quản lý khách mời: tải khách theo event để thống kê RSVP/check-in.
    @GET("guests")
    suspend fun getGuests(@Query("eventId") eventId: String): List<GuestResponseDto>

    // Quản lý khách mời: thêm khách thủ công hoặc từ nguồn import đã được người dùng duyệt.
    @POST("guests")
    suspend fun createGuest(@Body request: CreateGuestRequest): GuestResponseDto

    // Quản lý khách mời: cập nhật thông tin hoặc trạng thái Pending/Accepted/Denied/Maybe...
    @PUT("guests/{guestId}")
    suspend fun updateGuest(
        @Path("guestId") guestId: String,
        @Body request: UpdateGuestRequest,
    ): GuestResponseDto

    // Quản lý khách mời: xóa mềm khách khỏi sự kiện.
    @DELETE("guests/{guestId}")
    suspend fun deleteGuest(@Path("guestId") guestId: String): DeleteGuestResponse

    // Quản lý nhà cung cấp: lấy danh sách vendor để search/filter/sort ở UI.
    @GET("vendors")
    suspend fun getVendors(): List<VendorResponseDto>

    // Quản lý nhà cung cấp: tạo vendor gồm loại dịch vụ, giá dự kiến, liên hệ, ghi chú.
    @POST("vendors")
    suspend fun createVendor(@Body request: CreateVendorRequest): VendorResponseDto

    // Quản lý nhà cung cấp: cập nhật trạng thái chọn, thanh toán, đàm phán hoặc thông tin liên hệ.
    @PUT("vendors/{vendorId}")
    suspend fun updateVendor(
        @Path("vendorId") vendorId: String,
        @Body request: UpdateVendorRequest,
    ): VendorResponseDto

    // Quản lý nhà cung cấp: xóa vendor khỏi danh sách người dùng.
    @DELETE("vendors/{vendorId}")
    suspend fun deleteVendor(@Path("vendorId") vendorId: String): DeleteVendorResponse

    // Quản lý sự kiện: tạo sự kiện mới ở backend khi có mạng.
    @POST("events")
    suspend fun createEvent(@Body request: CreateEventRequest): EventResponseDto

    // Quản lý sự kiện: chỉnh sửa thông tin, trạng thái, ghi chú, ngân sách, lịch trình.
    @PUT("events/{eventId}")
    suspend fun updateEvent(
        @Path("eventId") eventId: String,
        @Body request: UpdateEventRequest,
    ): EventResponseDto

    // Địa điểm sự kiện: lưu placeId, lat/lng, formatted address và Google Maps URL.
    @PUT("events/{eventId}/venue")
    suspend fun updateEventVenue(
        @Path("eventId") eventId: String,
        @Body request: UpdateEventVenueRequest,
    ): UpdateEventVenueResponse

    // Quản lý sự kiện: xóa/hủy sự kiện trên backend.
    @DELETE("events/{eventId}")
    suspend fun deleteEvent(@Path("eventId") eventId: String): DeleteEventResponse

    // Lời mời: gửi dispatch qua Gmail/Zalo và cập nhật trạng thái giao gửi.
    @POST("invitations/send")
    suspend fun sendInvitations(@Body request: InvitationDispatchRequest): InvitationDispatchResponse

    // Phản hồi sau sự kiện: gửi form khảo sát ẩn danh cho khách đã Accepted/Checked-in.
    @POST("feedback/send")
    suspend fun sendFeedbackForms(@Body request: FeedbackDispatchRequest): FeedbackDispatchResponse
}
