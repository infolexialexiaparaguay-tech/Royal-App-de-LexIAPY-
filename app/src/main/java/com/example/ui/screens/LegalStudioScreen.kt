package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.domain.CitationVerificationService
import com.example.data.local.CaseEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.TemplateEntity
import com.example.data.model.*
import com.example.ui.viewmodel.StudioTab

@Composable
fun LegalStudioScreen(
    activeTab: StudioTab,
    activeRole: RoyalRole,
    templates: List<TemplateEntity>,
    documents: List<DocumentEntity>,
    cases: List<CaseEntity>,
    isGeneratingDocument: Boolean,
    summaryOutput: LegalSummaryOutput?,
    isSummarizing: Boolean,
    strategicOutput: StrategicAnalysisOutput?,
    isAnalyzingStrategy: Boolean,
    multimodalReport: MultimodalAnalysisReport?,
    isAnalyzingMultimodal: Boolean,
    onSelectTab: (StudioTab) -> Unit,
    onGenerateDocument: (TemplateEntity, Map<String, String>, String, Boolean, (DocumentEntity) -> Unit) -> Unit,
    onSaveDocumentVersion: (DocumentEntity, String) -> Unit,
    onApproveDocument: (DocumentEntity) -> Unit,
    onExportPdf: (DocumentEntity) -> Unit,
    onExportDocx: (DocumentEntity) -> Unit,
    onGenerateSummary: (SummaryProfile, String, String) -> Unit,
    onGenerateStrategy: (String, String, String) -> Unit,
    onAnalyzeMultimodalUri: (Uri, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = StudioTab.entries.indexOf(activeTab),
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            StudioTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            StudioTab.GENERATOR -> StudioGeneratorTab(
                activeRole = activeRole,
                templates = templates,
                documents = documents,
                isGenerating = isGeneratingDocument,
                onGenerateDocument = onGenerateDocument,
                onSaveDocumentVersion = onSaveDocumentVersion,
                onApproveDocument = onApproveDocument,
                onExportPdf = onExportPdf,
                onExportDocx = onExportDocx
            )
            StudioTab.SUMMARIZER -> StudioSummarizerTab(
                documents = documents,
                summaryOutput = summaryOutput,
                isSummarizing = isSummarizing,
                onGenerateSummary = onGenerateSummary
            )
            StudioTab.STRATEGIC -> StudioStrategicTab(
                cases = cases,
                strategicOutput = strategicOutput,
                isAnalyzing = isAnalyzingStrategy,
                onGenerateStrategy = onGenerateStrategy
            )
            StudioTab.MULTIMODAL -> StudioMultimodalTab(
                report = multimodalReport,
                isAnalyzing = isAnalyzingMultimodal,
                onAnalyzeUri = onAnalyzeMultimodalUri
            )
        }
    }
}

