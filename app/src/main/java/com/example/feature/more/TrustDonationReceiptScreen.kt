package com.example.feature.more

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val RECEIPT_PDF_WIDTH_PT = 420   // A5 portrait width (148 mm)
private const val RECEIPT_PDF_HEIGHT_PT = 595  // A5 portrait height (210 mm)
private const val RECEIPT_PDF_MARGIN_PT = 28f

private data class ReceiptDisplayData(
    val trustName: String?,
    val trustRegistrationNo: String?,
    val trustAddress: String?,
    val title: String,
    val receiptNo: String,
    val donorName: String,
    val donorPan: String?,
    val fundName: String,
    val amountFormatted: String,
    val paidOnFormatted: String,
    val utr: String?,
    val section80gLine: String?,
    val footer: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrustDonationReceiptScreen(
    pledge: TrustDonationPledge,
    fallbackDonorName: String?,
    fallbackFundName: String?,
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { TrustSetupRepository() }

    var isLoadingHeader by remember(pledge.id) { mutableStateOf(true) }
    var trustProfile by remember(pledge.id) { mutableStateOf<TrustProfileFull?>(null) }
    var resolvedFundName by remember(pledge.id, fallbackFundName) {
        mutableStateOf(fallbackFundName?.trim()?.takeIf { it.isNotEmpty() })
    }
    var isSharingPdf by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }

    // Clean up cached receipt-*.pdf files when this screen closes
    DisposableEffect(Unit) {
        onDispose {
            deleteCachedReceiptPdfs(context)
        }
    }

    // Load trust_profile (id = 1) and education fund name.
    // If trust_profile fails to load, still show receipt without trust header and without 80G wording.
    LaunchedEffect(pledge.id, currentLanguage) {
        isLoadingHeader = true
        val loadedProfile = repository.fetchTrustProfileFull().getOrNull()
        trustProfile = loadedProfile
        if (resolvedFundName.isNullOrBlank()) {
            val loadedFund = repository.fetchEducationFundFull().getOrNull()
            resolvedFundName = loadedFund?.displayName(currentLanguage)
        }
        isLoadingHeader = false
    }

    val receiptData = remember(
        pledge,
        trustProfile,
        resolvedFundName,
        fallbackDonorName,
        currentLanguage,
        strings,
    ) {
        buildReceiptDisplayData(
            pledge = pledge,
            trustProfile = trustProfile,
            resolvedFundName = resolvedFundName,
            fallbackDonorName = fallbackDonorName,
            currentLanguage = currentLanguage,
            strings = strings,
        )
    }

    val tableRows = remember(receiptData, strings) {
        buildReceiptTableRows(receiptData, strings)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_trust_donation_receipt"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.trustReceiptTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("trust_receipt_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (isLoadingHeader) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = strings.trustLoading,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Printable-style Receipt Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trust_receipt_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Trust Header (only shown when trust_profile loaded and fields present)
                        val hasHeader = !receiptData.trustName.isNullOrBlank() ||
                            !receiptData.trustRegistrationNo.isNullOrBlank() ||
                            !receiptData.trustAddress.isNullOrBlank()

                        if (hasHeader) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trust_receipt_header"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                receiptData.trustName?.let { name ->
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                receiptData.trustRegistrationNo?.let { regNo ->
                                    Text(
                                        text = "${strings.trustRegistrationNo}: $regNo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                receiptData.trustAddress?.let { addr ->
                                    Text(
                                        text = addr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }

                        // Receipt Title
                        Text(
                            text = receiptData.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Key-Value Receipt Table
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surface,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                tableRows.forEachIndexed { index, (label, value) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(0.44f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = value,
                                            style = if (label == strings.trustReceiptAmountLabel) {
                                                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            } else {
                                                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                            },
                                            color = if (label == strings.trustReceiptAmountLabel) {
                                                colorScheme.primary
                                            } else {
                                                colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.56f),
                                        )
                                    }
                                    if (index < tableRows.lastIndex) {
                                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }

                        // Conditional 80G Line
                        receiptData.section80gLine?.let { line80g ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("trust_receipt_80g_line"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = line80g,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }

                        // Footer
                        Text(
                            text = receiptData.footer,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                }

                if (shareError != null) {
                    CleanErrorBox(
                        message = shareError!!,
                        onRetry = null,
                        modifier = Modifier.testTag("trust_receipt_share_error"),
                    )
                }

                Button(
                    onClick = {
                        if (isSharingPdf) return@Button
                        scope.launch {
                            isSharingPdf = true
                            shareError = null
                            val pdfResult = withContext(Dispatchers.IO) {
                                runCatching {
                                    generateDonationReceiptPdf(
                                        context = context,
                                        data = receiptData,
                                        tableRows = tableRows,
                                        registrationLabel = strings.trustRegistrationNo,
                                    )
                                }
                            }
                            isSharingPdf = false
                            pdfResult.fold(
                                onSuccess = { file ->
                                    runCatching {
                                        shareReceiptPdfFile(
                                            context = context,
                                            file = file,
                                            chooserTitle = strings.trustReceiptTitle,
                                        )
                                    }.onFailure { err ->
                                        shareError = err.message ?: strings.treeExportFailed
                                    }
                                },
                                onFailure = { err ->
                                    shareError = err.message ?: strings.treeExportFailed
                                },
                            )
                        }
                    },
                    enabled = !isSharingPdf,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("trust_receipt_share_pdf_button"),
                ) {
                    if (isSharingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.trustReceiptGeneratingPdf)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.trustReceiptSharePdfButton)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun buildReceiptDisplayData(
    pledge: TrustDonationPledge,
    trustProfile: TrustProfileFull?,
    resolvedFundName: String?,
    fallbackDonorName: String?,
    currentLanguage: AppLanguage,
    strings: AppStrings,
): ReceiptDisplayData {
    val reg80gNo = trustProfile?.cleanReg80gNo
    val show80g = shouldShow80gOnReceipt(
        reg80gNo = reg80gNo,
        reg80gValidUntil = trustProfile?.cleanReg80gValidUntil,
        paidOn = pledge.paidOn,
    )
    val line80g = if (show80g && !reg80gNo.isNullOrBlank()) {
        String.format(Locale.getDefault(), strings.trustReceipt80gFormat, reg80gNo)
    } else {
        null
    }

    val donorName = pledge.cleanDonorName
        ?: fallbackDonorName?.trim()?.takeIf { it.isNotEmpty() }
        ?: "—"

    val fundName = resolvedFundName?.trim()?.takeIf { it.isNotEmpty() }
        ?: strings.trustDonateFundTitle

    val paidOnFormatted = formatShortDate(pledge.paidOn, currentLanguage)
        ?: pledge.paidOn?.trim()?.takeIf { it.isNotEmpty() }
        ?: "—"

    return ReceiptDisplayData(
        trustName = trustProfile?.displayName(currentLanguage),
        trustRegistrationNo = trustProfile?.cleanRegistrationNo,
        trustAddress = trustProfile?.displayAddress(currentLanguage),
        title = strings.trustReceiptTitle,
        receiptNo = pledge.cleanReceiptNo ?: "—",
        donorName = donorName,
        donorPan = pledge.cleanDonorPan,
        fundName = fundName,
        amountFormatted = formatIndianRupees(pledge.amount ?: 0.0),
        paidOnFormatted = paidOnFormatted,
        utr = pledge.cleanUtr,
        section80gLine = line80g,
        footer = strings.trustReceiptFooter,
    )
}

private fun buildReceiptTableRows(
    data: ReceiptDisplayData,
    strings: AppStrings,
): List<Pair<String, String>> = buildList {
    add(strings.trustReceiptNoLabel to data.receiptNo)
    add(strings.trustReceiptDonorNameLabel to data.donorName)
    if (!data.donorPan.isNullOrBlank()) {
        add(strings.trustReceiptDonorPanLabel to data.donorPan)
    }
    add(strings.trustReceiptFundNameLabel to data.fundName)
    add(strings.trustReceiptAmountLabel to data.amountFormatted)
    add(strings.trustReceiptPaidOnLabel to data.paidOnFormatted)
    if (!data.utr.isNullOrBlank()) {
        add(strings.trustReceiptUtrLabel to data.utr)
    }
}

private fun generateDonationReceiptPdf(
    context: Context,
    data: ReceiptDisplayData,
    tableRows: List<Pair<String, String>>,
    registrationLabel: String,
): File {
    val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportsDir, sanitizeReceiptPdfFileName(data.receiptNo))

    val document = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(RECEIPT_PDF_WIDTH_PT, RECEIPT_PDF_HEIGHT_PT, 1).create()
    val page = document.startPage(pageInfo)

    try {
        val canvas = page.canvas
        // Always paint a clean white background for print/PDF export regardless of app theme.
        canvas.drawColor(AndroidColor.WHITE)
        val contentWidth = (RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT * 2).toInt()
        var y = RECEIPT_PDF_MARGIN_PT

        val regularTypeface = Typeface.DEFAULT
        val boldTypeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val accentBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        // Outer border frame
        canvas.drawRoundRect(
            16f,
            16f,
            RECEIPT_PDF_WIDTH_PT - 16f,
            RECEIPT_PDF_HEIGHT_PT - 16f,
            10f,
            10f,
            borderPaint,
        )

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 15f
            typeface = boldTypeface
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#334155")
            textSize = 9.5f
            typeface = regularTypeface
        }
        val receiptTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1D4ED8")
            textSize = 13f
            typeface = boldTypeface
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#475569")
            textSize = 10f
            typeface = regularTypeface
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 10.5f
            typeface = boldTypeface
        }
        val note80gPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1E3A8A")
            textSize = 9.5f
            typeface = boldTypeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#64748B")
            textSize = 8.5f
            typeface = regularTypeface
        }

        val hasHeader = !data.trustName.isNullOrBlank() ||
            !data.trustRegistrationNo.isNullOrBlank() ||
            !data.trustAddress.isNullOrBlank()

        if (hasHeader) {
            data.trustName?.let { name ->
                y = drawWrappedText(canvas, name, headerTitlePaint, RECEIPT_PDF_MARGIN_PT, y, contentWidth, Layout.Alignment.ALIGN_CENTER)
                y += 4f
            }
            data.trustRegistrationNo?.let { regNo ->
                y = drawWrappedText(
                    canvas,
                    "$registrationLabel: $regNo",
                    headerSubPaint,
                    RECEIPT_PDF_MARGIN_PT,
                    y,
                    contentWidth,
                    Layout.Alignment.ALIGN_CENTER,
                )
                y += 3f
            }
            data.trustAddress?.let { addr ->
                y = drawWrappedText(canvas, addr, headerSubPaint, RECEIPT_PDF_MARGIN_PT, y, contentWidth, Layout.Alignment.ALIGN_CENTER)
                y += 6f
            }
            y += 4f
            canvas.drawLine(RECEIPT_PDF_MARGIN_PT, y, RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT, y, borderPaint)
            y += 14f
        } else {
            y += 6f
        }

        // Receipt title
        y = drawWrappedText(canvas, data.title, receiptTitlePaint, RECEIPT_PDF_MARGIN_PT, y, contentWidth, Layout.Alignment.ALIGN_CENTER)
        y += 14f

        // Table rows
        val tableTop = y
        val labelWidth = (contentWidth * 0.42f).toInt()
        val valueWidth = contentWidth - labelWidth - 20
        val labelX = RECEIPT_PDF_MARGIN_PT + 10f
        val valueX = RECEIPT_PDF_MARGIN_PT + labelWidth + 10f

        tableRows.forEachIndexed { index, (label, value) ->
            val rowStartY = y + 8f
            val labelLayout = buildStaticLayout(label, labelPaint, labelWidth, Layout.Alignment.ALIGN_NORMAL)
            val valueLayout = buildStaticLayout(value, valuePaint, valueWidth, Layout.Alignment.ALIGN_OPPOSITE)
            val rowHeight = maxOf(labelLayout.height, valueLayout.height) + 16f

            if (index % 2 == 0) {
                canvas.drawRect(
                    RECEIPT_PDF_MARGIN_PT,
                    y,
                    RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT,
                    y + rowHeight,
                    accentBgPaint,
                )
            }

            canvas.save()
            canvas.translate(labelX, rowStartY)
            labelLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate(valueX, rowStartY)
            valueLayout.draw(canvas)
            canvas.restore()

            y += rowHeight
            if (index < tableRows.lastIndex) {
                canvas.drawLine(RECEIPT_PDF_MARGIN_PT, y, RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT, y, dividerPaint)
            }
        }

        // Table border
        canvas.drawRoundRect(
            RECEIPT_PDF_MARGIN_PT,
            tableTop,
            RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT,
            y,
            6f,
            6f,
            borderPaint,
        )

        y += 18f

        // Conditional 80G note
        data.section80gLine?.let { line80g ->
            val layout80g = buildStaticLayout(line80g, note80gPaint, contentWidth - 16, Layout.Alignment.ALIGN_CENTER)
            val boxHeight = layout80g.height + 16f
            canvas.drawRoundRect(
                RECEIPT_PDF_MARGIN_PT,
                y,
                RECEIPT_PDF_WIDTH_PT - RECEIPT_PDF_MARGIN_PT,
                y + boxHeight,
                6f,
                6f,
                accentBgPaint,
            )
            canvas.save()
            canvas.translate(RECEIPT_PDF_MARGIN_PT + 8f, y + 8f)
            layout80g.draw(canvas)
            canvas.restore()
            y += boxHeight + 16f
        }

        // Footer near bottom (or right below content if taller)
        val footerY = maxOf(y + 10f, RECEIPT_PDF_HEIGHT_PT - 46f)
        drawWrappedText(
            canvas,
            data.footer,
            footerPaint,
            RECEIPT_PDF_MARGIN_PT,
            footerY,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER,
        )

        document.finishPage(page)
        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
    } finally {
        document.close()
    }

    return outFile
}

private fun buildStaticLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    alignment: Layout.Alignment,
): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
    .setAlignment(alignment)
    .setLineSpacing(2f, 1.1f)
    .setIncludePad(false)
    .build()

private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    paint: TextPaint,
    x: Float,
    y: Float,
    width: Int,
    alignment: Layout.Alignment,
): Float {
    val layout = buildStaticLayout(text, paint, width, alignment)
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
}

private fun shareReceiptPdfFile(
    context: Context,
    file: File,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

internal fun deleteCachedReceiptPdfs(context: Context) {
    runCatching {
        val exportsDir = File(context.cacheDir, "exports")
        if (!exportsDir.exists() || !exportsDir.isDirectory) return
        exportsDir.listFiles()?.forEach { child ->
            if (child.isFile && child.name.startsWith("receipt-") && child.name.endsWith(".pdf")) {
                child.delete()
            }
        }
    }
}
