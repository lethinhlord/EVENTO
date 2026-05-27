package com.eventconcierge.app.ui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventconcierge.app.EventConciergeApplication
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventDraft
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.User
import com.eventconcierge.app.data.UserGender
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VenueLocation
import com.eventconcierge.app.data.remote.GooglePlacesVenueSearchEngine
import com.eventconcierge.app.data.remote.MapboxVenueSearchEngine
import com.eventconcierge.app.data.remote.OsmVietnamVenueSearchEngine
import com.eventconcierge.app.data.remote.VietnamVenueAssetSearchEngine
import com.eventconcierge.app.data.repository.EventPlannerRepository
import com.eventconcierge.app.ui.localization.AppLanguage
import com.eventconcierge.app.ui.localization.CurrencyUnit
import com.eventconcierge.app.util.EventWorkbookImport
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.Normalizer

class AppViewModel(
    application: Application,
) : AndroidViewModel(application) {
    // Module điều phối dữ liệu: gom trạng thái từ Repository, Firebase Auth và các luồng tìm kiếm địa điểm.
    private val app = application as EventConciergeApplication
    private val repository: EventPlannerRepository = app.repository
    private val preferences = application.getSharedPreferences("event_concierge_ui", Context.MODE_PRIVATE)
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)
    private val mapboxVenueSearchEngine = MapboxVenueSearchEngine()
    private val googlePlacesVenueSearchEngine = GooglePlacesVenueSearchEngine(application)
    private val osmVietnamVenueSearchEngine = OsmVietnamVenueSearchEngine()
    private val vietnamVenueAssetSearchEngine = VietnamVenueAssetSearchEngine(application)

    private val _language = MutableStateFlow(
        preferences.getString("language", AppLanguage.English.name)
            ?.let { stored -> AppLanguage.entries.firstOrNull { it.name == stored } }
            ?: AppLanguage.English,
    )
    private val _currencyUnit = MutableStateFlow(
        preferences.getString("currency_unit", null)
            ?.let { stored -> CurrencyUnit.entries.firstOrNull { it.name == stored } }
            ?: CurrencyUnit.USD,
    )
    private val _sessionUser = MutableStateFlow<User?>(null)
    private val _isLoggedIn = MutableStateFlow(
        auth.currentUser != null || preferences.getBoolean("is_guest_mode", false)
    )
    private val _authError = MutableStateFlow<String?>(null)
    private val _uiState = MutableStateFlow(repository.state.value)
    private val _venueSuggestions = MutableStateFlow<List<VenueLocation>>(emptyList())

    private var profileListener: ListenerRegistration? = null
    private var venueSearchJob: Job? = null
    private var deviceLatitude: Double? = null
    private var deviceLongitude: Double? = null
    private var latestVenueQuery: String = ""
    private var latestVenueSearchToken: Long = 0L

    val uiState: StateFlow<AppState> = _uiState.asStateFlow()
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()
    val language: StateFlow<AppLanguage> = _language.asStateFlow()
    val currencyUnit: StateFlow<CurrencyUnit> = _currencyUnit.asStateFlow()
    val authError: StateFlow<String?> = _authError.asStateFlow()

    init {
        val isGuest = preferences.getBoolean("is_guest_mode", false)

        viewModelScope.launch {
            if (isGuest) {
                setupGuestMode()
            } else {
                auth.currentUser?.let { currentUser ->
                    beginAuthenticatedSession(currentUser)
                } ?: repository.setUserId("logged_out")
            }

            combine(repository.state, _sessionUser, _venueSuggestions) { state, sessionUser, venueSuggestions ->
                state.copy(
                    currentUser = sessionUser ?: User.GUEST,
                    venueSuggestions = venueSuggestions,
                )
            }.collect { merged ->
                _uiState.value = merged
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            vietnamVenueAssetSearchEngine.warmUp()
        }
    }

    private fun setupGuestMode() {
        stopProfileObservation()
        _sessionUser.value = User.GUEST
        _isLoggedIn.value = true
        repository.setUserId(User.GUEST_ID)
        preferences.edit()
            .putBoolean("is_logged_in", true)
            .putBoolean("is_guest_mode", true)
            .remove("last_logged_in_email")
            .apply()
    }

    fun skipToGuestMode() {
        auth.signOut()
        setupGuestMode()
    }

    fun createEvent(draft: EventDraft): String {
        // Chức năng Quản lý sự kiện: tạo sự kiện trước, sau đó upload ảnh bìa nếu người dùng chọn ảnh cục bộ.
        val eventId = repository.createEvent(
            currentUserId(),
            draft.withPersistentCover(existingCoverUri = null),
        )
        maybeUploadEventCover(eventId, draft.coverUri)
        return eventId
    }

    fun updateEvent(eventId: String, draft: EventDraft) {
        // Chức năng Quản lý sự kiện: giữ ảnh bìa cũ khi người dùng chỉ sửa thông tin văn bản/ngày giờ/địa điểm.
        repository.updateEvent(
            currentUserId(),
            eventId,
            draft.withPersistentCover(existingCoverUri = repository.eventById(eventId)?.coverUri),
        )
        maybeUploadEventCover(eventId, draft.coverUri)
    }

    fun deleteEvent(eventId: String) = repository.deleteEvent(currentUserId(), eventId)

    fun createGuest(eventId: String, guest: Guest): String = repository.createGuest(currentUserId(), eventId, guest)

    fun updateGuest(eventId: String, guest: Guest) = repository.updateGuest(currentUserId(), eventId, guest)

    fun deleteGuest(eventId: String, guestId: String) = repository.deleteGuest(currentUserId(), eventId, guestId)

    fun updateGuestStatus(eventId: String, guestId: String, status: GuestStatus) =
        repository.updateGuestStatus(currentUserId(), eventId, guestId, status)

    fun sendInvites(
        eventId: String,
        guestIds: Set<String> = emptySet(),
        channels: List<String> = emptyList(),
    ) = repository.sendInvites(currentUserId(), eventId, guestIds, channels)

    fun updateInvitationMessage(eventId: String, message: String) =
        repository.updateInvitationMessage(currentUserId(), eventId, message)

    fun completeEvent(eventId: String) = repository.completeEvent(currentUserId(), eventId)

    fun attachVenue(eventId: String, venue: VenueLocation) = repository.attachVenue(currentUserId(), eventId, venue)

    @SuppressLint("MissingPermission")
    fun refreshDeviceLocation() {
        viewModelScope.launch {
            if (!hasLocationPermission()) return@launch
            runCatching {
                fusedLocationClient.lastLocation.await()
                    ?: fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
            }.getOrNull()?.let { location ->
                deviceLatitude = location.latitude
                deviceLongitude = location.longitude
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val context = getApplication<Application>()
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    fun searchVenues(query: String) {
        // Tính năng Địa điểm/Bản đồ: hủy request cũ để tránh kết quả chậm ghi đè lên truy vấn mới.
        venueSearchJob?.cancel()
        val trimmedQuery = query.trim()
        latestVenueQuery = trimmedQuery
        if (trimmedQuery.isBlank()) {
            _venueSuggestions.value = emptyList()
            return
        }
        val requestToken = ++latestVenueSearchToken
        venueSearchJob = viewModelScope.launch {
            val requestQuery = trimmedQuery
            var localResults = emptyList<VenueLocation>()
            var googleResults = emptyList<VenueLocation>()
            var osmResults = emptyList<VenueLocation>()
            var remoteResults = emptyList<VenueLocation>()

            fun publishSuggestions() {
                // Chỉ publish khi token còn mới; cách này giữ UI ổn định khi nhiều nguồn trả kết quả lệch thời điểm.
                if (latestVenueQuery == requestQuery && latestVenueSearchToken == requestToken) {
                    _venueSuggestions.value = mergeVenueSuggestions(
                        local = localResults,
                        google = googleResults,
                        osm = osmResults,
                        remote = remoteResults,
                    )
                }
            }

            coroutineScope {
                launch {
                    localResults = withContext(Dispatchers.Default) {
                        vietnamVenueAssetSearchEngine.search(
                            query = requestQuery,
                            userLatitude = deviceLatitude,
                            userLongitude = deviceLongitude,
                        )
                    }
                    publishSuggestions()
                }
                launch {
                    googleResults = withContext(Dispatchers.IO) {
                        if (!googlePlacesVenueSearchEngine.isConfigured) {
                            emptyList()
                        } else {
                            googlePlacesVenueSearchEngine.search(requestQuery).getOrElse { emptyList() }
                        }
                    }
                    publishSuggestions()
                }
                launch {
                    osmResults = withContext(Dispatchers.IO) {
                        osmVietnamVenueSearchEngine.search(requestQuery).getOrElse { emptyList() }
                    }
                    publishSuggestions()
                }
                launch {
                    remoteResults = withContext(Dispatchers.IO) {
                        mapboxVenueSearchEngine.search(
                            query = requestQuery,
                            userLatitude = deviceLatitude,
                            userLongitude = deviceLongitude,
                        ).getOrElse { emptyList() }
                    }
                    publishSuggestions()
                }
            }
        }
    }

    private fun mergeVenueSuggestions(
        local: List<VenueLocation>,
        google: List<VenueLocation>,
        osm: List<VenueLocation>,
        remote: List<VenueLocation>,
    ): List<VenueLocation> {
        val normalizedQuery = normalizeVenueValue(latestVenueQuery)
        return (google + osm + local + remote)
            .distinctBy { venue ->
                val normalizedName = normalizeVenueValue(venue.name)
                val normalizedAddress = normalizeVenueValue(venue.address)
                listOf(
                    if (normalizedAddress.contains(normalizedName)) normalizedAddress else "$normalizedName#$normalizedAddress",
                    "%.3f".format(venue.latitude),
                    "%.3f".format(venue.longitude),
                ).joinToString("#")
            }
            .sortedWith(
                compareBy<VenueLocation> { venue ->
                    val name = normalizeVenueValue(venue.name)
                    val address = normalizeVenueValue(venue.address)
                    when {
                        normalizedQuery.isBlank() -> 3
                        name.startsWith(normalizedQuery) -> 0
                        address.startsWith(normalizedQuery) -> 1
                        else -> 2
                    }
                }.thenBy { venue ->
                    val address = normalizeVenueValue(venue.address)
                    val query = normalizedQuery
                    if (query.isBlank()) Int.MAX_VALUE else address.indexOf(query).let { if (it < 0) Int.MAX_VALUE else it }
                }
            )
    }

    private fun normalizeVenueValue(value: String): String =
        Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

    private fun normalizeImportLookupKey(value: String): String =
        Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

    fun addBudgetItem(eventId: String, item: BudgetItem) = repository.addBudgetItem(currentUserId(), eventId, item)

    fun updateBudgetItem(eventId: String, item: BudgetItem) = repository.updateBudgetItem(currentUserId(), eventId, item)

    fun deleteBudgetItem(eventId: String, itemId: String) = repository.deleteBudgetItem(currentUserId(), eventId, itemId)

    fun addScheduleItem(eventId: String, item: ScheduleItem) = repository.addScheduleItem(currentUserId(), eventId, item)

    fun updateScheduleItem(eventId: String, item: ScheduleItem) = repository.updateScheduleItem(currentUserId(), eventId, item)

    fun deleteScheduleItem(eventId: String, itemId: String) = repository.deleteScheduleItem(currentUserId(), eventId, itemId)

    fun importEventWorkbook(imported: EventWorkbookImport): String {
        // Chức năng Import template sự kiện: tạo sự kiện và liên kết khách mời, chi phí, vendor, task trong cùng một lượt.
        val eventId = createEvent(imported.draft)
        if (imported.invitationMessage.isNotBlank()) {
            repository.updateInvitationMessage(currentUserId(), eventId, imported.invitationMessage)
        }
        imported.guests.forEach { guest ->
            repository.createGuest(currentUserId(), eventId, guest)
        }
        imported.budgetItems.forEach { item ->
            repository.addBudgetItem(currentUserId(), eventId, item)
        }
        val vendorIdsByName = linkedMapOf<String, String>()
        imported.vendors.forEach { vendor ->
            val vendorId = repository.createVendor(currentUserId(), vendor.copy(selected = false))
            vendorIdsByName[normalizeImportLookupKey(vendor.name)] = vendorId
            repository.toggleVendor(currentUserId(), eventId, vendorId)
        }
        imported.tasks.forEach { task ->
            val resolvedVendorId = task.vendorId?.let { rawName ->
                vendorIdsByName[normalizeImportLookupKey(rawName)]
            }
            repository.addScheduleItem(currentUserId(), eventId, task.copy(vendorId = resolvedVendorId))
        }
        return eventId
    }

    fun createVendor(vendor: Vendor): String = repository.createVendor(currentUserId(), vendor)

    fun updateVendor(vendor: Vendor) = repository.updateVendor(currentUserId(), vendor)

    fun deleteVendor(vendorId: String) = repository.deleteVendor(currentUserId(), vendorId)

    fun toggleVendor(eventId: String, vendorId: String) = repository.toggleVendor(currentUserId(), eventId, vendorId)

    fun saveVendorDraft(vendor: Vendor) = repository.saveVendorDraft(currentUserId(), vendor)

    fun commitVendorChanges(vendor: Vendor) = repository.commitVendorChanges(currentUserId(), vendor)

    fun discardVendorDraft(vendorId: String) = repository.discardVendorDraft(currentUserId(), vendorId)

    fun markNotificationRead(notificationId: String) = repository.markNotificationRead(currentUserId(), notificationId)

    fun runSync() = repository.runSync()

    fun updateLanguage(language: AppLanguage) {
        _language.value = language
        preferences.edit().putString("language", language.name).apply()
    }

    fun updateCurrency(currencyUnit: CurrencyUnit) {
        _currencyUnit.value = currencyUnit
        preferences.edit().putString("currency_unit", currencyUnit.name).apply()
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setAuthError(message: String) {
        _authError.value = message
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            when {
                email.isBlank() || password.isBlank() -> _authError.value = "Please enter both email and password."
                else -> runCatching {
                    auth.signInWithEmailAndPassword(email.trim(), password).await()
                }.onSuccess { result ->
                    beginAuthenticatedSession(result.user ?: auth.currentUser)
                }.onFailure { error ->
                    _authError.value = error.localizedMessage ?: "Unable to sign in with email."
                }
            }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            when {
                name.isBlank() -> _authError.value = "Please enter your full name."
                email.isBlank() || "@" !in email -> _authError.value = "Please enter a valid email address."
                password.length < 6 -> _authError.value = "Password must be at least 6 characters."
                else -> runCatching {
                    val credential = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                    credential.user?.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(name.trim())
                            .build()
                    )?.await()
                    credential.user
                }.onSuccess { user ->
                    if (user != null) {
                        ensureUserProfile(user, providerHint = "password", fallbackName = name.trim())
                        beginAuthenticatedSession(user)
                    }
                }.onFailure { error ->
                    _authError.value = error.localizedMessage ?: "Unable to create account."
                }
            }
        }
    }

    fun loginWithGoogle(activity: Activity) {
        val provider = OAuthProvider.newBuilder("google.com")
        provider.addCustomParameter("prompt", "select_account")
        beginOAuthSignIn(activity = activity, provider = provider, providerHint = "google", providerLabel = "Google")
    }

    fun loginWithFacebook(activity: Activity) {
        val provider = OAuthProvider.newBuilder("facebook.com")
        provider.addCustomParameter("display", "touch")
        provider.addCustomParameter("auth_type", "rerequest")
        beginOAuthSignIn(activity = activity, provider = provider, providerHint = "facebook", providerLabel = "Facebook")
    }

    private fun beginOAuthSignIn(
        activity: Activity,
        provider: OAuthProvider.Builder,
        providerHint: String,
        providerLabel: String,
    ) {
        auth.pendingAuthResult
            ?.addOnSuccessListener { result ->
                val user = result.user
                if (user != null) {
                    viewModelScope.launch {
                        ensureUserProfile(user, providerHint = providerHint)
                        beginAuthenticatedSession(user)
                    }
                }
            }
            ?.addOnFailureListener { error ->
                _authError.value = providerAuthErrorMessage(providerLabel, error)
            }
            ?: auth.startActivityForSignInWithProvider(activity, provider.build())
                .addOnSuccessListener { result ->
                    val user = result.user
                    if (user != null) {
                        viewModelScope.launch {
                            ensureUserProfile(user, providerHint = providerHint)
                            beginAuthenticatedSession(user)
                        }
                    }
                }
                .addOnFailureListener { error ->
                    _authError.value = providerAuthErrorMessage(providerLabel, error)
                }
    }

    private fun providerAuthErrorMessage(providerLabel: String, error: Throwable): String {
        val raw = error.localizedMessage.orEmpty()
        val normalized = raw.lowercase()
        return when {
            normalized.contains("cancel") -> "$providerLabel sign-in was canceled."
            normalized.contains("network") -> "No network connection. Please try again."
            normalized.contains("provider isn't enabled") || normalized.contains("provider disabled") ->
                "$providerLabel sign-in is not enabled in Firebase Authentication."
            normalized.contains("configuration") || normalized.contains("misconfigured") ->
                "$providerLabel sign-in is not configured correctly for this app."
            raw.isNotBlank() -> raw
            else -> "Unable to sign in with $providerLabel."
        }
    }

    private fun beginAuthenticatedSession(user: FirebaseUser?) {
        if (user == null) return
        _isLoggedIn.value = true
        _authError.value = null
        preferences.edit()
            .putBoolean("is_logged_in", true)
            .putBoolean("is_guest_mode", false)
            .putString("last_logged_in_email", user.email)
            .apply()
        repository.setUserId(user.uid)
        observeUserProfile(user.uid)
        viewModelScope.launch {
            ensureUserProfile(user)
        }
    }

    private suspend fun ensureUserProfile(
        user: FirebaseUser,
        providerHint: String? = null,
        fallbackName: String? = null,
    ) {
        val provider = providerHint ?: firebaseProviderLabel(user)
        val profile = mapOf(
            "id" to user.uid,
            "name" to (user.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName
                ?: user.email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
                ?: "Evento User"),
            "email" to (user.email ?: ""),
            "provider" to provider,
            "role" to "Event Planner",
            "gender" to UserGender.Female.name,
            "dob" to "January 15, 1990",
            "phoneNumber" to "+84 123 456 789",
            "updatedAt" to System.currentTimeMillis(),
        )
        val ref = firestore.collection("users").document(user.uid)
        val existing = runCatching { ref.get().await() }.getOrNull()
        if (existing == null || !existing.exists()) {
            ref.set(profile).await()
        } else {
            ref.set(profile + existing.data.orEmpty(), com.google.firebase.firestore.SetOptions.merge()).await()
        }
    }

    private fun observeUserProfile(userId: String) {
        stopProfileObservation()
        profileListener = firestore.collection("users").document(userId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    _sessionUser.value = snapshot.toUser()
                } else {
                    auth.currentUser?.let { firebaseUser ->
                        _sessionUser.value = firebaseUser.toFallbackUser()
                    }
                }
            }
    }

    private fun stopProfileObservation() {
        profileListener?.remove()
        profileListener = null
    }

    fun logout() {
        stopProfileObservation()
        auth.signOut()
        val currentUserId = currentUserId()
        if (currentUserId == User.GUEST_ID) {
            repository.clearUserData(User.GUEST_ID)
        }
        preferences.edit()
            .putBoolean("is_logged_in", false)
            .putBoolean("is_guest_mode", false)
            .remove("last_logged_in_email")
            .apply()
        _isLoggedIn.value = false
        _sessionUser.value = null
        repository.setUserId("logged_out")
    }

    fun updateProfile(name: String, email: String, role: String, gender: UserGender, dob: String, phoneNumber: String) {
        val current = auth.currentUser ?: return
        viewModelScope.launch {
            runCatching {
                current.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(name.trim())
                        .build()
                ).await()
                firestore.collection("users").document(current.uid).set(
                    mapOf(
                        "name" to name.trim(),
                        "email" to current.email.orEmpty(),
                        "role" to role.trim().ifBlank { "Event Planner" },
                        "gender" to gender.name,
                        "dob" to dob.trim().ifBlank { "January 15, 1990" },
                        "phoneNumber" to phoneNumber.trim().ifBlank { "+84 123 456 789" },
                        "updatedAt" to System.currentTimeMillis(),
                    ),
                    com.google.firebase.firestore.SetOptions.merge(),
                ).await()
            }
        }
    }

    fun changePassword(currentPassword: String, nextPassword: String): String {
        val current = auth.currentUser ?: return "No user is currently signed in."
        val email = current.email ?: return "The current account cannot change its password here."
        if (nextPassword.length < 6) return "New password must be at least 6 characters."
        viewModelScope.launch {
            runCatching {
                val credential = EmailAuthProvider.getCredential(email, currentPassword)
                current.reauthenticate(credential).await()
                current.updatePassword(nextPassword).await()
            }.onFailure { error ->
                _authError.value = error.localizedMessage ?: "Unable to update password."
            }
        }
        return "Updating password..."
    }

    fun eventById(eventId: String?): Event? = repository.eventById(eventId)

    fun vendorById(vendorId: String?): Vendor? = repository.vendorById(vendorId)

    private fun currentUserId(): String = auth.currentUser?.uid ?: _sessionUser.value?.id ?: User.GUEST_ID

    private fun firebaseProviderLabel(user: FirebaseUser): String =
        user.providerData
            .mapNotNull { info -> info.providerId.takeIf { it != "firebase" } }
            .firstOrNull()
            ?.let {
                when (it) {
                    "google.com" -> "google"
                    "facebook.com" -> "facebook"
                    "password" -> "password"
                    else -> it
                }
            } ?: "password"

    private fun maybeUploadEventCover(eventId: String, coverUri: String?) {
        if (coverUri.isNullOrBlank() || !coverUri.startsWith("content://")) return
        viewModelScope.launch {
            runCatching {
                val fileUri = Uri.parse(coverUri)
                val reference = storage.reference
                    .child("users")
                    .child(currentUserId())
                    .child("events")
                    .child(eventId)
                    .child("cover.jpg")
                reference.putFile(fileUri).await()
                val remoteUrl = reference.downloadUrl.await().toString()
                repository.eventById(eventId)?.let { currentEvent ->
                    repository.updateEvent(
                        currentUserId(),
                        eventId,
                        EventDraft(
                            title = currentEvent.title,
                            type = currentEvent.type,
                            dateLabel = currentEvent.dateLabel,
                            timeLabel = currentEvent.timeLabel,
                            description = currentEvent.description,
                            notes = currentEvent.notes,
                            budgetGoal = currentEvent.budgetGoal,
                            location = currentEvent.location,
                            coverUri = remoteUrl,
                        ),
                    )
                }
            }.onFailure { error ->
                _authError.value = error.localizedMessage
                    ?: "Không thể tải ảnh bìa lên Firebase Storage."
            }
        }
    }

    private fun EventDraft.withPersistentCover(existingCoverUri: String?): EventDraft =
        if (coverUri.isNullOrBlank() || !coverUri.startsWith("content://")) {
            this
        } else {
            copy(coverUri = existingCoverUri)
        }

    private fun com.google.firebase.firestore.DocumentSnapshot.toUser(): User = User(
        id = id,
        name = getString("name").orEmpty().ifBlank { "Evento User" },
        email = getString("email").orEmpty(),
        role = getString("role").orEmpty().ifBlank { "Event Planner" },
        gender = getString("gender")
            ?.let { raw -> UserGender.entries.firstOrNull { it.name == raw } }
            ?: UserGender.Female,
        dob = getString("dob").orEmpty().ifBlank { "January 15, 1990" },
        phoneNumber = getString("phoneNumber").orEmpty().ifBlank { "+84 123 456 789" },
    )

    private fun FirebaseUser.toFallbackUser(): User = User(
        id = uid,
        name = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
            ?: "Evento User",
        email = email.orEmpty(),
        role = "Event Planner",
        gender = UserGender.Female,
    )
}
