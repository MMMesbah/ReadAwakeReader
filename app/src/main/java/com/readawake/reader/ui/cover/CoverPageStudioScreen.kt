package com.readawake.reader.ui.cover

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.cover.ExportedCoverResult
import com.readawake.reader.domain.AppWindowSizeClass
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.SuAccentPreset
import com.readawake.reader.domain.SuCatalog
import java.time.Instant
import java.time.ZoneOffset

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

    val mergePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.mergeWithExistingPdf(uri)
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
                            text = "SU Cover Page Studio",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${data.templateId.label} · ${data.effectiveAccentPreset.label}",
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
                            onSelectTemplate = viewModel::selectTemplate,
                            onSelectAccent = viewModel::selectAccentColor,
                            onToggleBanner = viewModel::setUseBannerHeader,
                            onToggleLogo = viewModel::setShowLogo,
                            onToggleCampusFooter = viewModel::setShowCampusFooter,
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
                            onSelectTemplate = viewModel::selectTemplate,
                            onSelectAccent = viewModel::selectAccentColor,
                            onToggleBanner = viewModel::setUseBannerHeader,
                            onToggleLogo = viewModel::setShowLogo,
                            onToggleCampusFooter = viewModel::setShowCampusFooter,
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
                    onSelectTemplate = viewModel::selectTemplate,
                    onSelectAccent = viewModel::selectAccentColor,
                    onToggleBanner = viewModel::setUseBannerHeader,
                    onToggleLogo = viewModel::setShowLogo,
                    onToggleCampusFooter = viewModel::setShowCampusFooter,
                    onOpenPreviewClick = onJumpToPreview,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "section_doc_course") {
            val deptCode = SuCatalog.findDepartment(data.departmentCode)?.code ?: data.departmentCode
            ExpandableStudioSectionCard(
                stepNumber = "1",
                title = "Document & Course",
                subtitle = "${data.documentType.label} · $deptCode · ${data.semester}",
                expanded = docExpanded,
                onToggleExpanded = onToggleDoc
            ) {
                DocumentCourseSectionContent(
                    data = data,
                    isUltraCompact = isUltraCompact,
                    onSelectDocType = viewModel::setDocumentType,
                    onCustomDocTypeChange = viewModel::setCustomDocumentType,
                    onAssignmentNoChange = viewModel::setAssignmentNo,
                    onOpenDepartmentPicker = onOpenDeptPicker,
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
                ).joinToString(" · ").ifBlank { data.campus }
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
    onSelectTemplate: (CoverTemplateId) -> Unit,
    onSelectAccent: (String) -> Unit,
    onToggleBanner: (Boolean) -> Unit,
    onToggleLogo: (Boolean) -> Unit,
    onToggleCampusFooter: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenPreviewClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Template & Branding",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (onOpenPreviewClick != null) {
                    TextButton(onClick = onOpenPreviewClick) {
                        Text("View A4")
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                CoverTemplateId.entries.forEach { tpl ->
                    FilterChip(
                        selected = data.templateId == tpl,
                        onClick = { onSelectTemplate(tpl) },
                        label = {
                            Text(
                                text = tpl.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SuAccentPreset.entries.forEach { preset ->
                    val selected = data.accentColorId == preset.id
                    val isMinimal = data.templateId == CoverTemplateId.MINIMAL_BW
                    Surface(
                        onClick = { onSelectAccent(preset.id) },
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
                                Color(preset.colorArgb)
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
                                    .background(Color(preset.colorArgb))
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
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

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
                    selected = data.showCampusFooter,
                    onClick = { onToggleCampusFooter(!data.showCampusFooter) },
                    label = { Text("Show Campus Footer", maxLines = 1) }
                )
            }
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
