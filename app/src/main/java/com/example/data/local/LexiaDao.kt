package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LexiaDao {
    // --- Usuarios ---
    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observeUser(id: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    // --- Clientes / CRM ---
    @Query("SELECT * FROM clientes ORDER BY createdAt DESC")
    fun getAllClients(): Flow<List<ClientEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClients(clients: List<ClientEntity>)

    @Query("DELETE FROM clientes WHERE id NOT IN (:ids)")
    suspend fun deleteClientsNotIn(ids: List<String>)

    @Query("DELETE FROM clientes")
    suspend fun clearAllClients()

    @Transaction
    suspend fun reconcileClients(items: List<ClientEntity>) {
        if (items.isEmpty()) {
            clearAllClients()
        } else {
            insertClients(items)
            if (items.size <= 500) {
                deleteClientsNotIn(items.map { it.id })
            }
        }
    }

    @Delete
    suspend fun deleteClient(client: ClientEntity)

    // --- Expedientes ---
    @Query("SELECT * FROM cases ORDER BY lastUpdated DESC")
    fun getAllCases(): Flow<List<CaseEntity>>

    @Query("SELECT * FROM cases WHERE id = :id")
    suspend fun getCaseById(id: String): CaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCase(caseEntity: CaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCases(cases: List<CaseEntity>)

    @Query("DELETE FROM cases WHERE id NOT IN (:ids)")
    suspend fun deleteCasesNotIn(ids: List<String>)

    @Query("DELETE FROM cases")
    suspend fun clearAllCases()

    @Transaction
    suspend fun reconcileCases(items: List<CaseEntity>) {
        if (items.isEmpty()) {
            clearAllCases()
        } else {
            insertCases(items)
            if (items.size <= 500) {
                deleteCasesNotIn(items.map { it.id })
            }
        }
    }

    @Update
    suspend fun updateCase(caseEntity: CaseEntity)

    @Delete
    suspend fun deleteCase(caseEntity: CaseEntity)

    @Query("UPDATE cases SET documentsCount = (SELECT COUNT(*) FROM documentos WHERE expedienteId = :caseId), lastUpdated = :updatedAt WHERE id = :caseId")
    suspend fun refreshCaseDocumentCount(caseId: String, updatedAt: Long = System.currentTimeMillis())

    // --- Documentos y Versionado ---
    @Query("SELECT * FROM documentos ORDER BY createdAt DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documentos WHERE expedienteId = :caseId ORDER BY createdAt DESC")
    fun getDocumentsByCase(caseId: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documentos WHERE expedienteId = :caseId AND (nombre LIKE '%' || :query || '%' OR contenido LIKE '%' || :query || '%') ORDER BY version DESC")
    fun searchDocumentsInCase(caseId: String, query: String): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(docs: List<DocumentEntity>)

    @Query("DELETE FROM documentos WHERE id NOT IN (:ids)")
    suspend fun deleteDocumentsNotIn(ids: List<String>)

    @Query("DELETE FROM documentos")
    suspend fun clearAllDocuments()

    @Transaction
    suspend fun reconcileDocuments(items: List<DocumentEntity>) {
        if (items.isEmpty()) {
            clearAllDocuments()
        } else {
            insertDocuments(items)
            if (items.size <= 500) {
                deleteDocumentsNotIn(items.map { it.id })
            }
        }
    }

    @Delete
    suspend fun deleteDocument(doc: DocumentEntity)

    // --- Plantillas ---
    @Query("SELECT * FROM plantillas ORDER BY nombre ASC")
    fun getAllTemplates(): Flow<List<TemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<TemplateEntity>)

    // --- Conversaciones y Mensajes ---
    @Query("SELECT * FROM conversaciones ORDER BY createdAt DESC")
    fun getAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversaciones WHERE expedienteId = :caseId ORDER BY createdAt DESC")
    fun getConversationsByCase(caseId: String): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conv: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<ConversationEntity>)

    @Query("DELETE FROM conversaciones WHERE id NOT IN (:ids)")
    suspend fun deleteConversationsNotIn(ids: List<String>)

    @Query("DELETE FROM conversaciones")
    suspend fun clearAllConversations()

    @Transaction
    suspend fun reconcileConversations(items: List<ConversationEntity>) {
        if (items.isEmpty()) {
            clearAllConversations()
        } else {
            insertConversations(items)
            if (items.size <= 500) {
                deleteConversationsNotIn(items.map { it.id })
            }
        }
    }

    @Query("SELECT * FROM mensajes WHERE conversacionId = :convId ORDER BY createdAt ASC")
    fun getMessagesByConversation(convId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    // --- Normativas y Jurisprudencias ---
    @Query("SELECT * FROM normativas ORDER BY titulo ASC")
    fun getAllNormativas(): Flow<List<NormativaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNormativas(items: List<NormativaEntity>)

    @Query("SELECT * FROM jurisprudencias ORDER BY fecha DESC")
    fun getAllJurisprudencias(): Flow<List<JurisprudenciaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJurisprudencias(items: List<JurisprudenciaEntity>)

    // --- Agenda y Plazos (Eventos) ---
    @Query("SELECT * FROM deadlines ORDER BY dueDateMillis ASC")
    fun getAllDeadlines(): Flow<List<DeadlineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadline(deadline: DeadlineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadlines(deadlines: List<DeadlineEntity>)

    @Query("DELETE FROM deadlines WHERE id NOT IN (:ids)")
    suspend fun deleteDeadlinesNotIn(ids: List<String>)

    @Query("DELETE FROM deadlines")
    suspend fun clearAllDeadlines()

    @Transaction
    suspend fun reconcileDeadlines(items: List<DeadlineEntity>) {
        if (items.isEmpty()) {
            clearAllDeadlines()
        } else {
            insertDeadlines(items)
            if (items.size <= 500) {
                deleteDeadlinesNotIn(items.map { it.id })
            }
        }
    }

    @Update
    suspend fun updateDeadline(deadline: DeadlineEntity)

    @Delete
    suspend fun deleteDeadline(deadline: DeadlineEntity)

    @Query("UPDATE deadlines SET isCompleted = :completed WHERE id = :id")
    suspend fun setDeadlineCompleted(id: String, completed: Boolean)

    @Query("UPDATE deadlines SET alertSent = :sent WHERE id = :id")
    suspend fun setDeadlineAlertSent(id: String, sent: Boolean)

    // --- Alertas ---
    @Query("SELECT * FROM alertas ORDER BY sentAt DESC")
    fun getAllAlerts(): Flow<List<AlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertEntity)

    // --- Análisis de Contratos y Hallazgos ---
    @Query("SELECT * FROM analisis_contratos ORDER BY createdAt DESC")
    fun getAllContractAnalyses(): Flow<List<ContractAnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContractAnalysis(analysis: ContractAnalysisEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContractAnalyses(analyses: List<ContractAnalysisEntity>)

    @Query("DELETE FROM analisis_contratos WHERE id NOT IN (:ids)")
    suspend fun deleteContractAnalysesNotIn(ids: List<String>)

    @Query("DELETE FROM analisis_contratos")
    suspend fun clearAllContractAnalyses()

    @Transaction
    suspend fun reconcileContractAnalyses(items: List<ContractAnalysisEntity>) {
        if (items.isEmpty()) {
            clearAllContractAnalyses()
        } else {
            insertContractAnalyses(items)
            if (items.size <= 500) {
                deleteContractAnalysesNotIn(items.map { it.id })
            }
        }
    }

    @Query("UPDATE analisis_contratos SET revisadoPorAbogado = :reviewed WHERE id = :id")
    suspend fun markContractReviewed(id: String, reviewed: Boolean)

    @Query("SELECT * FROM hallazgos WHERE analisisId = :analysisId")
    fun getFindingsForAnalysis(analysisId: String): Flow<List<ContractFindingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFindings(findings: List<ContractFindingEntity>)

    // --- Auditoría ---
    @Query("SELECT * FROM auditoria ORDER BY createdAt DESC LIMIT 150")
    fun getAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    // --- Espacios de Trabajo (Workspaces) ---
    @Query("SELECT * FROM workspaces ORDER BY createdAt ASC")
    fun getAllWorkspaces(): Flow<List<WorkspaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkspace(workspace: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkspaces(workspaces: List<WorkspaceEntity>)

    @Delete
    suspend fun deleteWorkspace(workspace: WorkspaceEntity)

    // --- Laboratorio de Prompts ---
    @Query("SELECT * FROM prompts_lab ORDER BY esFavorito DESC, updatedAt DESC")
    fun getAllPrompts(): Flow<List<PromptTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompt(prompt: PromptTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompts(prompts: List<PromptTemplateEntity>)

    @Delete
    suspend fun deletePrompt(prompt: PromptTemplateEntity)

    // --- Conocimiento Institucional / Wiki & Corpus ---
    @Query("SELECT * FROM conocimiento_institucional ORDER BY updatedAt DESC")
    fun getAllKnowledgeArticles(): Flow<List<KnowledgeArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeArticle(article: KnowledgeArticleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeArticles(articles: List<KnowledgeArticleEntity>)

    @Delete
    suspend fun deleteKnowledgeArticle(article: KnowledgeArticleEntity)

    // --- Automatizaciones Jurídicas ---
    @Query("SELECT * FROM automatizaciones ORDER BY updatedAt DESC")
    fun getAllWorkflowAutomations(): Flow<List<WorkflowAutomationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflowAutomation(workflow: WorkflowAutomationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflowAutomations(workflows: List<WorkflowAutomationEntity>)

    @Delete
    suspend fun deleteWorkflowAutomation(workflow: WorkflowAutomationEntity)

    // --- Telemetría AI Gateway ---
    @Query("SELECT * FROM ejecuciones_ia ORDER BY createdAt DESC LIMIT 200")
    fun getAllAiExecutionLogs(): Flow<List<AiExecutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiExecutionLog(log: AiExecutionLogEntity)
}
