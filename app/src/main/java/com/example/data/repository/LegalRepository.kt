package com.example.data.repository

import android.graphics.Bitmap
import com.example.data.local.AiExecutionLogEntity
import com.example.data.local.AlertEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CaseEntity
import com.example.data.local.ClientEntity
import com.example.data.local.ContractAnalysisEntity
import com.example.data.local.ContractFindingEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.DeadlineEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.JurisprudenciaEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LexiaDao
import com.example.data.local.MessageEntity
import com.example.data.local.NormativaEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.TemplateEntity
import com.example.data.local.UserEntity
import com.example.data.local.WorkflowAutomationEntity
import com.example.data.local.WorkspaceEntity
import com.example.data.model.AnalysisOption
import com.example.data.model.ChatMessage
import com.example.data.model.CorpusCollection
import com.example.data.model.DocumentReviewStatus
import com.example.data.model.KnowledgeWorkflowStatus
import com.example.data.model.LawArticle
import com.example.data.model.LegalAgentSpec
import com.example.data.model.LegalField
import com.example.data.model.LegalSummaryOutput
import com.example.data.model.MultimodalAnalysisReport
import com.example.data.model.PendingChatAttachment
import com.example.data.model.PromptVisibility
import com.example.data.model.RbacAction
import com.example.data.model.RbacPolicy
import com.example.data.model.RoyalRole
import com.example.data.model.StrategicAnalysisOutput
import com.example.data.model.StructuredLegalAnswer
import com.example.data.model.SummaryProfile
import com.example.data.model.WorkflowExecutionStatus
import com.example.data.remote.ContractAnalysisOutput
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.GeneratedAudioPayload
import com.example.data.remote.LegalAiService
import com.example.data.remote.LegalRagEngine
import com.example.data.remote.LegalStreamEvent
import com.example.data.remote.LegalStudioAiService
import com.example.data.security.SecurityManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class LegalRepository(
    private val dao: LexiaDao,
    private val firestore: FirestoreRepository? = null,
    private val aiService: LegalAiService = LegalAiService(),
    private val studioAiService: LegalStudioAiService = LegalStudioAiService()
) {

    val allClients: Flow<List<ClientEntity>> = dao.getAllClients()
    val allCases: Flow<List<CaseEntity>> = dao.getAllCases()
    val allDeadlines: Flow<List<DeadlineEntity>> = dao.getAllDeadlines()
    val allDocuments: Flow<List<DocumentEntity>> = dao.getAllDocuments()
    val allTemplates: Flow<List<TemplateEntity>> = dao.getAllTemplates()
    val allConversations: Flow<List<ConversationEntity>> = dao.getAllConversations()
    val allNormativas: Flow<List<NormativaEntity>> = dao.getAllNormativas()
    val allJurisprudencias: Flow<List<JurisprudenciaEntity>> = dao.getAllJurisprudencias()
    val allAlerts: Flow<List<AlertEntity>> = dao.getAllAlerts()
    val allContractAnalyses: Flow<List<ContractAnalysisEntity>> = dao.getAllContractAnalyses()
    val allAuditLogs: Flow<List<AuditLogEntity>> = dao.getAllAuditLogs()
    val allWorkspaces: Flow<List<WorkspaceEntity>> = dao.getAllWorkspaces()
    val allPrompts: Flow<List<PromptTemplateEntity>> = dao.getAllPrompts()
    val allKnowledgeArticles: Flow<List<KnowledgeArticleEntity>> = dao.getAllKnowledgeArticles()
    val allWorkflows: Flow<List<WorkflowAutomationEntity>> = dao.getAllWorkflowAutomations()
    val allAiExecutionLogs: Flow<List<AiExecutionLogEntity>> = dao.getAllAiExecutionLogs()

    fun observeUser(userId: String): Flow<UserEntity?> = dao.observeUser(userId)
    fun observeDocumentsByCase(caseId: String): Flow<List<DocumentEntity>> = dao.getDocumentsByCase(caseId)
    fun observeConversationsByCase(caseId: String): Flow<List<ConversationEntity>> = dao.getConversationsByCase(caseId)
    fun observeMessagesByConversation(convId: String): Flow<List<MessageEntity>> = dao.getMessagesByConversation(convId)
    fun observeFindingsForAnalysis(analysisId: String): Flow<List<ContractFindingEntity>> = dao.getFindingsForAnalysis(analysisId)

    fun requirePermission(role: RoyalRole, action: RbacAction): Result<Unit> {
        return if (RbacPolicy.can(role, action)) {
            Result.success(Unit)
        } else {
            Result.failure(SecurityException("Acceso denegado: el rol '${role.label}' no tiene permiso para '${action.name}'."))
        }
    }

    suspend fun seedNormativeCatalogIfNeeded() {
        if (dao.getAllNormativas().first().isEmpty()) {
            dao.insertNormativas(ParaguayanLawData.seedNormativas)
        }
        if (dao.getAllJurisprudencias().first().isEmpty()) {
            dao.insertJurisprudencias(ParaguayanLawData.seedJurisprudencias)
        }
        if (dao.getAllTemplates().first().isEmpty()) {
            dao.insertTemplates(ParaguayanLawData.paraguayanTemplates)
        }
        if (dao.getAllWorkspaces().first().isEmpty()) {
            dao.insertWorkspaces(ParaguayanLawData.seedWorkspaces)
        }
        if (dao.getAllPrompts().first().isEmpty()) {
            dao.insertPrompts(ParaguayanLawData.seedPrompts)
        }
        if (dao.getAllKnowledgeArticles().first().isEmpty()) {
            dao.insertKnowledgeArticles(ParaguayanLawData.seedKnowledgeArticles)
        }
        if (dao.getAllWorkflowAutomations().first().isEmpty()) {
            dao.insertWorkflowAutomations(ParaguayanLawData.seedWorkflows)
        }
    }

    fun activeUserId(): String = firestore?.currentUidOrNull() ?: "local"

    suspend fun syncUserProfile(uid: String, nombre: String, email: String, rol: String): UserEntity {
        val remote = firestore?.ensureUserProfile(nombre, email, rol)?.getOrNull()
        val entity = remote ?: UserEntity(
            id = uid,
            nombre = nombre.ifBlank { "Profesional Legal" },
            apellido = "",
            email = email,
            rol = rol,
            estado = "ACTIVO"
        )
        dao.insertUser(entity)
        return entity
    }

    fun observeRemoteUserProfile(): Flow<UserEntity?>? = firestore?.observeUserProfile()
    fun observeRemoteClients(): Flow<List<ClientEntity>>? = firestore?.observeClients()
    fun observeRemoteCases(): Flow<List<CaseEntity>>? = firestore?.observeCases()
    fun observeRemoteDocuments(): Flow<List<DocumentEntity>>? = firestore?.observeDocuments()
    fun observeRemoteEvents(): Flow<List<DeadlineEntity>>? = firestore?.observeEvents()
    fun observeRemoteConversations(): Flow<List<ConversationEntity>>? = firestore?.observeConversations()
    fun observeRemoteMessages(convId: String): Flow<List<MessageEntity>>? = firestore?.observeMessages(convId)
    fun observeRemoteContractAnalyses(): Flow<List<ContractAnalysisEntity>>? = firestore?.observeContractAnalyses()
    fun observeRemoteContractFindings(analysisId: String): Flow<List<ContractFindingEntity>>? =
        firestore?.observeContractFindings(analysisId)
    fun observeRemoteAuditLogs(): Flow<List<AuditLogEntity>>? = firestore?.observeAuditLogs()

    suspend fun cacheRemoteUserProfile(user: UserEntity) {
        dao.insertUser(user)
    }

    suspend fun reconcileRemoteClients(items: List<ClientEntity>) {
        dao.reconcileClients(items)
    }

    suspend fun reconcileRemoteCases(items: List<CaseEntity>) {
        dao.reconcileCases(items)
    }

    suspend fun reconcileRemoteDocuments(items: List<DocumentEntity>) {
        dao.reconcileDocuments(items)
    }

    suspend fun reconcileRemoteEvents(items: List<DeadlineEntity>) {
        dao.reconcileDeadlines(items)
    }

    suspend fun reconcileRemoteConversations(items: List<ConversationEntity>) {
        dao.reconcileConversations(items)
    }

    suspend fun reconcileRemoteContractAnalyses(items: List<ContractAnalysisEntity>) {
        dao.reconcileContractAnalyses(items)
    }

    suspend fun cacheRemoteMessages(items: List<MessageEntity>) {
        if (items.isNotEmpty()) dao.insertMessages(items)
    }

    suspend fun cacheRemoteContractFindings(items: List<ContractFindingEntity>) {
        if (items.isNotEmpty()) dao.insertFindings(items)
    }

    suspend fun cacheRemoteAuditLogs(items: List<AuditLogEntity>) {
        if (items.isNotEmpty()) dao.insertAuditLogs(items)
    }

    suspend fun cacheRemoteClients(items: List<ClientEntity>) {
        if (items.isNotEmpty()) dao.insertClients(items)
    }

    suspend fun cacheRemoteCases(items: List<CaseEntity>) {
        if (items.isNotEmpty()) dao.insertCases(items)
    }

    suspend fun cacheRemoteDocuments(items: List<DocumentEntity>) {
        if (items.isNotEmpty()) dao.insertDocuments(items)
    }

    suspend fun cacheRemoteEvents(items: List<DeadlineEntity>) {
        if (items.isNotEmpty()) dao.insertDeadlines(items)
    }

    // --- Workspaces ---
    suspend fun createWorkspace(
        role: RoyalRole,
        nombre: String,
        area: String,
        descripcion: String,
        linkedCaseId: String = "",
        clientScope: String = "GENERAL"
    ): Result<WorkspaceEntity> {
        requirePermission(role, RbacAction.ACCESS_CASE_WORKSPACE).onFailure { return Result.failure(it) }
        val ws = WorkspaceEntity(
            id = "ws-${UUID.randomUUID().toString().take(8)}",
            tenantId = "firma-py-principal",
            nombre = nombre.trim().ifBlank { "Nuevo Espacio Jurídico" },
            area = area.trim().ifBlank { "Derecho Paraguayo" },
            descripcion = descripcion.trim(),
            linkedCaseId = linkedCaseId,
            clientScope = clientScope
        )
        dao.insertWorkspace(ws)
        recordAudit(role.name, "CREAR_WORKSPACE", "WORKSPACES", "Espacio '${ws.nombre}' creado")
        return Result.success(ws)
    }

    // --- Prompt Lab ---
    suspend fun savePromptTemplate(
        role: RoyalRole,
        existing: PromptTemplateEntity? = null,
        titulo: String,
        materia: String,
        fuero: String,
        tarea: String,
        contenidoPrompt: String,
        autor: String,
        visibilidad: PromptVisibility,
        esFavorito: Boolean
    ): Result<PromptTemplateEntity> {
        if (visibilidad == PromptVisibility.INSTITUCIONAL) {
            requirePermission(role, RbacAction.MANAGE_INSTITUTIONAL_PROMPTS).onFailure { return Result.failure(it) }
        }
        val entity = PromptTemplateEntity(
            id = existing?.id ?: "prm-${UUID.randomUUID().toString().take(8)}",
            titulo = titulo.trim().ifBlank { "Prompt Jurídico" },
            materia = materia.trim().ifBlank { "General" },
            fuero = fuero.trim().ifBlank { "General" },
            tarea = tarea.trim().ifBlank { "Análisis" },
            contenidoPrompt = contenidoPrompt.trim(),
            autor = autor.ifBlank { role.label },
            version = (existing?.version ?: 0) + 1,
            visibilidad = visibilidad.name,
            evaluacionScore = existing?.evaluacionScore ?: 5,
            esFavorito = esFavorito,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.insertPrompt(entity)
        recordAudit(role.name, "GUARDAR_PROMPT", "PROMPT_LAB", "${entity.titulo} v${entity.version} (${entity.visibilidad})")
        return Result.success(entity)
    }

    suspend fun togglePromptFavorite(prompt: PromptTemplateEntity) {
        dao.insertPrompt(prompt.copy(esFavorito = !prompt.esFavorito, updatedAt = System.currentTimeMillis()))
    }

    // --- Institutional Knowledge Workflow ---
    suspend fun proposeKnowledgeArticle(
        role: RoyalRole,
        titulo: String,
        coleccion: CorpusCollection,
        fuero: String,
        jerarquiaFuente: String,
        contenido: String,
        fuenteOficial: String,
        autor: String
    ): Result<KnowledgeArticleEntity> {
        requirePermission(role, RbacAction.MANAGE_CORPUS_PROPOSE).onFailure { return Result.failure(it) }
        val article = KnowledgeArticleEntity(
            id = "knw-${UUID.randomUUID().toString().take(8)}",
            titulo = titulo.trim(),
            coleccion = coleccion.code,
            fuero = fuero,
            jerarquiaFuente = jerarquiaFuente,
            contenido = contenido.trim(),
            fuenteOficial = fuenteOficial.trim(),
            autor = autor.ifBlank { role.label },
            estadoWorkflow = KnowledgeWorkflowStatus.PROPUESTA.name
        )
        dao.insertKnowledgeArticle(article)
        recordAudit(role.name, "PROPONER_CONOCIMIENTO", "WIKI_CORPUS", "${article.titulo} [Col.${article.coleccion}]")
        return Result.success(article)
    }

    suspend fun transitionKnowledgeStatus(
        role: RoyalRole,
        article: KnowledgeArticleEntity,
        newStatus: KnowledgeWorkflowStatus,
        reviewerName: String,
        motivoRetiro: String = ""
    ): Result<KnowledgeArticleEntity> {
        if (newStatus == KnowledgeWorkflowStatus.PUBLICADA || newStatus == KnowledgeWorkflowStatus.RETIRADA) {
            requirePermission(role, RbacAction.APPROVE_KNOWLEDGE_PUBLICATION).onFailure { return Result.failure(it) }
        } else {
            requirePermission(role, RbacAction.MANAGE_CORPUS_PROPOSE).onFailure { return Result.failure(it) }
        }
        val updated = article.copy(
            estadoWorkflow = newStatus.name,
            revisor = reviewerName.ifBlank { role.label },
            motivoRetiro = if (newStatus == KnowledgeWorkflowStatus.RETIRADA) motivoRetiro else article.motivoRetiro,
            version = article.version + 1,
            updatedAt = System.currentTimeMillis()
        )
        dao.insertKnowledgeArticle(updated)
        recordAudit(role.name, "TRANSICION_CONOCIMIENTO", "WIKI_CORPUS", "${updated.titulo} -> ${newStatus.label}")
        return Result.success(updated)
    }

    // --- Automations with Human Approval Gate ---
    suspend fun approveWorkflow(
        role: RoyalRole,
        workflow: WorkflowAutomationEntity,
        approverName: String
    ): Result<WorkflowAutomationEntity> {
        requirePermission(role, RbacAction.APPROVE_CRITICAL_AUTOMATION).onFailure { return Result.failure(it) }
        val approved = workflow.copy(
            estado = WorkflowExecutionStatus.APROBADA.name,
            aprobadoPor = approverName.ifBlank { role.label },
            updatedAt = System.currentTimeMillis()
        )
        dao.insertWorkflowAutomation(approved)
        recordAudit(role.name, "APROBAR_AUTOMATIZACION", "AUTOMATIZACIONES", "Aprobada '${approved.nombre}' por ${approved.aprobadoPor}")
        return Result.success(approved)
    }

    suspend fun executeWorkflowWithApproval(
        role: RoyalRole,
        workflow: WorkflowAutomationEntity,
        executorName: String
    ): Result<WorkflowAutomationEntity> {
        if (workflow.requiereAprobacionHumana &&
            workflow.estado != WorkflowExecutionStatus.APROBADA.name &&
            workflow.estado != WorkflowExecutionStatus.EJECUTADA.name
        ) {
            return Result.failure(IllegalStateException("Esta automatización requiere aprobación humana previa antes de ejecutarse."))
        }
        if (workflow.ejecucionesRealizadas >= workflow.maxEjecucionesMes) {
            return Result.failure(IllegalStateException("Límite mensual de presupuesto alcanzado (${workflow.maxEjecucionesMes} ejecuciones)."))
        }
        return try {
            val summary = LegalGovernanceHelper.runLocalWorkflowTask(workflow, dao)
            val updated = workflow.copy(
                estado = WorkflowExecutionStatus.EJECUTADA.name,
                ultimaEjecucionPor = executorName.ifBlank { role.label },
                ejecucionesRealizadas = workflow.ejecucionesRealizadas + 1,
                ultimoResultado = summary,
                ultimoError = "",
                updatedAt = System.currentTimeMillis()
            )
            dao.insertWorkflowAutomation(updated)
            recordAudit(role.name, "EJECUTAR_AUTOMATIZACION", "AUTOMATIZACIONES", "${updated.nombre}: $summary")
            Result.success(updated)
        } catch (e: Exception) {
            val failed = workflow.copy(
                estado = WorkflowExecutionStatus.FALLIDA.name,
                reintentos = workflow.reintentos + 1,
                ultimoError = e.localizedMessage ?: "Error en ejecución",
                updatedAt = System.currentTimeMillis()
            )
            dao.insertWorkflowAutomation(failed)
            Result.failure(e)
        }
    }

    // --- Clients / CRM ---
    suspend fun saveClient(client: ClientEntity, isUpdate: Boolean = false): Result<Unit> {
        dao.insertClient(client)
        val cloudResult = firestore?.saveClient(client, isUpdate) ?: Result.success(Unit)
        recordAudit(activeUserId(), if (isUpdate) "ACTUALIZAR_CLIENTE" else "CREAR_CLIENTE", "CRM_CLIENTES", "Cliente ${client.nombre} ${client.apellido}")
        return cloudResult
    }

    suspend fun deleteClient(client: ClientEntity): Result<Unit> {
        dao.deleteClient(client)
        return firestore?.deleteClient(client.id) ?: Result.success(Unit)
    }

    // --- Cases ---
    suspend fun addCase(caseEntity: CaseEntity): Result<Unit> {
        dao.insertCase(caseEntity)
        val cloudResult = firestore?.createCase(caseEntity) ?: Result.success(Unit)
        recordAudit(activeUserId(), "CREAR_EXPEDIENTE", "EXPEDIENTES", "Expediente ${caseEntity.caseNumber} (${caseEntity.status})")
        return cloudResult
    }

    suspend fun updateCase(caseEntity: CaseEntity): Result<Unit> {
        dao.updateCase(caseEntity)
        val cloudResult = firestore?.updateCase(caseEntity) ?: Result.success(Unit)
        recordAudit(activeUserId(), "ACTUALIZAR_EXPEDIENTE", "EXPEDIENTES", "Expediente ${caseEntity.caseNumber} -> ${caseEntity.status}")
        return cloudResult
    }

    suspend fun deleteCase(caseEntity: CaseEntity): Result<Unit> {
        dao.deleteCase(caseEntity)
        val cloudResult = firestore?.deleteCase(caseEntity.id) ?: Result.success(Unit)
        recordAudit(activeUserId(), "ELIMINAR_EXPEDIENTE", "EXPEDIENTES", "Expediente eliminado: ${caseEntity.caseNumber}")
        return cloudResult
    }

    // --- Documents & Versioning ---
    suspend fun saveDocument(doc: DocumentEntity, isUpdate: Boolean = false): Result<Unit> {
        dao.insertDocument(doc)
        if (doc.expedienteId.isNotBlank()) {
            dao.refreshCaseDocumentCount(doc.expedienteId)
        }
        val cloudResult = firestore?.saveDocument(doc, isUpdate) ?: Result.success(Unit)
        recordAudit(activeUserId(), if (isUpdate) "ACTUALIZAR_DOCUMENTO" else "GUARDAR_DOCUMENTO", "DOCUMENTOS", "${doc.nombre} v${doc.version} (${doc.estadoRevision})")
        return cloudResult
    }

    suspend fun createDocumentVersion(baseDoc: DocumentEntity, newContent: String): Result<DocumentEntity> {
        val nextVersion = baseDoc.version + 1
        val newHash = SecurityManager.generateSha256Checksum("$newContent-${System.currentTimeMillis()}")
        val versioned = baseDoc.copy(
            id = UUID.randomUUID().toString(),
            version = nextVersion,
            contenido = newContent,
            estadoRevision = DocumentReviewStatus.BORRADOR_IA.name,
            sha256Hash = newHash,
            parentDocId = baseDoc.parentDocId.ifBlank { baseDoc.id },
            createdAt = System.currentTimeMillis()
        )
        val res = saveDocument(versioned, isUpdate = false)
        return if (res.isSuccess) Result.success(versioned) else Result.failure(res.exceptionOrNull() ?: Exception("Error al versionar"))
    }

    suspend fun approveDocument(doc: DocumentEntity, role: RoyalRole = RoyalRole.ABOGADO_SENIOR): Result<DocumentEntity> {
        requirePermission(role, RbacAction.APPROVE_DOCUMENT).onFailure { return Result.failure(it) }
        val updated = doc.copy(
            estadoRevision = DocumentReviewStatus.REVISADO_APROBADO.name,
            sha256Hash = SecurityManager.generateSha256Checksum("${doc.contenido}-APPROVED-${doc.version}")
        )
        val res = saveDocument(updated, isUpdate = true)
        return if (res.isSuccess) Result.success(updated) else Result.failure(res.exceptionOrNull() ?: Exception("Error al aprobar"))
    }

    suspend fun deleteDocument(doc: DocumentEntity): Result<Unit> {
        dao.deleteDocument(doc)
        if (doc.expedienteId.isNotBlank()) {
            dao.refreshCaseDocumentCount(doc.expedienteId)
        }
        return firestore?.deleteDocument(doc.id) ?: Result.success(Unit)
    }

    fun renderTemplate(template: TemplateEntity, variables: Map<String, String>): String {
        var result = template.contenidoTemplate
        variables.forEach { (key, value) ->
            val replacement = value.trim().ifBlank { "[PENDIENTE: $key]" }
            result = result.replace("{{$key}}", replacement)
        }
        return result
    }

    suspend fun refineDocumentWithAi(
        templateName: String,
        draftBody: String,
        linkedCase: CaseEntity?
    ): Result<String> = aiService.refineDocumentWithAi(templateName, draftBody, linkedCase)

    // --- Conversations ---
    suspend fun saveConsultationToCase(
        caseId: String,
        userId: String,
        title: String,
        chatMessages: List<ChatMessage>
    ): Result<ConversationEntity> {
        val convId = UUID.randomUUID().toString()
        val conversation = ConversationEntity(
            id = convId,
            expedienteId = caseId,
            usuarioId = userId,
            titulo = title.ifBlank { "Consulta Jurídica IA" }.take(200)
        )
        dao.insertConversation(conversation)
        val entities = chatMessages.map { msg ->
            MessageEntity(
                id = UUID.randomUUID().toString(),
                conversacionId = convId,
                rol = if (msg.isFromUser) "user" else "assistant",
                contenido = msg.text,
                citasJoined = msg.citations.joinToString("|"),
                esBorrador = msg.isDraftTemplate,
                createdAt = msg.timestamp
            )
        }
        entities.forEach { dao.insertMessage(it) }
        val cloudResult = firestore?.saveConversationAndMessages(conversation, entities) ?: Result.success(Unit)
        recordAudit(userId, "GUARDAR_CONSULTA_IA", "CHAT_IA", "Consulta '${conversation.titulo}' vinculada al expediente $caseId")
        return if (cloudResult.isSuccess) Result.success(conversation) else Result.failure(cloudResult.exceptionOrNull() ?: Exception("Error sincronizando"))
    }

    // --- AI Gateway & Hybrid RAG with RBAC Corpus Isolation ---
    fun computeAllowedCollections(role: RoyalRole, agentSpec: LegalAgentSpec?): Set<CorpusCollection> {
        val roleAllowed = CorpusCollection.entries.filter { RbacPolicy.canAccessCollection(role, it) }.toSet()
        return if (agentSpec == null) roleAllowed else roleAllowed.intersect(agentSpec.allowedCollections.toSet())
    }

    suspend fun streamLegalResponse(
        prompt: String,
        isProfessionalProfile: Boolean,
        linkedCase: CaseEntity? = null
    ): Flow<LegalStreamEvent> {
        val norms = dao.getAllNormativas().first().ifEmpty { ParaguayanLawData.seedNormativas }
        val juris = dao.getAllJurisprudencias().first().ifEmpty { ParaguayanLawData.seedJurisprudencias }
        return aiService.streamLegalConsultation(prompt, isProfessionalProfile, norms, juris, linkedCase)
    }

    suspend fun streamAdvancedLegalResponse(
        prompt: String,
        fuero: String,
        analysisOption: AnalysisOption,
        isProfessionalProfile: Boolean,
        conversationHistory: List<Pair<Boolean, String>>,
        linkedCase: CaseEntity? = null,
        attachment: PendingChatAttachment? = null,
        role: RoyalRole = RoyalRole.ABOGADO_SENIOR,
        agentSpec: LegalAgentSpec? = null,
        languageMode: String = "es-PY"
    ): Flow<LegalStreamEvent> {
        val norms = dao.getAllNormativas().first().ifEmpty { ParaguayanLawData.seedNormativas }
        val juris = dao.getAllJurisprudencias().first().ifEmpty { ParaguayanLawData.seedJurisprudencias }
        val knowledge = dao.getAllKnowledgeArticles().first().ifEmpty { ParaguayanLawData.seedKnowledgeArticles }
        val allowedCollections = computeAllowedCollections(role, agentSpec)
        val canReadCase = linkedCase != null && CorpusCollection.E_CONFIDENCIAL_CLIENTE in allowedCollections
        val caseDocs = if (canReadCase) dao.getDocumentsByCase(linkedCase!!.id).first() else emptyList()
        val ragMatches = LegalRagEngine.retrieveHybridContext(
            query = prompt,
            normativas = norms,
            jurisprudencias = juris,
            caseDocuments = caseDocs,
            linkedCase = if (canReadCase) linkedCase else null,
            fueroFilter = fuero,
            knowledgeArticles = knowledge,
            allowedCollections = allowedCollections
        )
        return aiService.streamAdvancedLegalConsultation(
            prompt = prompt,
            fuero = fuero,
            analysisOption = analysisOption,
            isProfessionalProfile = isProfessionalProfile,
            ragMatches = ragMatches,
            conversationHistory = conversationHistory,
            linkedCase = if (canReadCase) linkedCase else null,
            attachment = attachment,
            agentSpec = agentSpec,
            languageMode = languageMode
        )
    }

    suspend fun generateStructuredLegalResponse(
        prompt: String,
        fuero: String,
        analysisOption: AnalysisOption,
        isProfessionalProfile: Boolean,
        linkedCase: CaseEntity? = null,
        role: RoyalRole = RoyalRole.ABOGADO_SENIOR,
        agentSpec: LegalAgentSpec? = null,
        languageMode: String = "es-PY"
    ): Result<Pair<StructuredLegalAnswer, List<String>>> {
        val norms = dao.getAllNormativas().first().ifEmpty { ParaguayanLawData.seedNormativas }
        val juris = dao.getAllJurisprudencias().first().ifEmpty { ParaguayanLawData.seedJurisprudencias }
        val knowledge = dao.getAllKnowledgeArticles().first().ifEmpty { ParaguayanLawData.seedKnowledgeArticles }
        val allowedCollections = computeAllowedCollections(role, agentSpec)
        val canReadCase = linkedCase != null && CorpusCollection.E_CONFIDENCIAL_CLIENTE in allowedCollections
        val caseDocs = if (canReadCase) dao.getDocumentsByCase(linkedCase!!.id).first() else emptyList()
        val ragMatches = LegalRagEngine.retrieveHybridContext(
            query = prompt,
            normativas = norms,
            jurisprudencias = juris,
            caseDocuments = caseDocs,
            linkedCase = if (canReadCase) linkedCase else null,
            fueroFilter = fuero,
            knowledgeArticles = knowledge,
            allowedCollections = allowedCollections
        )
        val t0 = System.currentTimeMillis()
        val res = aiService.generateStructuredConsultation(
            prompt = prompt,
            fuero = fuero,
            analysisOption = analysisOption,
            isProfessionalProfile = isProfessionalProfile,
            ragMatches = ragMatches,
            linkedCase = if (canReadCase) linkedCase else null,
            agentSpec = agentSpec,
            languageMode = languageMode
        )
        logAiExecution(
            userId = activeUserId(),
            role = role,
            workspaceId = "ws-general",
            agentId = agentSpec?.id ?: "ag-legislacion",
            modelo = LegalAiService.MODEL_CHAT_DEFAULT,
            modulo = "CHAT_DICTAMEN",
            latenciaMs = System.currentTimeMillis() - t0,
            charsEntrada = prompt.length,
            charsSalida = res.getOrNull()?.analisisJuridico?.length ?: 0,
            fuentesUsadasCount = ragMatches.size,
            citasVerificablesCount = res.getOrNull()?.normativaAplicable?.size ?: 0,
            exito = res.isSuccess,
            errorMensaje = res.exceptionOrNull()?.message.orEmpty()
        )
        return res.map { answer ->
            val citations = (ragMatches.map { it.citationLabel } + answer.fuentesOficiales).distinct()
            answer to citations
        }
    }

    // --- Studio AI (Resumidor, Estratégico, Multimodal) ---
    suspend fun generateLegalSummary(
        role: RoyalRole,
        profile: SummaryProfile,
        sourceName: String,
        sourceText: String,
        agentSpec: LegalAgentSpec? = null,
        workspaceId: String = "ws-general"
    ): Result<LegalSummaryOutput> {
        val t0 = System.currentTimeMillis()
        val res = studioAiService.generateLegalSummary(profile, sourceName, sourceText, agentSpec)
        logAiExecution(
            userId = activeUserId(),
            role = role,
            workspaceId = workspaceId,
            agentId = agentSpec?.id ?: "ag-resumidor",
            modelo = LegalAiService.MODEL_CHAT_DEFAULT,
            modulo = "RESUMIDOR_LEGAL",
            latenciaMs = System.currentTimeMillis() - t0,
            charsEntrada = sourceText.length,
            charsSalida = res.getOrNull()?.resumenGeneral?.length ?: 0,
            fuentesUsadasCount = 1,
            citasVerificablesCount = res.getOrNull()?.fuentesCitadas?.size ?: 0,
            exito = res.isSuccess,
            errorMensaje = res.exceptionOrNull()?.message.orEmpty()
        )
        return res
    }

    suspend fun generateStrategicAnalysis(
        role: RoyalRole,
        caseTitle: String,
        factsAndContext: String,
        fuero: String,
        workspaceId: String = "ws-general"
    ): Result<StrategicAnalysisOutput> {
        val t0 = System.currentTimeMillis()
        val res = studioAiService.generateStrategicAnalysis(caseTitle, factsAndContext, fuero)
        logAiExecution(
            userId = activeUserId(),
            role = role,
            workspaceId = workspaceId,
            agentId = "ag-orquestador",
            modelo = LegalAiService.MODEL_CHAT_DEFAULT,
            modulo = "ANALISIS_ESTRATEGICO",
            latenciaMs = System.currentTimeMillis() - t0,
            charsEntrada = factsAndContext.length,
            charsSalida = res.getOrNull()?.escenarioProbable?.length ?: 0,
            fuentesUsadasCount = 1,
            citasVerificablesCount = res.getOrNull()?.cuestionesControvertidas?.size ?: 0,
            exito = res.isSuccess,
            errorMensaje = res.exceptionOrNull()?.message.orEmpty()
        )
        return res
    }

    suspend fun analyzeMultimodalFile(
        role: RoyalRole,
        fileName: String,
        mimeType: String,
        sha256: String,
        textContent: String? = null,
        imageBitmap: Bitmap? = null,
        binaryBytes: ByteArray? = null,
        pagesTotal: Int = 1,
        workspaceId: String = "ws-general"
    ): Result<MultimodalAnalysisReport> {
        val t0 = System.currentTimeMillis()
        val res = studioAiService.analyzeMultimodalAttachment(
            fileName = fileName,
            mimeType = mimeType,
            sha256 = sha256,
            textContent = textContent,
            imageBitmap = imageBitmap,
            binaryBytes = binaryBytes,
            pagesTotal = pagesTotal
        )
        logAiExecution(
            userId = activeUserId(),
            role = role,
            workspaceId = workspaceId,
            agentId = "ag-resumidor",
            modelo = LegalAiService.MODEL_CHAT_DEFAULT,
            modulo = "MULTIMODAL",
            latenciaMs = System.currentTimeMillis() - t0,
            charsEntrada = textContent?.length ?: binaryBytes?.size ?: 0,
            charsSalida = res.getOrNull()?.summary?.length ?: 0,
            fuentesUsadasCount = 1,
            citasVerificablesCount = res.getOrNull()?.extractedFieldsOrTables?.size ?: 0,
            exito = res.isSuccess,
            errorMensaje = res.exceptionOrNull()?.message.orEmpty()
        )
        return res
    }

    suspend fun synthesizeLegalSpeech(text: String): Result<GeneratedAudioPayload> = aiService.synthesizeSpeech(text)

    suspend fun createDraftFromChat(caseId: String, title: String, content: String, userId: String): Result<DocumentEntity> {
        val cleanTitle = title.trim().ifBlank { "Borrador desde Asistente IA" }.take(140)
        val hash = SecurityManager.generateSha256Checksum("$cleanTitle-$content-${System.currentTimeMillis()}")
        val doc = DocumentEntity(
            id = UUID.randomUUID().toString(),
            expedienteId = caseId.ifBlank { "general" },
            nombre = cleanTitle,
            tipo = "ESCRITO_IA",
            version = 1,
            archivoUrl = "",
            contenido = content,
            estadoRevision = DocumentReviewStatus.BORRADOR_IA.name,
            sha256Hash = hash
        )
        saveDocument(doc, isUpdate = false)
        recordAudit(userId, "BORRADOR_DESDE_CHAT", "CHAT_IA", "Borrador '$cleanTitle' guardado desde Chat IA")
        return Result.success(doc)
    }

    // --- Contract Analysis ---
    suspend fun analyzeAndSaveContract(
        documentId: String,
        documentName: String,
        contractText: String
    ): Result<Pair<ContractAnalysisEntity, List<ContractFindingEntity>>> {
        val aiResult: Result<ContractAnalysisOutput> = aiService.analyzeContract(documentName, contractText)
        val output = aiResult.getOrElse { return Result.failure(it) }
        val analysisId = UUID.randomUUID().toString()
        val analysisEntity = ContractAnalysisEntity(
            id = analysisId,
            documentoId = documentId,
            nombreDocumento = documentName,
            riesgoGeneral = output.overallRisk,
            resumen = output.summary,
            recomendaciones = output.recommendations,
            revisadoPorAbogado = false
        )
        val findingEntities = output.findings.map { f ->
            ContractFindingEntity(
                id = UUID.randomUUID().toString(),
                analisisId = analysisId,
                tipo = f.findingType,
                nivelRiesgo = f.riskLevel,
                clausulaFragmento = f.clauseExcerpt,
                descripcion = f.description
            )
        }
        dao.insertContractAnalysis(analysisEntity)
        dao.insertFindings(findingEntities)
        firestore?.saveContractAnalysis(analysisEntity, findingEntities)
        recordAudit(activeUserId(), "ANALISIS_CONTRATO", "ANALISIS_CONTRATOS", "Análisis '$documentName' • Riesgo: ${output.overallRisk}")
        return Result.success(analysisEntity to findingEntities)
    }

    suspend fun markContractReviewed(analysis: ContractAnalysisEntity): Result<Unit> {
        dao.markContractReviewed(analysis.id, true)
        val res = firestore?.markContractReviewed(analysis.id, true, analysis.recomendaciones) ?: Result.success(Unit)
        recordAudit(activeUserId(), "APROBAR_ANALISIS_CONTRATO", "ANALISIS_CONTRATOS", "Revisión aprobada para ${analysis.nombreDocumento}")
        return res
    }

    // --- Deadlines & Alerts ---
    suspend fun addDeadline(deadline: DeadlineEntity): Result<Unit> {
        dao.insertDeadline(deadline)
        val res = firestore?.saveEvent(deadline, isUpdate = false) ?: Result.success(Unit)
        recordAudit(activeUserId(), "AGENDAR_EVENTO", "AGENDA_PLAZOS", "${deadline.eventType}: ${deadline.title}")
        return res
    }

    suspend fun toggleDeadlineCompleted(deadline: DeadlineEntity): Result<Unit> {
        val updated = deadline.copy(isCompleted = !deadline.isCompleted)
        dao.updateDeadline(updated)
        return firestore?.saveEvent(updated, isUpdate = true) ?: Result.success(Unit)
    }

    suspend fun markDeadlineAlertSent(deadline: DeadlineEntity, userId: String, message: String) {
        val updated = deadline.copy(alertSent = true)
        dao.updateDeadline(updated)
        dao.insertAlert(AlertEntity(UUID.randomUUID().toString(), deadline.id, userId, deadline.reminderDaysBefore, true, mensaje = message))
        firestore?.saveEvent(updated, isUpdate = true)
        recordAudit(userId, "ALERTA_ENVIADA", "AGENDA_PLAZOS", message)
    }

    suspend fun deleteDeadline(deadline: DeadlineEntity): Result<Unit> {
        dao.deleteDeadline(deadline)
        return firestore?.deleteEvent(deadline.id) ?: Result.success(Unit)
    }

    // --- Laws Search ---
    fun getAllLaws(): List<LawArticle> = ParaguayanLawData.paraguayanLaws

    fun searchLaws(query: String, fieldFilter: LegalField?): List<LawArticle> {
        val normQuery = normalizeForSearch(query)
        val tokens = normQuery.split(Regex("\\s+")).filter { it.length >= 2 }
        return ParaguayanLawData.paraguayanLaws
            .filter { fieldFilter == null || it.field == fieldFilter }
            .mapNotNull { law ->
                if (normQuery.isBlank()) {
                    law to 0
                } else {
                    val normTitle = normalizeForSearch(law.title)
                    val normArt = normalizeForSearch(law.articleNumber)
                    val normCode = normalizeForSearch(law.codeName)
                    val normBody = normalizeForSearch("${law.content} ${law.jurisprudenceQuote.orEmpty()}")
                    var score = 0
                    if (normArt.contains(normQuery)) score += 10
                    if (normTitle.contains(normQuery)) score += 8
                    if (normCode.contains(normQuery)) score += 6
                    if (normBody.contains(normQuery)) score += 4
                    if (tokens.isNotEmpty() && tokens.all { tok -> normArt.contains(tok) || normTitle.contains(tok) || normCode.contains(tok) || normBody.contains(tok) }) {
                        score += tokens.size * 2
                    }
                    if (score > 0) law to score else null
                }
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun normalizeForSearch(raw: String): String {
        val decomposed = java.text.Normalizer.normalize(raw.lowercase(), java.text.Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }

    // --- Telemetry & Backup ---
    suspend fun logAiExecution(
        userId: String,
        role: RoyalRole,
        workspaceId: String,
        agentId: String,
        modelo: String,
        modulo: String,
        latenciaMs: Long,
        charsEntrada: Int,
        charsSalida: Int,
        fuentesUsadasCount: Int,
        citasVerificablesCount: Int,
        exito: Boolean,
        errorMensaje: String = ""
    ) {
        dao.insertAiExecutionLog(
            AiExecutionLogEntity(
                id = UUID.randomUUID().toString(),
                usuarioId = userId,
                rol = role.name,
                workspaceId = workspaceId,
                agenteId = agentId,
                modelo = modelo,
                modulo = modulo,
                latenciaMs = latenciaMs,
                charsEntrada = charsEntrada,
                charsSalida = charsSalida,
                fuentesUsadasCount = fuentesUsadasCount,
                citasVerificablesCount = citasVerificablesCount,
                exito = exito,
                errorMensaje = errorMensaje
            )
        )
    }

    suspend fun exportFullWorkspaceBackupJson(role: RoyalRole): Result<Pair<String, String>> {
        requirePermission(role, RbacAction.EXPORT_REPORTS).onFailure { return Result.failure(it) }
        val result = LegalGovernanceHelper.buildBackupJson(dao)
        recordAudit(role.name, "EXPORTAR_BACKUP_JSON", "GOBERNANZA", "Respaldo JSON generado • SHA-256: ${result.second.take(12)}...")
        return Result.success(result)
    }

    suspend fun restoreWorkspaceBackupJson(role: RoyalRole, jsonContent: String): Result<String> {
        requirePermission(role, RbacAction.RESTORE_BACKUP).onFailure { return Result.failure(it) }
        return try {
            val summary = LegalGovernanceHelper.restoreFromBackupJson(jsonContent, dao)
            recordAudit(role.name, "RESTAURAR_BACKUP_JSON", "GOBERNANZA", summary)
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("JSON de respaldo inválido: ${e.localizedMessage}"))
        }
    }

    suspend fun recordAudit(userId: String, accion: String, modulo: String, detalle: String) {
        val entry = AuditLogEntity(UUID.randomUUID().toString(), userId, accion, modulo, detalle)
        dao.insertAuditLog(entry)
        firestore?.logAudit(entry)
    }
}
