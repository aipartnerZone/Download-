package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DownloadRepository
import com.example.data.download.DownloadEngine
import com.example.data.download.DuplicateCheckResult
import com.example.data.download.RemoteVideoInfo
import com.example.data.download.ShareUtils
import com.example.data.download.StorageStats
import com.example.data.download.UrlValidationResult
import com.example.data.download.UrlValidator
import com.example.data.download.VideoProbeResult
import com.example.data.local.AppDatabase
import com.example.data.local.ConnectedPlatformEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserPreferences
import com.example.data.model.DownloadStatus
import com.example.data.model.LibrarySortOption
import com.example.data.model.SampleVideoSource
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQuality
import com.example.ui.navigation.NavRoutes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MediaCategoryFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIOS("Audios")
}

sealed class VideoPreviewState {
    data object Idle : VideoPreviewState()
    data object Loading : VideoPreviewState()
    data class Ready(val info: RemoteVideoInfo) : VideoPreviewState()
    data class Error(val message: String) : VideoPreviewState()
}

data class HomeUiState(
    val linkInput: String = "",
    val selectedQuality: VideoQuality = VideoQuality.ORIGINAL,
    val inputError: String? = null,
    val isSubmitting: Boolean = false,
    val incomingSharedNotice: String? = null,
    val previewState: VideoPreviewState = VideoPreviewState.Idle,
    val duplicateExistingDownload: DownloadEntity? = null
)

data class LibraryFilterState(
    val searchQuery: String = "",
    val category: MediaCategoryFilter = MediaCategoryFilter.ALL,
    val sortOption: LibrarySortOption = LibrarySortOption.NEWEST
)

sealed class UiEvent {
    data class ShowMessage(val text: String) : UiEvent()
    data class NavigateTo(val route: String) : UiEvent()
}

class DownloadZoneViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val engine = DownloadEngine(application, database.downloadDao())
    private val repository = DownloadRepository(
        downloadDao = database.downloadDao(),
        platformDao = database.platformDao(),
        engine = engine
    )
    private val prefsRepository = PreferencesRepository(application)

    private var inspectJob: Job? = null

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilterState())
    val libraryFilter: StateFlow<LibraryFilterState> = _libraryFilter.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _focusedDownloadId = MutableStateFlow<Long?>(null)
    val focusedDownloadId: StateFlow<Long?> = _focusedDownloadId.asStateFlow()

    private val _pendingPermissionPlatformId = MutableStateFlow<String?>(null)
    val pendingPermissionPlatformId: StateFlow<String?> = _pendingPermissionPlatformId.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val allDownloads: StateFlow<List<DownloadEntity>> = repository.allDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val managerQueue: StateFlow<List<DownloadEntity>> = repository.managerQueue
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val completedDownloads: StateFlow<List<DownloadEntity>> = repository.completedDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val focusedDownload: StateFlow<DownloadEntity?> = combine(
        repository.allDownloads,
        _focusedDownloadId
    ) { all, id ->
        if (id != null) all.firstOrNull { it.id == id } else all.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val filteredLibrary: StateFlow<List<DownloadEntity>> = combine(
        repository.completedDownloads,
        _libraryFilter
    ) { items, filter ->
        val byCategory = when (filter.category) {
            MediaCategoryFilter.ALL -> items
            MediaCategoryFilter.VIDEOS -> items.filter { !it.mimeType.startsWith("audio/") }
            MediaCategoryFilter.AUDIOS -> items.filter { it.mimeType.startsWith("audio/") }
        }
        val query = filter.searchQuery.trim()
        val matching = if (query.isEmpty()) {
            byCategory
        } else {
            byCategory.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.fileName.contains(query, ignoreCase = true) ||
                    it.platformName.contains(query, ignoreCase = true) ||
                    it.qualityLabel.contains(query, ignoreCase = true)
            }
        }
        when (filter.sortOption) {
            LibrarySortOption.NEWEST -> matching.sortedByDescending { it.updatedAt }
            LibrarySortOption.OLDEST -> matching.sortedBy { it.updatedAt }
            LibrarySortOption.TITLE_ASC -> matching.sortedBy { it.displayFileName.lowercase() }
            LibrarySortOption.SIZE_DESC -> matching.sortedByDescending { it.totalBytes }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeDownloadCount: StateFlow<Int> = repository.managerQueue
        .combine(_homeState) { queue, _ ->
            queue.count {
                it.downloadStatus == DownloadStatus.DOWNLOADING ||
                    it.downloadStatus == DownloadStatus.ANALYZING ||
                    it.downloadStatus == DownloadStatus.QUEUED
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val platforms: StateFlow<List<ConnectedPlatformEntity>> = repository.platforms
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureSupportedPlatformsSeeded()
            refreshStorageStats()
        }
        viewModelScope.launch {
            repository.completedDownloads.collect {
                refreshStorageStats()
            }
        }
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _homeState.update { state ->
                    if (state.linkInput.isBlank()) {
                        state.copy(selectedQuality = prefs.preferredQuality)
                    } else state
                }
            }
        }
    }

    fun onLinkChanged(value: String) {
        _homeState.update {
            it.copy(
                linkInput = value,
                inputError = null,
                incomingSharedNotice = null,
                duplicateExistingDownload = null,
                previewState = if (value.isBlank()) VideoPreviewState.Idle else it.previewState
            )
        }
        scheduleRemoteInspection(value)
    }

    private fun scheduleRemoteInspection(rawUrl: String) {
        inspectJob?.cancel()
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            _homeState.update { it.copy(previewState = VideoPreviewState.Idle) }
            return
        }
        val validation = UrlValidator.validate(trimmed)
        if (validation !is UrlValidationResult.Valid) {
            _homeState.update { it.copy(previewState = VideoPreviewState.Idle) }
            return
        }

        inspectJob = viewModelScope.launch {
            _homeState.update { it.copy(previewState = VideoPreviewState.Loading) }
            delay(380L)
            when (val result = repository.inspectRemoteVideo(validation)) {
                is VideoProbeResult.Success -> {
                    if (_homeState.value.linkInput.trim() == trimmed) {
                        _homeState.update {
                            it.copy(
                                previewState = VideoPreviewState.Ready(result.info),
                                inputError = null
                            )
                        }
                    }
                }
                is VideoProbeResult.Error -> {
                    if (_homeState.value.linkInput.trim() == trimmed) {
                        _homeState.update {
                            it.copy(previewState = VideoPreviewState.Error(result.message))
                        }
                    }
                }
            }
        }
    }

    fun clearLinkInput() {
        inspectJob?.cancel()
        _homeState.update {
            it.copy(
                linkInput = "",
                inputError = null,
                incomingSharedNotice = null,
                previewState = VideoPreviewState.Idle,
                duplicateExistingDownload = null
            )
        }
    }

    fun dismissDuplicateNotice() {
        _homeState.update { it.copy(duplicateExistingDownload = null) }
    }

    fun onQualitySelected(quality: VideoQuality) {
        _homeState.update { it.copy(selectedQuality = quality) }
    }

    fun focusDownload(downloadId: Long) {
        _focusedDownloadId.value = downloadId
    }

    fun beginPlatformPermissionFlow(platformId: String?) {
        _pendingPermissionPlatformId.value = platformId
        _events.tryEmit(UiEvent.NavigateTo(NavRoutes.PERMISSIONS))
    }

    fun onPermissionsGranted(notificationsGranted: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotificationsAllowed(notificationsGranted)
            val pendingId = _pendingPermissionPlatformId.value
            if (!pendingId.isNullOrBlank()) {
                repository.setPlatformConnection(pendingId, true, "Share Sheet Ready")
                _pendingPermissionPlatformId.value = null
                _events.emit(UiEvent.ShowMessage("App connected with minimal authorized permissions"))
            } else {
                _events.emit(UiEvent.ShowMessage("Download permissions updated"))
            }
        }
    }

    fun handleIncomingSharedText(sharedText: String?) {
        val url = UrlValidator.extractUrlFromSharedText(sharedText)
        if (url != null) {
            onLinkChanged(url)
            _homeState.update {
                it.copy(
                    incomingSharedNotice = "Shared link detected. Tap Download to save locally."
                )
            }
            if (preferences.value.autoDownload) {
                startDownloadFromInput()
            } else {
                _events.tryEmit(UiEvent.ShowMessage("Shared link ready in Download Zone"))
            }
        }
    }

    fun startDownloadFromInput(allowDuplicate: Boolean = false) {
        val currentInput = _homeState.value.linkInput
        when (val validation = UrlValidator.validate(currentInput)) {
            is UrlValidationResult.Invalid -> {
                _homeState.update {
                    it.copy(
                        inputError = validation.reason,
                        previewState = VideoPreviewState.Idle
                    )
                }
            }
            is UrlValidationResult.Valid -> {
                val probed = (_homeState.value.previewState as? VideoPreviewState.Ready)?.info
                launchValidatedDownload(
                    validation = validation,
                    quality = _homeState.value.selectedQuality,
                    customTitle = null,
                    probedInfo = probed,
                    allowDuplicate = allowDuplicate
                )
            }
        }
    }

    fun startSampleDownload(sample: SampleVideoSource) {
        when (val validation = UrlValidator.validate(sample.url)) {
            is UrlValidationResult.Valid -> {
                launchValidatedDownload(
                    validation = validation,
                    quality = _homeState.value.selectedQuality,
                    customTitle = null,
                    probedInfo = null,
                    allowDuplicate = false
                )
            }
            is UrlValidationResult.Invalid -> {
                _events.tryEmit(UiEvent.ShowMessage(validation.reason))
            }
        }
    }

    private fun launchValidatedDownload(
        validation: UrlValidationResult.Valid,
        quality: VideoQuality,
        customTitle: String?,
        probedInfo: RemoteVideoInfo?,
        allowDuplicate: Boolean
    ) {
        viewModelScope.launch {
            _homeState.update { it.copy(isSubmitting = true, inputError = null, duplicateExistingDownload = null) }
            try {
                val checkUrl = probedInfo?.resolvedUrl ?: validation.resolvedUrl
                if (!allowDuplicate) {
                    when (val dup = repository.checkDuplicate(checkUrl)) {
                        is DuplicateCheckResult.Active -> {
                            _focusedDownloadId.value = dup.existing.id
                            _homeState.update { it.copy(isSubmitting = false) }
                            _events.emit(UiEvent.ShowMessage("Already downloading ${dup.existing.displayFileName}"))
                            _events.emit(UiEvent.NavigateTo(NavRoutes.DOWNLOADING))
                            return@launch
                        }
                        is DuplicateCheckResult.Completed -> {
                            _homeState.update {
                                it.copy(
                                    isSubmitting = false,
                                    duplicateExistingDownload = dup.existing
                                )
                            }
                            _events.emit(UiEvent.ShowMessage("${dup.existing.displayFileName} is already saved in My Downloads"))
                            return@launch
                        }
                        DuplicateCheckResult.None -> Unit
                    }
                }

                // If the user pressed Download before debounced inspection completed, probe once quickly
                val effectiveProbe = probedInfo ?: when (val quickProbe = repository.inspectRemoteVideo(validation)) {
                    is VideoProbeResult.Success -> quickProbe.info
                    is VideoProbeResult.Error -> {
                        _homeState.update {
                            it.copy(
                                isSubmitting = false,
                                inputError = quickProbe.message,
                                previewState = VideoPreviewState.Error(quickProbe.message)
                            )
                        }
                        return@launch
                    }
                }

                val prefs = preferences.value
                val newId = repository.startDownload(
                    validation = validation,
                    quality = quality,
                    wifiOnly = prefs.wifiOnlyDownloads,
                    autoThumbnails = prefs.autoGenerateThumbnails,
                    customTitle = customTitle,
                    probedInfo = effectiveProbe
                )
                inspectJob?.cancel()
                _focusedDownloadId.value = newId
                _homeState.update {
                    it.copy(
                        linkInput = "",
                        isSubmitting = false,
                        incomingSharedNotice = null,
                        previewState = VideoPreviewState.Idle,
                        duplicateExistingDownload = null
                    )
                }
                _events.emit(UiEvent.NavigateTo(NavRoutes.DOWNLOADING))
            } catch (t: Throwable) {
                _homeState.update {
                    it.copy(
                        isSubmitting = false,
                        inputError = t.localizedMessage ?: "Failed to queue download."
                    )
                }
            }
        }
    }

    fun pauseDownload(downloadId: Long) {
        repository.pauseDownload(downloadId)
        _events.tryEmit(UiEvent.ShowMessage("Download paused"))
    }

    fun resumeDownload(downloadId: Long) {
        val prefs = preferences.value
        _focusedDownloadId.value = downloadId
        repository.resumeDownload(
            downloadId = downloadId,
            wifiOnly = prefs.wifiOnlyDownloads,
            autoThumbnails = prefs.autoGenerateThumbnails
        )
        _events.tryEmit(UiEvent.ShowMessage("Resuming download…"))
    }

    fun cancelDownload(downloadId: Long) {
        repository.cancelDownload(downloadId)
        _events.tryEmit(UiEvent.ShowMessage("Download cancelled"))
    }

    fun deleteDownload(downloadId: Long) {
        viewModelScope.launch {
            repository.deleteDownload(downloadId)
            refreshStorageStats()
            _events.emit(UiEvent.ShowMessage("Deleted file from local storage"))
        }
    }

    fun clearInactiveQueue() {
        viewModelScope.launch {
            repository.clearInactiveQueue()
            _events.emit(UiEvent.ShowMessage("Cleared failed and cancelled entries"))
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val freed = repository.clearAppCache()
            refreshStorageStats()
            val label = if (freed > 0L) "Cleared ${ShareUtils.formatBytes(freed)} of cache" else "Cache is already clean"
            _events.emit(UiEvent.ShowMessage(label))
        }
    }

    fun updateSearchQuery(query: String) {
        _libraryFilter.update { it.copy(searchQuery = query) }
    }

    fun updateCategoryFilter(category: MediaCategoryFilter) {
        _libraryFilter.update { it.copy(category = category) }
    }

    fun updateSortOption(option: LibrarySortOption) {
        _libraryFilter.update { it.copy(sortOption = option) }
    }

    fun connectPlatform(platformId: String, accountLabel: String) {
        viewModelScope.launch {
            repository.setPlatformConnection(platformId, true, accountLabel)
            _events.emit(UiEvent.ShowMessage("Platform connected"))
        }
    }

    fun disconnectPlatform(platformId: String) {
        viewModelScope.launch {
            repository.setPlatformConnection(platformId, false, "")
            _events.emit(UiEvent.ShowMessage("Platform disconnected"))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setPreferredQuality(quality: VideoQuality) {
        viewModelScope.launch { prefsRepository.setPreferredQuality(quality) }
    }

    fun setAutoDownload(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutoDownload(enabled) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setWifiOnlyDownloads(enabled) }
    }

    fun setAutoThumbnails(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAutoGenerateThumbnails(enabled) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            prefsRepository.setUserName(name)
            _events.emit(UiEvent.ShowMessage("Profile updated"))
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.getStorageStats()
        }
    }
}
