package com.readawake.reader.data.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.createBitmap
import com.readawake.reader.R
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.StudentEntry
import com.readawake.reader.domain.SuCatalog
import java.time.format.DateTimeFormatter
import java.util.Locale

class CoverPageRenderer {

    private var cachedCrest: Bitmap? = null
    private var cachedBanner: Bitmap? = null
    private val logoLock = Any()

    fun renderPreviewBitmap(
        context: Context,
        data: CoverPageData,
        widthPx: Int = PREVIEW_WIDTH_PX,
        heightPx: Int = PREVIEW_HEIGHT_PX
    ): Bitmap {
        val safeW = widthPx.coerceIn(300, PNG_WIDTH_PX)
        val safeH = heightPx.coerceIn(424, PNG_HEIGHT_PX)
        val bitmap = createBitmap(safeW, safeH)
        val canvas = Canvas(bitmap)
        renderOnScaledCanvas(context, canvas, data, safeW.toFloat(), safeH.toFloat())
        return bitmap
    }

    fun renderHighResPngBitmap(context: Context, data: CoverPageData): Bitmap {
        val bitmap = createBitmap(PNG_WIDTH_PX, PNG_HEIGHT_PX)
        val canvas = Canvas(bitmap)
        renderOnScaledCanvas(
            context,
            canvas,
            data,
            PNG_WIDTH_PX.toFloat(),
            PNG_HEIGHT_PX.toFloat()
        )
        return bitmap
    }

    fun drawPageOnPdfDocument(context: Context, document: PdfDocument, data: CoverPageData) {
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
        val page = document.startPage(pageInfo)
        try {
            drawA4Page(context, page.canvas, data)
        } finally {
            document.finishPage(page)
        }
    }

    private fun renderOnScaledCanvas(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        targetWidthPx: Float,
        targetHeightPx: Float
    ) {
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.scale(targetWidthPx / A4_WIDTH_PT.toFloat(), targetHeightPx / A4_HEIGHT_PT.toFloat())
        drawA4Page(context, canvas, data)
        canvas.restore()
    }

    private fun drawA4Page(context: Context, canvas: Canvas, data: CoverPageData) {
        canvas.drawColor(Color.WHITE)

        val isBwMinimal = data.templateId == CoverTemplateId.MINIMAL_BW
        val accentColor = if (isBwMinimal) {
            Color.rgb(26, 26, 26)
        } else {
            data.effectiveAccentPreset.colorArgb.toInt()
        }
        val inkPrimary = Color.rgb(24, 24, 28)
        val inkSecondary = Color.rgb(86, 90, 98)
        val hairlineColor = if (isBwMinimal) Color.rgb(120, 120, 120) else Color.rgb(212, 216, 224)
        val softFillColor = if (isBwMinimal) Color.WHITE else blendWithWhite(accentColor, 0.055f)
        val headerBandFill = if (isBwMinimal) Color.WHITE else blendWithWhite(accentColor, 0.09f)

        // Outer margins & frame styling per template
        val marginLeft = when (data.templateId) {
            CoverTemplateId.MODERN_ACCENT -> 54f
            CoverTemplateId.FORMAL_BORDER -> 48f
            else -> 44f
        }
        val marginRight = if (data.templateId == CoverTemplateId.FORMAL_BORDER) 48f else 44f
        val contentWidth = A4_WIDTH_PT - marginLeft - marginRight

        drawTemplateChrome(canvas, data.templateId, accentColor, hairlineColor)

        val isSerifHeader = data.templateId == CoverTemplateId.CLASSIC_SU ||
            data.templateId == CoverTemplateId.FORMAL_BORDER
        val isLeftAligned = data.templateId == CoverTemplateId.MODERN_ACCENT

        val deptObj = SuCatalog.findDepartment(data.departmentCode)
        val deptDisplay = deptObj?.name ?: "Department of ${data.departmentCode}"
        val teacherDeptObj = SuCatalog.findDepartment(data.teacherDepartment)
        val teacherDeptDisplay = teacherDeptObj?.name
            ?: data.teacherDepartment.takeIf { it.isNotBlank() }?.let { "Department of $it" }
            ?: deptDisplay

        var cursorY = when (data.templateId) {
            CoverTemplateId.FORMAL_BORDER -> 48f
            CoverTemplateId.MODERN_ACCENT -> 42f
            else -> 44f
        }

        // 1. Header & Official SU Logo
        val alignment = if (isLeftAligned) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (isBwMinimal) {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                colorFilter = ColorMatrixColorFilter(cm)
            }
        }

