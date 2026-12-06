package com.readawake.reader.data.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import com.readawake.reader.R
import com.readawake.reader.domain.CampusPhotoPreset
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.StudentEntry
import com.readawake.reader.domain.SuCatalog
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class CoverPageRenderer {

    private var cachedCrest: Bitmap? = null
    private var cachedBanner: Bitmap? = null
    private val cachedCampusDrawables = mutableMapOf<Int, Bitmap>()
    private var cachedCustomPhotoPath: String? = null
    private var cachedCustomPhotoBitmap: Bitmap? = null
    private val assetLock = Any()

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

    private data class BrandPalette(
        val accent: Int,
        val gradientEnd: Int,
        val orange: Int,
        val inkPrimary: Int,
        val inkSecondary: Int,
        val hairline: Int,
        val softFill: Int,
        val cardFill: Int,
        val headerBandFill: Int,
        val isMonochrome: Boolean
    )

    private fun paletteFor(data: CoverPageData): BrandPalette {
        val isBw = data.templateId == CoverTemplateId.MINIMAL_EXECUTIVE
        if (isBw) {
            return BrandPalette(
                accent = Color.rgb(17, 17, 17),
                gradientEnd = Color.rgb(48, 48, 48),
                orange = Color.rgb(68, 68, 68),
                inkPrimary = Color.rgb(17, 17, 17),
                inkSecondary = Color.rgb(68, 68, 68),
                hairline = Color.rgb(212, 212, 212),
                softFill = Color.WHITE,
                cardFill = Color.WHITE,
                headerBandFill = Color.rgb(245, 245, 245),
                isMonochrome = true
            )
        }
        val accent = data.effectiveAccentPreset.colorArgb.toInt()
        val gradientEnd = when (data.accentColorId) {
            "su_indigo" -> 0xFF902080.toInt()
            "su_magenta" -> 0xFF302080.toInt()
            "su_teal" -> 0xFF1E4C8A.toInt()
            else -> 0xFF424248.toInt()
        }
        return BrandPalette(
            accent = accent,
            gradientEnd = gradientEnd,
            orange = SuCatalog.BRAND_ORANGE_ARGB.toInt(),
            inkPrimary = Color.rgb(22, 24, 30),
            inkSecondary = Color.rgb(88, 94, 106),
            hairline = Color.rgb(216, 220, 230),
            softFill = blendWithWhite(accent, 0.05f),
            cardFill = blendWithWhite(accent, 0.038f),
            headerBandFill = blendWithWhite(accent, 0.105f),
            isMonochrome = false
        )
    }

    private fun drawA4Page(context: Context, canvas: Canvas, data: CoverPageData) {
        canvas.drawColor(Color.WHITE)

        val p = paletteFor(data)
        val deptObj = SuCatalog.findDepartment(data.departmentCode)
        val deptDisplay = deptObj?.name ?: "Department of ${data.departmentCode}"
        val facultyDisplay = deptObj?.faculty?.label ?: ""
        val teacherDeptObj = SuCatalog.findDepartment(data.teacherDepartment)
        val teacherDeptDisplay = teacherDeptObj?.name
            ?: data.teacherDepartment.takeIf { it.isNotBlank() }?.let {
                if (it.startsWith("Department", ignoreCase = true)) it else "Department of $it"
            }
            ?: deptDisplay

        val marginLeft = when (data.templateId) {
            CoverTemplateId.HERITAGE_CREST,
            CoverTemplateId.FORMAL_LAB -> 46f
            else -> 42f
        }
        val marginRight = marginLeft
        val contentWidth = A4_WIDTH_PT - marginLeft - marginRight

        val bottomPad = when (data.templateId) {
            CoverTemplateId.HERITAGE_CREST,
            CoverTemplateId.FORMAL_LAB -> 42f
            else -> 32f
        }
        val footerHeight = if (data.showCampusFooter) 34f else 0f
        val footerTopY = A4_HEIGHT_PT - bottomPad - footerHeight

        val sigBlockHeight = if (data.showSignatureBlock) 46f else 0f
        val sigTopY = if (data.showSignatureBlock) footerTopY - sigBlockHeight - 8f else footerTopY
        val aboveSigY = if (data.showSignatureBlock) sigTopY - 10f else footerTopY - 8f

        // 1. Background Chrome & Optional Crest Watermark
        drawTemplateBackgroundChrome(canvas, data, p)
        if (data.showWatermark && data.showLogo) {
            drawCenterWatermark(context, canvas, p.isMonochrome)
        }

        // 2. Top Header Section (varies distinctively per template)
        var centerStartY = when (data.templateId) {
            CoverTemplateId.CAMPUS_HERO -> drawCampusHeroHeader(
                context = context,
                canvas = canvas,
                data = data,
                p = p,
                deptDisplay = deptDisplay,
                facultyDisplay = facultyDisplay,
                marginX = marginLeft,
                contentWidth = contentWidth
            )
            CoverTemplateId.HERITAGE_CREST -> drawHeritageHeader(
                context = context,
                canvas = canvas,
                data = data,
                p = p,
                deptDisplay = deptDisplay,
                facultyDisplay = facultyDisplay,
                marginX = marginLeft,
                contentWidth = contentWidth
            )
            CoverTemplateId.MODERN_GEOMETRIC -> drawModernGeometricHeader(
                context = context,
                canvas = canvas,
                data = data,
                p = p,
                deptDisplay = deptDisplay,
                facultyDisplay = facultyDisplay,
                marginX = marginLeft,
                contentWidth = contentWidth
            )
            CoverTemplateId.FORMAL_LAB -> drawFormalLabHeader(
                context = context,
                canvas = canvas,
                data = data,
                p = p,
                deptDisplay = deptDisplay,
                facultyDisplay = facultyDisplay,
                marginX = marginLeft,
                contentWidth = contentWidth
            )
            CoverTemplateId.MINIMAL_EXECUTIVE -> drawMinimalExecutiveHeader(
                context = context,
                canvas = canvas,
                data = data,
                p = p,
                deptDisplay = deptDisplay,
                facultyDisplay = facultyDisplay,
                marginX = marginLeft,
                contentWidth = contentWidth
            )
        }

        // 3. Measure Bottom Submission Block FIRST so center card & bottom cards never collide
        val submissionHeight = measureSubmissionBlockHeight(
            data = data,
            teacherDeptDisplay = teacherDeptDisplay,
            studentDeptDisplay = deptDisplay,
            contentWidth = contentWidth
        )
        val submissionTopMinY = (aboveSigY - submissionHeight).coerceAtLeast(centerStartY + 120f)
        val maxCenterHeight = (submissionTopMinY - centerStartY - 14f).coerceAtLeast(108f)

        // 4. Center Document Type, Topic & Course Block
        val centerEndY = when (data.templateId) {
            CoverTemplateId.CAMPUS_HERO -> drawCampusHeroCenter(
                canvas = canvas,
                data = data,
                p = p,
                x = marginLeft,
                y = centerStartY,
                width = contentWidth,
                maxHeight = maxCenterHeight
            )
            CoverTemplateId.HERITAGE_CREST -> drawHeritageCenter(
                canvas = canvas,
                data = data,
                p = p,
                x = marginLeft,
                y = centerStartY,
                width = contentWidth,
                maxHeight = maxCenterHeight
            )
            CoverTemplateId.MODERN_GEOMETRIC -> drawModernGeometricCenter(
                canvas = canvas,
                data = data,
                p = p,
                x = marginLeft,
                y = centerStartY,
                width = contentWidth,
                maxHeight = maxCenterHeight
            )
            CoverTemplateId.FORMAL_LAB -> drawFormalLabCenter(
                canvas = canvas,
                data = data,
                p = p,
                x = marginLeft,
                y = centerStartY,
                width = contentWidth,
                maxHeight = maxCenterHeight
            )
            CoverTemplateId.MINIMAL_EXECUTIVE -> drawMinimalExecutiveCenter(
                canvas = canvas,
                data = data,
                p = p,
                x = marginLeft,
                y = centerStartY,
                width = contentWidth,
                maxHeight = maxCenterHeight
            )
        }

        // 5. Submitted To / Submitted By (or Group Assignment Table)
        val idealSubmissionY = ((centerEndY + aboveSigY - submissionHeight) / 2f)
            .coerceAtLeast(centerEndY + 12f)
            .coerceAtMost(aboveSigY - submissionHeight)

        drawSubmissionSection(
            canvas = canvas,
            data = data,
            p = p,
            teacherDeptDisplay = teacherDeptDisplay,
            studentDeptDisplay = deptDisplay,
            x = marginLeft,
            y = idealSubmissionY,
            width = contentWidth
        )

        // 6. Optional Signature & Remarks Row
        if (data.showSignatureBlock) {
            drawSignatureAndRemarksRow(
                canvas = canvas,
                p = p,
                x = marginLeft,
                y = sigTopY,
                width = contentWidth,
                height = sigBlockHeight
            )
        }

        // 7. Exact Campus Address Footer
        if (data.showCampusFooter) {
            drawCampusFooter(
                canvas = canvas,
                campus = data.campus,
                p = p,
                templateId = data.templateId,
                x = marginLeft,
                y = footerTopY,
                width = contentWidth
            )
        }
    }

    private fun drawTemplateBackgroundChrome(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette
    ) {
        when (data.templateId) {
            CoverTemplateId.CAMPUS_HERO -> {
                // Soft subtle side edge accent at bottom
                val footLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    alpha = 60
                    strokeWidth = 1f
                }
                canvas.drawLine(34f, A4_HEIGHT_PT - 22f, A4_WIDTH_PT - 34f, A4_HEIGHT_PT - 22f, footLine)
            }
            CoverTemplateId.HERITAGE_CREST -> {
                // Luxury double outer ornamental border + L-shaped corner brackets + top ribbon
                val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
                val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    alpha = 140
                    style = Paint.Style.STROKE
                    strokeWidth = 0.75f
                }
                canvas.drawRect(22f, 22f, A4_WIDTH_PT - 22f, A4_HEIGHT_PT - 22f, outerBorder)
                canvas.drawRect(27f, 27f, A4_WIDTH_PT - 27f, A4_HEIGHT_PT - 27f, innerBorder)

                // Top gradient ribbon inside frame
                val ribbonRect = RectF(27f, 27f, A4_WIDTH_PT - 27f, 36f)
                val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        ribbonRect.left,
                        ribbonRect.top,
                        ribbonRect.right,
                        ribbonRect.top,
                        p.accent,
                        p.gradientEnd,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(ribbonRect, ribbonPaint)

                // Thin #E87722 orange underline beneath ribbon
                val orangeLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.orange
                    strokeWidth = 1.8f
                }
                canvas.drawLine(27f, 37.5f, A4_WIDTH_PT - 27f, 37.5f, orangeLine)

                // L-shaped corner brackets in accent + orange tips
                val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.orange
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                    strokeCap = Paint.Cap.SQUARE
                }
                val arm = 18f
                val m = 18f
                // Top-left & Top-right & Bottom-left & Bottom-right
                canvas.drawLine(m, m + arm, m, m, bracketPaint)
                canvas.drawLine(m, m, m + arm, m, bracketPaint)

                canvas.drawLine(A4_WIDTH_PT - m - arm, m, A4_WIDTH_PT - m, m, bracketPaint)
                canvas.drawLine(A4_WIDTH_PT - m, m, A4_WIDTH_PT - m, m + arm, bracketPaint)

                canvas.drawLine(m, A4_HEIGHT_PT - m - arm, m, A4_HEIGHT_PT - m, bracketPaint)
                canvas.drawLine(m, A4_HEIGHT_PT - m, m + arm, A4_HEIGHT_PT - m, bracketPaint)

                canvas.drawLine(A4_WIDTH_PT - m - arm, A4_HEIGHT_PT - m, A4_WIDTH_PT - m, A4_HEIGHT_PT - m, bracketPaint)
                canvas.drawLine(A4_WIDTH_PT - m, A4_HEIGHT_PT - m - arm, A4_WIDTH_PT - m, A4_HEIGHT_PT - m, bracketPaint)
            }
            CoverTemplateId.MODERN_GEOMETRIC -> {
                // Sleek layered diagonal geometric polygons in top-right and bottom-left (su.edu.bd vibe)
                val primaryFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
                val softFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; alpha = 64 }
                val orangeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.orange }

                // Top-right polygons
                val trSoft = Path().apply {
                    moveTo(A4_WIDTH_PT - 185f, 0f)
                    lineTo(A4_WIDTH_PT.toFloat(), 0f)
                    lineTo(A4_WIDTH_PT.toFloat(), 148f)
                    close()
                }
                val trAccent = Path().apply {
                    moveTo(A4_WIDTH_PT - 118f, 0f)
                    lineTo(A4_WIDTH_PT.toFloat(), 0f)
                    lineTo(A4_WIDTH_PT.toFloat(), 96f)
                    close()
                }
                val trOrangeSlash = Path().apply {
                    moveTo(A4_WIDTH_PT - 142f, 0f)
                    lineTo(A4_WIDTH_PT - 126f, 0f)
                    lineTo(A4_WIDTH_PT.toFloat(), 104f)
                    lineTo(A4_WIDTH_PT.toFloat(), 116f)
                    close()
                }
                canvas.drawPath(trSoft, softFill)
                canvas.drawPath(trAccent, primaryFill)
                canvas.drawPath(trOrangeSlash, orangeFill)

                // Bottom-left matching geometric accent
                val blSoft = Path().apply {
                    moveTo(0f, A4_HEIGHT_PT - 135f)
                    lineTo(148f, A4_HEIGHT_PT.toFloat())
                    lineTo(0f, A4_HEIGHT_PT.toFloat())
                    close()
                }
                val blAccent = Path().apply {
                    moveTo(0f, A4_HEIGHT_PT - 86f)
                    lineTo(94f, A4_HEIGHT_PT.toFloat())
                    lineTo(0f, A4_HEIGHT_PT.toFloat())
                    close()
                }
                val blOrangeSlash = Path().apply {
                    moveTo(0f, A4_HEIGHT_PT - 104f)
                    lineTo(114f, A4_HEIGHT_PT.toFloat())
                    lineTo(100f, A4_HEIGHT_PT.toFloat())
                    lineTo(0f, A4_HEIGHT_PT - 92f)
                    close()
                }
                canvas.drawPath(blSoft, softFill)
                canvas.drawPath(blAccent, primaryFill)
                canvas.drawPath(blOrangeSlash, orangeFill)
            }
            CoverTemplateId.FORMAL_LAB -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    style = Paint.Style.STROKE
                    strokeWidth = 2.0f
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    alpha = 185
                    style = Paint.Style.STROKE
                    strokeWidth = 0.85f
                }
                canvas.drawRect(22f, 22f, A4_WIDTH_PT - 22f, A4_HEIGHT_PT - 22f, outer)
                canvas.drawRect(27f, 27f, A4_WIDTH_PT - 27f, A4_HEIGHT_PT - 27f, inner)
            }
            CoverTemplateId.MINIMAL_EXECUTIVE -> {
                val edgeRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.inkPrimary
                    strokeWidth = 2.5f
                }
                canvas.drawLine(42f, 28f, A4_WIDTH_PT - 42f, 28f, edgeRule)
            }
        }
    }

    private fun drawCenterWatermark(context: Context, canvas: Canvas, monochrome: Boolean) {
        val logo = loadLogoBitmap(context, useBanner = false) ?: return
        val w = 230f
        val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat()
        val h = w * ratio
        val left = (A4_WIDTH_PT - w) / 2f
        val top = A4_HEIGHT_PT * 0.44f - h / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = 15 // ~6% subtle opacity
            if (monochrome) {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                colorFilter = ColorMatrixColorFilter(cm)
            }
        }
        canvas.drawBitmap(logo, null, RectF(left, top, left + w, top + h), paint)
    }

    // --- TEMPLATE 1: CAMPUS_HERO ---
    private fun drawCampusHeroHeader(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        deptDisplay: String,
        facultyDisplay: String,
        marginX: Float,
        contentWidth: Float
    ): Float {
        val heroHeight = 224f
        val curveDepth = 26f
        val heroPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(A4_WIDTH_PT.toFloat(), 0f)
            lineTo(A4_WIDTH_PT.toFloat(), heroHeight - curveDepth)
            quadTo(A4_WIDTH_PT / 2f, heroHeight + curveDepth * 0.7f, 0f, heroHeight - curveDepth)
            close()
        }

        canvas.save()
        canvas.clipPath(heroPath)

        val campusPhoto = loadCampusPhotoBitmap(context, data)
        if (campusPhoto != null && !campusPhoto.isRecycled) {
            drawBitmapCenterCrop(
                canvas = canvas,
                bitmap = campusPhoto,
                dest = RectF(0f, 0f, A4_WIDTH_PT.toFloat(), heroHeight + curveDepth)
            )
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    A4_WIDTH_PT.toFloat(),
                    heroHeight + 10f,
                    intArrayOf(
                        Color.argb(200, 48, 32, 128),
                        Color.argb(176, 90, 36, 133),
                        Color.argb(166, 144, 32, 128)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, A4_WIDTH_PT.toFloat(), heroHeight + curveDepth, scrimPaint)
        } else {
            // Architectural gradient banner fallback (#302080 -> #5A2485 -> #902080)
            val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    A4_WIDTH_PT.toFloat(),
                    heroHeight + 12f,
                    intArrayOf(
                        0xFF302080.toInt(),
                        0xFF5A2485.toInt(),
                        0xFF902080.toInt()
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, A4_WIDTH_PT.toFloat(), heroHeight + curveDepth, gradPaint)

            // Crisp architectural glass facets & orange sun glow lines
            val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = 20
            }
            val facet1 = Path().apply {
                moveTo(350f, 0f)
                lineTo(A4_WIDTH_PT.toFloat(), 0f)
                lineTo(A4_WIDTH_PT.toFloat(), heroHeight)
                lineTo(255f, heroHeight)
                close()
            }
            val facet2 = Path().apply {
                moveTo(0f, 0f)
                lineTo(155f, 0f)
                lineTo(75f, heroHeight)
                lineTo(0f, heroHeight)
                close()
            }
            canvas.drawPath(facet1, glassPaint)
            canvas.drawPath(facet2, glassPaint)

            val orangeBeam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.orange
                alpha = 65
                strokeWidth = 3f
            }
            canvas.drawLine(345f, 0f, 245f, heroHeight, orangeBeam)
        }
        canvas.restore()

        // Orange highlight curve along the bottom edge of hero
        val curveStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.orange
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        val curveEdgePath = Path().apply {
            moveTo(0f, heroHeight - curveDepth)
            quadTo(A4_WIDTH_PT / 2f, heroHeight + curveDepth * 0.7f, A4_WIDTH_PT.toFloat(), heroHeight - curveDepth)
        }
        canvas.drawPath(curveEdgePath, curveStroke)

        // Crisp white hero typography
        val uniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(232, 255, 255, 255)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val deptWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var ty = 34f
        ty = drawStaticText(
            canvas,
            "SONARGAON UNIVERSITY",
            uniPaint,
            marginX,
            ty,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        ) + 3f
        ty = drawStaticText(
            canvas,
            "\"${SuCatalog.UNIVERSITY_TAGLINE}\"",
            tagPaint,
            marginX,
            ty,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        ) + 8f

        if (facultyDisplay.isNotBlank()) {
            val facPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.4f
                letterSpacing = 0.06f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val facUpper = facultyDisplay.uppercase(Locale.ENGLISH)
            val facL = buildLayout(facUpper, facPaint, contentWidth - 40f, Layout.Alignment.ALIGN_CENTER)
            val pillW = (maxLineWidth(facL) + 28f).coerceAtMost(contentWidth)
            val pillH = facL.height + 9f
            val pillL = (A4_WIDTH_PT - pillW) / 2f
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(58, 255, 255, 255)
            }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            val rect = RectF(pillL, ty, pillL + pillW, ty + pillH)
            canvas.drawRoundRect(rect, 50f, 50f, pillFill)
            canvas.drawRoundRect(rect, 50f, 50f, pillStroke)
            drawStaticLayoutAt(canvas, facL, marginX + 20f, ty + 4.5f)
            ty += pillH + 7f
        }

        drawStaticText(
            canvas,
            deptDisplay,
            deptWhitePaint,
            marginX,
            ty,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        )

        // Overlapping Medallion (88pt diameter) or Banner Pill on the bottom curve
        val medallionCenterY = heroHeight + 6f
        if (data.showLogo) {
            if (data.useBannerHeader) {
                val banner = loadLogoBitmap(context, useBanner = true)
                if (banner != null) {
                    val bW = 288f
                    val bH = bW * (banner.height.toFloat() / banner.width.coerceAtLeast(1).toFloat())
                    val pillW = bW + 24f
                    val pillH = bH + 14f
                    val pillX = (A4_WIDTH_PT - pillW) / 2f
                    val pillY = medallionCenterY - pillH / 2f
                    drawSoftShadowRoundRect(canvas, RectF(pillX, pillY, pillX + pillW, pillY + pillH), 14f)
                    val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                    val ringStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = p.orange
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f
                    }
                    val rect = RectF(pillX, pillY, pillX + pillW, pillY + pillH)
                    canvas.drawRoundRect(rect, 14f, 14f, whiteFill)
                    canvas.drawRoundRect(rect, 14f, 14f, ringStroke)
                    val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(banner, null, RectF(pillX + 12f, pillY + 7f, pillX + 12f + bW, pillY + 7f + bH), bp)
                    return pillY + pillH + 14f
                }
            } else {
                val crest = loadLogoBitmap(context, useBanner = false)
                val diameter = 88f
                val radius = diameter / 2f
                val cx = A4_WIDTH_PT / 2f
                // Subtle drop shadow circle
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(38, 16, 18, 36)
                }
                canvas.drawCircle(cx, medallionCenterY + 3f, radius + 1.5f, shadowPaint)

                val circleWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
                val orangeInnerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.orange
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                canvas.drawCircle(cx, medallionCenterY, radius, circleWhite)
                canvas.drawCircle(cx, medallionCenterY, radius, outerRing)
                canvas.drawCircle(cx, medallionCenterY, radius - 3.5f, orangeInnerRing)

                if (crest != null) {
                    val innerMaxH = 62f
                    val ratio = crest.width.toFloat() / crest.height.coerceAtLeast(1).toFloat()
                    val cW = innerMaxH * ratio
                    val left = cx - cW / 2f
                    val top = medallionCenterY - innerMaxH / 2f
                    val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(crest, null, RectF(left, top, left + cW, top + innerMaxH), bp)
                }
                return medallionCenterY + radius + 14f
            }
        }
        return heroHeight + 22f
    }

    private fun drawCampusHeroCenter(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float
    ): Float {
        var cy = drawGradientPillBadge(
            canvas = canvas,
            text = data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH),
            p = p,
            x = x,
            y = y,
            width = width,
            centered = true
        ) + 14f

        val topicEndY = drawCenteredTopicBlock(
            canvas = canvas,
            topic = data.topicTitle,
            p = p,
            x = x,
            y = cy,
            width = width,
            maxTopicHeight = (maxHeight - (cy - y) - 96f).coerceAtLeast(36f),
            initialSize = 15.5f
        )
        cy = topicEndY + 12f

        return drawCourseDetailsAccentCard(
            canvas = canvas,
            data = data,
            p = p,
            x = x,
            y = cy,
            width = width,
            stripeColor = p.orange,
            centered = false
        )
    }

    // --- TEMPLATE 2: HERITAGE_CREST ---
    private fun drawHeritageHeader(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        deptDisplay: String,
        facultyDisplay: String,
        marginX: Float,
        contentWidth: Float
    ): Float {
        var cy = 48f
        if (data.showLogo) {
            val logo = loadLogoBitmap(context, data.useBannerHeader)
            if (logo != null) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                if (data.useBannerHeader) {
                    val bW = contentWidth.coerceAtMost(360f)
                    val bH = bW * (logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat())
                    val left = (A4_WIDTH_PT - bW) / 2f
                    canvas.drawBitmap(logo, null, RectF(left, cy, left + bW, cy + bH), bp)
                    cy += bH + 8f
                } else {
                    val cH = 74f
                    val cW = cH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
                    val left = (A4_WIDTH_PT - cW) / 2f
                    canvas.drawBitmap(logo, null, RectF(left, cy, left + cW, cy + cH), bp)
                    cy += cH + 8f
                }
            }
        }

        val uniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            textSize = if (data.useBannerHeader && data.showLogo) 13.5f else 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.03f
        }
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val deptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val facPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        if (!(data.useBannerHeader && data.showLogo)) {
            cy = drawStaticText(
                canvas,
                SuCatalog.UNIVERSITY_NAME.uppercase(Locale.ENGLISH),
                uniPaint,
                marginX,
                cy,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            ) + 3f
        }
        cy = drawStaticText(
            canvas,
            "\"${SuCatalog.UNIVERSITY_TAGLINE}\"",
            tagPaint,
            marginX,
            cy,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        ) + 7f
        cy = drawStaticText(
            canvas,
            deptDisplay,
            deptPaint,
            marginX,
            cy,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        ) + 2f
        if (facultyDisplay.isNotBlank()) {
            cy = drawStaticText(
                canvas,
                facultyDisplay,
                facPaint,
                marginX,
                cy,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            ) + 8f
        }

        // Centered ornamental divider with orange diamond accent
        val midX = A4_WIDTH_PT / 2f
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            alpha = 120
            strokeWidth = 1f
        }
        canvas.drawLine(marginX + 36f, cy + 4f, midX - 12f, cy + 4f, lineP)
        canvas.drawLine(midX + 12f, cy + 4f, A4_WIDTH_PT - marginX - 36f, cy + 4f, lineP)
        val diamond = Path().apply {
            moveTo(midX, cy)
            lineTo(midX + 4.5f, cy + 4f)
            lineTo(midX, cy + 8f)
            lineTo(midX - 4.5f, cy + 4f)
            close()
        }
        canvas.drawPath(diamond, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.orange })
        return cy + 18f
    }

    private fun drawHeritageCenter(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float
    ): Float {
        var cy = drawGradientPillBadge(
            canvas = canvas,
            text = data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH),
            p = p,
            x = x,
            y = y,
            width = width,
            centered = true
        ) + 14f

        // Elevated Topic Showcase Card
        val topicStr = data.topicTitle.trim().ifBlank { "Topic / Assignment Title" }
        val innerW = (width - 36f).coerceAtLeast(100f)
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.orange
            textSize = 8.8f
            letterSpacing = 0.1f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var topicSize = 15.2f
        lateinit var topicL: StaticLayout
        val maxTopicH = (maxHeight - (cy - y) - 102f).coerceAtLeast(40f)
        while (topicSize >= 10.5f) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.accent
                textSize = topicSize
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            topicL = buildLayout(topicStr, tp, innerW, Layout.Alignment.ALIGN_CENTER, 1.25f)
            if (topicL.height + 36f <= maxTopicH) break
            topicSize -= 1f
        }
        val showcaseH = 38f + topicL.height
        val cardRect = RectF(x, cy, x + width, cy + showcaseH)
        drawSoftShadowRoundRect(canvas, cardRect, 10f)
        canvas.drawRoundRect(cardRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.softFill })
        canvas.drawRoundRect(
            cardRect,
            10f,
            10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.accent
                alpha = 95
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
        )
        drawStaticText(canvas, "TOPIC / TITLE", labelPaint, x + 18f, cy + 12f, innerW, Layout.Alignment.ALIGN_CENTER)
        drawStaticLayoutAt(canvas, topicL, x + 18f, cy + 27f)
        cy += showcaseH + 12f

        return drawCourseDetailsAccentCard(
            canvas = canvas,
            data = data,
            p = p,
            x = x,
            y = cy,
            width = width,
            stripeColor = p.accent,
            centered = false
        )
    }

    // --- TEMPLATE 3: MODERN_GEOMETRIC ---
    private fun drawModernGeometricHeader(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        deptDisplay: String,
        facultyDisplay: String,
        marginX: Float,
        contentWidth: Float
    ): Float {
        var cy = 40f
        if (data.showLogo) {
            val logo = loadLogoBitmap(context, data.useBannerHeader)
            if (logo != null) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                if (data.useBannerHeader) {
                    val bW = (contentWidth * 0.72f).coerceAtMost(330f)
                    val bH = bW * (logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat())
                    canvas.drawBitmap(logo, null, RectF(marginX, cy, marginX + bW, cy + bH), bp)
                    cy += bH + 10f
                } else {
                    val cH = 60f
                    val cW = cH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
                    canvas.drawBitmap(logo, null, RectF(marginX, cy, marginX + cW, cy + cH), bp)
                    val uniP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = p.accent
                        textSize = 18f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    val tagP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = p.inkSecondary
                        textSize = 9.2f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                    }
                    val textX = marginX + cW + 12f
                    val textW = (contentWidth - cW - 110f).coerceAtLeast(120f)
                    val endU = drawStaticText(canvas, "SONARGAON UNIVERSITY", uniP, textX, cy + 8f, textW)
                    drawStaticText(canvas, SuCatalog.UNIVERSITY_TAGLINE, tagP, textX, endU + 3f, textW)
                    cy += maxOf(cH, 54f) + 10f
                }
            }
        }

        if (!(data.showLogo && !data.useBannerHeader)) {
            if (!data.showLogo) {
                val uniP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent
                    textSize = 20f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                cy = drawStaticText(canvas, SuCatalog.UNIVERSITY_NAME.uppercase(Locale.ENGLISH), uniP, marginX, cy, contentWidth - 95f) + 4f
            }
        }

        val deptP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 11.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        cy = drawStaticText(canvas, deptDisplay, deptP, marginX, cy, contentWidth - 70f) + 2f
        if (facultyDisplay.isNotBlank()) {
            val facP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkSecondary
                textSize = 9.2f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            cy = drawStaticText(canvas, facultyDisplay, facP, marginX, cy, contentWidth - 70f) + 6f
        }
        return cy + 12f
    }

    private fun drawModernGeometricCenter(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float
    ): Float {
        // Editorial tracked uppercase Document Type + dual orange/accent underline
        val docP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            textSize = 12f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var cy = drawStaticText(
            canvas,
            data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH),
            docP,
            x,
            y,
            width,
            Layout.Alignment.ALIGN_NORMAL
        ) + 5f

        canvas.drawRect(x, cy, x + 56f, cy + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.orange })
        canvas.drawRect(x + 60f, cy, x + 132f, cy + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
        cy += 16f

        // Large Bold Left-Aligned Topic Headline
        val topicStr = data.topicTitle.trim().ifBlank { "Assignment Topic / Title" }
        val maxTopicH = (maxHeight - (cy - y) - 90f).coerceAtLeast(36f)
        var tSize = 18f
        lateinit var topicL: StaticLayout
        while (tSize >= 11.5f) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkPrimary
                textSize = tSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            topicL = buildLayout(topicStr, tp, width, Layout.Alignment.ALIGN_NORMAL, 1.2f)
            if (topicL.height <= maxTopicH) break
            tSize -= 1f
        }
        drawStaticLayoutAt(canvas, topicL, x, cy)
        cy += topicL.height + 14f

        // Structured Pill Chips for Course Code & Semester & Submission Date
        val chipRowY = cy
        val chips = buildList {
            data.courseCode.trim().takeIf { it.isNotBlank() }?.let {
                add(it.uppercase(Locale.ENGLISH) to true)
            }
            data.semester.trim().takeIf { it.isNotBlank() }?.let {
                add(it to false)
            }
            add(formatDate(data.submissionDate) to false)
        }
        val chipTextP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var cx = x
        var rowEndY = chipRowY + 24f
        chips.forEach { (txt, isPrimary) ->
            val tw = chipTextP.measureText(txt)
            val cw = tw + 20f
            if (cx + cw > x + width) {
                cx = x
                cy += 27f
                rowEndY = cy + 24f
            }
            chipTextP.color = if (isPrimary) Color.WHITE else p.accent
            val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isPrimary) p.accent else p.headerBandFill
            }
            val rect = RectF(cx, cy, cx + cw, cy + 21f)
            canvas.drawRoundRect(rect, 50f, 50f, fillP)
            canvas.drawText(txt, cx + 10f, cy + 14f, chipTextP)
            cx += cw + 8f
        }
        cy = rowEndY + 10f

        // Borderless tinted Course Title strip with crisp left accent bar
        val courseTitle = data.courseTitle.trim().ifBlank { "Course Title" }
        val ctLabelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.6f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val ctValP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val ctValL = buildLayout(courseTitle, ctValP, (width - 28f).coerceAtLeast(100f))
        val stripH = 26f + ctValL.height
        canvas.drawRoundRect(
            RectF(x, cy, x + width, cy + stripH),
            6f,
            6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.softFill }
        )
        canvas.drawRoundRect(
            RectF(x, cy, x + 4f, cy + stripH),
            3f,
            3f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.orange }
        )
        drawStaticText(canvas, "COURSE TITLE", ctLabelP, x + 14f, cy + 7f, width - 24f)
        drawStaticLayoutAt(canvas, ctValL, x + 14f, cy + 19f)
        return cy + stripH
    }

    // --- TEMPLATE 4: FORMAL_LAB ---
    private fun drawFormalLabHeader(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        deptDisplay: String,
        facultyDisplay: String,
        marginX: Float,
        contentWidth: Float
    ): Float {
        // Top tinted academic header strip inside double-rule frame
        val stripRect = RectF(27f, 27f, A4_WIDTH_PT - 27f, 136f)
        canvas.drawRect(stripRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.softFill })
        canvas.drawLine(
            27f,
            136f,
            A4_WIDTH_PT - 27f,
            136f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 1.2f }
        )
        canvas.drawLine(
            27f,
            138.5f,
            A4_WIDTH_PT - 27f,
            138.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.orange; strokeWidth = 1.4f }
        )

        var textX = marginX
        var textW = contentWidth
        if (data.showLogo) {
            val logo = loadLogoBitmap(context, data.useBannerHeader)
            if (logo != null) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                if (data.useBannerHeader) {
                    val bW = contentWidth.coerceAtMost(320f)
                    val bH = bW * (logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat())
                    val lx = (A4_WIDTH_PT - bW) / 2f
                    canvas.drawBitmap(logo, null, RectF(lx, 36f, lx + bW, 36f + bH), bp)
                    val deptP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = p.inkPrimary
                        textSize = 11.2f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    drawStaticText(canvas, deptDisplay, deptP, marginX, 36f + bH + 8f, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    return 152f
                } else {
                    val cH = 66f
                    val cW = cH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
                    canvas.drawBitmap(logo, null, RectF(marginX, 46f, marginX + cW, 46f + cH), bp)
                    textX = marginX + cW + 14f
                    textW = (contentWidth - cW - 14f).coerceAtLeast(120f)
                }
            }
        }

        val uniP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            textSize = 17f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tagP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val deptP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 11.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val facP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        var ty = 44f
        ty = drawStaticText(canvas, SuCatalog.UNIVERSITY_NAME.uppercase(Locale.ENGLISH), uniP, textX, ty, textW) + 2f
        ty = drawStaticText(canvas, "\"${SuCatalog.UNIVERSITY_TAGLINE}\"", tagP, textX, ty, textW) + 5f
        ty = drawStaticText(canvas, deptDisplay, deptP, textX, ty, textW) + 2f
        if (facultyDisplay.isNotBlank()) {
            drawStaticText(canvas, facultyDisplay, facP, textX, ty, textW)
        }
        return 152f
    }

    private fun drawFormalLabCenter(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float
    ): Float {
        var cy = drawGradientPillBadge(
            canvas = canvas,
            text = data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH),
            p = p,
            x = x,
            y = y,
            width = width,
            centered = true
        ) + 14f

        // Structured Key-Value Bordered Table for Course Code, Title, Experiment/Topic, Semester, Submission Date
        val labelColW = 136f
        val valueColW = (width - labelColW).coerceAtLeast(160f)
        val lblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }

        val rows = buildList {
            add(Triple("Course Code", data.courseCode.trim().uppercase(Locale.ENGLISH).ifBlank { "—" }, false))
            add(Triple("Course Title", data.courseTitle.trim().ifBlank { "—" }, false))
            add(Triple("Topic / Experiment", data.topicTitle.trim().ifBlank { "—" }, true))
            add(Triple("Semester", data.semester.ifBlank { "—" }, false))
            add(Triple("Submission Date", formatDate(data.submissionDate), false))
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            alpha = 130
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val altFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.softFill }
        val keyColFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.headerBandFill }

        val tableTop = cy
        var rowY = tableTop
        val padV = 7.5f
        val padH = 10f
        rows.forEachIndexed { idx, (k, v, bold) ->
            val vp = if (bold) valBoldPaint else valPaint
            val kl = buildLayout(k, lblPaint, labelColW - padH * 2f)
            val vl = buildLayout(v, vp, valueColW - padH * 2f, lineMult = 1.18f)
            val rowH = maxOf(kl.height, vl.height) + padV * 2f
            if (rowY + rowH > y + maxHeight) return@forEachIndexed

            canvas.drawRect(x, rowY, x + labelColW, rowY + rowH, keyColFill)
            if (idx % 2 == 1) {
                canvas.drawRect(x + labelColW, rowY, x + width, rowY + rowH, altFill)
            }
            canvas.drawLine(x, rowY, x + width, rowY, borderPaint)

            drawStaticLayoutAt(canvas, kl, x + padH, rowY + padV)
            drawStaticLayoutAt(canvas, vl, x + labelColW + padH, rowY + padV)
            rowY += rowH
        }
        canvas.drawRect(x, tableTop, x + width, rowY, borderPaint)
        canvas.drawLine(x + labelColW, tableTop, x + labelColW, rowY, borderPaint)
        return rowY
    }

    // --- TEMPLATE 5: MINIMAL_EXECUTIVE ---
    private fun drawMinimalExecutiveHeader(
        context: Context,
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        deptDisplay: String,
        facultyDisplay: String,
        marginX: Float,
        contentWidth: Float
    ): Float {
        var cy = 44f
        if (data.showLogo) {
            val logo = loadLogoBitmap(context, data.useBannerHeader)
            if (logo != null) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    val cm = ColorMatrix().apply { setSaturation(0f) }
                    colorFilter = ColorMatrixColorFilter(cm)
                }
                if (data.useBannerHeader) {
                    val bW = contentWidth.coerceAtMost(340f)
                    val bH = bW * (logo.height.toFloat() / logo.width.coerceAtLeast(1).toFloat())
                    val left = (A4_WIDTH_PT - bW) / 2f
                    canvas.drawBitmap(logo, null, RectF(left, cy, left + bW, cy + bH), bp)
                    cy += bH + 8f
                } else {
                    val cH = 66f
                    val cW = cH * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
                    val left = (A4_WIDTH_PT - cW) / 2f
                    canvas.drawBitmap(logo, null, RectF(left, cy, left + cW, cy + cH), bp)
                    cy += cH + 8f
                }
            }
        }

        val uniP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = if (data.useBannerHeader && data.showLogo) 13.5f else 19f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        val tagP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val deptP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 11.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        if (!(data.useBannerHeader && data.showLogo)) {
            cy = drawStaticText(canvas, SuCatalog.UNIVERSITY_NAME.uppercase(Locale.ENGLISH), uniP, marginX, cy, contentWidth, Layout.Alignment.ALIGN_CENTER) + 3f
        }
        cy = drawStaticText(canvas, "\"${SuCatalog.UNIVERSITY_TAGLINE}\"", tagP, marginX, cy, contentWidth, Layout.Alignment.ALIGN_CENTER) + 7f
        cy = drawStaticText(canvas, deptDisplay, deptP, marginX, cy, contentWidth, Layout.Alignment.ALIGN_CENTER) + 2f
        if (facultyDisplay.isNotBlank()) {
            val facP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkSecondary
                textSize = 8.8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            cy = drawStaticText(canvas, facultyDisplay, facP, marginX, cy, contentWidth, Layout.Alignment.ALIGN_CENTER) + 8f
        }

        // Thick + thin editorial rule
        val thickP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkPrimary; strokeWidth = 1.6f }
        val thinP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkSecondary; strokeWidth = 0.5f }
        canvas.drawLine(marginX, cy + 2f, A4_WIDTH_PT - marginX, cy + 2f, thickP)
        canvas.drawLine(marginX, cy + 5.5f, A4_WIDTH_PT - marginX, cy + 5.5f, thinP)
        return cy + 18f
    }

    private fun drawMinimalExecutiveCenter(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxHeight: Float
    ): Float {
        // Solid crisp #111111 black pill tag with pure white uppercase text
        val badgeText = data.resolvedDocumentTypeTitle.uppercase(Locale.ENGLISH)
        val badgeTP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bLayout = buildLayout(badgeText, badgeTP, width - 48f, Layout.Alignment.ALIGN_CENTER)
        val pillW = (maxLineWidth(bLayout) + 36f).coerceIn(130f, width)
        val pillH = bLayout.height + 12f
        val pillX = (A4_WIDTH_PT - pillW) / 2f
        canvas.drawRoundRect(
            RectF(pillX, y, pillX + pillW, y + pillH),
            50f,
            50f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkPrimary }
        )
        drawStaticLayoutAt(canvas, bLayout, x + 24f, y + 6f)
        var cy = y + pillH + 16f

        cy = drawCenteredTopicBlock(
            canvas = canvas,
            topic = data.topicTitle,
            p = p,
            x = x,
            y = cy,
            width = width,
            maxTopicHeight = (maxHeight - (cy - y) - 96f).coerceAtLeast(36f),
            initialSize = 15.8f
        ) + 14f

        // Tabular editorial metadata block (no heavy color fills)
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.hairline
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val boldRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            strokeWidth = 1.2f
        }
        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.8f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 10.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val codeText = data.courseCode.trim().uppercase(Locale.ENGLISH).ifBlank { "—" }
        val courseTitle = data.courseTitle.trim().ifBlank { "Course Title" }
        val courseFull = if (codeText == "—") courseTitle else "$codeText — $courseTitle"
        val courseL = buildLayout(courseFull, valP, width - 28f, Layout.Alignment.ALIGN_CENTER)
        val metaText = "Semester: ${data.semester.ifBlank { "—" }}   ·   Date: ${formatDate(data.submissionDate)}"
        val metaP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val metaL = buildLayout(metaText, metaP, width - 28f, Layout.Alignment.ALIGN_CENTER)
        val blockH = 22f + courseL.height + 10f + metaL.height + 14f

        canvas.drawLine(x, cy, x + width, cy, boldRule)
        canvas.drawRect(x, cy, x + width, cy + blockH, borderP)
        drawStaticText(canvas, "COURSE & SUBMISSION", lblP, x + 14f, cy + 8f, width - 28f, Layout.Alignment.ALIGN_CENTER)
        drawStaticLayoutAt(canvas, courseL, x + 14f, cy + 21f)
        drawStaticLayoutAt(canvas, metaL, x + 14f, cy + 21f + courseL.height + 8f)
        return cy + blockH
    }

    // --- SHARED DESIGN HELPERS ---
    private fun drawGradientPillBadge(
        canvas: Canvas,
        text: String,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        centered: Boolean
    ): Float {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.6f
            letterSpacing = 0.1f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val layout = buildLayout(
            text = text,
            paint = textPaint,
            width = (width - 40f).coerceAtLeast(100f),
            alignment = if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        )
        val pillW = (maxLineWidth(layout) + 42f).coerceIn(148f, width)
        val pillH = layout.height + 14f
        val pillLeft = if (centered) (A4_WIDTH_PT - pillW) / 2f else x
        val pillRect = RectF(pillLeft, y, pillLeft + pillW, y + pillH)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left,
                pillRect.top,
                pillRect.right,
                pillRect.bottom,
                p.accent,
                p.gradientEnd,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(pillRect, 50f, 50f, pillPaint)
        drawStaticLayoutAt(canvas, layout, x + 20f, y + 7f)
        return y + pillH
    }

    private fun drawCenteredTopicBlock(
        canvas: Canvas,
        topic: String,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        maxTopicHeight: Float,
        initialSize: Float
    ): Float {
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.8f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var cy = drawStaticText(
            canvas,
            "TOPIC / ASSIGNMENT TITLE",
            labelPaint,
            x,
            y,
            width,
            Layout.Alignment.ALIGN_CENTER
        ) + 5f

        val topicText = topic.trim().ifBlank { "Topic / Assignment Title" }
        var size = initialSize
        lateinit var layout: StaticLayout
        while (size >= 10.5f) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkPrimary
                textSize = size
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            layout = buildLayout(topicText, tp, width - 16f, Layout.Alignment.ALIGN_CENTER, 1.24f)
            if (layout.height <= maxTopicHeight) break
            size -= 1f
        }
        drawStaticLayoutAt(canvas, layout, x + 8f, cy)
        return cy + layout.height
    }

    private fun drawCourseDetailsAccentCard(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        stripeColor: Int,
        centered: Boolean
    ): Float {
        val padX = 16f
        val innerW = (width - padX * 2f).coerceAtLeast(100f)
        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.6f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 11.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val align = if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val codeStr = data.courseCode.trim().uppercase(Locale.ENGLISH)
        val titleStr = data.courseTitle.trim()
        val courseHeading = when {
            codeStr.isNotEmpty() && titleStr.isNotEmpty() -> "$codeStr — $titleStr"
            codeStr.isNotEmpty() -> codeStr
            titleStr.isNotEmpty() -> titleStr
            else -> "Course Code & Course Title"
        }
        val courseL = buildLayout(courseHeading, valP, innerW, align, 1.2f)
        val metaText = "Semester: ${data.semester.ifBlank { "—" }}   ·   Submission Date: ${formatDate(data.submissionDate)}"
        val metaL = buildLayout(metaText, subP, innerW, align, 1.15f)

        val cardH = 12f + 13f + courseL.height + 8f + metaL.height + 12f
        val rect = RectF(x, y, x + width, y + cardH)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardFill })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.hairline
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
        )
        canvas.drawRoundRect(
            RectF(x, y, x + 4.5f, y + cardH),
            4f,
            4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stripeColor }
        )

        var cy = y + 12f
        cy = drawStaticText(canvas, "COURSE DETAILS", lblP, x + padX, cy, innerW, align) + 2f
        drawStaticLayoutAt(canvas, courseL, x + padX, cy)
        cy += courseL.height + 7f
        drawStaticLayoutAt(canvas, metaL, x + padX, cy)
        return y + cardH
    }

    private fun measureSubmissionBlockHeight(
        data: CoverPageData,
        teacherDeptDisplay: String,
        studentDeptDisplay: String,
        contentWidth: Float
    ): Float {
        val groupActive = data.isGroupAssignment && data.students.size > 1
        val dummyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.9f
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
            val teacherBodyL = buildLayout(teacherLines, dummyTextPaint, innerW, lineMult = 1.24f)
            val studentNameL = buildLayout(
                student.studentName.trim().ifBlank { "Student Full Name" },
                boldPaint,
                innerW
            )
            val studentBodyL = buildLayout(studentLines, dummyTextPaint, innerW, lineMult = 1.24f)

            val leftH = 34f + teacherNameL.height + 4f + teacherBodyL.height + 12f
            val rightH = 34f + studentNameL.height + 4f + studentBodyL.height + 12f
            return maxOf(leftH, rightH, 124f)
        }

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
        val teacherSummaryL = buildLayout(teacherSummary, dummyTextPaint, innerFullW, lineMult = 1.18f)
        val submittedToH = 29f + teacherSummaryL.height + 10f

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
            val minRowH = (tableFont * 1.38f + cellPadV * 2f)
            tableBodyH += maxOf(nameL.height + cellPadV * 2f, minRowH)
        }
        val tableH = 24f + 21f + tableBodyH + 4f
        return submittedToH + 8f + tableH
    }

    private fun drawSubmissionSection(
        canvas: Canvas,
        data: CoverPageData,
        p: BrandPalette,
        teacherDeptDisplay: String,
        studentDeptDisplay: String,
        x: Float,
        y: Float,
        width: Float
    ) {
        val groupActive = data.isGroupAssignment && data.students.size > 1
        val headerLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) p.inkPrimary else p.accent
            textSize = 9.4f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkPrimary
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) p.hairline else p.accent
            alpha = if (p.isMonochrome) 255 else 100
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) Color.WHITE else p.cardFill
            style = Paint.Style.FILL
        }
        val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.headerBandFill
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
                lineMult = 1.24f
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
                lineMult = 1.24f
            )

            val leftH = 34f + teacherNameL.height + 4f + teacherBodyL.height + 12f
            val rightH = 34f + studentNameL.height + 4f + studentBodyL.height + 12f
            val boxH = maxOf(leftH, rightH, 124f)

            val cards = listOf(
                Triple(leftX, "SUBMITTED TO", p.accent),
                Triple(rightX, "SUBMITTED BY", if (p.isMonochrome) p.inkPrimary else p.orange)
            )
            cards.forEach { (boxX, heading, stripCol) ->
                val rect = RectF(boxX, y, boxX + colWidth, y + boxH)
                if (data.templateId == CoverTemplateId.MINIMAL_EXECUTIVE) {
                    canvas.drawLine(
                        boxX,
                        y,
                        boxX + colWidth,
                        y,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkPrimary; strokeWidth = 1.2f }
                    )
                    canvas.drawRect(rect, cardBorderPaint)
                    canvas.drawLine(
                        boxX,
                        y + 24f,
                        boxX + colWidth,
                        y + 24f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hairline; strokeWidth = 0.8f }
                    )
                } else {
                    if (data.templateId == CoverTemplateId.HERITAGE_CREST ||
                        data.templateId == CoverTemplateId.CAMPUS_HERO
                    ) {
                        drawSoftShadowRoundRect(canvas, rect, 8f)
                    }
                    canvas.drawRoundRect(rect, 8f, 8f, cardFillPaint)
                    canvas.drawRoundRect(RectF(boxX, y, boxX + colWidth, y + 25f), 8f, 8f, headerFillPaint)
                    canvas.drawRoundRect(rect, 8f, 8f, cardBorderPaint)
                    if (data.templateId == CoverTemplateId.HERITAGE_CREST ||
                        data.templateId == CoverTemplateId.CAMPUS_HERO
                    ) {
                        canvas.drawRoundRect(
                            RectF(boxX, y, boxX + colWidth, y + 3f),
                            4f,
                            4f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stripCol }
                        )
                    }
                }
                drawStaticText(canvas, heading, headerLabelPaint, boxX + 12f, y + 6.5f, innerW)
            }

            // Left Content (Teacher)
            var ty = y + 33f
            drawStaticLayoutAt(canvas, teacherNameL, leftX + 12f, ty)
            ty += teacherNameL.height + 4f
            drawStaticLayoutAt(canvas, teacherBodyL, leftX + 12f, ty)

            // Right Content (Student)
            var sy = y + 33f
            drawStaticLayoutAt(canvas, studentNameL, rightX + 12f, sy)
            sy += studentNameL.height + 4f
            drawStaticLayoutAt(canvas, studentBodyL, rightX + 12f, sy)
        } else {
            // Group Assignment: Submitted To Header Card + Bordered 4-column Student Table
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
            val teacherL = buildLayout(teacherLine, bodyPaint, innerFullW, lineMult = 1.18f)
            val submittedToH = 29f + teacherL.height + 10f

            val toRect = RectF(x, y, x + width, y + submittedToH)
            if (!p.isMonochrome) {
                canvas.drawRoundRect(toRect, 7f, 7f, cardFillPaint)
                canvas.drawRoundRect(RectF(x, y, x + width, y + 22f), 7f, 7f, headerFillPaint)
            } else {
                canvas.drawLine(x, y + 22f, x + width, y + 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hairline; strokeWidth = 0.8f })
            }
            canvas.drawRoundRect(toRect, 7f, 7f, cardBorderPaint)
            drawStaticText(canvas, "SUBMITTED TO", headerLabelPaint, x + 12f, y + 5.5f, innerFullW)
            drawStaticLayoutAt(canvas, teacherL, x + 12f, y + 27.5f)

            val tableTop = y + submittedToH + 8f
            val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkSecondary
                textSize = 8.6f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            drawStaticText(
                canvas,
                "SUBMITTED BY (GROUP MEMBERS)",
                headerLabelPaint,
                x,
                tableTop,
                width * 0.54f
            )
            drawStaticText(
                canvas,
                studentDeptDisplay,
                subHeaderPaint,
                x,
                tableTop + 0.5f,
                width,
                Layout.Alignment.ALIGN_OPPOSITE
            )

            val rows = data.students
            val tableFont = groupFontSizeFor(rows.size)
            val cellPadV = groupCellPaddingFor(rows.size)
            val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = tableFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.inkPrimary
                textSize = tableFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }

            val (colSlW, colNameW, colIdW, colBatchW) = groupColumnWidths(width)
            val colHeaderY = tableTop + 17f
            val colHeaderH = 21f

            val tableStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (p.isMonochrome) p.inkPrimary else p.accent
                alpha = if (p.isMonochrome) 200 else 145
                style = Paint.Style.STROKE
                strokeWidth = 0.85f
            }
            val altRowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (p.isMonochrome) Color.rgb(248, 248, 248) else p.softFill
                style = Paint.Style.FILL
            }
            val headerRowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (p.isMonochrome) p.inkPrimary else p.accent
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
                val minRowH = (tableFont * 1.38f + cellPadV * 2f)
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

            canvas.drawRect(x, colHeaderY, x + width, rowY, tableStroke)
            val c1 = x + colSlW
            val c2 = c1 + colNameW
            val c3 = c2 + colIdW
            listOf(c1, c2, c3).forEach { cx ->
                canvas.drawLine(cx, colHeaderY, cx, rowY, tableStroke)
            }
        }
    }

    private fun drawSignatureAndRemarksRow(
        canvas: Canvas,
        p: BrandPalette,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val gap = 10f
        val boxW = (width - gap * 2f) / 3f
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) p.inkSecondary else p.accent
            alpha = if (p.isMonochrome) 180 else 120
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) Color.WHITE else p.softFill
            style = Paint.Style.FILL
        }
        val sigLineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.hairline
            strokeWidth = 0.8f
        }
        val labelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.0f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val labels = listOf("Student's Signature", "Instructor's Signature", "Marks / Remarks")
        labels.forEachIndexed { idx, lbl ->
            val bx = x + idx * (boxW + gap)
            val rect = RectF(bx, y, bx + boxW, y + height)
            if (!p.isMonochrome) {
                canvas.drawRoundRect(rect, 6f, 6f, fillP)
            }
            canvas.drawRoundRect(rect, 6f, 6f, borderP)
            if (idx < 2) {
                canvas.drawLine(bx + 12f, y + height - 15f, bx + boxW - 12f, y + height - 15f, sigLineP)
            }
            val l = buildLayout(lbl, labelP, boxW - 10f, Layout.Alignment.ALIGN_CENTER)
            drawStaticLayoutAt(canvas, l, bx + 5f, y + height - 13f)
        }
    }

    private fun drawCampusFooter(
        canvas: Canvas,
        campus: String,
        p: BrandPalette,
        templateId: CoverTemplateId,
        x: Float,
        y: Float,
        width: Float
    ) {
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (templateId == CoverTemplateId.MINIMAL_EXECUTIVE) p.inkPrimary else p.hairline
            strokeWidth = if (templateId == CoverTemplateId.MINIMAL_EXECUTIVE) 0.9f else 0.8f
        }
        canvas.drawLine(x, y, x + width, y, rulePaint)

        val campusName = campus.ifBlank { SuCatalog.CAMPUSES.first() }
        val exactAddress = SuCatalog.campusAddressFor(campusName)

        val campusPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isMonochrome) p.inkPrimary else p.accent
            textSize = 8.9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val addressPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.inkSecondary
            textSize = 8.1f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val nextY = drawStaticText(
            canvas,
            campusName,
            campusPaint,
            x,
            y + 5.5f,
            width,
            Layout.Alignment.ALIGN_CENTER
        )
        drawStaticText(
            canvas,
            exactAddress,
            addressPaint,
            x,
            nextY + 2f,
            width,
            Layout.Alignment.ALIGN_CENTER
        )
    }

    private fun drawSoftShadowRoundRect(canvas: Canvas, rect: RectF, radius: Float) {
        val shadowRect = RectF(rect.left, rect.top + 2f, rect.right, rect.bottom + 3f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, 22, 24, 48)
        }
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
        val bw = bitmap.width.coerceAtLeast(1).toFloat()
        val bh = bitmap.height.coerceAtLeast(1).toFloat()
        val dw = dest.width().coerceAtLeast(1f)
        val dh = dest.height().coerceAtLeast(1f)
        val srcRatio = bw / bh
        val dstRatio = dw / dh
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bh * dstRatio).toInt().coerceIn(1, bitmap.width)
            val left = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, bitmap.height)
        } else {
            val cropH = (bw / dstRatio).toInt().coerceIn(1, bitmap.height)
            val top = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, bitmap.width, top + cropH)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, dest, paint)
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
        count <= 5 -> 9.2f
        count <= 8 -> 8.4f
        else -> 7.6f
    }

    private fun groupCellPaddingFor(count: Int): Float = when {
        count <= 5 -> 5.0f
        count <= 8 -> 3.8f
        else -> 2.8f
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

    private fun formatDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH))

    private fun blendWithWhite(color: Int, colorRatio: Float): Int {
        val ratio = colorRatio.coerceIn(0f, 1f)
        val inv = 1f - ratio
        val r = (Color.red(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * ratio + 255f * inv).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun loadLogoBitmap(context: Context, useBanner: Boolean): Bitmap? = synchronized(assetLock) {
        val current = if (useBanner) cachedBanner else cachedCrest
        if (current != null && !current.isRecycled) return@synchronized current
        val resId = if (useBanner) R.drawable.su_banner_logo else R.drawable.su_logo
        val options = BitmapFactory.Options().apply { inScaled = false }
        return@synchronized BitmapFactory.decodeResource(context.resources, resId, options)?.also { bmp ->
            if (useBanner) cachedBanner = bmp else cachedCrest = bmp
        }
    }

    private fun loadCampusPhotoBitmap(context: Context, data: CoverPageData): Bitmap? {
        val resolved = data.campusPhotoPreset.resolveForCampus(data.campus)
        return when (resolved) {
            CampusPhotoPreset.NONE -> null
            CampusPhotoPreset.PERMANENT ->
                loadBundledCampusDrawable(context, R.drawable.su_campus_permanent)
            CampusPhotoPreset.PANTHAPATH ->
                loadBundledCampusDrawable(context, R.drawable.su_campus_panthapath)
            CampusPhotoPreset.MOHAKHALI ->
                loadBundledCampusDrawable(context, R.drawable.su_campus_mohakhali)
            CampusPhotoPreset.CUSTOM_GALLERY -> loadCustomCampusFile(data.campusPhotoPath)
            CampusPhotoPreset.AUTO_BY_CAMPUS ->
                loadBundledCampusDrawable(context, R.drawable.su_campus_panthapath)
        }
    }

    private fun loadBundledCampusDrawable(context: Context, @DrawableRes resId: Int): Bitmap? =
        synchronized(assetLock) {
            val cached = cachedCampusDrawables[resId]
            if (cached != null && !cached.isRecycled) return@synchronized cached
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, 1400, 1000)
                inScaled = false
            }
            return@synchronized BitmapFactory.decodeResource(context.resources, resId, opts)?.also { bmp ->
                cachedCampusDrawables[resId] = bmp
            }
        }

    private fun loadCustomCampusFile(customPath: String): Bitmap? = synchronized(assetLock) {
        val trimmed = customPath.trim()
        if (trimmed.isBlank()) return@synchronized null
        if (trimmed == cachedCustomPhotoPath && cachedCustomPhotoBitmap?.isRecycled == false) {
            return@synchronized cachedCustomPhotoBitmap
        }
        val file = File(trimmed)
        if (!file.exists()) return@synchronized null
        return@synchronized decodeSampledFile(file, 1400, 1000)?.also { decoded ->
            cachedCustomPhotoPath = trimmed
            cachedCustomPhotoBitmap = decoded
        }
    }

    private fun computeInSampleSize(outW: Int, outH: Int, reqW: Int, reqH: Int): Int {
        var inSample = 1
        while (outW / inSample > reqW * 2 || outH / inSample > reqH * 2) {
            inSample *= 2
        }
        return inSample.coerceAtLeast(1)
    }

    private fun decodeSampledFile(file: File, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, reqW, reqH)
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    companion object {
        const val A4_WIDTH_PT = 595
        const val A4_HEIGHT_PT = 842
        const val PNG_WIDTH_PX = 1240
        const val PNG_HEIGHT_PX = 1754
        const val PREVIEW_WIDTH_PX = 794
        const val PREVIEW_HEIGHT_PX = 1123
    }
}
