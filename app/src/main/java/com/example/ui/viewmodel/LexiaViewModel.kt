package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.domain.CitationVerificationDialogState
import com.example.data.domain.CitationVerificationService
import com.example.data.domain.DeadlineDayType
import com.example.data.domain.ParaguayDeadlineCalculator
import com.example.data.domain.VerifiedCitationItem
import com.example.data.export.DocumentExporter
import com.example.data.export.DocumentFileHelper
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.LegalAiService
import com.example.data.remote.LegalStreamEvent
import com.example.data.remote.LegalTtsPlayer
import com.example.data.repository.LegalRepository
import com.example.data.repository.ParaguayanLawData
import com.example.data.security.NotificationHelper
import com.example.data.security.SecurityManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val VM_TAG = "LexiaViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class LexiaViewModel(
    application: Application,
    val currentUserId: String
) : AndroidViewModel(application) {

    private val database = LexiaDatabase.getDatabase(application)
    private val firestoreRepo = FirestoreRepository(application)
    private val prefsManager = UserPreferencesManager(application)
    val repository = LegalRepository(dao = database.lexiaDao(), firestore = firestoreRepo)

    // 5-Pillar + Sub-tab Navigation (Default: Centro IA per user preference)
    private val _currentScreen = MutableStateFlow(ScreenDestination.AI_HUB)
    val currentScreen: StateFlow<ScreenDestination> = _currentScreen.asStateFlow()

    private val _studioTab = MutableStateFlow(StudioTab.GENERATOR)
    val studioTab: StateFlow<StudioTab> = _studioTab.asStateFlow()

    private val _knowledgeTab = MutableStateFlow(KnowledgeTab.OFFICIAL_SOURCES)
    val knowledgeTab: StateFlow<KnowledgeTab> = _knowledgeTab.asStateFlow()

    private val _governanceTab = MutableStateFlow(GovernanceTab.EXECUTIVE_BI)
    val governanceTab: StateFlow<GovernanceTab> = _governanceTab.asStateFlow()

    private val _legalContextSubTab = MutableStateFlow(LegalContextSubTab.CASES)
    val legalContextSubTab: StateFlow<LegalContextSubTab> = _legalContextSubTab.asStateFlow()

    private val _showGlobalSearch = MutableStateFlow(false)
    val showGlobalSearch: StateFlow<Boolean> = _showGlobalSearch.asStateFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    // 9-Role RBAC + Backward-compatible PlatformRole & Plain Language mode
    private val _royalRole = MutableStateFlow(RoyalRole.ABOGADO_SENIOR)
    val royalRole: StateFlow<RoyalRole> = _royalRole.asStateFlow()

    private val _platformRole = MutableStateFlow(PlatformRole.ABOGADO)
    val platformRole: StateFlow<PlatformRole> = _platformRole.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfile.ABOGADO)
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(false)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _activeWorkspaceId = MutableStateFlow("ws-general")
    val activeWorkspaceId: StateFlow<String> = _activeWorkspaceId.asStateFlow()

    private val _selectedAgentId = MutableStateFlow(LegalAgentRegistry.agents.first().id)
    val selectedAgentId: StateFlow<String> = _selectedAgentId.asStateFlow()

    private val _selectedLanguageMode = MutableStateFlow("es-PY")
    val selectedLanguageMode: StateFlow<String> = _selectedLanguageMode.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow(CloudSyncStatus.LOCAL)
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private val _lastCloudSyncEpochMs = MutableStateFlow<Long?>(null)
    val lastCloudSyncEpochMs: StateFlow<Long?> = _lastCloudSyncEpochMs.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    private val cloudSyncJobs = mutableListOf<Job>()
    private val syncedConvIds = mutableSetOf<String>()
    private val syncedAnalysisIds = mutableSetOf<String>()

    // Reactive Flows from Room v3 (19 tables)
    val clients: StateFlow<List<ClientEntity>> = repository.allClients.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val cases: StateFlow<List<CaseEntity>> = repository.allCases.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val deadlines: StateFlow<List<DeadlineEntity>> = combine(repository.allDeadlines, _nowEpochMs) { items, now ->
        items.map { d ->
            d.copy(businessDaysRemaining = ParaguayDeadlineCalculator.remainingBusinessDays(d.dueDateMillis, now))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val allDocuments: StateFlow<List<DocumentEntity>> = repository.allDocuments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val templates: StateFlow<List<TemplateEntity>> = repository.allTemplates.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val savedConversations: StateFlow<List<ConversationEntity>> = repository.allConversations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val normativas: StateFlow<List<NormativaEntity>> = repository.allNormativas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val jurisprudencias: StateFlow<List<JurisprudenciaEntity>> = repository.allJurisprudencias.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val alerts: StateFlow<List<AlertEntity>> = repository.allAlerts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val contractAnalyses: StateFlow<List<ContractAnalysisEntity>> = repository.allContractAnalyses.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val persistedAuditLogs: StateFlow<List<AuditLogEntity>> = repository.allAuditLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val workspaces: StateFlow<List<WorkspaceEntity>> = repository.allWorkspaces.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val prompts: StateFlow<List<PromptTemplateEntity>> = repository.allPrompts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val knowledgeArticles: StateFlow<List<KnowledgeArticleEntity>> = repository.allKnowledgeArticles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val workflows: StateFlow<List<WorkflowAutomationEntity>> = repository.allWorkflows.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val aiExecutionLogs: StateFlow<List<AiExecutionLogEntity>> = repository.allAiExecutionLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val securityAuditLog: StateFlow<List<String>> = persistedAuditLogs
        .map { logs -> logs.map { "[${it.modulo}] ${it.detalle}" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Delegated Support for Studio, Knowledge, Automations, Backup
    val support = LexiaViewModelSupport(
        repository = repository,
        scope = viewModelScope,
        activeRoleProvider = { _royalRole.value },
        activeWorkspaceProvider = { _activeWorkspaceId.value },
        activeAgentIdProvider = { _selectedAgentId.value },
        onFeedback = { showFeedback(it) }
    )

    // Chat State
    private val ttsPlayer = LegalTtsPlayer(application)
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()
    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()
    private val _chatInputText = MutableStateFlow("")
    val chatInputText: StateFlow<String> = _chatInputText.asStateFlow()
    private val _linkedChatCaseId = MutableStateFlow<String?>(null)
    val linkedChatCaseId: StateFlow<String?> = _linkedChatCaseId.asStateFlow()
    private val _selectedAnalysisOption = MutableStateFlow(AnalysisOption.WEB_SEARCH)
    val selectedAnalysisOption: StateFlow<AnalysisOption> = _selectedAnalysisOption.asStateFlow()
    private val _selectedFuero = MutableStateFlow("General")
    val selectedFuero: StateFlow<String> = _selectedFuero.asStateFlow()
    private val _isTemporaryChat = MutableStateFlow(false)
    val isTemporaryChat: StateFlow<Boolean> = _isTemporaryChat.asStateFlow()
    private val _isStructuredMode = MutableStateFlow(false)
    val isStructuredMode: StateFlow<Boolean> = _isStructuredMode.asStateFlow()
    private val _pendingAttachment = MutableStateFlow<PendingChatAttachment?>(null)
    val pendingAttachment: StateFlow<PendingChatAttachment?> = _pendingAttachment.asStateFlow()
    private val _ttsState = MutableStateFlow(TtsPlaybackState())
    val ttsState: StateFlow<TtsPlaybackState> = _ttsState.asStateFlow()
    private val _citationVerificationState = MutableStateFlow<CitationVerificationDialogState?>(null)
    val citationVerificationState: StateFlow<CitationVerificationDialogState?> = _citationVerificationState.asStateFlow()
    private var chatStreamJob: Job? = null

    // Laws Search State
    private val _lawSearchQuery = MutableStateFlow("")
    val lawSearchQuery: StateFlow<String> = _lawSearchQuery.asStateFlow()
    private val _selectedLawField = MutableStateFlow<LegalField?>(null)
    val selectedLawField: StateFlow<LegalField?> = _selectedLawField.asStateFlow()
    private val _lawSearchResults = MutableStateFlow<List<LawArticle>>(emptyList())
    val lawSearchResults: StateFlow<List<LawArticle>> = _lawSearchResults.asStateFlow()
    private val _selectedLawArticle = MutableStateFlow<LawArticle?>(null)
    val selectedLawArticle: StateFlow<LawArticle?> = _selectedLawArticle.asStateFlow()

    // Cases & Documents State
    private val _caseStatusFilter = MutableStateFlow<CaseStatus?>(null)
    val caseStatusFilter: StateFlow<CaseStatus?> = _caseStatusFilter.asStateFlow()
    private val _caseSearchQuery = MutableStateFlow("")
    val caseSearchQuery: StateFlow<String> = _caseSearchQuery.asStateFlow()
    private val _selectedCaseDetail = MutableStateFlow<CaseEntity?>(null)
    val selectedCaseDetail: StateFlow<CaseEntity?> = _selectedCaseDetail.asStateFlow()

    val selectedCaseDocuments: StateFlow<List<DocumentEntity>> = _selectedCaseDetail
        .flatMapLatest { if (it == null) flowOf(emptyList()) else repository.observeDocumentsByCase(it.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedCaseConversations: StateFlow<List<ConversationEntity>> = _selectedCaseDetail
        .flatMapLatest { if (it == null) flowOf(emptyList()) else repository.observeConversationsByCase(it.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedAnalysisId = MutableStateFlow<String?>(null)
    val selectedAnalysisFindings: StateFlow<List<ContractFindingEntity>> = _selectedAnalysisId
        .flatMapLatest { if (it == null) flowOf(emptyList()) else repository.observeFindingsForAnalysis(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isAnalyzingContract = MutableStateFlow(false)
    val isAnalyzingContract: StateFlow<Boolean> = _isAnalyzingContract.asStateFlow()
    private val _isGeneratingDocument = MutableStateFlow(false)
    val isGeneratingDocument: StateFlow<Boolean> = _isGeneratingDocument.asStateFlow()

    private val _showNewCaseDialog = MutableStateFlow(false)
    val showNewCaseDialog: StateFlow<Boolean> = _showNewCaseDialog.asStateFlow()
    private val _showNewDeadlineDialog = MutableStateFlow(false)
    val showNewDeadlineDialog: StateFlow<Boolean> = _showNewDeadlineDialog.asStateFlow()
    private val _showSecurityDialog = MutableStateFlow(false)
    val showSecurityDialog: StateFlow<Boolean> = _showSecurityDialog.asStateFlow()
    private val _isVaultUnlocked = MutableStateFlow(true)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()
    private val _snackBarMessage = MutableStateFlow<String?>(null)
    val snackBarMessage: StateFlow<String?> = _snackBarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { prefsManager.preferencesFlow.first() }.getOrNull()?.let { prefs ->
                _isDarkTheme.value = prefs.isDarkTheme
                _royalRole.value = prefs.royalRole
                _platformRole.value = prefs.royalRole.toPlatformRole()
                if (prefs.royalRole == RoyalRole.CLIENTE_CORPORATIVO) {
                    _userProfile.value = UserProfile.CIUDADANO
                }
                _activeWorkspaceId.value = prefs.activeWorkspaceId
                val agent = LegalAgentRegistry.findById(prefs.selectedAgentId)
                _selectedAgentId.value = agent.id
                _selectedFuero.value = agent.defaultFuero
                _selectedLanguageMode.value = prefs.selectedLanguageMode
            }
            repository.seedNormativeCatalogIfNeeded()
            _lawSearchResults.value = repository.getAllLaws()
            initializeDefaultChat()
            syncAuthenticatedUserAndCloud()
        }
        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                _nowEpochMs.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshCloudSync() {
        syncAuthenticatedUserAndCloud()
    }

    fun onAppResumed(context: Context) {
        _nowEpochMs.value = System.currentTimeMillis()
        if (_cloudSyncStatus.value == CloudSyncStatus.ERROR) {
            refreshCloudSync()
        }
        dispatchPendingAlerts(context, silent = true)
    }

    private fun syncAuthenticatedUserAndCloud() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs.clear()
        syncedConvIds.clear()
        syncedAnalysisIds.clear()

        val firebaseUser = Firebase.auth.currentUser
        if (firebaseUser == null || currentUserId.isBlank()) {
            _cloudSyncStatus.value = CloudSyncStatus.LOCAL
            return
        }
        _cloudSyncStatus.value = CloudSyncStatus.SYNCING

        cloudSyncJobs += viewModelScope.launch {
            val synced = repository.syncUserProfile(
                uid = firebaseUser.uid,
                nombre = firebaseUser.displayName ?: "Profesional Legal",
                email = firebaseUser.email ?: "usuario@royalpurple.tech",
                rol = _royalRole.value.firestoreFallbackRole
            )
            repository.recordAudit(firebaseUser.uid, "INICIO_SESION", "AUTENTICACION", "Sesión Google verificada (${synced.email})")
        }

        repository.observeRemoteUserProfile()?.let { profileFlow ->
            cloudSyncJobs += viewModelScope.launch {
                profileFlow.catch { error ->
                    handleCloudStreamError(error)
                }.collect { user ->
                    if (user != null) {
                        repository.cacheRemoteUserProfile(user)
                    }
                    markCloudSyncLive()
                }
            }
        }

        observeRemoteStream(repository.observeRemoteClients()) { repository.reconcileRemoteClients(it) }
        observeRemoteStream(repository.observeRemoteCases()) { repository.reconcileRemoteCases(it) }
        observeRemoteStream(repository.observeRemoteDocuments()) { repository.reconcileRemoteDocuments(it) }
        observeRemoteStream(repository.observeRemoteEvents()) { repository.reconcileRemoteEvents(it) }
        observeRemoteStream(repository.observeRemoteConversations()) { convs ->
            repository.reconcileRemoteConversations(convs)
            convs.take(8).forEach { attachConversationMessagesSync(it.id) }
        }
        observeRemoteStream(repository.observeRemoteContractAnalyses()) { analyses ->
            repository.reconcileRemoteContractAnalyses(analyses)
            analyses.take(10).forEach { attachContractFindingsSync(it.id) }
        }
        observeRemoteStream(repository.observeRemoteAuditLogs()) { repository.cacheRemoteAuditLogs(it) }
    }

    private fun attachConversationMessagesSync(convId: String) {
        if (convId.isBlank() || !syncedConvIds.add(convId)) return
        val remoteFlow = repository.observeRemoteMessages(convId) ?: return
        cloudSyncJobs += viewModelScope.launch {
            remoteFlow.catch { error ->
                handleCloudStreamError(error)
            }.collect { messages ->
                repository.cacheRemoteMessages(messages)
                markCloudSyncLive()
            }
        }
    }

    private fun attachContractFindingsSync(analysisId: String) {
        if (analysisId.isBlank() || !syncedAnalysisIds.add(analysisId)) return
        val remoteFlow = repository.observeRemoteContractFindings(analysisId) ?: return
        cloudSyncJobs += viewModelScope.launch {
            remoteFlow.catch { error ->
                handleCloudStreamError(error)
            }.collect { findings ->
                repository.cacheRemoteContractFindings(findings)
                markCloudSyncLive()
            }
        }
    }

    private fun <T> observeRemoteStream(flow: Flow<List<T>>?, onItems: suspend (List<T>) -> Unit) {
        if (flow == null) return
        cloudSyncJobs += viewModelScope.launch {
            flow.catch { error ->
                handleCloudStreamError(error)
            }.collect { items ->
                onItems(items)
                markCloudSyncLive()
            }
        }
    }

    private fun markCloudSyncLive() {
        _cloudSyncStatus.value = CloudSyncStatus.LIVE
        _lastCloudSyncEpochMs.value = System.currentTimeMillis()
    }

    private fun handleCloudStreamError(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(VM_TAG, "Cloud sync stream error: ${(firestoreError ?: error).message}")
        _cloudSyncStatus.value = CloudSyncStatus.ERROR
    }

    private fun initializeDefaultChat() {
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome-01",
                isFromUser = false,
                agentName = LegalAgentRegistry.findById(_selectedAgentId.value).name,
                text = "Bienvenido a Royal Purple Tech — Chat Jurídico con Firebase AI.\n\nConsultá códigos nacionales del Paraguay (Constitución Nacional, Código Civil, CPC, Penal, Laboral) y jurisprudencia de la CSJ con verificación RAG en fuentes oficiales (Gaceta Oficial, BACN, PJ y CSJ).\n\nAviso: La IA asiste y no reemplaza el criterio profesional del abogado.",
                suggestedFollowUps = listOf(
                    "Código Procesal Civil (Art. 145 y 396 CPC): cómputo de plazo para contestar demanda",
                    "Jurisprudencia CSJ Sala Constitucional: acción de inconstitucionalidad contra sentencias",
                    "Código del Trabajo (Ley 213/93 Art. 91): indemnización por despido injustificado",
                    "Código Civil (Ley 1183/85 Art. 659): plazos de prescripción ordinaria y mercantil"
                )
            )
        )
    }

    // Navigation & Global Actions
    fun navigateTo(screen: ScreenDestination) { _currentScreen.value = screen }
    fun selectStudioTab(tab: StudioTab) { _studioTab.value = tab; _currentScreen.value = ScreenDestination.STUDIO }
    fun selectKnowledgeTab(tab: KnowledgeTab) { _knowledgeTab.value = tab; _currentScreen.value = ScreenDestination.KNOWLEDGE }
    fun selectGovernanceTab(tab: GovernanceTab, contextSubTab: LegalContextSubTab? = null) {
        _governanceTab.value = tab
        if (contextSubTab != null) _legalContextSubTab.value = contextSubTab
        _currentScreen.value = ScreenDestination.GOVERNANCE
    }
    fun navigateDrawerModule(module: RoyalDrawerModule) {
        _currentScreen.value = module.destination
        module.studioTab?.let { _studioTab.value = it }
        module.knowledgeTab?.let { _knowledgeTab.value = it }
        module.governanceTab?.let { _governanceTab.value = it }
        module.legalContextSubTab?.let { _legalContextSubTab.value = it }
    }
    fun openGlobalSearch() { _showGlobalSearch.value = true }
    fun closeGlobalSearch() { _showGlobalSearch.value = false }
    fun onGlobalSearchChanged(q: String) { _globalSearchQuery.value = q }
    fun toggleDarkTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        viewModelScope.launch { prefsManager.setDarkTheme(next) }
    }
    fun selectWorkspace(workspaceId: String) {
        _activeWorkspaceId.value = workspaceId
        workspaces.value.firstOrNull { it.id == workspaceId }?.linkedCaseId?.takeIf { it.isNotBlank() }?.let { _linkedChatCaseId.value = it }
        viewModelScope.launch { prefsManager.setActiveWorkspaceId(workspaceId) }
    }
    fun selectAgent(agentId: String) {
        val spec = LegalAgentRegistry.findById(agentId)
        _selectedAgentId.value = spec.id
        _selectedFuero.value = spec.defaultFuero
        viewModelScope.launch { prefsManager.setSelectedAgentId(spec.id) }
        showFeedback("Agente activo: ${spec.name}")
    }
    fun togglePlainLanguageChat() {
        _userProfile.value = if (_userProfile.value == UserProfile.ABOGADO) UserProfile.CIUDADANO else UserProfile.ABOGADO
        showFeedback(if (_userProfile.value == UserProfile.CIUDADANO) "Lenguaje claro activado en Chat" else "Modo técnico forense activado")
    }
    fun toggleLanguageMode() {
        val next = if (_selectedLanguageMode.value == "es-PY") "gn-PY" else "es-PY"
        _selectedLanguageMode.value = next
        viewModelScope.launch { prefsManager.setSelectedLanguageMode(next) }
        showFeedback(if (next == "gn-PY") "Modo bilingüe Castellano + Guaraní activado" else "Idioma Castellano (es-PY)")
    }
    fun setRoyalRole(role: RoyalRole) {
        _royalRole.value = role
        _platformRole.value = role.toPlatformRole()
        if (role == RoyalRole.CLIENTE_CORPORATIVO) _userProfile.value = UserProfile.CIUDADANO
        viewModelScope.launch {
            prefsManager.setRoyalRole(role)
            repository.recordAudit(currentUserId, "CAMBIO_ROL_RBAC", "SEGURIDAD_RBAC", "Rol activo: ${role.label}")
        }
        showFeedback("Rol activo: ${role.label}")
    }

    // Chat & Attachments
    fun onChatInputChanged(text: String) { _chatInputText.value = text }
    fun selectLinkedChatCase(caseId: String?) {
        _linkedChatCaseId.value = caseId
        cases.value.firstOrNull { it.id == caseId }?.let { linked ->
            LegalField.entries.firstOrNull { it.name == linked.legalField }?.displayName?.let { _selectedFuero.value = it }
        }
    }
    fun selectAnalysisOption(option: AnalysisOption) { _selectedAnalysisOption.value = option }
    fun selectFuero(fuero: String) { _selectedFuero.value = fuero }
    fun toggleTemporaryChat() {
        val next = !_isTemporaryChat.value
        _isTemporaryChat.value = next
        if (next) startNewConversation(true)
        showFeedback(if (next) "Chat temporal activado (sin historial)." else "Chat temporal desactivado.")
    }
    fun toggleStructuredMode() {
        _isStructuredMode.value = !_isStructuredMode.value
        showFeedback(if (_isStructuredMode.value) "Dictamen estructurado activado." else "Modo conversación continua activado.")
    }
    fun startNewConversation(keepTemp: Boolean = false) {
        chatStreamJob?.cancel(); _isChatGenerating.value = false; stopSpeech(); _pendingAttachment.value = null
        if (!keepTemp) _isTemporaryChat.value = false
        initializeDefaultChat()
    }
    fun clearPendingAttachment() { _pendingAttachment.value = null }
    fun attachDeviceImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Imagen ilegible")
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("Formato inválido")
                    val name = queryDisplayName(context, uri) ?: "imagen_${System.currentTimeMillis()}.jpg"
                    PendingChatAttachment(name = name, imageBitmap = scaleBitmap(bmp, 1600), mimeType = context.contentResolver.getType(uri) ?: "image/jpeg")
                }
            }
            res.onSuccess { _pendingAttachment.value = it; showFeedback("Imagen adjuntada: ${it.name}") }
                .onFailure { showFeedback("Error imagen: ${it.localizedMessage}") }
        }
    }
    fun attachStorageDocument(context: Context, uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    val imported = DocumentFileHelper.importDocumentFromUri(context, uri).getOrThrow()
                    val fileBytes = java.io.File(imported.localFilePath).takeIf { it.exists() && it.length() <= 15_000_000L }?.readBytes()
                    PendingChatAttachment(imported.displayName, imported.extractedText, binaryBytes = if (imported.docType == "PDF") fileBytes else null, mimeType = if (imported.docType == "PDF") "application/pdf" else mime)
                }
            }
            res.onSuccess { _pendingAttachment.value = it; showFeedback("Documento adjuntado: ${it.name}") }
                .onFailure { showFeedback("Error documento: ${it.localizedMessage}") }
        }
    }

    fun sendChatMessage(overrideText: String? = null) {
        val currentAttachment = _pendingAttachment.value
        val rawText = (overrideText ?: _chatInputText.value).trim()
        val prompt = rawText.ifBlank { if (currentAttachment != null) "Analiza jurídicamente el archivo adjunto: ${currentAttachment.name}" else "" }
        if (prompt.isBlank() || _isChatGenerating.value) return

        val agentSpec = LegalAgentRegistry.findById(_selectedAgentId.value)
        val currentFuero = _selectedFuero.value
        val activeOption = _selectedAnalysisOption.value
        val isStructured = _isStructuredMode.value
        val isTemp = _isTemporaryChat.value
        val lang = _selectedLanguageMode.value
        val wsId = _activeWorkspaceId.value
        val role = _royalRole.value

        val userMsg = ChatMessage(UUID.randomUUID().toString(), true, prompt, fuero = currentFuero, analysisMode = activeOption.label, attachmentName = currentAttachment?.name, agentName = agentSpec.name, workspaceId = wsId, languageMode = lang)
        val streamingId = UUID.randomUUID().toString()
        val aiMsg = ChatMessage(streamingId, false, if (isStructured) "Estructurando dictamen jurídico..." else "Consultando fuentes RAG y Gemini...", fuero = currentFuero, analysisMode = activeOption.label, modelUsed = activeOption.queryMode.modelLabel, agentName = agentSpec.name, workspaceId = wsId, languageMode = lang)
        val history = _chatMessages.value.filter { it.id != "welcome-01" && !it.isError }.map { it.isFromUser to it.text }

        _chatMessages.value = _chatMessages.value + userMsg + aiMsg
        if (overrideText == null) _chatInputText.value = ""
        _pendingAttachment.value = null
        _isChatGenerating.value = true

        val linkedCase = cases.value.firstOrNull { it.id == _linkedChatCaseId.value }
        val isPro = _userProfile.value == UserProfile.ABOGADO
        val t0 = System.currentTimeMillis()

        chatStreamJob?.cancel()
        chatStreamJob = viewModelScope.launch {
            if (isStructured) {
                val res = repository.generateStructuredLegalResponse(prompt, currentFuero, activeOption, isPro, linkedCase, role, agentSpec, lang)
                res.onSuccess { (answer, citations) ->
                    val text = "${answer.titulo}\n\n${answer.resumenEjecutivo}\n\n${answer.analisisJuridico}\n\n${answer.advertenciaAcademica}"
                    updateMessageById(streamingId) { it.copy(text = text, citations = citations, isStructured = true, structuredAnswer = answer, modelUsed = "Gemini 4 Hydrogen · Dictamen JSON") }
                    _isChatGenerating.value = false
                }.onFailure { err ->
                    updateMessageById(streamingId) { it.copy(text = err.localizedMessage ?: "Error en dictamen", isError = true) }
                    _isChatGenerating.value = false
                }
            } else {
                repository.streamAdvancedLegalResponse(prompt, currentFuero, activeOption, isPro, history, linkedCase, currentAttachment, role, agentSpec, lang).collect { event ->
                    when (event) {
                        is LegalStreamEvent.Chunk -> updateMessageById(streamingId) { it.copy(text = event.accumulatedText, citations = event.citations, thinkingSummary = event.thinkingText.takeIf { t -> t.isNotBlank() }, modelUsed = event.modelLabel.ifBlank { it.modelUsed }) }
                        is LegalStreamEvent.Completed -> {
                            updateMessageById(streamingId) { it.copy(text = event.finalText, citations = event.citations, isDraftTemplate = event.isDraft, thinkingSummary = event.thinkingText.takeIf { t -> t.isNotBlank() }, modelUsed = event.modelLabel.ifBlank { it.modelUsed }) }
                            _isChatGenerating.value = false
                            repository.logAiExecution(currentUserId, role, wsId, agentSpec.id, LegalAiService.MODEL_CHAT_DEFAULT, "CHAT_IA", System.currentTimeMillis() - t0, prompt.length, event.finalText.length, event.citations.size, event.citations.size, true)
                            if (!isTemp) repository.recordAudit(currentUserId, "CONSULTA_IA", "CHAT_IA", "${agentSpec.name} (${activeOption.label}): '${prompt.take(45)}'")
                        }
                        is LegalStreamEvent.Error -> {
                            updateMessageById(streamingId) { it.copy(text = event.message, isError = true) }
                            _isChatGenerating.value = false
                            repository.logAiExecution(currentUserId, role, wsId, agentSpec.id, LegalAiService.MODEL_CHAT_DEFAULT, "CHAT_IA", System.currentTimeMillis() - t0, prompt.length, 0, 0, 0, false, event.message)
                            showFeedback(event.message)
                        }
                    }
                }
            }
        }
    }

    fun toggleSpeechForMessage(messageId: String, text: String) {
        val current = _ttsState.value
        if (current.activeMessageId == messageId && (current.isPlaying || current.isLoading)) { ttsPlayer.stop(); _ttsState.value = TtsPlaybackState(); return }
        viewModelScope.launch {
            _ttsState.value = TtsPlaybackState(messageId, isLoading = true)
            repository.synthesizeLegalSpeech(text).onSuccess { audio ->
                _ttsState.value = TtsPlaybackState(messageId, isPlaying = true)
                ttsPlayer.play(audio) { _ttsState.value = TtsPlaybackState() }
            }.onFailure { _ttsState.value = TtsPlaybackState(); showFeedback(it.localizedMessage ?: "Error en TTS") }
        }
    }
    fun stopSpeech() { ttsPlayer.stop(); _ttsState.value = TtsPlaybackState() }
    fun verifyMessageCitations(message: ChatMessage) {
        viewModelScope.launch {
            val results = CitationVerificationService.verifyCitations(message.text, message.citations, normativas.value.ifEmpty { ParaguayanLawData.seedNormativas }, jurisprudencias.value.ifEmpty { ParaguayanLawData.seedJurisprudencias }, allDocuments.value.filter { it.expedienteId == _linkedChatCaseId.value })
            _citationVerificationState.value = CitationVerificationDialogState(message.id, message.modelUsed.ifBlank { "Gemini 4 Hydrogen" }, results)
            repository.recordAudit(currentUserId, "VERIFICACION_CITA", "CHAT_IA", "Verificadas ${results.size} cita(s)")
        }
    }
    fun dismissCitationVerification() { _citationVerificationState.value = null }
    fun reportCitationIssue(item: VerifiedCitationItem, reason: String) {
        viewModelScope.launch { repository.recordAudit(currentUserId, "REPORTE_CITA", "CHAT_IA", "${item.detectedReference}: $reason"); showFeedback("Reporte registrado en Auditoría.") }
    }
    fun saveMessageAsDraft(message: ChatMessage) {
        if (repository.requirePermission(_royalRole.value, RbacAction.GENERATE_DOCUMENT).isFailure) { showFeedback("Sin permiso para guardar borradores."); return }
        viewModelScope.launch {
            repository.createDraftFromChat(_linkedChatCaseId.value ?: cases.value.firstOrNull()?.id ?: "general", message.text.lineSequence().firstOrNull().orEmpty().take(90), message.text, currentUserId)
            showFeedback("Borrador guardado en Documentos (requiere aprobación profesional).")
        }
    }
    fun createDeadlineFromChat(context: Context, title: String, days: Int, isFatal: Boolean) {
        val linkedCase = cases.value.firstOrNull { it.id == _linkedChatCaseId.value }
        createNewDeadline(context, linkedCase?.id ?: "general", linkedCase?.title ?: "Consulta Chat IA", title, "Generado desde Chat IA", JudicialEventType.PLAZO_PROCESAL, days, isFatal, if (days <= 2) 1 else 2, 8)
    }
    private fun updateMessageById(id: String, transform: (ChatMessage) -> ChatMessage) { _chatMessages.value = _chatMessages.value.map { if (it.id == id) transform(it) else it } }
    fun saveConversationToCase(caseId: String, customTitle: String) {
        val msgs = _chatMessages.value.filter { it.id != "welcome-01" && !it.isError }
        if (msgs.isEmpty()) return
        viewModelScope.launch {
            val res = repository.saveConsultationToCase(caseId, currentUserId, customTitle.ifBlank { msgs.firstOrNull { it.isFromUser }?.text?.take(60) ?: "Consulta" }, msgs)
            showFeedback(if (res.isSuccess) "Consulta guardada en expediente" else "Guardado local completado")
        }
    }
    fun observeConversationMessages(convId: String): Flow<List<MessageEntity>> {
        attachConversationMessagesSync(convId)
        return repository.observeMessagesByConversation(convId)
    }

    // Laws, Cases, Clients, Documents, Contracts, Deadlines, Security, Exports
    fun onLawSearchQueryChanged(query: String) { _lawSearchQuery.value = query; _lawSearchResults.value = repository.searchLaws(query, _selectedLawField.value) }
    fun onLawFieldSelected(field: LegalField?) { _selectedLawField.value = field; _lawSearchResults.value = repository.searchLaws(_lawSearchQuery.value, field) }
    fun selectLawArticle(article: LawArticle?) { _selectedLawArticle.value = article }
    fun saveClient(id: String? = null, nombre: String, apellido: String, documento: String, telefono: String, email: String, direccion: String, tipoCliente: String, honorariosGs: Long, estadoCrm: String) {
        if (!canEditData()) return
        viewModelScope.launch {
            val client = ClientEntity(id ?: UUID.randomUUID().toString(), nombre.trim(), apellido.trim(), documento.trim(), telefono.trim(), email.trim(), direccion.trim(), tipoCliente, honorariosGs.coerceAtLeast(0L), estadoCrm)
            val res = repository.saveClient(client, isUpdate = id != null)
            showFeedback(if (res.isSuccess) "Cliente guardado" else "Guardado localmente")
        }
    }
    fun deleteClient(client: ClientEntity) { if (!canEditData()) return; viewModelScope.launch { repository.deleteClient(client); showFeedback("Cliente eliminado") } }
    fun onCaseSearchQueryChanged(q: String) { _caseSearchQuery.value = q }
    fun onCaseStatusFilterSelected(s: CaseStatus?) { _caseStatusFilter.value = s }
    fun selectCaseDetail(c: CaseEntity?) { _selectedCaseDetail.value = c }
    fun openNewCaseDialog() { if (canEditData()) _showNewCaseDialog.value = true }
    fun closeNewCaseDialog() { _showNewCaseDialog.value = false }
    fun createNewCase(caseNumber: String, title: String, court: String, secretary: String, judge: String, clientId: String, clientName: String, counterparty: String, field: LegalField, status: CaseStatus, notes: String) {
        if (!canEditData()) return
        viewModelScope.launch {
            val c = CaseEntity(UUID.randomUUID().toString(), caseNumber.ifBlank { "EXP-${cases.value.size + 1}/2026" }, title.trim(), notes.trim(), court.ifBlank { "Juzgado Civil - Capital" }, secretary.ifBlank { "Sec. N° 1" }, judge.ifBlank { "A designar" }, clientId, clientName.trim(), counterparty.ifBlank { "A determinar" }, field.name, status.name, true, SecurityManager.generateSha256Checksum("$caseNumber-$title"), notes.trim(), 0)
            repository.addCase(c); _showNewCaseDialog.value = false; showFeedback("Expediente registrado")
        }
    }
    fun closeCase(c: CaseEntity) {
        if (!canEditData()) return
        viewModelScope.launch {
            val closed = c.copy(status = CaseStatus.CONCLUIDO.name, closedAt = System.currentTimeMillis(), lastUpdated = System.currentTimeMillis())
            repository.updateCase(closed); if (_selectedCaseDetail.value?.id == closed.id) _selectedCaseDetail.value = closed; showFeedback("Expediente concluido")
        }
    }
    fun deleteCase(c: CaseEntity) { if (!canEditData()) return; viewModelScope.launch { repository.deleteCase(c); if (_selectedCaseDetail.value?.id == c.id) _selectedCaseDetail.value = null; showFeedback("Expediente eliminado") } }
    fun attachDocumentToCase(context: Context, caseId: String, uri: Uri) {
        if (!canEditData()) return
        viewModelScope.launch {
            DocumentFileHelper.importDocumentFromUri(context, uri).onSuccess { f ->
                repository.saveDocument(DocumentEntity(UUID.randomUUID().toString(), caseId, f.displayName, f.docType, 1, f.localFilePath, f.extractedText, DocumentReviewStatus.ADJUNTO_ORIGINAL.name, f.sha256Hash))
                showFeedback("Adjunto guardado: ${f.displayName}")
            }.onFailure { showFeedback("Error adjuntando: ${it.localizedMessage}") }
        }
    }
    fun generateDocumentFromTemplate(caseEntity: CaseEntity, template: TemplateEntity, variables: Map<String, String>, customName: String, useAiRefinement: Boolean) {
        if (repository.requirePermission(_royalRole.value, RbacAction.GENERATE_DOCUMENT).isFailure) { showFeedback("Sin permiso para generar documentos."); return }
        viewModelScope.launch {
            _isGeneratingDocument.value = true
            val rendered = repository.renderTemplate(template, variables)
            val content = if (useAiRefinement) repository.refineDocumentWithAi(template.nombre, rendered, caseEntity).getOrElse { rendered } else rendered
            val docName = customName.ifBlank { "${template.nombre} - ${caseEntity.caseNumber}" }
            repository.saveDocument(DocumentEntity(UUID.randomUUID().toString(), caseEntity.id, docName, template.tipo, 1, "", content, DocumentReviewStatus.BORRADOR_IA.name, SecurityManager.generateSha256Checksum(content)))
            _isGeneratingDocument.value = false
            showFeedback("Borrador generado (requiere aprobación profesional)")
        }
    }
    fun generateStandaloneDocument(template: TemplateEntity, variables: Map<String, String>, customName: String, useAi: Boolean, onDone: (DocumentEntity) -> Unit) {
        if (repository.requirePermission(_royalRole.value, RbacAction.GENERATE_DOCUMENT).isFailure) { showFeedback("Sin permiso para generar."); return }
        viewModelScope.launch {
            _isGeneratingDocument.value = true
            val rendered = repository.renderTemplate(template, variables)
            val linkedCase = cases.value.firstOrNull { it.id == _linkedChatCaseId.value }
            val content = if (useAi) repository.refineDocumentWithAi(template.nombre, rendered, linkedCase).getOrElse { rendered } else rendered
            val doc = DocumentEntity(UUID.randomUUID().toString(), linkedCase?.id ?: "general", customName.ifBlank { template.nombre }, template.tipo, 1, "", content, DocumentReviewStatus.BORRADOR_IA.name, SecurityManager.generateSha256Checksum(content))
            repository.saveDocument(doc)
            _isGeneratingDocument.value = false
            onDone(doc)
            showFeedback("Documento generado en Estudio IA")
        }
    }
    fun createNewDocumentVersion(baseDoc: DocumentEntity, editedContent: String) {
        if (repository.requirePermission(_royalRole.value, RbacAction.GENERATE_DOCUMENT).isFailure) return
        viewModelScope.launch { repository.createDocumentVersion(baseDoc, editedContent).onSuccess { showFeedback("Versión v${it.version} guardada") } }
    }
    fun restoreDocumentVersion(versionDoc: DocumentEntity, latestVersionNumber: Int) {
        if (repository.requirePermission(_royalRole.value, RbacAction.GENERATE_DOCUMENT).isFailure) return
        viewModelScope.launch {
            repository.saveDocument(versionDoc.copy(id = UUID.randomUUID().toString(), version = latestVersionNumber + 1, estadoRevision = DocumentReviewStatus.BORRADOR_IA.name, sha256Hash = SecurityManager.generateSha256Checksum(versionDoc.contenido), createdAt = System.currentTimeMillis()))
            showFeedback("Versión restaurada")
        }
    }
    fun approveDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.approveDocument(doc, _royalRole.value)
                .onSuccess { showFeedback("Documento aprobado por ${_royalRole.value.label}") }
                .onFailure { showFeedback(it.localizedMessage ?: "Solo Abogado Senior o Socio Director pueden aprobar") }
        }
    }
    fun deleteDocument(doc: DocumentEntity) { if (canEditData()) viewModelScope.launch { repository.deleteDocument(doc); showFeedback("Documento eliminado") } }
    fun exportDocumentPdf(context: Context, doc: DocumentEntity) {
        runCatching {
            val bytes = DocumentExporter.generateBinaryPdfBytes(doc.nombre, doc.contenido.ifBlank { "Sin contenido." })
            DocumentExporter.shareBinaryExport(context, bytes, doc.nombre, doc.nombre.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40) + ".pdf", "application/pdf")
        }.onFailure { showFeedback("Error PDF: ${it.localizedMessage}") }
    }
    fun exportDocumentDocx(context: Context, doc: DocumentEntity) {
        runCatching {
            val bytes = DocumentExporter.generateBinaryDocxBytes(doc.nombre, doc.contenido.ifBlank { "Sin contenido." })
            DocumentExporter.shareBinaryExport(context, bytes, doc.nombre, doc.nombre.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40) + ".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        }.onFailure { showFeedback("Error DOCX: ${it.localizedMessage}") }
    }
    fun selectAnalysis(id: String?) {
        _selectedAnalysisId.value = id
        if (id != null) attachContractFindingsSync(id)
    }
    fun analyzeContractText(docId: String, docName: String, text: String) {
        if (_isAnalyzingContract.value) return
        viewModelScope.launch {
            _isAnalyzingContract.value = true
            repository.analyzeAndSaveContract(docId, docName, text).onSuccess { (a, f) -> _selectedAnalysisId.value = a.id; showFeedback("Riesgo ${a.riesgoGeneral} (${f.size} hallazgos)") }.onFailure { showFeedback(it.localizedMessage ?: "Error análisis") }
            _isAnalyzingContract.value = false
        }
    }
    fun markContractReviewed(a: ContractAnalysisEntity) { if (canEditData()) viewModelScope.launch { repository.markContractReviewed(a); showFeedback("Contrato aprobado") } }
    fun openNewDeadlineDialog() { if (canEditData()) _showNewDeadlineDialog.value = true }
    fun closeNewDeadlineDialog() { _showNewDeadlineDialog.value = false }
    fun createNewDeadline(context: Context, caseId: String, caseTitle: String, title: String, description: String, eventType: JudicialEventType, businessDays: Int, isFatal: Boolean, reminderDaysBefore: Int, reminderHour: Int) {
        if (!canEditData()) return
        viewModelScope.launch {
            val safeDays = businessDays.coerceAtLeast(1)
            val now = System.currentTimeMillis()
            _nowEpochMs.value = now
            val calc = ParaguayDeadlineCalculator.calculateCustomDeadline(title.trim(), eventType.label, safeDays, DeadlineDayType.HABILES, now, now)
            val liveRemaining = ParaguayDeadlineCalculator.remainingBusinessDays(calc.dueDateEpochMs, now)
            val d = DeadlineEntity(UUID.randomUUID().toString(), caseId.ifBlank { "general" }, caseTitle.ifBlank { "General" }, title.trim(), description.trim(), eventType.name, calc.dueDateEpochMs, liveRemaining, isFatal, false, reminderDaysBefore.coerceIn(0, 90), false, reminderHour.coerceIn(0, 23))
            repository.addDeadline(d); _showNewDeadlineDialog.value = false
            if (liveRemaining <= d.reminderDaysBefore && NotificationHelper.sendDeadlineNotification(context, d.id.hashCode(), "Royal Purple Tech: ${eventType.label}", "${d.title} (${d.caseTitle})")) {
                repository.markDeadlineAlertSent(d, currentUserId, "Notificación enviada: ${d.title}")
            }
            showFeedback("${eventType.label} agendada ($liveRemaining días hábiles)")
        }
    }
    fun dispatchPendingAlerts(context: Context, silent: Boolean = false) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            _nowEpochMs.value = now
            val currentList = deadlines.value.ifEmpty { repository.allDeadlines.first() }
            val pending = currentList.filter { d ->
                val remaining = ParaguayDeadlineCalculator.remainingBusinessDays(d.dueDateMillis, now)
                !d.isCompleted && !d.alertSent && remaining <= d.reminderDaysBefore
            }
            var sentCount = 0
            pending.forEach { d ->
                if (NotificationHelper.sendDeadlineNotification(context, d.id.hashCode(), "Vencimiento: ${d.title}", d.caseTitle)) {
                    repository.markDeadlineAlertSent(d, currentUserId, "Alerta: ${d.title}")
                    sentCount++
                }
            }
            if (sentCount > 0) {
                showFeedback("$sentCount notificación(es) enviadas")
            } else if (!silent) {
                showFeedback("Sin alertas pendientes o permiso requerido")
            }
        }
    }
    fun toggleDeadline(d: DeadlineEntity) { if (canEditData()) viewModelScope.launch { repository.toggleDeadlineCompleted(d); showFeedback("Estado actualizado") } }
    fun deleteDeadline(d: DeadlineEntity) { if (canEditData()) viewModelScope.launch { repository.deleteDeadline(d); showFeedback("Evento eliminado") } }
    fun openSecurityDialog() { _showSecurityDialog.value = true }
    fun closeSecurityDialog() { _showSecurityDialog.value = false }
    fun verifyPinAndUnlockVault(pin: String): Boolean {
        val ok = SecurityManager.verifyPin(pin)
        viewModelScope.launch { repository.recordAudit(currentUserId, if (ok) "DESBLOQUEAR_BOVEDA" else "PIN_FALLIDO", "SEGURIDAD", if (ok) "Bóveda desbloqueada" else "PIN inválido") }
        if (ok) { _isVaultUnlocked.value = true; showFeedback("Bóveda desbloqueada") } else showFeedback("PIN incorrecto")
        return ok
    }
    fun lockVault() { _isVaultUnlocked.value = false; showFeedback("Bóveda bloqueada") }
    fun exportExcel(context: Context) {
        if (repository.requirePermission(_royalRole.value, RbacAction.EXPORT_REPORTS).isFailure) { showFeedback("Sin permiso de exportación."); return }
        runCatching {
            DocumentExporter.shareExport(context, DocumentExporter.generateExcelCsv(cases.value, deadlines.value), "Reporte_RoyalPurpleTech.csv", "Reporte_RoyalPurpleTech.csv", "text/csv")
        }.onFailure { showFeedback("Error CSV: ${it.localizedMessage}") }
    }
    fun exportPrintablePdf(context: Context) {
        if (repository.requirePermission(_royalRole.value, RbacAction.EXPORT_REPORTS).isFailure) { showFeedback("Sin permiso de exportación."); return }
        runCatching {
            val bytes = DocumentExporter.generateBinaryPdfBytes("Informe Ejecutivo - Royal Purple Tech", DocumentExporter.generatePrintableReportText(cases.value, deadlines.value))
            DocumentExporter.shareBinaryExport(context, bytes, "Informe_RoyalPurpleTech.pdf", "Informe_RoyalPurpleTech.pdf", "application/pdf")
        }.onFailure { showFeedback("Error PDF: ${it.localizedMessage}") }
    }
    private fun canEditData(): Boolean = repository.requirePermission(_royalRole.value, RbacAction.EDIT_CASE_OR_CRM).onFailure { showFeedback(it.localizedMessage ?: "Modo solo lectura") }.isSuccess
    fun showFeedback(msg: String) { _snackBarMessage.value = msg }
    fun clearFeedback() { _snackBarMessage.value = null }
    override fun onCleared() { super.onCleared(); ttsPlayer.stop() }
    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching { context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null } }.getOrNull()
    private fun scaleBitmap(b: Bitmap, max: Int): Bitmap = if (b.width <= max && b.height <= max) b else { val r = max.toFloat() / maxOf(b.width, b.height); Bitmap.createScaledBitmap(b, (b.width * r).toInt().coerceAtLeast(1), (b.height * r).toInt().coerceAtLeast(1), true) }

    class Factory(private val application: Application, private val currentUserId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            if (modelClass.isAssignableFrom(LexiaViewModel::class.java)) LexiaViewModel(application, currentUserId) as T
            else throw IllegalArgumentException("Unknown ViewModel class")
    }
}
