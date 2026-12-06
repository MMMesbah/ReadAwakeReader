package com.readawake.reader.ui.cover

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.cover.CoverPageExporter
import com.readawake.reader.data.cover.CoverPagePdfMerger
import com.readawake.reader.data.cover.CoverPagePrintHelper
import com.readawake.reader.data.cover.CoverPageRenderer
import com.readawake.reader.data.cover.ExportedCoverResult
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.CoverPageRepository
import com.readawake.reader.data.repository.UniversityProfileRepository
import com.readawake.reader.domain.CampusPhotoPreset
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.StudentEntry
import com.readawake.reader.domain.StudentProfile
import com.readawake.reader.domain.SuAccentPreset
import com.readawake.reader.domain.SuCatalog
import com.readawake.reader.domain.SuDocumentType
import com.readawake.reader.domain.UniversityProfile
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface CoverStudioEvent {
    data class Message(val text: String) : CoverStudioEvent
    data class PdfReady(val result: ExportedCoverResult, val message: String) : CoverStudioEvent
    data class ShareFile(val uri: Uri, val mimeType: String, val title: String) : CoverStudioEvent
    data class OpenBookInReader(val bookId: Long) : CoverStudioEvent
}

data class CoverStudioUiState(
    val coverData: CoverPageData = CoverPageData(),
    val activeUniversity: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET,
    val availableUniversities: List<UniversityProfile> = listOf(UniversityProfile.OFFICIAL_SU_PRESET),
    val savedProfile: StudentProfile = StudentProfile(),
    val previewBitmap: Bitmap? = null,
    val isBusy: Boolean = false,
    val isMergingPdf: Boolean = false,
    val mergeProgressCurrent: Int = 0,
    val mergeProgressTotal: Int = 0,
    val lastGeneratedPdf: ExportedCoverResult? = null
)

