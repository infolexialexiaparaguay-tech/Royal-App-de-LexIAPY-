package com.example.ui.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.export.DocumentFileHelper
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.WorkflowAutomationEntity
import com.example.data.model.CorpusCollection
import com.example.data.model.KnowledgeWorkflowStatus
import com.example.data.model.LegalAgentRegistry
import com.example.data.model.LegalSummaryOutput
import com.example.data.model.MultimodalAnalysisReport
import com.example.data.model.PromptVisibility
import com.example.data.model.RbacAction
import com.example.data.model.RoyalRole
import com.example.data.model.StrategicAnalysisOutput
import com.example.data.model.SummaryProfile
import com.example.data.remote.LegalRagEngine
import com.example.data.remote.RagMatch
import com.example.data.repository.LegalRepository
import com.example.data.repository.ParaguayanLawData
import com.example.data.security.SecurityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Delegado modular para Studio IA, Corpus/Wiki, Prompt Lab, Automatizaciones,
 * Espacios de Trabajo y Backup JSON con verificación de permisos RBAC.
 */
class LexiaViewModelSupport(
    private val repository: LegalRepository,
    private val scope: CoroutineScope,
    private val activeRoleProvider: () -> RoyalRole,
    private val activeWorkspaceProvider: () -> String,
    private val activeAgentIdProvider: () -> String,
    private val onFeedback: (String) -> Unit
) {

    private val _summaryOutput = MutableStateFlow<LegalSummaryOutput?>(null)
    val summaryOutput: StateFlow<LegalSummaryOutput?> = _summaryOutput.asStateFlow()

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()

    private val _strategicOutput = MutableStateFlow<StrategicAnalysisOutput?>(null)
    val strategicOutput: StateFlow<StrategicAnalysisOutput?> = _strategicOutput.asStateFlow()

    private val _isAnalyzingStrategy = MutableStateFlow(false)
    val isAnalyzingStrategy: StateFlow<Boolean> = _isAnalyzingStrategy.asStateFlow()

    private val _multimodalReport = MutableStateFlow<MultimodalAnalysisReport?>(null)
    val multimodalReport: StateFlow<MultimodalAnalysisReport?> = _multimodalReport.asStateFlow()

    private val _isAnalyzingMultimodal = MutableStateFlow(false)
    val isAnalyzingMultimodal: StateFlow<Boolean> = _isAnalyzingMultimodal.asStateFlow()

    private val _ragTestResults = MutableStateFlow<List<RagMatch>>(emptyList())
    val ragTestResults: StateFlow<List<RagMatch>> = _ragTestResults.asStateFlow()

    private val _backupJsonPreview = MutableStateFlow<Pair<String, String>?>(null)
    val backupJsonPreview: StateFlow<Pair<String, String>?> = _backupJsonPreview.asStateFlow()

    fun createWorkspace(nombre: String, area: String, descripcion: String, onCreated: (String) -> Unit) {
        scope.launch {
            val res = repository.createWorkspace(activeRoleProvider(), nombre, area, descripcion)
            res.onSuccess { ws ->
                onCreated(ws.id)
                onFeedback("Espacio creado: ${ws.nombre}")
            }.onFailure { onFeedback(it.localizedMessage ?: "No autorizado para crear espacios.") }
        }
    }

    fun generateSummary(profile: SummaryProfile, sourceName: String, sourceText: String) {
        if (_isSummarizing.value) return
        val role = activeRoleProvider()
        if (repository.requirePermission(role, RbacAction.GENERATE_DOCUMENT).isFailure) {
            onFeedback("Tu rol (${role.label}) no tiene permiso para ejecutar el Resumidor IA.")
            return
        }
        scope.launch {
            _isSummarizing.value = true
            val agent = LegalAgentRegistry.findById(activeAgentIdProvider())
            val res = repository.generateLegalSummary(role, profile, sourceName, sourceText, agent, activeWorkspaceProvider())
            _isSummarizing.value = false
            res.onSuccess {
                _summaryOutput.value = it
                onFeedback("Resumen ${profile.label} generado con éxito")
            }.onFailure { onFeedback(it.localizedMessage ?: "Error en resumidor legal") }
        }
    }

    fun generateStrategy(caseTitle: String, factsAndContext: String, fuero: String) {
        if (_isAnalyzingStrategy.value) return
        val role = activeRoleProvider()
        if (repository.requirePermission(role, RbacAction.GENERATE_DOCUMENT).isFailure) {
            onFeedback("Tu rol (${role.label}) no tiene permiso para ejecutar Análisis Estratégico.")
            return
        }
        scope.launch {
            _isAnalyzingStrategy.value = true
            val res = repository.generateStrategicAnalysis(role, caseTitle, factsAndContext, fuero, activeWorkspaceProvider())
            _isAnalyzingStrategy.value = false
            res.onSuccess {
                _strategicOutput.value = it
                onFeedback("Análisis FODA y escenarios estratégicos completados")
            }.onFailure { onFeedback(it.localizedMessage ?: "Error en análisis estratégico") }
        }
    }

    fun analyzeMultimodalUri(context: Context, uri: Uri, isImagePicker: Boolean) {
        if (_isAnalyzingMultimodal.value) return
        val role = activeRoleProvider()
        if (repository.requirePermission(role, RbacAction.GENERATE_DOCUMENT).isFailure) {
            onFeedback("Tu rol (${role.label}) no tiene permiso para análisis multimodal.")
            return
        }
        scope.launch {
            _isAnalyzingMultimodal.value = true
            val prep = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val mime = resolver.getType(uri) ?: if (isImagePicker) "image/jpeg" else "application/octet-stream"
                    val name = queryName(context, uri) ?: "archivo_${System.currentTimeMillis()}"
                    if (isImagePicker || mime.startsWith("image/")) {
                        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("No se pudo abrir la imagen")
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: error("Imagen corrupta o formato incompatible")
                        val hash = SecurityManager.generateSha256Checksum(bytes.take(4096).joinToString(","))
                        Triple(name, mime, hash) to Triple(null as String?, bitmap, null as ByteArray? to 1)
                    } else if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("No se pudo leer el archivo multimedia")
                        val hash = SecurityManager.generateSha256Checksum("${name}-${bytes.size}")
                        val clipped = if (mime.startsWith("audio/") && bytes.size <= 12_000_000) bytes else null
                        Triple(name, mime, hash) to Triple(null as String?, null, clipped to 1)
                    } else {
                        val imported = DocumentFileHelper.importDocumentFromUri(context, uri).getOrThrow()
                        val fileBytes = File(imported.localFilePath).takeIf { it.exists() && it.length() <= 15_000_000L }?.readBytes()
                        val finalMime = if (imported.docType == "PDF") "application/pdf" else mime
                        Triple(imported.displayName, finalMime, imported.sha256Hash) to
                            Triple(imported.extractedText, null, (if (imported.docType == "PDF") fileBytes else null) to imported.pageCount.coerceAtLeast(1))
                    }
                }
            }
            prep.onFailure {
                _isAnalyzingMultimodal.value = false
                onFeedback("Error cargando archivo: ${it.localizedMessage}")
            }.onSuccess { (meta, payload) ->
                val (fileName, mimeType, sha) = meta
                val (textContent, bitmap, bytesAndPages) = payload
                val res = repository.analyzeMultimodalFile(
                    role = role,
                    fileName = fileName,
                    mimeType = mimeType,
                    sha256 = sha,
                    textContent = textContent,
                    imageBitmap = bitmap,
                    binaryBytes = bytesAndPages.first,
                    pagesTotal = bytesAndPages.second,
                    workspaceId = activeWorkspaceProvider()
                )
                _isAnalyzingMultimodal.value = false
                res.onSuccess { report ->
                    _multimodalReport.value = report
                    onFeedback("Multimodal: ${report.status.label} (${report.fileName})")
                }.onFailure { onFeedback(it.localizedMessage ?: "Error en análisis multimodal") }
            }
        }
    }

    fun runRagCollectionTest(query: String) {
        if (query.isBlank()) return
        scope.launch {
            val norms = repository.allNormativas.first().ifEmpty { ParaguayanLawData.seedNormativas }
            val juris = repository.allJurisprudencias.first().ifEmpty { ParaguayanLawData.seedJurisprudencias }
            val knowledge = repository.allKnowledgeArticles.first().ifEmpty { ParaguayanLawData.seedKnowledgeArticles }
            val agent = LegalAgentRegistry.findById(activeAgentIdProvider())
            val allowed = repository.computeAllowedCollections(activeRoleProvider(), agent)
            _ragTestResults.value = LegalRagEngine.retrieveHybridContext(
                query = query,
                normativas = norms,
                jurisprudencias = juris,
                knowledgeArticles = knowledge,
                allowedCollections = allowed
            )
        }
    }

    fun savePrompt(
        existing: PromptTemplateEntity?,
        titulo: String,
        materia: String,
        fuero: String,
        tarea: String,
        contenido: String,
        visibilidad: PromptVisibility,
        favorito: Boolean
    ) {
        scope.launch {
            val role = activeRoleProvider()
            val res = repository.savePromptTemplate(
                role = role,
                existing = existing,
                titulo = titulo,
                materia = materia,
                fuero = fuero,
                tarea = tarea,
                contenidoPrompt = contenido,
                autor = role.label,
                visibilidad = visibilidad,
                esFavorito = favorito
            )
            res.onSuccess { onFeedback("Prompt guardado: ${it.titulo} (v${it.version})") }
                .onFailure { onFeedback(it.localizedMessage ?: "No autorizado") }
        }
    }

    fun togglePromptFavorite(prompt: PromptTemplateEntity) {
        scope.launch { repository.togglePromptFavorite(prompt) }
    }

    fun proposeKnowledge(
        titulo: String,
        coleccion: CorpusCollection,
        fuero: String,
        jerarquia: String,
        contenido: String,
        fuenteOficial: String
    ) {
        scope.launch {
            val role = activeRoleProvider()
            repository.proposeKnowledgeArticle(role, titulo, coleccion, fuero, jerarquia, contenido, fuenteOficial, role.label)
                .onSuccess { onFeedback("Propuesta creada en Wiki: ${it.titulo}") }
                .onFailure { onFeedback(it.localizedMessage ?: "No autorizado") }
        }
    }

    fun transitionKnowledge(article: KnowledgeArticleEntity, newStatus: KnowledgeWorkflowStatus, reason: String = "") {
        scope.launch {
            val role = activeRoleProvider()
            repository.transitionKnowledgeStatus(role, article, newStatus, role.label, reason)
                .onSuccess { onFeedback("Artículo '${it.titulo}' -> ${newStatus.label}") }
                .onFailure { onFeedback(it.localizedMessage ?: "No autorizado para publicar/retirar") }
        }
    }

    fun approveWorkflow(workflow: WorkflowAutomationEntity) {
        scope.launch {
            val role = activeRoleProvider()
            repository.approveWorkflow(role, workflow, role.label)
                .onSuccess { onFeedback("Flujo aprobado por ${it.aprobadoPor}") }
                .onFailure { onFeedback(it.localizedMessage ?: "Sin permisos de aprobación") }
        }
    }

    fun executeWorkflow(workflow: WorkflowAutomationEntity) {
        scope.launch {
            val role = activeRoleProvider()
            repository.executeWorkflowWithApproval(role, workflow, role.label)
                .onSuccess { onFeedback(it.ultimoResultado) }
                .onFailure { onFeedback(it.localizedMessage ?: "No se pudo ejecutar") }
        }
    }

    fun exportBackupJson() {
        scope.launch {
            repository.exportFullWorkspaceBackupJson(activeRoleProvider())
                .onSuccess { pair ->
                    _backupJsonPreview.value = pair
                    onFeedback("Respaldo JSON generado • SHA-256 ${pair.second.take(10)}...")
                }
                .onFailure { onFeedback(it.localizedMessage ?: "No autorizado para exportar respaldo") }
        }
    }

    fun restoreBackupJson(jsonContent: String) {
        scope.launch {
            repository.restoreWorkspaceBackupJson(activeRoleProvider(), jsonContent)
                .onSuccess { onFeedback(it) }
                .onFailure { onFeedback(it.localizedMessage ?: "Error al restaurar respaldo") }
        }
    }

    fun clearBackupPreview() {
        _backupJsonPreview.value = null
    }

    private fun queryName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
        }
    }.getOrNull()
}
