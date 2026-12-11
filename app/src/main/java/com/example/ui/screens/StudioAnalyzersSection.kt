package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.data.local.CaseEntity
import com.example.data.local.DocumentEntity
import com.example.data.model.*
import com.example.ui.theme.LocalRoyalPurpleColors

@Composable
fun StudioSummarizerTab(
    documents: List<DocumentEntity>,
    summaryOutput: LegalSummaryOutput?,
    isSummarizing: Boolean,
    onGenerateSummary: (SummaryProfile, String, String) -> Unit
) {
    var selectedProfile by remember { mutableStateOf(SummaryProfile.EJECUTIVO) }
    var docTitle by remember { mutableStateOf("Escrito o Expediente a Resumir") }
    var sourceText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Resumidor Legal (6 Perfiles)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryProfile.entries.forEach { profile ->
                FilterChip(
                    selected = selectedProfile == profile,
                    onClick = { selectedProfile = profile },
                    label = { Text(profile.label, fontSize = 11.sp) }
                )
            }
        }
        Text(selectedProfile.focus, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)

        if (documents.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                documents.take(5).forEach { d ->
                    AssistChip(
                        onClick = { docTitle = d.nombre; sourceText = d.contenido },
                        label = { Text("Cargar: ${d.nombre.take(20)}", fontSize = 10.sp) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = docTitle,
            onValueChange = { docTitle = it },
            label = { Text("Título del documento") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            label = { Text("Texto jurídico a resumir") },
            minLines = 4,
            maxLines = 9,
            modifier = Modifier.fillMaxWidth().testTag("summarizer_input_field")
        )
        Button(
            onClick = { onGenerateSummary(selectedProfile, docTitle, sourceText) },
            enabled = !isSummarizing && sourceText.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("run_summarizer_button")
        ) {
            if (isSummarizing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generar Resumen ${selectedProfile.label}")
        }

        summaryOutput?.let { out ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Resumen ${out.perfil}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                    Text(out.resumenGeneral, fontSize = 13.sp, lineHeight = 19.sp)
                    SummaryListSection("Partes involucradas", out.partes)
                    SummaryListSection("Fechas clave", out.fechasClaves)
                    SummaryListSection("Pretensiones y obligaciones", out.pretensionesYObligaciones)
                    SummaryListSection("Plazos y decisiones", out.plazosYDecisiones)
                    SummaryListSection("Riesgos detectados", out.riesgosDetectados)
                    SummaryListSection("Cronología", out.cronologia)
                    SummaryListSection("Contradicciones y vacíos", out.contradiccionesYVacios)
                    SummaryListSection("Fuentes citadas", out.fuentesCitadas)
                    Text(out.advertencia, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SummaryListSection(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        items.forEach { item -> Text("• $item", fontSize = 12.sp) }
    }
}

@Composable
fun StudioStrategicTab(
    cases: List<CaseEntity>,
    strategicOutput: StrategicAnalysisOutput?,
    isAnalyzing: Boolean,
    onGenerateStrategy: (String, String, String) -> Unit
) {
    var caseTitle by remember { mutableStateOf("") }
    var fuero by remember { mutableStateOf("Civil y Comercial") }
    var contextText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Análisis Estratégico (FODA & Escenarios)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        if (cases.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cases.take(6).forEach { c ->
                    AssistChip(
                        onClick = {
                            caseTitle = "${c.caseNumber} - ${c.title}"
                            fuero = LegalField.entries.firstOrNull { it.name == c.legalField }?.displayName ?: c.legalField
                            contextText = "Partes: ${c.clientName} vs ${c.counterpartyName}\nJuzgado: ${c.court}\nNotas: ${c.notes}"
                        },
                        label = { Text(c.caseNumber, fontSize = 10.sp) }
                    )
                }
            }
        }

        OutlinedTextField(value = caseTitle, onValueChange = { caseTitle = it }, label = { Text("Asunto o carátula") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = fuero, onValueChange = { fuero = it }, label = { Text("Fuero / Materia") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = contextText,
            onValueChange = { contextText = it },
            label = { Text("Hechos, pruebas disponibles y postura contraria") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth().testTag("strategic_input_field")
        )
        Button(
            onClick = { onGenerateStrategy(caseTitle.ifBlank { "Caso en evaluación" }, contextText, fuero) },
            enabled = !isAnalyzing && contextText.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("run_strategic_button")
        ) {
            if (isAnalyzing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generar FODA y 3 Escenarios")
        }

        strategicOutput?.let { st ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Riesgo: ${st.nivelRiesgo}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Sin porcentajes ficticios", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SummaryListSection("Fortalezas", st.fortalezas)
                    SummaryListSection("Debilidades", st.debilidades)
                    SummaryListSection("Oportunidades", st.oportunidades)
                    SummaryListSection("Amenazas", st.amenazas)
                    SummaryListSection("Cuestiones controvertidas", st.cuestionesControvertidas)
                    SummaryListSection("Hechos pendientes de prueba", st.hechosPendientesPrueba)
                    Text("Escenario Optimista: ${st.escenarioOptimista}", fontSize = 12.sp)
                    Text("Escenario Probable: ${st.escenarioProbable}", fontSize = 12.sp)
                    Text("Escenario Adverso: ${st.escenarioAdverso}", fontSize = 12.sp)
                    Text("Confianza explicable: ${st.nivelConfianzaExplicable}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    Text(st.advertencia, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun StudioMultimodalTab(
    report: MultimodalAnalysisReport?,
    isAnalyzing: Boolean,
    onAnalyzeUri: (Uri, Boolean) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAnalyzeUri(uri, true)
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAnalyzeUri(uri, false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Analizador Multimodal de Evidencia y Documentos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            text = "Procesamiento real para imágenes (Vision/OCR), PDF, DOCX, TXT y audio corto. El procesamiento de video largo requiere pipeline cloud backend.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !isAnalyzing,
                modifier = Modifier.weight(1f).testTag("multimodal_image_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Imagen / Captura", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { docPicker.launch(arrayOf("application/pdf", "text/*", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "audio/*")) },
                enabled = !isAnalyzing,
                modifier = Modifier.weight(1f).testTag("multimodal_doc_button")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF / DOCX / Audio", fontSize = 12.sp)
            }
        }

        if (isAnalyzing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        report?.let { r ->
            val statusColor = when (r.status) {
                MultimodalProcessingStatus.COMPLETADO -> royalColors.esmeraldaSeguro
                MultimodalProcessingStatus.COMPLETADO_CON_ADVERTENCIAS -> royalColors.ambarRiesgo
                MultimodalProcessingStatus.FALLIDO -> royalColors.carmesiAlerta
                else -> royalColors.violetaPremium
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.fileName, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                            Text(r.status.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor, modifier = Modifier.padding(6.dp))
                        }
                    }
                    Text("MIME: ${r.mimeType} · Páginas procesadas: ${r.pagesProcessed} / omitidas: ${r.pagesSkipped}", fontSize = 11.sp)
                    Text("SHA-256: ${r.sha256Hash.take(24)}...", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    r.qualityWarnings.forEach { w ->
                        Text("⚠ $w", fontSize = 11.sp, color = royalColors.ambarRiesgo, fontWeight = FontWeight.SemiBold)
                    }
                    if (r.extractedFieldsOrTables.isNotEmpty()) {
                        SummaryListSection("Campos / cláusulas detectadas", r.extractedFieldsOrTables)
                    }
                    Text(r.summary, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}