@OptIn(FlowPreview::class)
class CoverPageStudioViewModel(
    private val application: Application,
    private val coverPageRepository: CoverPageRepository,
    private val universityProfileRepository: UniversityProfileRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val bookRepository: BookRepository,
    private val initialCoverId: Long?,
    private val duplicateMode: Boolean,
    private val initialTemplateId: CoverTemplateId? = null
) : ViewModel() {

    private val renderer = CoverPageRenderer()
    private val coverDataFlow = MutableStateFlow(CoverPageData())
    private val _uiState = MutableStateFlow(CoverStudioUiState())
    val uiState: StateFlow<CoverStudioUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CoverStudioEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<CoverStudioEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.studentProfileFlow.collect { profile ->
                _uiState.update { it.copy(savedProfile = profile) }
            }
        }

        viewModelScope.launch {
            universityProfileRepository.observeAllProfiles().collect { profiles ->
                val currentProfileId = coverDataFlow.value.universityProfileId
                val active = profiles.firstOrNull { it.id == currentProfileId }
                    ?: UniversityProfile.OFFICIAL_SU_PRESET
                _uiState.update {
                    it.copy(
                        availableUniversities = profiles,
                        activeUniversity = active
                    )
                }
            }
        }

        viewModelScope.launch {
            val loaded = if (initialCoverId != null && initialCoverId > 0L) {
                coverPageRepository.getById(initialCoverId)
            } else {
                null
            }
            val studentProfile = preferencesRepository.studentProfileFlow.first()
            val activeUniId = loaded?.universityProfileId
                ?: preferencesRepository.activeUniversityProfileIdFlow.first()
            val uni = universityProfileRepository.getProfileById(activeUniId)

            val initial = when {
                loaded != null && duplicateMode -> {
                    val tpl = initialTemplateId ?: loaded.templateId
                    loaded.copy(
                        id = 0L,
                        createdAt = System.currentTimeMillis(),
                        submissionDate = LocalDate.now(),
                        universityProfileId = uni.id,
                        templateId = tpl
                    )
                }
                loaded != null -> loaded.copy(universityProfileId = uni.id)
                else -> buildInitialCoverForUniversity(
                    uni = uni,
                    studentProfile = studentProfile,
                    templateOverride = initialTemplateId
                )
            }
            updateCoverData { initial }
        }

        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            combine(coverDataFlow, universityProfileRepository.observeAllProfiles()) { data, profiles ->
                val active = profiles.firstOrNull { it.id == data.universityProfileId }
                    ?: UniversityProfile.OFFICIAL_SU_PRESET
                data to active
            }
                .debounce(70L)
                .mapLatest { (data, uni) ->
                    withContext(Dispatchers.Default) {
                        renderer.renderPreviewBitmap(application, data, uni)
                    }
                }
                .collect { bitmap ->
                    _uiState.update { it.copy(previewBitmap = bitmap) }
                }
        }
    }

    private fun buildInitialCoverForUniversity(
        uni: UniversityProfile,
        studentProfile: StudentProfile,
        templateOverride: CoverTemplateId?
    ): CoverPageData {
        val tpl = templateOverride ?: CoverTemplateId.HERITAGE_CREST
        val studentList = if (studentProfile.hasIdentity()) {
            listOf(studentProfile.toStudentEntry())
        } else {
            listOf(StudentEntry())
        }
        return if (uni.isOfficialPreset) {
            val dept = studentProfile.departmentCode.ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE }
            CoverPageData(
                universityProfileId = uni.id,
                templateId = tpl,
                useBannerHeader = tpl.defaultBannerHeader,
                showWatermark = tpl.defaultWatermark,
                showSignatureBlock = tpl.defaultSignatureBlock,
                accentColorId = SuAccentPreset.SU_INDIGO.id,
                departmentCode = dept,
                teacherDepartment = dept,
                semester = SuCatalog.defaultSemesterFor(dept),
                campus = studentProfile.campus.ifBlank { SuCatalog.CAMPUSES.first() },
                students = studentList
            )
        } else {
            val defaultDept = uni.customDepartments.firstOrNull().orEmpty()
            CoverPageData(
                universityProfileId = uni.id,
                templateId = tpl,
                useBannerHeader = tpl.defaultBannerHeader && !uni.bannerLogoPath.isNullOrBlank(),
                showWatermark = tpl.defaultWatermark,
                showSignatureBlock = tpl.defaultSignatureBlock,
                accentColorId = SuAccentPreset.PROFILE_BRAND_ID,
                departmentCode = defaultDept,
                teacherDepartment = defaultDept,
                semester = uni.defaultSemester(),
                campus = "",
                students = studentList
            )
        }
    }

    private inline fun updateCoverData(transform: (CoverPageData) -> CoverPageData) {
        val updated = transform(coverDataFlow.value)
        coverDataFlow.value = updated
        val matchedUni = _uiState.value.availableUniversities
            .firstOrNull { it.id == updated.universityProfileId }
            ?: _uiState.value.activeUniversity.takeIf { it.id == updated.universityProfileId }
            ?: UniversityProfile.OFFICIAL_SU_PRESET
        _uiState.update {
            it.copy(
                coverData = updated,
                activeUniversity = matchedUni
            )
        }
    }

    fun setDocumentType(type: SuDocumentType) {
        updateCoverData { current ->
            val enableSig = if (type == SuDocumentType.LAB_REPORT || type == SuDocumentType.EXPERIMENT) {
                true
            } else {
                current.showSignatureBlock
            }
            current.copy(
                documentType = type,
                showSignatureBlock = enableSig
            )
        }
    }

    fun setCustomDocumentType(value: String) {
        updateCoverData { it.copy(customDocumentType = value) }
    }

    fun setAssignmentNo(value: String) {
        updateCoverData { it.copy(assignmentNo = value) }
    }

    fun setDepartment(departmentCode: String) {
        updateCoverData { current ->
            val uni = _uiState.value.activeUniversity
            val validSemesters = if (uni.isOfficialPreset) {
                SuCatalog.semesterOptionsFor(departmentCode)
            } else {
                uni.semesterOptions()
            }
            val nextSemester = if (current.semester in validSemesters) {
                current.semester
            } else if (uni.isOfficialPreset) {
                SuCatalog.defaultSemesterFor(departmentCode)
            } else {
                uni.defaultSemester()
            }
            val nextTeacherDept = if (
                current.teacherDepartment.isBlank() ||
                current.teacherDepartment == current.departmentCode
            ) {
                departmentCode
            } else {
                current.teacherDepartment
            }
            current.copy(
                departmentCode = departmentCode,
                semester = nextSemester,
                teacherDepartment = nextTeacherDept
            )
        }
    }

    fun setDepartmentCode(departmentCode: String) {
        updateCoverData { current ->
            val nextTeacherDept = if (
                current.teacherDepartment.isBlank() ||
                current.teacherDepartment == current.departmentCode
            ) {
                departmentCode
            } else {
                current.teacherDepartment
            }
            current.copy(
                departmentCode = departmentCode,
                teacherDepartment = nextTeacherDept
            )
        }
    }

    fun switchUniversityProfile(profileId: String) {
        viewModelScope.launch {
            val targetUni = universityProfileRepository.getProfileById(profileId)
            preferencesRepository.setActiveUniversityProfileId(targetUni.id)
            updateCoverData { current ->
                if (targetUni.isOfficialPreset) {
                    val dept = if (SuCatalog.findDepartment(current.departmentCode) != null) {
                        current.departmentCode
                    } else {
                        _uiState.value.savedProfile.departmentCode.ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE }
                    }
                    val validSems = SuCatalog.semesterOptionsFor(dept)
                    val nextSem = if (current.semester in validSems) {
                        current.semester
                    } else {
                        SuCatalog.defaultSemesterFor(dept)
                    }
                    val nextCampus = if (current.campus in SuCatalog.CAMPUSES) {
                        current.campus
                    } else {
                        _uiState.value.savedProfile.campus.ifBlank { SuCatalog.CAMPUSES.first() }
                    }
                    val nextAccent = if (current.accentColorId == SuAccentPreset.PROFILE_BRAND_ID) {
                        SuAccentPreset.SU_INDIGO.id
                    } else {
                        current.accentColorId
                    }
                    current.copy(
                        universityProfileId = targetUni.id,
                        accentColorId = nextAccent,
                        departmentCode = dept,
                        teacherDepartment = current.teacherDepartment.ifBlank { dept },
                        semester = nextSem,
                        campus = nextCampus
                    )
                } else {
                    val validSems = targetUni.semesterOptions()
                    val nextSem = if (current.semester in validSems) {
                        current.semester
                    } else {
                        targetUni.defaultSemester()
                    }
                    val nextDept = if (targetUni.customDepartments.isNotEmpty() &&
                        current.departmentCode !in targetUni.customDepartments &&
                        (current.universityProfileId == UniversityProfile.OFFICIAL_SU_ID || current.departmentCode.isBlank())
                    ) {
                        targetUni.customDepartments.first()
                    } else {
                        current.departmentCode
                    }
                    val nextCampus = if (current.campus in SuCatalog.CAMPUSES) "" else current.campus
                    current.copy(
                        universityProfileId = targetUni.id,
                        accentColorId = SuAccentPreset.PROFILE_BRAND_ID,
                        departmentCode = nextDept,
                        semester = nextSem,
                        campus = nextCampus
                    )
                }
            }
            _events.tryEmit(CoverStudioEvent.Message("Switched to ${targetUni.name}"))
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
            updateCoverData { current ->
                current.copy(
                    universityProfileId = saved.id,
                    accentColorId = SuAccentPreset.PROFILE_BRAND_ID,
                    semester = if (current.semester in saved.semesterOptions()) {
                        current.semester
                    } else {
                        saved.defaultSemester()
                    },
                    departmentCode = if (saved.customDepartments.isNotEmpty() &&
                        (current.universityProfileId == UniversityProfile.OFFICIAL_SU_ID || current.departmentCode.isBlank())
                    ) {
                        saved.customDepartments.first()
                    } else {
                        current.departmentCode
                    },
                    campus = if (current.campus in SuCatalog.CAMPUSES) "" else current.campus
                )
            }
            _events.tryEmit(CoverStudioEvent.Message("Saved ${saved.name} (${saved.sanitizedShortCode()})"))
        }
    }

    fun deleteUniversityProfile(profileId: String) {
        if (profileId == UniversityProfile.OFFICIAL_SU_ID) return
        viewModelScope.launch {
            universityProfileRepository.deleteProfile(profileId)
            if (coverDataFlow.value.universityProfileId == profileId) {
                preferencesRepository.setActiveUniversityProfileId(UniversityProfile.OFFICIAL_SU_ID)
                switchUniversityProfile(UniversityProfile.OFFICIAL_SU_ID)
            }
            _events.tryEmit(CoverStudioEvent.Message("University profile removed."))
        }
    }

    fun setSemester(semester: String) {
        updateCoverData { it.copy(semester = semester) }
    }

    fun setCourseCode(code: String) {
        updateCoverData { it.copy(courseCode = code) }
    }

    fun setCourseTitle(title: String) {
        updateCoverData { it.copy(courseTitle = title) }
    }

    fun setTopicTitle(topic: String) {
        updateCoverData { it.copy(topicTitle = topic) }
    }

    fun setSubmissionDate(date: LocalDate) {
        updateCoverData { it.copy(submissionDate = date) }
    }

    fun setTeacherName(name: String) {
        updateCoverData { it.copy(teacherName = name) }
    }

    fun setTeacherDesignation(designation: String) {
        updateCoverData { it.copy(teacherDesignation = designation) }
    }

    fun setTeacherDepartment(department: String) {
        updateCoverData { it.copy(teacherDepartment = department) }
    }

    fun setCampus(campus: String) {
        updateCoverData { it.copy(campus = campus) }
    }

    fun setGroupAssignment(enabled: Boolean) {
        updateCoverData { current ->
            val nextStudents = if (enabled && current.students.size < 2) {
                current.students + StudentEntry()
            } else {
                current.students.ifEmpty { listOf(StudentEntry()) }
            }
            current.copy(
                isGroupAssignment = enabled,
                students = nextStudents
            )
        }
    }

    fun addGroupStudent() {
        updateCoverData { current ->
            if (current.students.size >= 15) return@updateCoverData current
            current.copy(students = current.students + StudentEntry())
        }
    }

    fun removeGroupStudent(index: Int) {
        updateCoverData { current ->
            if (current.students.size <= 1 || index !in current.students.indices) {
                return@updateCoverData current
            }
            val updated = current.students.toMutableList().apply { removeAt(index) }
            current.copy(students = updated)
        }
    }

    fun updateStudent(index: Int, transform: (StudentEntry) -> StudentEntry) {
        updateCoverData { current ->
            val list = current.students.ifEmpty { listOf(StudentEntry()) }.toMutableList()
            if (index !in list.indices) return@updateCoverData current
            list[index] = transform(list[index])
            current.copy(students = list)
        }
    }

    fun applySavedProfile() {
        val profile = _uiState.value.savedProfile
        if (!profile.hasIdentity()) {
            _events.tryEmit(CoverStudioEvent.Message("No saved student profile yet."))
            return
        }
        val activeUni = _uiState.value.activeUniversity
        val dept = profile.departmentCode.ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE }
        updateCoverData { current ->
            val list = current.students.ifEmpty { listOf(StudentEntry()) }.toMutableList()
            list[0] = profile.toStudentEntry()
            if (activeUni.isOfficialPreset) {
                val validSemesters = SuCatalog.semesterOptionsFor(dept)
                val nextSemester = if (current.semester in validSemesters) {
                    current.semester
                } else {
                    SuCatalog.defaultSemesterFor(dept)
                }
                current.copy(
                    departmentCode = dept,
                    semester = nextSemester,
                    campus = profile.campus.ifBlank { current.campus },
                    students = list
                )
            } else {
                current.copy(students = list)
            }
        }
        _events.tryEmit(CoverStudioEvent.Message("Student profile applied."))
    }

    fun savePrimaryStudentAsProfile() {
        val current = _uiState.value.coverData
        val profile = current.primaryStudent.toStudentProfile(
            departmentCode = current.departmentCode,
            campus = current.campus
        )
        if (!profile.hasIdentity()) {
            _events.tryEmit(CoverStudioEvent.Message("Enter your Name or Student ID first."))
            return
        }
        viewModelScope.launch {
            preferencesRepository.saveStudentProfile(profile)
            _events.tryEmit(
                CoverStudioEvent.Message("Saved profile for one-tap auto-fill in future cover pages.")
            )
        }
    }

    fun selectTemplate(templateId: CoverTemplateId) {
        updateCoverData { current ->
            val keepLabSig = current.documentType == SuDocumentType.LAB_REPORT ||
                current.documentType == SuDocumentType.EXPERIMENT
            current.copy(
                templateId = templateId,
                useBannerHeader = templateId.defaultBannerHeader,
                showWatermark = templateId.defaultWatermark,
                showSignatureBlock = templateId.defaultSignatureBlock || keepLabSig
            )
        }
    }

    fun selectAccentColor(accentColorId: String) {
        updateCoverData { it.copy(accentColorId = accentColorId) }
    }

    fun setUseBannerHeader(enabled: Boolean) {
        updateCoverData { it.copy(useBannerHeader = enabled) }
    }

    fun setShowLogo(enabled: Boolean) {
        updateCoverData { it.copy(showLogo = enabled) }
    }

    fun setShowCampusFooter(enabled: Boolean) {
        updateCoverData { it.copy(showCampusFooter = enabled) }
    }

    fun setShowWatermark(enabled: Boolean) {
        updateCoverData { it.copy(showWatermark = enabled) }
    }

    fun setShowSignatureBlock(enabled: Boolean) {
        updateCoverData { it.copy(showSignatureBlock = enabled) }
    }

    fun selectCampusPhotoPreset(preset: CampusPhotoPreset) {
        updateCoverData { current ->
            current.copy(campusPhotoPreset = preset)
        }
    }

    fun setCampusPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(application.filesDir, "cover_photos").apply { mkdirs() }
                    val outFile = File(dir, "campus_${System.currentTimeMillis()}.jpg")

                    // Decode bounds first to prevent OOM on ultra-high-res gallery photos
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    application.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    val maxDim = 1600
                    var inSample = 1
                    while (bounds.outWidth / inSample > maxDim * 2 ||
                        bounds.outHeight / inSample > maxDim * 2
                    ) {
                        inSample *= 2
                    }

                    val opts = BitmapFactory.Options().apply { inSampleSize = inSample }
                    val decoded = application.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    } ?: error("Unable to read selected image.")

                    val scale = minOf(
                        maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                        maxDim.toFloat() / decoded.height.coerceAtLeast(1),
                        1f
                    )
                    val target = if (scale < 0.99f) {
                        Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * scale).roundToInt().coerceAtLeast(1),
                            (decoded.height * scale).roundToInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        decoded
                    }
                    try {
                        outFile.outputStream().use { out ->
                            target.compress(Bitmap.CompressFormat.JPEG, 92, out)
                            out.flush()
                        }
                    } finally {
                        if (target !== decoded) decoded.recycle()
                        target.recycle()
                    }
                    outFile.absolutePath
                }
            }
            savedPath.fold(
                onSuccess = { path ->
                    updateCoverData {
                        it.copy(
                            campusPhotoPreset = CampusPhotoPreset.CUSTOM_GALLERY,
                            campusPhotoPath = path
                        )
                    }
                    _events.tryEmit(CoverStudioEvent.Message("Custom campus photo uploaded."))
                },
                onFailure = { err ->
                    _events.tryEmit(
                        CoverStudioEvent.Message(
                            "Could not load photo: ${err.localizedMessage ?: "Unsupported image"}"
                        )
                    )
                }
            )
        }
    }

    fun clearCampusPhoto() {
        updateCoverData {
            it.copy(
                campusPhotoPreset = CampusPhotoPreset.NONE,
                campusPhotoPath = ""
            )
        }
        _events.tryEmit(CoverStudioEvent.Message("Campus photo reset to SU gradient hero."))
    }

    fun saveCoverDraft() {
        viewModelScope.launch {
            val savedId = persistCoverInternal()
            if (savedId > 0L) {
                _events.tryEmit(CoverStudioEvent.Message("Saved to Cover Page History."))
            }
        }
    }

    fun exportPdf() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                persistCoverInternal()
                val snapshot = _uiState.value.coverData
                val uni = _uiState.value.activeUniversity
                val result = CoverPageExporter.exportCoverPdf(application, renderer, snapshot, uni)
                result.fold(
                    onSuccess = { exported ->
                        _uiState.update { it.copy(lastGeneratedPdf = exported) }
                        _events.tryEmit(
                            CoverStudioEvent.PdfReady(
                                result = exported,
                                message = "Saved ${exported.locationDescription}"
                            )
                        )
                    },
                    onFailure = { err ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("PDF export failed: ${err.localizedMessage ?: "Unknown error"}")
                        )
                    }
                )
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun exportPng() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                persistCoverInternal()
                val snapshot = _uiState.value.coverData
                val uni = _uiState.value.activeUniversity
                val result = CoverPageExporter.exportCoverPng(application, renderer, snapshot, uni)
                result.fold(
                    onSuccess = { exported ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("Saved PNG to ${exported.locationDescription}")
                        )
                    },
                    onFailure = { err ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("PNG export failed: ${err.localizedMessage ?: "Unknown error"}")
                        )
                    }
                )
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun mergeWithExistingPdf(existingPdfUri: Uri) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    isMergingPdf = true,
                    mergeProgressCurrent = 0,
                    mergeProgressTotal = 0
                )
            }
            try {
                persistCoverInternal()
                val snapshot = _uiState.value.coverData
                val uni = _uiState.value.activeUniversity
                val result = CoverPagePdfMerger.mergeCoverWithExistingPdf(
                    context = application,
                    renderer = renderer,
                    coverData = snapshot,
                    existingPdfUri = existingPdfUri,
                    onProgress = { current, total ->
                        _uiState.update {
                            it.copy(mergeProgressCurrent = current, mergeProgressTotal = total)
                        }
                    },
                    universityProfile = uni
                )
                result.fold(
                    onSuccess = { exported ->
                        _uiState.update { it.copy(lastGeneratedPdf = exported) }
                        _events.tryEmit(
                            CoverStudioEvent.PdfReady(
                                result = exported,
                                message = "Merged submission PDF saved: ${exported.locationDescription}"
                            )
                        )
                    },
                    onFailure = { err ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("PDF merge failed: ${err.localizedMessage ?: "Unable to read selected PDF"}")
                        )
                    }
                )
            } finally {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isMergingPdf = false,
                        mergeProgressCurrent = 0,
                        mergeProgressTotal = 0
                    )
                }
            }
        }
    }

    fun shareCover(asPdf: Boolean) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                val snapshot = _uiState.value.coverData
                val uni = _uiState.value.activeUniversity
                val res = if (asPdf) {
                    CoverPageExporter.prepareSharePdfUri(application, renderer, snapshot, uni)
                } else {
                    CoverPageExporter.prepareSharePngUri(application, renderer, snapshot, uni)
                }
                res.fold(
                    onSuccess = { (uri, fileName) ->
                        _events.tryEmit(
                            CoverStudioEvent.ShareFile(
                                uri = uri,
                                mimeType = if (asPdf) "application/pdf" else "image/png",
                                title = fileName
                            )
                        )
                    },
                    onFailure = { err ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("Unable to prepare share file: ${err.localizedMessage ?: "Unknown error"}")
                        )
                    }
                )
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun shareResult(result: ExportedCoverResult) {
        _events.tryEmit(
            CoverStudioEvent.ShareFile(
                uri = result.shareUri,
                mimeType = result.mimeType,
                title = result.fileName
            )
        )
    }

    fun printCover(activityContext: Context) {
        CoverPagePrintHelper.printCoverPage(
            context = activityContext,
            renderer = renderer,
            data = _uiState.value.coverData,
            universityProfile = _uiState.value.activeUniversity
        ).onFailure { err ->
            _events.tryEmit(
                CoverStudioEvent.Message("Print failed: ${err.localizedMessage ?: "Unknown error"}")
            )
        }
    }

    fun openPdfInReader(result: ExportedCoverResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                // Use shareUri (FileProvider) or displayUri — FileProvider always grants read permission immediately
                val importRes = bookRepository.importBook(
                    uri = result.shareUri,
                    explicitMimeType = "application/pdf"
                )
                importRes.fold(
                    onSuccess = { book ->
                        _events.tryEmit(CoverStudioEvent.OpenBookInReader(book.id))
                    },
                    onFailure = { err ->
                        _events.tryEmit(
                            CoverStudioEvent.Message("Unable to open in Reader: ${err.localizedMessage ?: "Unknown error"}")
                        )
                    }
                )
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun dismissLastGeneratedBanner() {
        _uiState.update { it.copy(lastGeneratedPdf = null) }
    }

    private suspend fun persistCoverInternal(): Long {
        val current = _uiState.value.coverData
        val savedId = runCatching { coverPageRepository.saveOrUpdate(current) }.getOrDefault(-1L)
        if (savedId > 0L && current.id != savedId) {
            updateCoverData { it.copy(id = savedId) }
        }
        return savedId
    }

    class Factory(
        private val application: Application,
        private val coverPageRepository: CoverPageRepository,
        private val universityProfileRepository: UniversityProfileRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val bookRepository: BookRepository,
        private val initialCoverId: Long?,
        private val duplicateMode: Boolean,
        private val initialTemplateId: CoverTemplateId? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoverPageStudioViewModel(
                application = application,
                coverPageRepository = coverPageRepository,
                universityProfileRepository = universityProfileRepository,
                preferencesRepository = preferencesRepository,
                bookRepository = bookRepository,
                initialCoverId = initialCoverId,
                duplicateMode = duplicateMode,
                initialTemplateId = initialTemplateId
            ) as T
        }
    }
}

fun buildShareChooserIntent(uri: Uri, mimeType: String, fileName: String): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(sendIntent, "Share $fileName")
}
