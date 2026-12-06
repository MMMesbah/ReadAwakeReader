package com.readawake.reader.ui.cover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.CoverPageRepository
import com.readawake.reader.data.repository.UniversityProfileRepository
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.UniversityProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudioHomeUiState(
    val activeUniversity: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET,
    val availableUniversities: List<UniversityProfile> = listOf(UniversityProfile.OFFICIAL_SU_PRESET),
    val coverHistory: List<CoverPageData> = emptyList(),
    val filteredCovers: List<CoverPageData> = emptyList(),
    val searchQuery: String = ""
)

class StudioHomeViewModel(
    private val universityProfileRepository: UniversityProfileRepository,
    private val coverPageRepository: CoverPageRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<StudioHomeUiState> = combine(
        universityProfileRepository.observeAllProfiles(),
        preferencesRepository.activeUniversityProfileIdFlow,
        coverPageRepository.observeHistory(),
        searchQuery
    ) { profiles, activeId, covers, query ->
        val active = profiles.firstOrNull { it.id == activeId }
            ?: UniversityProfile.OFFICIAL_SU_PRESET
        val trimmed = query.trim()
        val profileMap = profiles.associateBy { it.id }
        val filtered = if (trimmed.isBlank()) {
            covers
        } else {
            covers.filter { cover ->
                val uni = profileMap[cover.universityProfileId] ?: UniversityProfile.OFFICIAL_SU_PRESET
                cover.courseCode.contains(trimmed, ignoreCase = true) ||
                    cover.courseTitle.contains(trimmed, ignoreCase = true) ||
                    cover.topicTitle.contains(trimmed, ignoreCase = true) ||
                    cover.departmentCode.contains(trimmed, ignoreCase = true) ||
                    cover.primaryStudent.studentName.contains(trimmed, ignoreCase = true) ||
                    cover.primaryStudent.studentId.contains(trimmed, ignoreCase = true) ||
                    uni.name.contains(trimmed, ignoreCase = true) ||
                    uni.sanitizedShortCode().contains(trimmed, ignoreCase = true)
            }
        }
        StudioHomeUiState(
            activeUniversity = active,
            availableUniversities = profiles,
            coverHistory = covers,
            filteredCovers = filtered,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioHomeUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun selectUniversityProfile(profileId: String) {
        viewModelScope.launch {
            preferencesRepository.setActiveUniversityProfileId(profileId)
            val chosen = uiState.value.availableUniversities.firstOrNull { it.id == profileId }
            if (chosen != null) {
                _events.tryEmit("Switched to ${chosen.name}")
            }
        }
    }

    fun saveUniversityProfile(submission: UniversityProfileEditorSubmission) {
        viewModelScope.launch {
            val saved = universityProfileRepository.saveProfileWithAssets(
                existingId = submission.existingId,
                createdAt = submission.createdAt,
                name = submission.name,
                shortCode = submission.shortCode,
                tagline = submission.tagline,
                address = submission.address,
                semesterSystem = submission.semesterSystem,
                primaryColorArgb = submission.primaryColorArgb,
                secondaryColorArgb = submission.secondaryColorArgb,
                customDepartments = submission.customDepartments,
                existingCrestPath = submission.existingCrestPath,
                existingBannerPath = submission.existingBannerPath,
                existingCampusPhotoPath = submission.existingCampusPhotoPath,
                newCrestUri = submission.newCrestUri,
                newBannerUri = submission.newBannerUri,
                newCampusPhotoUri = submission.newCampusPhotoUri,
                clearCrest = submission.clearCrest,
                clearBanner = submission.clearBanner,
                clearCampusPhoto = submission.clearCampusPhoto
            )
            preferencesRepository.setActiveUniversityProfileId(saved.id)
            _events.tryEmit("Saved ${saved.name} (${saved.sanitizedShortCode()})")
        }
    }

    fun deleteUniversityProfile(profileId: String) {
        if (profileId == UniversityProfile.OFFICIAL_SU_ID) return
        viewModelScope.launch {
            val wasActive = uiState.value.activeUniversity.id == profileId
            universityProfileRepository.deleteProfile(profileId)
            if (wasActive) {
                preferencesRepository.setActiveUniversityProfileId(UniversityProfile.OFFICIAL_SU_ID)
            }
            _events.tryEmit("University profile removed.")
        }
    }

    fun deleteCoverPage(coverId: Long) {
        viewModelScope.launch {
            coverPageRepository.deleteById(coverId)
            _events.tryEmit("Cover page removed from history.")
        }
    }

    class Factory(
        private val universityProfileRepository: UniversityProfileRepository,
        private val coverPageRepository: CoverPageRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioHomeViewModel(
                universityProfileRepository = universityProfileRepository,
                coverPageRepository = coverPageRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