@Composable
private fun StudioGeneratorTab(
    activeRole: RoyalRole,
    templates: List<TemplateEntity>,
    documents: List<DocumentEntity>,
    isGenerating: Boolean,
    onGenerateDocument: (TemplateEntity, Map<String, String>, String, Boolean, (DocumentEntity) -> Unit) -> Unit,
    onSaveDocumentVersion: (DocumentEntity, String) -> Unit,
    onApproveDocument: (DocumentEntity) -> Unit,
    onExportPdf: (DocumentEntity) -> Unit,
    onExportDocx: (DocumentEntity) -> Unit
) {
    var selectedTemplateId by remember { mutableStateOf(templates.firstOrNull()?.id) }
    LaunchedEffect(templates) {
        if (templates.isNotEmpty() && templates.none { it.id == selectedTemplateId }) {
            selectedTemplateId = templates.first().id
        }
    }
    val selectedTemplate = templates.firstOrNull { it.id == selectedTemplateId } ?: templates.firstOrNull()

    var customName by remember { mutableStateOf("") }
    var useAiRefine by remember { mutableStateOf(true) }
    val varValues = remember(selectedTemplate?.id) { mutableStateMapOf<String, String>() }

    var activeDocId by remember { mutableStateOf(documents.firstOrNull()?.id) }
    var editorText by remember { mutableStateOf(documents.firstOrNull()?.contenido.orEmpty()) }
    var compareBaseDoc by remember { mutableStateOf<DocumentEntity?>(null) }

    LaunchedEffect(documents) {
        if (documents.isNotEmpty() && activeDocId == null) {
            val first = documents.first()
            activeDocId = first.id
            editorText = first.contenido
        }
    }
    val activeDoc = documents.firstOrNull { it.id == activeDocId } ?: documents.firstOrNull()

    val pendingMarkers = remember(editorText) {
        Regex("""\[PENDIENTE[^\]]*\]|\{\{[A-Z0-9_]+\}\}""").findAll(editorText).map { it.value }.distinct().toList()
    }
    val canApprove = RbacPolicy.can(activeRole, RbacAction.APPROVE_DOCUMENT)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Generador de Documentos Jurídicos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            text = "Selecciona plantilla oficial paraguaya, completa variables y revisa marcas [PENDIENTE] antes de aprobar.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            templates.forEach { tpl ->
                FilterChip(
                    selected = selectedTemplate?.id == tpl.id,
                    onClick = { selectedTemplateId = tpl.id },
                    label = { Text(tpl.nombre.take(28), fontSize = 11.sp) }
                )
            }
        }

        selectedTemplate?.let { tpl ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tpl.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Título del borrador") },
                        placeholder = { Text("Ej: Demanda Cobro de Guaraníes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val keys = tpl.variablesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(6)
                    keys.forEach { key ->
                        OutlinedTextField(
                            value = varValues[key].orEmpty(),
                            onValueChange = { varValues[key] = it },
                            label = { Text(key.replace("_", " ")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = useAiRefine, onCheckedChange = { useAiRefine = it })
                        Text("Refinar estilo forense paraguayo con Gemini", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            onGenerateDocument(tpl, varValues.toMap(), customName, useAiRefine) { created ->
                                activeDocId = created.id
                                editorText = created.contenido
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.fillMaxWidth().testTag("studio_generate_doc_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Generar Borrador IA")
                    }
                }
            }
        }

        if (documents.isNotEmpty()) {
            Text("Borradores y Versiones (${documents.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                documents.take(10).forEach { doc ->
                    FilterChip(
                        selected = activeDoc?.id == doc.id,
                        onClick = {
                            compareBaseDoc = activeDoc
                            activeDocId = doc.id
                            editorText = doc.contenido
                        },
                        label = { Text("${doc.nombre.take(22)} v${doc.version}", fontSize = 11.sp) }
                    )
                }
            }
        }

        activeDoc?.let { doc ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${doc.nombre} (v${doc.version})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Estado: ${doc.estadoRevision}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        if (pendingMarkers.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF59E0B).copy(alpha = 0.16f)) {
                                Text("${pendingMarkers.size} [PENDIENTE]", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309), modifier = Modifier.padding(6.dp))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editorText,
                        onValueChange = { editorText = it },
                        label = { Text("Editor jurídico directo") },
                        minLines = 6,
                        maxLines = 14,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveDocumentVersion(doc, editorText) }, modifier = Modifier.weight(1f)) {
                            Text("Guardar v${doc.version + 1}", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onApproveDocument(doc) },
                            enabled = canApprove,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (canApprove) "Aprobar" else "Solo Senior/Socio", fontSize = 11.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onExportDocx(doc) }, modifier = Modifier.weight(1f)) {
                            Text("Exportar DOCX", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onExportPdf(doc) }, modifier = Modifier.weight(1f)) {
                            Text("Exportar PDF", fontSize = 11.sp)
                        }
                    }

                    compareBaseDoc?.takeIf { it.id != doc.id }?.let { prev ->
                        val diff = remember(prev.id, doc.id) {
                            CitationVerificationService.computeTextDiffSummary(prev.contenido, doc.contenido)
                        }
                        Text("Comparación de cambios (${prev.version} -> ${doc.version}):", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        diff.take(6).forEach { seg ->
                            val prefix = when (seg.changeType) { "ADDED" -> "+"; "REMOVED" -> "-"; else -> "•" }
                            Text("$prefix ${seg.lineText.take(90)}", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
