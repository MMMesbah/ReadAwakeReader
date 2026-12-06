package com.readawake.reader.ui.cover

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.StudentEntry
import com.readawake.reader.domain.StudentProfile
import com.readawake.reader.domain.SuCatalog
import com.readawake.reader.domain.SuDocumentType
import com.readawake.reader.domain.SuSemesterSystem
import com.readawake.reader.domain.UniversityProfile
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ExpandableStudioSectionCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentCourseSectionContent(
    data: CoverPageData,
    activeProfile: UniversityProfile,
    isUltraCompact: Boolean,
    onSelectDocType: (SuDocumentType) -> Unit,
    onCustomDocTypeChange: (String) -> Unit,
    onAssignmentNoChange: (String) -> Unit,
    onOpenDepartmentPicker: () -> Unit,
    onDepartmentCodeChange: (String) -> Unit,
    onSemesterChange: (String) -> Unit,
    onCourseCodeChange: (String) -> Unit,
    onCourseTitleChange: (String) -> Unit,
    onTopicTitleChange: (String) -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val isOfficialSu = activeProfile.isOfficialPreset
    val dept = if (isOfficialSu) SuCatalog.findDepartment(data.departmentCode) else null
    val deptDisplay = if (isOfficialSu) {
        dept?.let { "${it.code} — ${it.name}" } ?: data.departmentCode
    } else {
        data.departmentCode
    }
    val semesterOptions = remember(data.departmentCode, activeProfile.id, activeProfile.semesterSystem) {
        if (isOfficialSu) {
            SuCatalog.semesterOptionsFor(data.departmentCode)
        } else {
            activeProfile.semesterOptions()
        }
    }
    var semesterMenuExpanded by remember { mutableStateOf(false) }
    var customDeptExpanded by remember { mutableStateOf(false) }
    val dateLabel = remember(data.submissionDate) {
        data.submissionDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
    }

    Text(
        text = "Document Type",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        SuDocumentType.entries.forEach { docType ->
            FilterChip(
                selected = data.documentType == docType,
                onClick = { onSelectDocType(docType) },
                label = {
                    Text(
                        text = docType.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }

    if (data.documentType == SuDocumentType.CUSTOM) {
        OutlinedTextField(
            value = data.customDocumentType,
            onValueChange = onCustomDocTypeChange,
            label = { Text("Custom Document Title") },
            placeholder = { Text("e.g. Term Paper / Thesis Proposal") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    OutlinedTextField(
        value = data.assignmentNo,
        onValueChange = onAssignmentNoChange,
        label = { Text("Assignment / Lab No. (Optional)") },
        placeholder = { Text("e.g. 01 or Experiment 03") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    // Department selector (SU uses searchable Faculty sheet; custom universities support free-text + dropdown autocomplete)
    if (isOfficialSu) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = deptDisplay,
                onValueChange = {},
                readOnly = true,
                label = { Text("Department (Sonargaon University)") },
                trailingIcon = {
                    Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = "Choose department")
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDepartmentPicker)
            )
        }
    } else if (activeProfile.customDepartments.isNotEmpty()) {
        val suggestions = remember(activeProfile.customDepartments, data.departmentCode) {
            val q = data.departmentCode.trim()
            if (q.isBlank()) {
                activeProfile.customDepartments
            } else {
                val filtered = activeProfile.customDepartments.filter {
                    it.contains(q, ignoreCase = true)
                }
                filtered.ifEmpty { activeProfile.customDepartments }
            }
        }
        ExposedDropdownMenuBox(
            expanded = customDeptExpanded,
            onExpandedChange = { customDeptExpanded = !customDeptExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = data.departmentCode,
                onValueChange = {
                    onDepartmentCodeChange(it)
                    customDeptExpanded = true
                },
                label = { Text("Department") },
                placeholder = { Text("Pick or type any department") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = customDeptExpanded)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = customDeptExpanded,
                onDismissRequest = { customDeptExpanded = false }
            ) {
                suggestions.forEach { deptName ->
                    DropdownMenuItem(
                        text = { Text(deptName) },
                        onClick = {
                            onDepartmentCodeChange(deptName)
                            customDeptExpanded = false
                        }
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = data.departmentCode,
            onValueChange = onDepartmentCodeChange,
            label = { Text("Department") },
            placeholder = { Text("e.g. CSE / Department of English") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    // Smart Semester + Submission Date
    @Composable
    fun SemesterSelector(modifier: Modifier = Modifier) {
        ExposedDropdownMenuBox(
            expanded = semesterMenuExpanded,
            onExpandedChange = { semesterMenuExpanded = !semesterMenuExpanded },
            modifier = modifier
        ) {
            OutlinedTextField(
                value = data.semester,
                onValueChange = { if (!isOfficialSu) onSemesterChange(it) },
                readOnly = isOfficialSu,
                label = { Text("Semester / Year") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = semesterMenuExpanded)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(
                        if (isOfficialSu) {
                            ExposedDropdownMenuAnchorType.PrimaryNotEditable
                        } else {
                            ExposedDropdownMenuAnchorType.PrimaryEditable
                        }
                    )
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = semesterMenuExpanded,
                onDismissRequest = { semesterMenuExpanded = false }
            ) {
                semesterOptions.forEach { sem ->
                    DropdownMenuItem(
                        text = { Text(sem) },
                        onClick = {
                            onSemesterChange(sem)
                            semesterMenuExpanded = false
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun DateField(modifier: Modifier = Modifier) {
        Box(modifier = modifier) {
            OutlinedTextField(
                value = dateLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text("Submission Date") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Select date"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDatePicker)
            )
        }
    }

    if (isUltraCompact) {
        SemesterSelector(modifier = Modifier.fillMaxWidth())
        DateField(modifier = Modifier.fillMaxWidth())
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SemesterSelector(modifier = Modifier.weight(1f))
            DateField(modifier = Modifier.weight(1f))
        }
    }

    if (isUltraCompact) {
        OutlinedTextField(
            value = data.courseCode,
            onValueChange = onCourseCodeChange,
            label = { Text("Course Code") },
            placeholder = { Text("e.g. CSE-301") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = data.courseTitle,
            onValueChange = onCourseTitleChange,
            label = { Text("Course Title") },
            placeholder = { Text("e.g. Computer Networks") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = data.courseCode,
                onValueChange = onCourseCodeChange,
                label = { Text("Course Code") },
                placeholder = { Text("CSE-301") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.42f)
            )
            OutlinedTextField(
                value = data.courseTitle,
                onValueChange = onCourseTitleChange,
                label = { Text("Course Title") },
                placeholder = { Text("Computer Networks") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.58f)
            )
        }
    }

    OutlinedTextField(
        value = data.topicTitle,
        onValueChange = onTopicTitleChange,
        label = { Text("Assignment / Topic Title (English or বাংলা)") },
        placeholder = { Text("Enter topic or experiment title...") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubmittedToSectionContent(
    data: CoverPageData,
    activeProfile: UniversityProfile,
    onTeacherNameChange: (String) -> Unit,
    onTeacherDesignationChange: (String) -> Unit,
    onTeacherDepartmentChange: (String) -> Unit,
    onOpenTeacherDepartmentPicker: () -> Unit
) {
    var designationExpanded by remember { mutableStateOf(false) }
    var customTeacherDeptExpanded by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = data.teacherName,
        onValueChange = onTeacherNameChange,
        label = { Text("Instructor / Teacher Name") },
        placeholder = { Text("e.g. Md. Rafiqul Islam") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    ExposedDropdownMenuBox(
        expanded = designationExpanded,
        onExpandedChange = { designationExpanded = !designationExpanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = data.teacherDesignation,
            onValueChange = {},
            readOnly = true,
            label = { Text("Designation") },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = designationExpanded)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = designationExpanded,
            onDismissRequest = { designationExpanded = false }
        ) {
            SuCatalog.TEACHER_DESIGNATIONS.forEach { designation ->
                DropdownMenuItem(
                    text = { Text(designation) },
                    onClick = {
                        onTeacherDesignationChange(designation)
                        designationExpanded = false
                    }
                )
            }
        }
    }

    if (activeProfile.isOfficialPreset) {
        OutlinedTextField(
            value = data.teacherDepartment,
            onValueChange = onTeacherDepartmentChange,
            label = { Text("Teacher's Department (Code or Full Name)") },
            placeholder = { Text("e.g. CSE or Department of Computer Science & Engineering") },
            trailingIcon = {
                IconButton(onClick = onOpenTeacherDepartmentPicker) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Choose SU department"
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    } else if (activeProfile.customDepartments.isNotEmpty()) {
        ExposedDropdownMenuBox(
            expanded = customTeacherDeptExpanded,
            onExpandedChange = { customTeacherDeptExpanded = !customTeacherDeptExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = data.teacherDepartment,
                onValueChange = onTeacherDepartmentChange,
                label = { Text("Teacher's Department") },
                placeholder = { Text("Pick or type department") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = customTeacherDeptExpanded)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = customTeacherDeptExpanded,
                onDismissRequest = { customTeacherDeptExpanded = false }
            ) {
                activeProfile.customDepartments.forEach { deptName ->
                    DropdownMenuItem(
                        text = { Text(deptName) },
                        onClick = {
                            onTeacherDepartmentChange(deptName)
                            customTeacherDeptExpanded = false
                        }
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = data.teacherDepartment,
            onValueChange = onTeacherDepartmentChange,
            label = { Text("Teacher's Department") },
            placeholder = { Text("e.g. CSE or Department of Computer Science") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubmittedBySectionContent(
    data: CoverPageData,
    activeProfile: UniversityProfile,
    savedProfile: StudentProfile,
    isUltraCompact: Boolean,
    onCampusChange: (String) -> Unit,
    onToggleGroupAssignment: (Boolean) -> Unit,
    onUpdateStudent: (Int, (StudentEntry) -> StudentEntry) -> Unit,
    onAddGroupStudent: () -> Unit,
    onRemoveGroupStudent: (Int) -> Unit,
    onApplyProfile: () -> Unit,
    onSaveProfile: () -> Unit
) {
    var campusExpanded by remember { mutableStateOf(false) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        FilledTonalButton(onClick = onSaveProfile) {
            Icon(
                imageVector = Icons.Outlined.BookmarkAdded,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save as My Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (savedProfile.hasIdentity()) {
            OutlinedButton(onClick = onApplyProfile) {
                Text("Auto-Fill Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (activeProfile.isOfficialPreset) {
        ExposedDropdownMenuBox(
            expanded = campusExpanded,
            onExpandedChange = { campusExpanded = !campusExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = data.campus,
                onValueChange = {},
                readOnly = true,
                label = { Text("SU Campus") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = campusExpanded)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = campusExpanded,
                onDismissRequest = { campusExpanded = false }
            ) {
                SuCatalog.CAMPUSES.forEach { campus ->
                    DropdownMenuItem(
                        text = { Text(campus) },
                        onClick = {
                            onCampusChange(campus)
                            campusExpanded = false
                        }
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = data.campus,
            onValueChange = onCampusChange,
            label = { Text("Campus / Branch (Optional)") },
            placeholder = { Text(activeProfile.address.ifBlank { "e.g. Main Campus" }) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable { onToggleGroupAssignment(!data.isGroupAssignment) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Group Assignment",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Render bordered table (SL | Name | ID | Batch/Sec)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = data.isGroupAssignment,
            onCheckedChange = onToggleGroupAssignment
        )
    }

    val students = data.students.ifEmpty { listOf(StudentEntry()) }
    students.forEachIndexed { idx, student ->
        StudentEntryFields(
            index = idx,
            showMemberHeader = data.isGroupAssignment,
            canRemove = data.isGroupAssignment && students.size > 1,
            student = student,
            isUltraCompact = isUltraCompact,
            onUpdate = { transform -> onUpdateStudent(idx, transform) },
            onRemove = { onRemoveGroupStudent(idx) }
        )
    }

    if (data.isGroupAssignment) {
        OutlinedButton(
            onClick = onAddGroupStudent,
            enabled = students.size < 15,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonAddAlt1,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Student (${students.size}/15)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StudentEntryFields(
    index: Int,
    showMemberHeader: Boolean,
    canRemove: Boolean,
    student: StudentEntry,
    isUltraCompact: Boolean,
    onUpdate: ((StudentEntry) -> StudentEntry) -> Unit,
    onRemove: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (showMemberHeader) {
                    Modifier
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                } else {
                    Modifier
                }
            )
    ) {
        if (showMemberHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Student ${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (canRemove) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove student",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = student.studentName,
            onValueChange = { v -> onUpdate { it.copy(studentName = v) } },
            label = { Text("Student Name") },
            placeholder = { Text("Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = student.studentId,
            onValueChange = { v -> onUpdate { it.copy(studentId = v) } },
            label = { Text("Student ID") },
            placeholder = { Text("e.g. CSE2301012345") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (isUltraCompact) {
            OutlinedTextField(
                value = student.batch,
                onValueChange = { v -> onUpdate { it.copy(batch = v) } },
                label = { Text("Batch") },
                placeholder = { Text("e.g. 28th") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = student.section,
                onValueChange = { v -> onUpdate { it.copy(section = v) } },
                label = { Text("Section") },
                placeholder = { Text("e.g. A / Day") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = student.batch,
                    onValueChange = { v -> onUpdate { it.copy(batch = v) } },
                    label = { Text("Batch") },
                    placeholder = { Text("e.g. 28th") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = student.section,
                    onValueChange = { v -> onUpdate { it.copy(section = v) } },
                    label = { Text("Section") },
                    placeholder = { Text("e.g. A") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!showMemberHeader) {
            if (isUltraCompact) {
                OutlinedTextField(
                    value = student.email,
                    onValueChange = { v -> onUpdate { it.copy(email = v) } },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = student.phone,
                    onValueChange = { v -> onUpdate { it.copy(phone = v) } },
                    label = { Text("Phone (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = student.email,
                        onValueChange = { v -> onUpdate { it.copy(email = v) } },
                        label = { Text("Email (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = student.phone,
                        onValueChange = { v -> onUpdate { it.copy(phone = v) } },
                        label = { Text("Phone (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DepartmentPickerSheet(
    title: String,
    selectedDepartmentCode: String,
    onSelectDepartment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search department or code (e.g. CSE, Law)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            val trimmed = query.trim()
            val grouped = remember(trimmed) {
                SuCatalog.departmentsByFaculty.mapNotNull { (faculty, depts) ->
                    val filtered = if (trimmed.isBlank()) {
                        depts
                    } else {
                        depts.filter {
                            it.code.contains(trimmed, ignoreCase = true) ||
                                it.name.contains(trimmed, ignoreCase = true) ||
                                faculty.label.contains(trimmed, ignoreCase = true)
                        }
                    }
                    if (filtered.isEmpty()) null else faculty to filtered
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
            ) {
                grouped.forEach { (faculty, depts) ->
                    item(key = "fac_${faculty.name}") {
                        Text(
                            text = faculty.label.uppercase(Locale.ENGLISH),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(depts, key = { it.code }) { dept ->
                        val isSelected = dept.code.equals(selectedDepartmentCode, ignoreCase = true)
                        val semBadge = if (dept.semesterSystem == SuSemesterSystem.TRI_SEMESTER) {
                            "Tri-semester"
                        } else {
                            "Bi-semester"
                        }
                        Surface(
                            onClick = { onSelectDepartment(dept.code) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dept.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = "${dept.code} · $semBadge",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
