package com.readawake.reader.ui.cover

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.R
import com.readawake.reader.data.cover.ExportedCoverResult
import com.readawake.reader.domain.AppWindowSizeClass
import com.readawake.reader.domain.CampusPhotoPreset
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.SuAccentPreset
import com.readawake.reader.domain.SuCatalog
import com.readawake.reader.domain.UniversityProfile
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DepartmentPickerTarget {
    NONE,
    STUDENT_DEPARTMENT,
    TEACHER_DEPARTMENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverPageStudioScreen(
    viewModel: CoverPageStudioViewModel,
    onNavigateBack: () -> Unit,
    onOpenPdfBook: (bookId: Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val data = uiState.coverData
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val isSplitPane = layoutSpec.isSplitStudyWorkspaceSupported

    var compactTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var docSectionExpanded by rememberSaveable { mutableStateOf(true) }
    var toSectionExpanded by rememberSaveable { mutableStateOf(true) }
    var bySectionExpanded by rememberSaveable { mutableStateOf(true) }
    var departmentPickerTarget by remember { mutableStateOf(DepartmentPickerTarget.NONE) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var showUniversityPicker by remember { mutableStateOf(false) }
    var showUniversityEditor by remember { mutableStateOf(false) }
    var editingUniversity by remember { mutableStateOf<UniversityProfile?>(null) }

    val activeUniversity = uiState.activeUniversity
    val accentSubtitle = if (data.accentColorId == SuAccentPreset.PROFILE_BRAND_ID && !activeUniversity.isOfficialPreset) {
        "${activeUniversity.sanitizedShortCode()} Brand"
    } else {
        data.effectiveAccentPreset.label
    }

    val mergePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.mergeWithExistingPdf(uri)
        }
    }

    val campusPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCampusPhotoFromUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CoverStudioEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.text)
                }
                is CoverStudioEvent.PdfReady -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val action = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Open in Reader",
                        duration = SnackbarDuration.Long
                    )
                    if (action == SnackbarResult.ActionPerformed) {
                        viewModel.openPdfInReader(event.result)
                    }
                }
                is CoverStudioEvent.ShareFile -> {
                    runCatching {
                        val chooser = buildShareChooserIntent(
                            uri = event.uri,
                            mimeType = event.mimeType,
                            fileName = event.title
                        )
                        context.startActivity(chooser)
                    }.onFailure {
                        snackbarHostState.showSnackbar("No app available to share this file.")
                    }
                }
                is CoverStudioEvent.OpenBookInReader -> {
                    onOpenPdfBook(event.bookId)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Cover Page Studio",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeUniversity.sanitizedShortCode()} · ${data.templateId.label} · $accentSubtitle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::saveCoverDraft) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = "Save Cover Draft"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            StudioBottomActionDock(
                isBusy = uiState.isBusy,
                lastGeneratedPdf = uiState.lastGeneratedPdf,
                showShareMenu = showShareMenu,
                onDismissShareMenu = { showShareMenu = false },
                onOpenShareMenu = { showShareMenu = true },
                onExportPdf = viewModel::exportPdf,
                onMergePdf = { mergePdfLauncher.launch(arrayOf("application/pdf")) },
                onExportPng = viewModel::exportPng,
                onSharePdf = {
                    showShareMenu = false
                    viewModel.shareCover(asPdf = true)
                },
                onSharePng = {
                    showShareMenu = false
                    viewModel.shareCover(asPdf = false)
                },
                onPrint = { viewModel.printCover(context) },
                onOpenPdfInReader = { result -> viewModel.openPdfInReader(result) },
                onShareReadyResult = { result -> viewModel.shareResult(result) },
                onDismissReadyBanner = viewModel::dismissLastGeneratedBanner
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (uiState.isBusy) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.isMergingPdf && uiState.mergeProgressTotal > 0) {
                        val frac = (uiState.mergeProgressCurrent.toFloat() / uiState.mergeProgressTotal.toFloat())
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Merging assignment PDF: page ${uiState.mergeProgressCurrent} of ${uiState.mergeProgressTotal}...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Active University Switcher Pill at the top of CoverPageStudioScreen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = layoutSpec.horizontalPaddingDp.dp,
                        vertical = 6.dp
                    )
            ) {
                ActiveUniversitySwitcherPill(
                    activeProfile = activeUniversity,
                    onClick = { showUniversityPicker = true }
                )
            }

            if (!isSplitPane) {
                // Compact Phone Mode: Segmented Edit Form / Live Preview Switcher
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = layoutSpec.horizontalPaddingDp.dp,
                            vertical = 8.dp
                        )
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Edit Form", "Live Preview").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = compactTabIndex == idx,
                                onClick = { compactTabIndex = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (compactTabIndex == 0) {
                    StudioFormColumn(
                        data = data,
                        activeProfile = activeUniversity,
                        savedProfile = uiState.savedProfile,
                        isUltraCompact = layoutSpec.isUltraCompactPhone,
                        horizontalPaddingDp = layoutSpec.horizontalPaddingDp,
                        docExpanded = docSectionExpanded,
                        toExpanded = toSectionExpanded,
                        byExpanded = bySectionExpanded,
                        onToggleDoc = { docSectionExpanded = !docSectionExpanded },
                        onToggleTo = { toSectionExpanded = !toSectionExpanded },
                        onToggleBy = { bySectionExpanded = !bySectionExpanded },
                        viewModel = viewModel,
                        onOpenDeptPicker = { departmentPickerTarget = DepartmentPickerTarget.STUDENT_DEPARTMENT },
                        onOpenTeacherDeptPicker = { departmentPickerTarget = DepartmentPickerTarget.TEACHER_DEPARTMENT },
                        onOpenDatePicker = { showDatePicker = true },
                        onPickCampusPhoto = {
                            campusPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        includeInlineDesignCard = true,
                        onJumpToPreview = { compactTabIndex = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = layoutSpec.horizontalPaddingDp.dp,
                                vertical = 8.dp
                            )
                    ) {
                        LiveA4PaperPreviewCard(
                            previewBitmap = uiState.previewBitmap,
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                        )
                        DesignCustomizationCard(
                            data = data,
                            activeProfile = activeUniversity,
                            onSelectTemplate = viewModel::selectTemplate,
                            onSelectAccent = viewModel::selectAccentColor,
                            onToggleBanner = viewModel::setUseBannerHeader,
                            onToggleLogo = viewModel::setShowLogo,
                            onToggleCampusFooter = viewModel::setShowCampusFooter,
                            onToggleWatermark = viewModel::setShowWatermark,
                            onToggleSignatureBlock = viewModel::setShowSignatureBlock,
                            onSelectCampusPhotoPreset = viewModel::selectCampusPhotoPreset,
                            onPickCampusPhoto = {
                                campusPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            } else {
                // Tablet / Foldable / Landscape Split-Pane Studio
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val formWeight = if (layoutSpec.windowSizeClass == AppWindowSizeClass.EXPANDED) 1.08f else 1f
                    StudioFormColumn(
                        data = data,
                        activeProfile = activeUniversity,
                        savedProfile = uiState.savedProfile,
                        isUltraCompact = false,
                        horizontalPaddingDp = layoutSpec.horizontalPaddingDp,
                        docExpanded = docSectionExpanded,
                        toExpanded = toSectionExpanded,
                        byExpanded = bySectionExpanded,
                        onToggleDoc = { docSectionExpanded = !docSectionExpanded },
                        onToggleTo = { toSectionExpanded = !toSectionExpanded },
                        onToggleBy = { bySectionExpanded = !bySectionExpanded },
                        viewModel = viewModel,
                        onOpenDeptPicker = { departmentPickerTarget = DepartmentPickerTarget.STUDENT_DEPARTMENT },
                        onOpenTeacherDeptPicker = { departmentPickerTarget = DepartmentPickerTarget.TEACHER_DEPARTMENT },
                        onOpenDatePicker = { showDatePicker = true },
                        onPickCampusPhoto = {
                            campusPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        includeInlineDesignCard = false,
                        onJumpToPreview = {},
                        modifier = Modifier
                            .weight(formWeight)
                            .fillMaxHeight()
                    )

                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = layoutSpec.horizontalPaddingDp.dp, vertical = 12.dp)
                    ) {
                        DesignCustomizationCard(
                            data = data,
                            activeProfile = activeUniversity,
                            onSelectTemplate = viewModel::selectTemplate,
                            onSelectAccent = viewModel::selectAccentColor,
                            onToggleBanner = viewModel::setUseBannerHeader,
                            onToggleLogo = viewModel::setShowLogo,
                            onToggleCampusFooter = viewModel::setShowCampusFooter,
                            onToggleWatermark = viewModel::setShowWatermark,
                            onToggleSignatureBlock = viewModel::setShowSignatureBlock,
                            onSelectCampusPhotoPreset = viewModel::selectCampusPhotoPreset,
                            onPickCampusPhoto = {
                                campusPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                        )
                        LiveA4PaperPreviewCard(
                            previewBitmap = uiState.previewBitmap,
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showUniversityPicker) {
        UniversityProfilePickerSheet(
            profiles = uiState.availableUniversities,
            activeProfileId = activeUniversity.id,
            onSelectProfile = { chosen ->
                viewModel.switchUniversityProfile(chosen.id)
                showUniversityPicker = false
            },
            onAddProfile = {
                showUniversityPicker = false
                editingUniversity = null
                showUniversityEditor = true
            },
            onEditProfile = { profile ->
                showUniversityPicker = false
                editingUniversity = profile
                showUniversityEditor = true
            },
            onDeleteProfile = { profile ->
                viewModel.deleteUniversityProfile(profile.id)
            },
            onDismiss = { showUniversityPicker = false }
        )
    }

    if (showUniversityEditor) {
        UniversityProfileEditorDialog(
            initialProfile = editingUniversity,
            onDismiss = { showUniversityEditor = false },
            onSave = { submission ->
                viewModel.saveUniversityProfile(submission)
                showUniversityEditor = false
            }
        )
    }

    if (departmentPickerTarget != DepartmentPickerTarget.NONE) {
        val currentDept = if (departmentPickerTarget == DepartmentPickerTarget.STUDENT_DEPARTMENT) {
            data.departmentCode
        } else {
            data.teacherDepartment
        }
        DepartmentPickerSheet(
            title = if (departmentPickerTarget == DepartmentPickerTarget.STUDENT_DEPARTMENT) {
                "Select Department"
            } else {
                "Select Teacher's Department"
            },
            selectedDepartmentCode = currentDept,
            onSelectDepartment = { code ->
                if (departmentPickerTarget == DepartmentPickerTarget.STUDENT_DEPARTMENT) {
                    viewModel.setDepartment(code)
                } else {
                    viewModel.setTeacherDepartment(code)
                }
                departmentPickerTarget = DepartmentPickerTarget.NONE
            },
            onDismiss = { departmentPickerTarget = DepartmentPickerTarget.NONE }
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(data.submissionDate) {
            data.submissionDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            viewModel.setSubmissionDate(picked)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun StudioFormColumn(
    data: CoverPageData,
    activeProfile: UniversityProfile,
    savedProfile: com.readawake.reader.domain.StudentProfile,
    isUltraCompact: Boolean,
    horizontalPaddingDp: Int,
    docExpanded: Boolean,
    toExpanded: Boolean,
    byExpanded: Boolean,
    onToggleDoc: () -> Unit,
    onToggleTo: () -> Unit,
    onToggleBy: () -> Unit,
    viewModel: CoverPageStudioViewModel,
    onOpenDeptPicker: () -> Unit,
    onOpenTeacherDeptPicker: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onPickCampusPhoto: () -> Unit,
    includeInlineDesignCard: Boolean,
    onJumpToPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(
            horizontal = horizontalPaddingDp.dp,
            vertical = 10.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        if (includeInlineDesignCard) {
            item(key = "compact_design_bar") {
                DesignCustomizationCard(
                    data = data,
                    activeProfile = activeProfile,
                    onSelectTemplate = viewModel::selectTemplate,
                    onSelectAccent = viewModel::selectAccentColor,
                    onToggleBanner = viewModel::setUseBannerHeader,
                    onToggleLogo = viewModel::setShowLogo,
                    onToggleCampusFooter = viewModel::setShowCampusFooter,
                    onToggleWatermark = viewModel::setShowWatermark,
                    onToggleSignatureBlock = viewModel::setShowSignatureBlock,
                    onSelectCampusPhotoPreset = viewModel::selectCampusPhotoPreset,
                    onPickCampusPhoto = onPickCampusPhoto,
                    onOpenPreviewClick = onJumpToPreview,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "section_doc_course") {
            val deptCode = if (activeProfile.isOfficialPreset) {
                SuCatalog.findDepartment(data.departmentCode)?.code ?: data.departmentCode
            } else {
                data.departmentCode.ifBlank { activeProfile.sanitizedShortCode() }
            }
            ExpandableStudioSectionCard(
                stepNumber = "1",
                title = "Document & Course",
                subtitle = "${data.documentType.label} · $deptCode · ${data.semester}",
                expanded = docExpanded,
                onToggleExpanded = onToggleDoc
            ) {
                DocumentCourseSectionContent(
                    data = data,
                    activeProfile = activeProfile,
                    isUltraCompact = isUltraCompact,
                    onSelectDocType = viewModel::setDocumentType,
                    onCustomDocTypeChange = viewModel::setCustomDocumentType,
                    onAssignmentNoChange = viewModel::setAssignmentNo,
                    onOpenDepartmentPicker = onOpenDeptPicker,
                    onDepartmentCodeChange = viewModel::setDepartmentCode,
                    onSemesterChange = viewModel::setSemester,
                    onCourseCodeChange = viewModel::setCourseCode,
                    onCourseTitleChange = viewModel::setCourseTitle,
                    onTopicTitleChange = viewModel::setTopicTitle,
                    onOpenDatePicker = onOpenDatePicker
                )
            }
        }

        item(key = "section_submitted_to") {
            ExpandableStudioSectionCard(
                stepNumber = "2",
                title = "Submitted To",
                subtitle = data.teacherName.ifBlank { data.teacherDesignation },
                expanded = toExpanded,
                onToggleExpanded = onToggleTo
            ) {
                SubmittedToSectionContent(
                    data = data,
                    activeProfile = activeProfile,
                    onTeacherNameChange = viewModel::setTeacherName,
                    onTeacherDesignationChange = viewModel::setTeacherDesignation,
                    onTeacherDepartmentChange = viewModel::setTeacherDepartment,
                    onOpenTeacherDepartmentPicker = onOpenTeacherDeptPicker
                )
            }
        }

        item(key = "section_submitted_by") {
            val primary = data.primaryStudent
            val bySub = if (data.isGroupAssignment) {
                "Group (${data.students.size} students)"
            } else {
                listOfNotNull(
                    primary.studentName.takeIf { it.isNotBlank() },
                    primary.studentId.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank {
                    data.campus.ifBlank { activeProfile.name }
                }
            }
            ExpandableStudioSectionCard(
                stepNumber = "3",
                title = "Submitted By",
                subtitle = bySub,
                expanded = byExpanded,
                onToggleExpanded = onToggleBy
            ) {
                SubmittedBySectionContent(
                    data = data,
                    activeProfile = activeProfile,
                    savedProfile = savedProfile,
                    isUltraCompact = isUltraCompact,
                    onCampusChange = viewModel::setCampus,
                    onToggleGroupAssignment = viewModel::setGroupAssignment,
                    onUpdateStudent = viewModel::updateStudent,
                    onAddGroupStudent = viewModel::addGroupStudent,
                    onRemoveGroupStudent = viewModel::removeGroupStudent,
                    onApplyProfile = viewModel::applySavedProfile,
                    onSaveProfile = viewModel::savePrimaryStudentAsProfile
                )
            }
        }

        item(key = "bottom_pad") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LiveA4PaperPreviewCard(
    previewBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    // Always render on pure white #FFFFFF paper regardless of app Light/Dark theme
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f / 1.414f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                ) {
                    if (previewBitmap != null && !previewBitmap.isRecycled) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "A4 Cover Page Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = Color(0xFF302080)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesignCustomizationCard(
    data: CoverPageData,
    activeProfile: UniversityProfile,
    onSelectTemplate: (CoverTemplateId) -> Unit,
    onSelectAccent: (String) -> Unit,
    onToggleBanner: (Boolean) -> Unit,
    onToggleLogo: (Boolean) -> Unit,
    onToggleCampusFooter: (Boolean) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onToggleSignatureBlock: (Boolean) -> Unit,
    onSelectCampusPhotoPreset: (CampusPhotoPreset) -> Unit,
    onPickCampusPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPreviewClick: (() -> Unit)? = null
) {
    val activeAccentArgb = if (!activeProfile.isOfficialPreset && data.accentColorId == SuAccentPreset.PROFILE_BRAND_ID) {
        activeProfile.primaryColorArgb
    } else {
        data.effectiveAccentPreset.colorArgb
    }
    val accentOptions = remember(activeProfile.id, activeProfile.primaryColorArgb) {
        buildList {
            if (!activeProfile.isOfficialPreset) {
                add(
                    Triple(
                        SuAccentPreset.PROFILE_BRAND_ID,
                        "${activeProfile.sanitizedShortCode()} Brand",
                        activeProfile.primaryColorArgb
                    )
                )
            }
            SuAccentPreset.entries.forEach { preset ->
                add(Triple(preset.id, preset.label, preset.colorArgb))
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Template & Branding",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = data.templateId.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onOpenPreviewClick != null) {
                    TextButton(onClick = onOpenPreviewClick) {
                        Text("View A4")
                    }
                }
            }

            // Visual Mini-Thumbnail Template Cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                CoverTemplateId.entries.forEach { tpl ->
                    TemplateThumbnailCard(
                        templateId = tpl,
                        accentColor = Color(activeAccentArgb),
                        selected = data.templateId == tpl,
                        onClick = { onSelectTemplate(tpl) }
                    )
                }
            }

            // Accent Presets (includes Institution Brand color for custom universities)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                accentOptions.forEach { (id, label, colorArgb) ->
                    val selected = data.accentColorId == id
                    val isMinimal = data.templateId == CoverTemplateId.MINIMAL_EXECUTIVE
                    Surface(
                        onClick = { onSelectAccent(id) },
                        enabled = !isMinimal,
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected && !isMinimal) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.border(
                            width = if (selected && !isMinimal) 1.5.dp else 1.dp,
                            color = if (selected && !isMinimal) {
                                Color(colorArgb)
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorArgb))
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Visual Campus Hero Photo Picker Row (adapts dynamically to SU vs Custom University)
            CampusPhotoPresetSelectorSection(
                selectedPreset = data.campusPhotoPreset,
                activeProfile = activeProfile,
                campus = data.campus,
                customPhotoPath = data.campusPhotoPath,
                isCampusHeroTemplate = data.templateId == CoverTemplateId.CAMPUS_HERO,
                onSelectPreset = onSelectCampusPhotoPreset,
                onPickCustomPhoto = onPickCampusPhoto,
                onSwitchToCampusHero = { onSelectTemplate(CoverTemplateId.CAMPUS_HERO) }
            )

            // Layout & Branding Toggles
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = data.useBannerHeader,
                    onClick = { onToggleBanner(!data.useBannerHeader) },
                    label = { Text("Use Full Banner Header", maxLines = 1) }
                )
                FilterChip(
                    selected = data.showLogo,
                    onClick = { onToggleLogo(!data.showLogo) },
                    label = { Text("Show Logo", maxLines = 1) }
                )
                FilterChip(
                    selected = data.showWatermark,
                    onClick = { onToggleWatermark(!data.showWatermark) },
                    label = { Text("Show Watermark", maxLines = 1) }
                )
                FilterChip(
                    selected = data.showSignatureBlock,
                    onClick = { onToggleSignatureBlock(!data.showSignatureBlock) },
                    label = { Text("Signature & Remarks Box", maxLines = 1) }
                )
                FilterChip(
                    selected = data.showCampusFooter,
                    onClick = { onToggleCampusFooter(!data.showCampusFooter) },
                    label = { Text("Show Address Footer", maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun CampusPhotoPresetSelectorSection(
    selectedPreset: CampusPhotoPreset,
    activeProfile: UniversityProfile,
    campus: String,
    customPhotoPath: String,
    isCampusHeroTemplate: Boolean,
    onSelectPreset: (CampusPhotoPreset) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onSwitchToCampusHero: () -> Unit
) {
    val isOfficialSu = activeProfile.isOfficialPreset
    val matchedPreset = remember(campus) {
        CampusPhotoPreset.AUTO_BY_CAMPUS.resolveForCampus(campus)
    }
    val permanentThumb by rememberSampledDrawableThumbnail(R.drawable.su_campus_permanent)
    val panthapathThumb by rememberSampledDrawableThumbnail(R.drawable.su_campus_panthapath)
    val mohakhaliThumb by rememberSampledDrawableThumbnail(R.drawable.su_campus_mohakhali)
    val uniProfileThumb by rememberSampledFileThumbnail(activeProfile.campusPhotoPath.orEmpty())
    val customThumb by rememberSampledFileThumbnail(customPhotoPath)
    val gradStart = Color(activeProfile.primaryColorArgb)
    val gradEnd = Color(activeProfile.secondaryColorArgb)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Campus Photo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!isCampusHeroTemplate) {
                Surface(
                    onClick = onSwitchToCampusHero,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "Best with Campus Hero · Use",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            if (isOfficialSu) {
                // 1. Auto by Campus
                CampusPhotoPresetCard(
                    label = "Auto",
                    subLabel = matchedPreset.label,
                    selected = selectedPreset == CampusPhotoPreset.AUTO_BY_CAMPUS,
                    onClick = { onSelectPreset(CampusPhotoPreset.AUTO_BY_CAMPUS) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF302080), Color(0xFF5A2485), Color(0xFF902080))
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Auto by campus",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 2. Permanent Campus
                CampusPhotoPresetCard(
                    label = "Permanent",
                    selected = selectedPreset == CampusPhotoPreset.PERMANENT,
                    onClick = { onSelectPreset(CampusPhotoPreset.PERMANENT) }
                ) {
                    CampusThumbnailImage(
                        bitmap = permanentThumb,
                        contentDescription = "Permanent Campus"
                    )
                }

                // 3. Panthapath Campus
                CampusPhotoPresetCard(
                    label = "Panthapath",
                    selected = selectedPreset == CampusPhotoPreset.PANTHAPATH,
                    onClick = { onSelectPreset(CampusPhotoPreset.PANTHAPATH) }
                ) {
                    CampusThumbnailImage(
                        bitmap = panthapathThumb,
                        contentDescription = "Panthapath Campus"
                    )
                }

                // 4. Mohakhali Campus
                CampusPhotoPresetCard(
                    label = "Mohakhali",
                    selected = selectedPreset == CampusPhotoPreset.MOHAKHALI,
                    onClick = { onSelectPreset(CampusPhotoPreset.MOHAKHALI) }
                ) {
                    CampusThumbnailImage(
                        bitmap = mohakhaliThumb,
                        contentDescription = "Mohakhali Campus"
                    )
                }
            } else {
                // 1. Custom University Profile Photo (maps cleanly to AUTO_BY_CAMPUS)
                val isProfileSelected = selectedPreset != CampusPhotoPreset.CUSTOM_GALLERY &&
                    selectedPreset != CampusPhotoPreset.NONE
                CampusPhotoPresetCard(
                    label = "University Photo",
                    selected = isProfileSelected,
                    onClick = { onSelectPreset(CampusPhotoPreset.AUTO_BY_CAMPUS) }
                ) {
                    val bmp = uniProfileThumb
                    if (bmp != null && !bmp.isRecycled) {
                        CampusThumbnailImage(
                            bitmap = bmp,
                            contentDescription = "${activeProfile.name} Campus Photo"
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(gradStart, gradEnd)))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "University profile default",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Upload Photo (cover-specific override)
            CampusPhotoPresetCard(
                label = "Upload Photo",
                selected = selectedPreset == CampusPhotoPreset.CUSTOM_GALLERY,
                onClick = onPickCustomPhoto
            ) {
                val uploaded = customThumb
                if (uploaded != null && !uploaded.isRecycled) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = uploaded.asImageBitmap(),
                            contentDescription = "Uploaded custom campus photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "Change uploaded photo",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "Upload custom campus photo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "+ Upload",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            // No Photo (Brand Gradient Swatch)
            CampusPhotoPresetCard(
                label = "No Photo",
                selected = selectedPreset == CampusPhotoPreset.NONE,
                onClick = { onSelectPreset(CampusPhotoPreset.NONE) }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = if (isOfficialSu) {
                                listOf(Color(0xFF302080), Color(0xFF5A2485), Color(0xFF902080))
                            } else {
                                listOf(gradStart, gradEnd)
                            }
                        )
                    )
                    drawLine(
                        color = if (isOfficialSu) Color(SuCatalog.BRAND_ORANGE_ARGB).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.55f),
                        start = Offset(size.width * 0.65f, 0f),
                        end = Offset(size.width * 0.44f, size.height),
                        strokeWidth = 2.5f
                    )
                }
            }
        }
    }
}

@Composable
private fun CampusPhotoPresetCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    subLabel: String? = null,
    thumbnailContent: @Composable () -> Unit
) {
    val borderShape = RoundedCornerShape(12.dp)
    val accentColor = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = borderShape,
            shadowElevation = if (selected) 3.dp else 0.dp,
            modifier = Modifier
                .width(72.dp)
                .height(52.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                    shape = borderShape
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(borderShape)
            ) {
                thumbnailContent()
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CampusThumbnailImage(
    bitmap: Bitmap?,
    contentDescription: String
) {
    if (bitmap != null && !bitmap.isRecycled) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    }
}

@Composable
private fun rememberSampledDrawableThumbnail(@DrawableRes resId: Int): androidx.compose.runtime.State<Bitmap?> {
    val appContext = LocalContext.current.applicationContext
    return produceState<Bitmap?>(initialValue = null, key1 = resId) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(appContext.resources, resId, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeThumbSampleSize(bounds.outWidth, bounds.outHeight)
                    inScaled = false
                }
                BitmapFactory.decodeResource(appContext.resources, resId, opts)
            }.getOrNull()
        }
    }
}

@Composable
private fun rememberSampledFileThumbnail(path: String) =
    produceState<Bitmap?>(initialValue = null, key1 = path) {
        val trimmed = path.trim()
        if (trimmed.isBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(trimmed)
                if (!file.exists()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeThumbSampleSize(bounds.outWidth, bounds.outHeight)
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
        }
    }

private fun computeThumbSampleSize(outWidth: Int, outHeight: Int): Int {
    var sample = 1
    while (outWidth / sample > 240 || outHeight / sample > 180) {
        sample *= 2
    }
    return sample.coerceAtLeast(1)
}

@Composable
private fun TemplateThumbnailCard(
    templateId: CoverTemplateId,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val orangeColor = Color(SuCatalog.BRAND_ORANGE_ARGB)
    val effectiveAccent = if (templateId == CoverTemplateId.MINIMAL_EXECUTIVE) {
        Color(0xFF111111)
    } else {
        accentColor
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        modifier = Modifier
            .width(96.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            // Crisp white A4 mini sheet preview
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(4.dp),
                shadowElevation = if (selected) 4.dp else 1.dp,
                modifier = Modifier
                    .width(60.dp)
                    .aspectRatio(1f / 1.414f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Color.White)

                    when (templateId) {
                        CoverTemplateId.CAMPUS_HERO -> {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(w, 0f)
                                lineTo(w, h * 0.25f)
                                quadraticTo(w * 0.5f, h * 0.32f, 0f, h * 0.25f)
                                close()
                            }
                            drawPath(
                                path = path,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFF302080), Color(0xFF902080))
                                )
                            )
                            // Medallion circle
                            drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.27f))
                            drawCircle(orangeColor, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.27f), style = Stroke(width = 1.5f))
                            drawCircle(effectiveAccent, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.27f))
                            // Pill + card stripe
                            drawRoundRect(effectiveAccent, topLeft = Offset(w * 0.24f, h * 0.42f), size = Size(w * 0.52f, h * 0.07f), cornerRadius = CornerRadius(8f, 8f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.09f), topLeft = Offset(w * 0.1f, h * 0.56f), size = Size(w * 0.8f, h * 0.14f), cornerRadius = CornerRadius(4f, 4f))
                            drawRect(orangeColor, topLeft = Offset(w * 0.1f, h * 0.56f), size = Size(w * 0.04f, h * 0.14f))
                            // 2 bottom boxes
                            drawRoundRect(effectiveAccent.copy(alpha = 0.14f), topLeft = Offset(w * 0.1f, h * 0.76f), size = Size(w * 0.37f, h * 0.15f), cornerRadius = CornerRadius(3f, 3f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.14f), topLeft = Offset(w * 0.53f, h * 0.76f), size = Size(w * 0.37f, h * 0.15f), cornerRadius = CornerRadius(3f, 3f))
                        }
                        CoverTemplateId.HERITAGE_CREST -> {
                            drawRect(effectiveAccent, topLeft = Offset(3f, 3f), size = Size(w - 6f, h - 6f), style = Stroke(width = 1.4f))
                            drawRect(effectiveAccent.copy(alpha = 0.2f), topLeft = Offset(6f, 6f), size = Size(w - 12f, h - 12f), style = Stroke(width = 0.8f))
                            drawRect(effectiveAccent, topLeft = Offset(6f, 6f), size = Size(w - 12f, h * 0.04f))
                            drawLine(orangeColor, Offset(6f, 6f + h * 0.045f), Offset(w - 6f, 6f + h * 0.045f), strokeWidth = 1.2f)
                            drawCircle(effectiveAccent, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.2f))
                            drawRoundRect(effectiveAccent, topLeft = Offset(w * 0.25f, h * 0.38f), size = Size(w * 0.5f, h * 0.06f), cornerRadius = CornerRadius(6f, 6f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.1f), topLeft = Offset(w * 0.14f, h * 0.49f), size = Size(w * 0.72f, h * 0.18f), cornerRadius = CornerRadius(4f, 4f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.15f), topLeft = Offset(w * 0.14f, h * 0.74f), size = Size(w * 0.34f, h * 0.16f), cornerRadius = CornerRadius(3f, 3f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.15f), topLeft = Offset(w * 0.52f, h * 0.74f), size = Size(w * 0.34f, h * 0.16f), cornerRadius = CornerRadius(3f, 3f))
                        }
                        CoverTemplateId.MODERN_GEOMETRIC -> {
                            val topCorner = Path().apply {
                                moveTo(w * 0.55f, 0f); lineTo(w, 0f); lineTo(w, h * 0.22f); close()
                            }
                            drawPath(topCorner, effectiveAccent)
                            drawLine(orangeColor, Offset(w * 0.48f, 0f), Offset(w, h * 0.26f), strokeWidth = 2.2f)
                            val botCorner = Path().apply {
                                moveTo(0f, h * 0.82f); lineTo(w * 0.32f, h); lineTo(0f, h); close()
                            }
                            drawPath(botCorner, effectiveAccent)
                            drawRect(effectiveAccent.copy(alpha = 0.7f), topLeft = Offset(w * 0.12f, h * 0.16f), size = Size(w * 0.42f, h * 0.06f))
                            drawRect(orangeColor, topLeft = Offset(w * 0.12f, h * 0.34f), size = Size(w * 0.28f, 2f))
                            drawRect(Color(0xFF222228), topLeft = Offset(w * 0.12f, h * 0.40f), size = Size(w * 0.68f, h * 0.06f))
                            drawRoundRect(effectiveAccent.copy(alpha = 0.12f), topLeft = Offset(w * 0.12f, h * 0.54f), size = Size(w * 0.76f, h * 0.16f), cornerRadius = CornerRadius(4f, 4f))
                            drawRect(orangeColor, topLeft = Offset(w * 0.12f, h * 0.54f), size = Size(3f, h * 0.16f))
                        }
                        CoverTemplateId.FORMAL_LAB -> {
                            drawRect(effectiveAccent, topLeft = Offset(3f, 3f), size = Size(w - 6f, h - 6f), style = Stroke(width = 1.5f))
                            drawRect(effectiveAccent.copy(alpha = 0.1f), topLeft = Offset(5f, 5f), size = Size(w - 10f, h * 0.18f))
                            drawLine(orangeColor, Offset(5f, 5f + h * 0.18f), Offset(w - 5f, 5f + h * 0.18f), strokeWidth = 1.4f)
                            drawRoundRect(effectiveAccent, topLeft = Offset(w * 0.25f, h * 0.28f), size = Size(w * 0.5f, h * 0.06f), cornerRadius = CornerRadius(6f, 6f))
                            // Table grid
                            drawRect(effectiveAccent.copy(alpha = 0.5f), topLeft = Offset(w * 0.12f, h * 0.4f), size = Size(w * 0.76f, h * 0.28f), style = Stroke(width = 1f))
                            drawLine(effectiveAccent.copy(alpha = 0.4f), Offset(w * 0.38f, h * 0.4f), Offset(w * 0.38f, h * 0.68f), strokeWidth = 1f)
                            drawLine(effectiveAccent.copy(alpha = 0.4f), Offset(w * 0.12f, h * 0.49f), Offset(w * 0.88f, h * 0.49f), strokeWidth = 0.8f)
                            drawLine(effectiveAccent.copy(alpha = 0.4f), Offset(w * 0.12f, h * 0.58f), Offset(w * 0.88f, h * 0.58f), strokeWidth = 0.8f)
                            // Signature grid at bottom
                            drawRect(effectiveAccent.copy(alpha = 0.4f), topLeft = Offset(w * 0.12f, h * 0.78f), size = Size(w * 0.23f, h * 0.11f), style = Stroke(width = 0.8f))
                            drawRect(effectiveAccent.copy(alpha = 0.4f), topLeft = Offset(w * 0.385f, h * 0.78f), size = Size(w * 0.23f, h * 0.11f), style = Stroke(width = 0.8f))
                            drawRect(effectiveAccent.copy(alpha = 0.4f), topLeft = Offset(w * 0.65f, h * 0.78f), size = Size(w * 0.23f, h * 0.11f), style = Stroke(width = 0.8f))
                        }
                        CoverTemplateId.MINIMAL_EXECUTIVE -> {
                            val blk = Color(0xFF111111)
                            val gry = Color(0xFFD6D6D6)
                            drawLine(blk, Offset(w * 0.14f, h * 0.08f), Offset(w * 0.86f, h * 0.08f), strokeWidth = 2f)
                            drawLine(blk, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), strokeWidth = 1.4f)
                            drawLine(gry, Offset(w * 0.14f, h * 0.29f), Offset(w * 0.86f, h * 0.29f), strokeWidth = 0.8f)
                            drawRoundRect(blk, topLeft = Offset(w * 0.24f, h * 0.35f), size = Size(w * 0.52f, h * 0.07f), cornerRadius = CornerRadius(8f, 8f))
                            drawRect(blk, topLeft = Offset(w * 0.2f, h * 0.47f), size = Size(w * 0.6f, h * 0.05f))
                            drawRect(gry, topLeft = Offset(w * 0.14f, h * 0.58f), size = Size(w * 0.72f, h * 0.16f), style = Stroke(width = 1f))
                            drawRect(gry, topLeft = Offset(w * 0.14f, h * 0.79f), size = Size(w * 0.34f, h * 0.13f), style = Stroke(width = 1f))
                            drawRect(gry, topLeft = Offset(w * 0.52f, h * 0.79f), size = Size(w * 0.34f, h * 0.13f), style = Stroke(width = 1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = templateId.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioBottomActionDock(
    isBusy: Boolean,
    lastGeneratedPdf: ExportedCoverResult?,
    showShareMenu: Boolean,
    onDismissShareMenu: () -> Unit,
    onOpenShareMenu: () -> Unit,
    onExportPdf: () -> Unit,
    onMergePdf: () -> Unit,
    onExportPng: () -> Unit,
    onSharePdf: () -> Unit,
    onSharePng: () -> Unit,
    onPrint: () -> Unit,
    onOpenPdfInReader: (ExportedCoverResult) -> Unit,
    onShareReadyResult: (ExportedCoverResult) -> Unit,
    onDismissReadyBanner: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

            if (lastGeneratedPdf != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ready: ${lastGeneratedPdf.fileName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onOpenPdfInReader(lastGeneratedPdf) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open in Reader", maxLines = 1)
                        }
                        IconButton(
                            onClick = { onShareReadyResult(lastGeneratedPdf) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share exported PDF",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismissReadyBanner,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Export PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = onMergePdf,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.NoteAdd,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Merge with PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onExportPng,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save PNG", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Box {
                    OutlinedButton(
                        onClick = onOpenShareMenu,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = onDismissShareMenu
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share A4 PDF") },
                            leadingIcon = {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                            },
                            onClick = onSharePdf
                        )
                        DropdownMenuItem(
                            text = { Text("Share High-Res PNG") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Image, contentDescription = null)
                            },
                            onClick = onSharePng
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPrint,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Print,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