        if (data.showLogo) {
            val logo = loadLogoBitmap(context, data.useBannerHeader)
            if (logo != null) {
                if (data.useBannerHeader) {
                    val maxBannerW = contentWidth.coerceAtMost(360f)
                    val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat()
                    val bannerW = maxBannerW
                    val bannerH = bannerW * ratio
                    val left = if (isLeftAligned) marginLeft else (A4_WIDTH_PT - bannerW) / 2f
                    canvas.drawBitmap(
                        logo,
                        null,
                        RectF(left, cursorY, left + bannerW, cursorY + bannerH),
                        bitmapPaint
                    )
                    cursorY += bannerH + 8f
                } else {
                    val crestH = 74f
                    val ratio = logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat()
                    val crestW = crestH * ratio
                    val left = if (isLeftAligned) marginLeft else (A4_WIDTH_PT - crestW) / 2f
                    canvas.drawBitmap(
                        logo,
                        null,
                        RectF(left, cursorY, left + crestW, cursorY + crestH),
                        bitmapPaint
                    )
                    cursorY += crestH + 8f
                }
            }
        }

        val uniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = if (data.useBannerHeader && data.showLogo) 13.5f else 19.5f
            typeface = Typeface.create(
                if (isSerifHeader) Typeface.SERIF else Typeface.SANS_SERIF,
                Typeface.BOLD
            )
        }
        val taglinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val deptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        if (!(data.useBannerHeader && data.showLogo)) {
            cursorY = drawStaticText(
                canvas = canvas,
                text = SuCatalog.UNIVERSITY_NAME.uppercase(Locale.ENGLISH),
                paint = uniPaint,
                x = marginLeft,
                y = cursorY,
                width = contentWidth,
                alignment = alignment
            ) + 3f
        }

        cursorY = drawStaticText(
            canvas = canvas,
            text = "\"${SuCatalog.UNIVERSITY_TAGLINE}\"",
            paint = taglinePaint,
            x = marginLeft,
            y = cursorY,
            width = contentWidth,
            alignment = alignment
        ) + 6f

        cursorY = drawStaticText(
            canvas = canvas,
            text = deptDisplay,
            paint = deptPaint,
            x = marginLeft,
            y = cursorY,
            width = contentWidth,
            alignment = alignment
        ) + 10f

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLeftAligned || !isBwMinimal) accentColor else hairlineColor
            strokeWidth = if (data.templateId == CoverTemplateId.MODERN_ACCENT) 2f else 1.2f
        }
        if (data.templateId == CoverTemplateId.MODERN_ACCENT) {
            canvas.drawLine(marginLeft, cursorY, marginLeft + 140f, cursorY, rulePaint)
        } else {
            val inset = 24f
            canvas.drawLine(marginLeft + inset, cursorY, A4_WIDTH_PT - marginRight - inset, cursorY, rulePaint)
        }
        cursorY += 16f

        // 2. Document Type Badge / Academic Header
        val docTitle = data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBwMinimal || data.templateId == CoverTemplateId.MODERN_ACCENT) accentColor else Color.WHITE
            textSize = 14f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val badgeLayout = StaticLayout.Builder
            .obtain(docTitle, 0, docTitle.length, badgeTextPaint, (contentWidth - 36f).toInt().coerceAtLeast(100))
            .setAlignment(alignment)
            .build()

        if (isBwMinimal) {
            val bwBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val bwTextW = maxLineWidth(badgeLayout)
            val padX = 22f
            val boxW = (bwTextW + padX * 2f).coerceAtMost(contentWidth)
            val boxH = badgeLayout.height + 14f
            val boxLeft = if (isLeftAligned) marginLeft else (A4_WIDTH_PT - boxW) / 2f
            canvas.drawRoundRect(
                RectF(boxLeft, cursorY, boxLeft + boxW, cursorY + boxH),
                4f,
                4f,
                bwBorder
            )
            canvas.save()
            val tx = if (isLeftAligned) boxLeft + padX else marginLeft + 18f
            canvas.translate(tx, cursorY + 7f)
            badgeLayout.draw(canvas)
            canvas.restore()
            cursorY += boxH + 16f
        } else if (data.templateId == CoverTemplateId.MODERN_ACCENT) {
            cursorY = drawStaticText(
                canvas = canvas,
                text = "DOCUMENT · $docTitle",
                paint = badgeTextPaint,
                x = marginLeft,
                y = cursorY,
                width = contentWidth,
                alignment = Layout.Alignment.ALIGN_NORMAL
            ) + 12f
        } else {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.FILL
            }
            val textMaxW = maxLineWidth(badgeLayout)
            val boxW = (textMaxW + 44f).coerceIn(150f, contentWidth)
            val boxH = badgeLayout.height + 14f
            val boxLeft = (A4_WIDTH_PT - boxW) / 2f
            canvas.drawRoundRect(
                RectF(boxLeft, cursorY, boxLeft + boxW, cursorY + boxH),
                6f,
                6f,
                badgePaint
            )
            canvas.save()
            canvas.translate(marginLeft + 18f, cursorY + 7f)
            badgeLayout.draw(canvas)
            canvas.restore()
            cursorY += boxH + 16f
        }

        // Measure Footer + Bottom Submitted To / Submitted By FIRST so we know exact middle room!
        val bottomMargin = if (data.templateId == CoverTemplateId.FORMAL_BORDER) 48f else 38f
        val footerTopY = if (data.showCampusFooter) {
            A4_HEIGHT_PT - bottomMargin - 34f
        } else {
            A4_HEIGHT_PT - bottomMargin - 6f
        }

        val submissionBlockHeight = measureSubmissionBlockHeight(
            data = data,
            teacherDeptDisplay = teacherDeptDisplay,
            studentDeptDisplay = deptDisplay,
            contentWidth = contentWidth
        )
        val submissionBlockTopMinY = footerTopY - submissionBlockHeight - 14f

        // 3. Course & Topic Card (adapts cleanly to available vertical gap)
        val availableCenterHeight = (submissionBlockTopMinY - cursorY - 14f).coerceAtLeast(110f)
        val courseCardBottomY = drawCourseAndTopicSection(
            canvas = canvas,
            data = data,
            x = marginLeft,
            y = cursorY,
            width = contentWidth,
            maxHeight = availableCenterHeight,
            accentColor = accentColor,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            hairlineColor = hairlineColor,
            softFillColor = softFillColor,
            headerBandFill = headerBandFill,
            isBwMinimal = isBwMinimal,
            isLeftAligned = isLeftAligned
        )

        // 4. Bottom Submission Block (Submitted To & Submitted By)
        val idealSubmissionTop = ((courseCardBottomY + footerTopY - submissionBlockHeight) / 2f)
            .coerceAtLeast(courseCardBottomY + 14f)
            .coerceAtMost(submissionBlockTopMinY)

        drawSubmissionSection(
            canvas = canvas,
            data = data,
            teacherDeptDisplay = teacherDeptDisplay,
            studentDeptDisplay = deptDisplay,
            x = marginLeft,
            y = idealSubmissionTop,
            width = contentWidth,
            accentColor = accentColor,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            hairlineColor = hairlineColor,
            softFillColor = softFillColor,
            headerBandFill = headerBandFill,
            isBwMinimal = isBwMinimal
        )

        // 5. Campus & University Address Footer
        if (data.showCampusFooter) {
            drawFooter(
                canvas = canvas,
                campus = data.campus,
                x = marginLeft,
                y = footerTopY,
                width = contentWidth,
                hairlineColor = hairlineColor,
                inkSecondary = inkSecondary,
                accentColor = accentColor
            )
        }
    }

    private fun drawTemplateChrome(
        canvas: Canvas,
        templateId: CoverTemplateId,
        accentColor: Int,
        hairlineColor: Int
    ) {
        when (templateId) {
            CoverTemplateId.CLASSIC_SU -> {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 90
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                canvas.drawRect(24f, 24f, A4_WIDTH_PT - 24f, A4_HEIGHT_PT - 24f, borderPaint)
            }
            CoverTemplateId.MODERN_ACCENT -> {
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawRect(0f, 0f, 18f, A4_HEIGHT_PT.toFloat(), barPaint)
                val slimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = blendWithWhite(accentColor, 0.35f)
                    style = Paint.Style.FILL
                }
                canvas.drawRect(22f, 0f, 26f, A4_HEIGHT_PT.toFloat(), slimPaint)
            }
            CoverTemplateId.FORMAL_BORDER -> {
                val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                }
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 180
                    style = Paint.Style.STROKE
                    strokeWidth = 0.85f
                }
                canvas.drawRect(22f, 22f, A4_WIDTH_PT - 22f, A4_HEIGHT_PT - 22f, outerPaint)
                canvas.drawRect(28f, 28f, A4_WIDTH_PT - 28f, A4_HEIGHT_PT - 28f, innerPaint)

                // Classic corner accent squares
                val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                val corners = listOf(
                    22f to 22f,
                    (A4_WIDTH_PT - 28f) to 22f,
                    22f to (A4_HEIGHT_PT - 28f),
                    (A4_WIDTH_PT - 28f) to (A4_HEIGHT_PT - 28f)
                )
                corners.forEach { (cx, cy) ->
                    canvas.drawRect(cx, cy, cx + 6f, cy + 6f, cornerPaint)
                }
            }
            CoverTemplateId.MINIMAL_BW -> {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = hairlineColor
                    style = Paint.Style.STROKE
                    strokeWidth = 0.75f
                }
                canvas.drawRect(26f, 26f, A4_WIDTH_PT - 26f, A4_HEIGHT_PT - 26f, borderPaint)
            }
        }
    }

    private fun drawCourseAndTopicSection(
        canvas: Canvas,
        data: CoverPageData,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float,
        accentColor: Int,
        inkPrimary: Int,
        inkSecondary: Int,
        hairlineColor: Int,
        softFillColor: Int,
        headerBandFill: Int,
        isBwMinimal: Boolean,
        isLeftAligned: Boolean
    ): Float {
        val align = if (isLeftAligned) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
        val innerPadX = 18f
        val textW = (width - innerPadX * 2f).coerceAtLeast(100f)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 9.2f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val courseLinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 12.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val codePart = data.courseCode.trim().uppercase(Locale.ENGLISH)
        val titlePart = data.courseTitle.trim()
        val courseHeading = when {
            codePart.isNotEmpty() && titlePart.isNotEmpty() -> "$codePart : $titlePart"
            codePart.isNotEmpty() -> codePart
            titlePart.isNotEmpty() -> titlePart
            else -> "Course Code & Title"
        }
        val topicText = data.topicTitle.trim().ifBlank { "Topic / Assignment Title" }

        // Adapt topic font size gracefully if the topic spans many lines in Bangla/English
        var topicSize = 14.5f
        lateinit var topicPaint: TextPaint
        lateinit var topicLayout: StaticLayout
        val courseLayout = buildLayout(courseHeading, courseLinePaint, textW, align, lineMult = 1.2f)
        val metaText = "Semester: ${data.semester.ifBlank { "—" }}   |   Submission Date: ${formatDate(data.submissionDate)}"
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val metaLayout = buildLayout(metaText, metaPaint, textW, align, lineMult = 1.15f)

        while (topicSize >= 10.5f) {
            topicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBwMinimal) inkPrimary else accentColor
                textSize = topicSize
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            topicLayout = buildLayout(topicText, topicPaint, textW, align, lineMult = 1.25f)
            val totalEst = 14f + 14f + courseLayout.height + 12f + 14f + topicLayout.height + 14f + metaLayout.height + 16f
            if (totalEst <= maxHeight) break
            topicSize -= 1f
        }

        val totalCardHeight = (14f + 14f + courseLayout.height + 12f + 14f + topicLayout.height + 14f + metaLayout.height + 16f)
            .coerceAtMost(maxHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softFillColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBwMinimal) hairlineColor else accentColor
            alpha = if (isBwMinimal) 255 else 110
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        if (data.templateId != CoverTemplateId.MODERN_ACCENT) {
            val rect = RectF(x, y, x + width, y + totalCardHeight)
            if (!isBwMinimal) {
                canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
            }
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            if (data.templateId == CoverTemplateId.CLASSIC_SU) {
                val leftBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(RectF(x, y, x + 4.5f, y + totalCardHeight), 4f, 4f, leftBar)
            }
        } else {
            val topRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                alpha = 90
                strokeWidth = 1f
            }
            canvas.drawLine(x, y, x + width, y, topRule)
            canvas.drawLine(x, y + totalCardHeight, x + width, y + totalCardHeight, topRule)
        }

        var cy = y + 14f
        cy = drawStaticText(canvas, "COURSE INFORMATION", labelPaint, x + innerPadX, cy, textW, align) + 3f
        drawStaticLayoutAt(canvas, courseLayout, x + innerPadX, cy)
        cy += courseLayout.height + 12f

        val innerDiv = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hairlineColor
            strokeWidth = 0.8f
        }
        canvas.drawLine(x + innerPadX, cy - 5f, x + width - innerPadX, cy - 5f, innerDiv)

        cy = drawStaticText(canvas, "TOPIC / TITLE", labelPaint, x + innerPadX, cy, textW, align) + 4f
        drawStaticLayoutAt(canvas, topicLayout, x + innerPadX, cy)
        cy += topicLayout.height + 12f

        val metaBandTop = y + totalCardHeight - metaLayout.height - 14f
        if (!isBwMinimal && data.templateId != CoverTemplateId.MODERN_ACCENT) {
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = headerBandFill
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(
                RectF(x + 10f, metaBandTop - 4f, x + width - 10f, y + totalCardHeight - 8f),
                5f,
                5f,
                bandPaint
            )
        }
        drawStaticLayoutAt(canvas, metaLayout, x + innerPadX, metaBandTop)

        return y + totalCardHeight
    }

    private fun measureSubmissionBlockHeight(
        data: CoverPageData,
        teacherDeptDisplay: String,
        studentDeptDisplay: String,
        contentWidth: Float
    ): Float {
        val groupActive = data.isGroupAssignment && data.students.size > 1
        val dummyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        if (!groupActive) {
            val colWidth = (contentWidth - 14f) / 2f
            val innerW = (colWidth - 24f).coerceAtLeast(80f)
            val teacherLines = buildTeacherBodyLines(data, teacherDeptDisplay)
            val student = data.primaryStudent
            val studentLines = buildSingleStudentLines(student, studentDeptDisplay)

            val teacherNameL = buildLayout(
                data.teacherName.trim().ifBlank { "Course Instructor Name" },
                boldPaint,
                innerW
            )
            val teacherBodyL = buildLayout(teacherLines, dummyTextPaint, innerW, lineMult = 1.25f)
            val studentNameL = buildLayout(
                student.studentName.trim().ifBlank { "Student Full Name" },
                boldPaint,
                innerW
            )
            val studentBodyL = buildLayout(studentLines, dummyTextPaint, innerW, lineMult = 1.25f)

            val leftH = 34f + teacherNameL.height + 4f + teacherBodyL.height + 14f
            val rightH = 34f + studentNameL.height + 4f + studentBodyL.height + 14f
            return maxOf(leftH, rightH, 132f)
        }

        // Group mode: compact Submitted To header card + Submitted By bordered table
        val innerFullW = (contentWidth - 24f).coerceAtLeast(100f)
        val teacherSummary = buildString {
            append(data.teacherName.trim().ifBlank { "Course Instructor Name" })
            append(" · ")
            append(data.teacherDesignation)
            append("\n")
            append(teacherDeptDisplay)
            append(", ")
            append(SuCatalog.UNIVERSITY_NAME)
        }
        val teacherSummaryL = buildLayout(teacherSummary, dummyTextPaint, innerFullW, lineMult = 1.2f)
        val submittedToH = 30f + teacherSummaryL.height + 12f

        val rows = data.students
        val tableFont = groupFontSizeFor(rows.size)
        val cellPadV = groupCellPaddingFor(rows.size)
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tableFont
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val (_, colNameW, _, _) = groupColumnWidths(contentWidth)
        var tableBodyH = 0f
        rows.forEach { st ->
            val nameText = st.studentName.trim().ifBlank { "—" }
            val nameL = buildLayout(nameText, cellPaint, (colNameW - 8f).coerceAtLeast(50f), lineMult = 1.1f)
            val minRowH = (tableFont * 1.4f + cellPadV * 2f)
            tableBodyH += maxOf(nameL.height + cellPadV * 2f, minRowH)
        }
        val tableH = 26f + 22f + tableBodyH + 6f
        return submittedToH + 10f + tableH
    }

    private fun drawSubmissionSection(
        canvas: Canvas,
        data: CoverPageData,
        teacherDeptDisplay: String,
        studentDeptDisplay: String,
        x: Float,
        y: Float,
        width: Float,
        accentColor: Int,
        inkPrimary: Int,
        inkSecondary: Int,
        hairlineColor: Int,
        softFillColor: Int,
        headerBandFill: Int,
        isBwMinimal: Boolean
    ) {
        val groupActive = data.isGroupAssignment && data.students.size > 1
        val headerLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBwMinimal) inkPrimary else accentColor
            textSize = 9.8f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 9.9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBwMinimal) hairlineColor else accentColor
            alpha = if (isBwMinimal) 255 else 110
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softFillColor
            style = Paint.Style.FILL
        }
        val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBandFill
            style = Paint.Style.FILL
        }

        if (!groupActive) {
            val gap = 14f
            val colWidth = (width - gap) / 2f
            val leftX = x
            val rightX = x + colWidth + gap
            val innerW = (colWidth - 24f).coerceAtLeast(80f)

            val teacherNameL = buildLayout(
                data.teacherName.trim().ifBlank { "Course Instructor Name" },
                boldPaint,
                innerW
            )
            val teacherBodyL = buildLayout(
                buildTeacherBodyLines(data, teacherDeptDisplay),
                bodyPaint,
                innerW,
                lineMult = 1.25f
            )
            val student = data.primaryStudent
            val studentNameL = buildLayout(
                student.studentName.trim().ifBlank { "Student Full Name" },
                boldPaint,
                innerW
            )
            val studentBodyL = buildLayout(
                buildSingleStudentLines(student, studentDeptDisplay),
                bodyPaint,
                innerW,
                lineMult = 1.25f
            )

            val leftH = 34f + teacherNameL.height + 4f + teacherBodyL.height + 14f
            val rightH = 34f + studentNameL.height + 4f + studentBodyL.height + 14f
            val boxH = maxOf(leftH, rightH, 132f)

            listOf(leftX to "SUBMITTED TO", rightX to "SUBMITTED BY").forEach { (boxX, heading) ->
                val rect = RectF(boxX, y, boxX + colWidth, y + boxH)
                if (!isBwMinimal) {
                    canvas.drawRoundRect(rect, 7f, 7f, cardFillPaint)
                    canvas.drawRoundRect(RectF(boxX, y, boxX + colWidth, y + 25f), 7f, 7f, headerFillPaint)
                } else {
                    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = hairlineColor
                        strokeWidth = 0.8f
                    }
                    canvas.drawLine(boxX, y + 25f, boxX + colWidth, y + 25f, linePaint)
                }
                canvas.drawRoundRect(rect, 7f, 7f, cardBorderPaint)
                drawStaticText(canvas, heading, headerLabelPaint, boxX + 12f, y + 6.5f, innerW)
            }

            // Left Content (Teacher)
            var ty = y + 34f
            drawStaticLayoutAt(canvas, teacherNameL, leftX + 12f, ty)
            ty += teacherNameL.height + 4f
            drawStaticLayoutAt(canvas, teacherBodyL, leftX + 12f, ty)

            // Right Content (Student)
            var sy = y + 34f
            drawStaticLayoutAt(canvas, studentNameL, rightX + 12f, sy)
            sy += studentNameL.height + 4f
            drawStaticLayoutAt(canvas, studentBodyL, rightX + 12f, sy)
        } else {
            // Group Assignment: Full-width Submitted To bar + Bordered 4-column Submitted By table
            val innerFullW = (width - 24f).coerceAtLeast(100f)
            val teacherLine = buildString {
                append(data.teacherName.trim().ifBlank { "Course Instructor Name" })
                append("  ·  ")
                append(data.teacherDesignation)
                append("\n")
                append(teacherDeptDisplay)
                append(", ")
                append(SuCatalog.UNIVERSITY_NAME)
            }
            val teacherL = buildLayout(teacherLine, bodyPaint, innerFullW, lineMult = 1.2f)
            val submittedToH = 30f + teacherL.height + 12f

            val toRect = RectF(x, y, x + width, y + submittedToH)
            if (!isBwMinimal) {
                canvas.drawRoundRect(toRect, 7f, 7f, cardFillPaint)
                canvas.drawRoundRect(RectF(x, y, x + width, y + 23f), 7f, 7f, headerFillPaint)
            } else {
                val divP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hairlineColor; strokeWidth = 0.8f }
                canvas.drawLine(x, y + 23f, x + width, y + 23f, divP)
            }
            canvas.drawRoundRect(toRect, 7f, 7f, cardBorderPaint)
            drawStaticText(canvas, "SUBMITTED TO", headerLabelPaint, x + 12f, y + 5.5f, innerFullW)
            drawStaticLayoutAt(canvas, teacherL, x + 12f, y + 29f)

            // Submitted By Group Table
            val tableTop = y + submittedToH + 10f
            val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 8.8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            drawStaticText(
                canvas,
                "SUBMITTED BY (GROUP MEMBERS)",
                headerLabelPaint,
                x,
                tableTop,
                width * 0.55f
            )
            drawStaticText(
                canvas,
                studentDeptDisplay,
                subHeaderPaint,
                x,
                tableTop + 1f,
                width,
                Layout.Alignment.ALIGN_OPPOSITE
            )

            val rows = data.students
            val tableFont = groupFontSizeFor(rows.size)
            val cellPadV = groupCellPaddingFor(rows.size)
            val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBwMinimal) inkPrimary else Color.WHITE
                textSize = tableFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkPrimary
                textSize = tableFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

            val (colSlW, colNameW, colIdW, colBatchW) = groupColumnWidths(width)
            val colHeaderY = tableTop + 18f
            val colHeaderH = 22f

            val tableStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBwMinimal) inkPrimary else accentColor
                alpha = if (isBwMinimal) 200 else 150
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            }
            val altRowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBwMinimal) Color.rgb(248, 248, 248) else softFillColor
                style = Paint.Style.FILL
            }
            val headerRowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isBwMinimal) Color.rgb(238, 238, 238) else accentColor
                style = Paint.Style.FILL
            }

            canvas.drawRect(x, colHeaderY, x + width, colHeaderY + colHeaderH, headerRowFill)
            drawTableRowText(
                canvas = canvas,
                y = colHeaderY + 5f,
                x = x,
                colWidths = listOf(colSlW, colNameW, colIdW, colBatchW),
                cells = listOf("SL", "Name", "Student ID", "Batch / Sec"),
                paint = thPaint
            )

            var rowY = colHeaderY + colHeaderH
            rows.forEachIndexed { index, st ->
                val nameText = st.studentName.trim().ifBlank { "—" }
                val idText = st.studentId.trim().ifBlank { "—" }
                val batchSecText = listOfNotNull(
                    st.batch.trim().takeIf { it.isNotBlank() },
                    st.section.trim().takeIf { it.isNotBlank() }
                ).joinToString(" / ").ifBlank { "—" }

                val nameL = buildLayout(nameText, cellPaint, (colNameW - 8f).coerceAtLeast(50f), lineMult = 1.1f)
                val minRowH = (tableFont * 1.4f + cellPadV * 2f)
                val rowH = maxOf(nameL.height + cellPadV * 2f, minRowH)

                if (index % 2 == 1) {
                    canvas.drawRect(x, rowY, x + width, rowY + rowH, altRowFill)
                }
                canvas.drawLine(x, rowY, x + width, rowY, tableStroke)

                val slStr = (index + 1).toString().padStart(2, '0')
                val slL = buildLayout(slStr, cellPaint, (colSlW - 4f).coerceAtLeast(16f), Layout.Alignment.ALIGN_CENTER)
                val idL = buildLayout(idText, cellPaint, (colIdW - 8f).coerceAtLeast(40f))
                val bsL = buildLayout(batchSecText, cellPaint, (colBatchW - 8f).coerceAtLeast(40f))

                drawStaticLayoutAt(canvas, slL, x + 2f, rowY + cellPadV)
                drawStaticLayoutAt(canvas, nameL, x + colSlW + 5f, rowY + cellPadV)
                drawStaticLayoutAt(canvas, idL, x + colSlW + colNameW + 5f, rowY + cellPadV)
                drawStaticLayoutAt(canvas, bsL, x + colSlW + colNameW + colIdW + 5f, rowY + cellPadV)

                rowY += rowH
            }

            // Outer table border & vertical column dividers
            canvas.drawRect(x, colHeaderY, x + width, rowY, tableStroke)
            val c1 = x + colSlW
            val c2 = c1 + colNameW
            val c3 = c2 + colIdW
            listOf(c1, c2, c3).forEach { cx ->
                canvas.drawLine(cx, colHeaderY, cx, rowY, tableStroke)
            }
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        campus: String,
        x: Float,
        y: Float,
        width: Float,
        hairlineColor: Int,
        inkSecondary: Int,
        accentColor: Int
    ) {
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hairlineColor
            strokeWidth = 0.85f
        }
        canvas.drawLine(x, y, x + width, y, rulePaint)

        val campusPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val addressPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val nextY = drawStaticText(
            canvas,
            campus.ifBlank { SuCatalog.CAMPUSES.first() },
            campusPaint,
            x,
            y + 6f,
            width,
            Layout.Alignment.ALIGN_CENTER
        )
        drawStaticText(
            canvas,
            SuCatalog.MAIN_ADDRESS,
            addressPaint,
            x,
            nextY + 2f,
            width,
            Layout.Alignment.ALIGN_CENTER
        )
    }

    private fun drawTableRowText(
        canvas: Canvas,
        y: Float,
        x: Float,
        colWidths: List<Float>,
        cells: List<String>,
        paint: TextPaint
    ) {
        var curX = x
        cells.forEachIndexed { idx, txt ->
            val colW = colWidths[idx]
            val align = if (idx == 0) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            val padL = if (idx == 0) 2f else 5f
            val l = buildLayout(txt, paint, (colW - padL * 2f).coerceAtLeast(16f), align)
            drawStaticLayoutAt(canvas, l, curX + padL, y)
            curX += colW
        }
    }

    private fun buildTeacherBodyLines(data: CoverPageData, teacherDeptDisplay: String): String =
        buildString {
            append(data.teacherDesignation.ifBlank { "Lecturer" })
            append("\n")
            append(teacherDeptDisplay)
            append("\n")
            append(SuCatalog.UNIVERSITY_NAME)
        }

    private fun buildSingleStudentLines(student: StudentEntry, deptDisplay: String): String =
        buildString {
            append("ID: ")
            append(student.studentId.trim().ifBlank { "—" })
            append("\n")
            append(deptDisplay)
            val batchSec = listOfNotNull(
                student.batch.trim().takeIf { it.isNotBlank() }?.let { "Batch: $it" },
                student.section.trim().takeIf { it.isNotBlank() }?.let { "Sec: $it" }
            ).joinToString("  ·  ")
            if (batchSec.isNotBlank()) {
                append("\n")
                append(batchSec)
            }
            if (student.email.isNotBlank()) {
                append("\nEmail: ")
                append(student.email.trim())
            }
            if (student.phone.isNotBlank()) {
                append("\nPhone: ")
                append(student.phone.trim())
            }
        }

    private fun groupFontSizeFor(count: Int): Float = when {
        count <= 5 -> 9.4f
        count <= 8 -> 8.6f
        else -> 7.8f
    }

    private fun groupCellPaddingFor(count: Int): Float = when {
        count <= 5 -> 5.5f
        count <= 8 -> 4.2f
        else -> 3.0f
    }

    private fun groupColumnWidths(totalW: Float): List<Float> {
        val sl = 34f
        val id = (totalW * 0.24f).coerceIn(95f, 125f)
        val batch = (totalW * 0.19f).coerceIn(78f, 102f)
        val name = (totalW - sl - id - batch).coerceAtLeast(120f)
        return listOf(sl, name, id, batch)
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        lineMult: Float = 1.15f
    ): StaticLayout {
        val safeW = width.toInt().coerceAtLeast(24)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, safeW)
            .setAlignment(alignment)
            .setLineSpacing(1f, lineMult)
            .build()
    }

    private fun drawStaticText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val layout = buildLayout(text, paint, width, alignment)
        drawStaticLayoutAt(canvas, layout, x, y)
        return y + layout.height
    }

    private fun drawStaticLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun maxLineWidth(layout: StaticLayout): Float {
        var max = 0f
        for (i in 0 until layout.lineCount) {
            val w = layout.getLineWidth(i)
            if (w > max) max = w
        }
        return max
    }

    private fun formatDate(date: java.time.LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH))

    private fun blendWithWhite(color: Int, colorRatio: Float): Int {
        val ratio = colorRatio.coerceIn(0f, 1f)
        val inv = 1f - ratio
        val r = (Color.red(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun loadLogoBitmap(context: Context, useBanner: Boolean): Bitmap? = synchronized(logoLock) {
        val current = if (useBanner) cachedBanner else cachedCrest
        if (current != null && !current.isRecycled) return@synchronized current
        val resId = if (useBanner) R.drawable.su_banner_logo else R.drawable.su_logo
        val options = BitmapFactory.Options().apply { inScaled = false }
        return@synchronized BitmapFactory.decodeResource(context.resources, resId, options)?.also { bmp ->
            if (useBanner) cachedBanner = bmp else cachedCrest = bmp
        }
    }

    companion object {
        const val A4_WIDTH_PT = 595
        const val A4_HEIGHT_PT = 842
        const val PNG_WIDTH_PX = 1240
        const val PNG_HEIGHT_PX = 1754
        const val PREVIEW_WIDTH_PX = 794
        const val PREVIEW_HEIGHT_PX = 1123
    }
}
