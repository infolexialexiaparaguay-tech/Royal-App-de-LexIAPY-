package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.security.NotificationHelper
import com.example.data.security.configureAppCheck
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.RoyalPurpleTheme
import com.example.ui.viewmodel.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                RoyalPurpleTheme(darkTheme = false) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            } else {
                val uid = currentUser!!.uid
                val userEmail = currentUser?.email.orEmpty()
                val userName = currentUser?.displayName.orEmpty()
                val app = applicationContext as Application
                key(uid) {
                    val viewModel: LexiaViewModel = viewModel(key = uid, factory = LexiaViewModel.Factory(app, uid))
                    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
                    RoyalPurpleTheme(darkTheme = isDarkTheme) {
                        RoyalPurpleMainApp(viewModel = viewModel, userEmail = userEmail, userName = userName)
                    }
                }
            }
        }
    }
}

@Composable
fun RoyalPurpleMainApp(
    viewModel: LexiaViewModel,
    userEmail: String,
    userName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val studioTab by viewModel.studioTab.collectAsStateWithLifecycle()
    val knowledgeTab by viewModel.knowledgeTab.collectAsStateWithLifecycle()
    val governanceTab by viewModel.governanceTab.collectAsStateWithLifecycle()
    val legalContextSubTab by viewModel.legalContextSubTab.collectAsStateWithLifecycle()
    val showGlobalSearch by viewModel.showGlobalSearch.collectAsStateWithLifecycle()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsStateWithLifecycle()

    val royalRole by viewModel.royalRole.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val activeWorkspaceId by viewModel.activeWorkspaceId.collectAsStateWithLifecycle()
    val selectedAgentId by viewModel.selectedAgentId.collectAsStateWithLifecycle()
    val selectedLanguageMode by viewModel.selectedLanguageMode.collectAsStateWithLifecycle()
    val snackBarMessage by viewModel.snackBarMessage.collectAsStateWithLifecycle()
    val showSecurityDialog by viewModel.showSecurityDialog.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()

    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val cases by viewModel.cases.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val deadlines by viewModel.deadlines.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val allDocuments by viewModel.allDocuments.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val contractAnalyses by viewModel.contractAnalyses.collectAsStateWithLifecycle()
    val prompts by viewModel.prompts.collectAsStateWithLifecycle()
    val knowledgeArticles by viewModel.knowledgeArticles.collectAsStateWithLifecycle()
    val workflows by viewModel.workflows.collectAsStateWithLifecycle()
    val aiExecutionLogs by viewModel.aiExecutionLogs.collectAsStateWithLifecycle()
    val persistedAuditLogs by viewModel.persistedAuditLogs.collectAsStateWithLifecycle()
    val auditLogStrings by viewModel.securityAuditLog.collectAsStateWithLifecycle()
    val laws by viewModel.lawSearchResults.collectAsStateWithLifecycle()

    val activeWorkspaceName = workspaces.firstOrNull { it.id == activeWorkspaceId }?.nombre ?: "Despacho General"
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed(context)
    }

    LaunchedEffect(snackBarMessage) {
        snackBarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    BackHandler(enabled = currentScreen != ScreenDestination.AI_HUB) {
        viewModel.navigateTo(ScreenDestination.AI_HUB)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            RoyalDrawerContent(
                currentScreen = currentScreen,
                activeRole = royalRole,
                onSelectModule = { module ->
                    viewModel.navigateDrawerModule(module)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                topBar = {
                    RoyalTopBar(
                        currentScreen = currentScreen,
                        activeRole = royalRole,
                        activeWorkspaceName = activeWorkspaceName,
                        isDarkTheme = isDarkTheme,
                        isVaultUnlocked = isVaultUnlocked,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenGlobalSearch = { viewModel.openGlobalSearch() },
                        onToggleDarkTheme = { viewModel.toggleDarkTheme() },
                        onOpenSecurity = { viewModel.openSecurityDialog() },
                        cloudSyncStatus = cloudSyncStatus,
                        onRefreshCloudSync = {
                            viewModel.refreshCloudSync()
                            viewModel.showFeedback("Sincronización en tiempo real: ${cloudSyncStatus.detail}")
                        }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        RoyalBottomNavigationBar(
                            currentScreen = currentScreen,
                            onNavigate = { viewModel.navigateTo(it) },
                            modifier = Modifier.navigationBarsPadding()
                        )
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        RoyalNavigationRail(
                            currentScreen = currentScreen,
                            onNavigate = { viewModel.navigateTo(it) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentScreen) {
                            ScreenDestination.AI_HUB -> AiHubScreen(
                                activeRole = royalRole,
                                activeWorkspaceId = activeWorkspaceId,
                                workspaces = workspaces,
                                cases = cases,
                                deadlines = deadlines,
                                documents = allDocuments,
                                prompts = prompts,
                                aiExecutionLogs = aiExecutionLogs,
                                onSelectWorkspace = { viewModel.selectWorkspace(it) },
                                onCreateWorkspace = { nombre, area, desc ->
                                    viewModel.support.createWorkspace(nombre, area, desc) { viewModel.selectWorkspace(it) }
                                },
                                onNavigatePillar = { viewModel.navigateTo(it) },
                                onNavigateStudio = { viewModel.selectStudioTab(it) },
                                onNavigateKnowledge = { viewModel.selectKnowledgeTab(it) },
                                onNavigateLegalContext = { sub ->
                                    viewModel.selectGovernanceTab(GovernanceTab.LEGAL_CONTEXT, sub)
                                },
                                onLaunchPromptInChat = { prompt ->
                                    viewModel.navigateTo(ScreenDestination.CHAT)
                                    viewModel.onChatInputChanged(prompt.contenidoPrompt)
                                }
                            )

                            ScreenDestination.CHAT -> {
                                val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
                                val isGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
                                val inputText by viewModel.chatInputText.collectAsStateWithLifecycle()
                                val linkedCaseId by viewModel.linkedChatCaseId.collectAsStateWithLifecycle()
                                val savedConversations by viewModel.savedConversations.collectAsStateWithLifecycle()
                                val selectedAnalysisOption by viewModel.selectedAnalysisOption.collectAsStateWithLifecycle()
                                val selectedFuero by viewModel.selectedFuero.collectAsStateWithLifecycle()
                                val isTemporaryChat by viewModel.isTemporaryChat.collectAsStateWithLifecycle()
                                val isStructuredMode by viewModel.isStructuredMode.collectAsStateWithLifecycle()
                                val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
                                val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
                                val citationVerificationState by viewModel.citationVerificationState.collectAsStateWithLifecycle()

                                ChatScreen(
                                    messages = messages,
                                    isGenerating = isGenerating,
                                    inputText = inputText,
                                    userProfile = userProfile,
                                    cases = cases,
                                    linkedCaseId = linkedCaseId,
                                    savedConversations = savedConversations,
                                    selectedAnalysisOption = selectedAnalysisOption,
                                    selectedFuero = selectedFuero,
                                    isTemporaryChat = isTemporaryChat,
                                    isStructuredMode = isStructuredMode,
                                    pendingAttachment = pendingAttachment,
                                    ttsState = ttsState,
                                    citationVerificationState = citationVerificationState,
                                    observeMessages = { convId -> viewModel.observeConversationMessages(convId) },
                                    onSelectLinkedCase = { viewModel.selectLinkedChatCase(it) },
                                    onSaveConsultation = { cid, title -> viewModel.saveConversationToCase(cid, title) },
                                    onInputChanged = { viewModel.onChatInputChanged(it) },
                                    onSendMessage = { viewModel.sendChatMessage(it) },
                                    onSelectAnalysisOption = { viewModel.selectAnalysisOption(it) },
                                    onSelectFuero = { viewModel.selectFuero(it) },
                                    onToggleTemporaryChat = { viewModel.toggleTemporaryChat() },
                                    onToggleStructuredMode = { viewModel.toggleStructuredMode() },
                                    onNewConversation = { viewModel.startNewConversation() },
                                    onAttachDeviceImage = { uri -> viewModel.attachDeviceImage(context, uri) },
                                    onAttachStorageDocument = { uri -> viewModel.attachStorageDocument(context, uri) },
                                    onClearAttachment = { viewModel.clearPendingAttachment() },
                                    onToggleTts = { msgId, text -> viewModel.toggleSpeechForMessage(msgId, text) },
                                    onVerifyCitations = { msg -> viewModel.verifyMessageCitations(msg) },
                                    onDismissCitationVerification = { viewModel.dismissCitationVerification() },
                                    onReportCitationIssue = { item, reason -> viewModel.reportCitationIssue(item, reason) },
                                    onSaveMessageAsDraft = { msg -> viewModel.saveMessageAsDraft(msg) },
                                    onCreateDeadlineFromChat = { title, days, isFatal ->
                                        viewModel.createDeadlineFromChat(context, title, days, isFatal)
                                    },
                                    selectedAgentId = selectedAgentId,
                                    onSelectAgent = { viewModel.selectAgent(it) },
                                    onTogglePlainLanguage = { viewModel.togglePlainLanguageChat() },
                                    selectedLanguageCode = selectedLanguageMode,
                                    onToggleLanguageMode = { viewModel.toggleLanguageMode() },
                                    activeWorkspaceName = activeWorkspaceName
                                )
                            }

                            ScreenDestination.STUDIO -> {
                                val isGeneratingDocument by viewModel.isGeneratingDocument.collectAsStateWithLifecycle()
                                val summaryOutput by viewModel.support.summaryOutput.collectAsStateWithLifecycle()
                                val isSummarizing by viewModel.support.isSummarizing.collectAsStateWithLifecycle()
                                val strategicOutput by viewModel.support.strategicOutput.collectAsStateWithLifecycle()
                                val isAnalyzingStrategy by viewModel.support.isAnalyzingStrategy.collectAsStateWithLifecycle()
                                val multimodalReport by viewModel.support.multimodalReport.collectAsStateWithLifecycle()
                                val isAnalyzingMultimodal by viewModel.support.isAnalyzingMultimodal.collectAsStateWithLifecycle()

                                LegalStudioScreen(
                                    activeTab = studioTab,
                                    activeRole = royalRole,
                                    templates = templates,
                                    documents = allDocuments,
                                    cases = cases,
                                    isGeneratingDocument = isGeneratingDocument,
                                    summaryOutput = summaryOutput,
                                    isSummarizing = isSummarizing,
                                    strategicOutput = strategicOutput,
                                    isAnalyzingStrategy = isAnalyzingStrategy,
                                    multimodalReport = multimodalReport,
                                    isAnalyzingMultimodal = isAnalyzingMultimodal,
                                    onSelectTab = { viewModel.selectStudioTab(it) },
                                    onGenerateDocument = { tpl, vars, name, useAi, onDone ->
                                        viewModel.generateStandaloneDocument(tpl, vars, name, useAi, onDone)
                                    },
                                    onSaveDocumentVersion = { doc, content -> viewModel.createNewDocumentVersion(doc, content) },
                                    onApproveDocument = { viewModel.approveDocument(it) },
                                    onExportPdf = { viewModel.exportDocumentPdf(context, it) },
                                    onExportDocx = { viewModel.exportDocumentDocx(context, it) },
                                    onGenerateSummary = { prof, srcName, srcText ->
                                        viewModel.support.generateSummary(prof, srcName, srcText)
                                    },
                                    onGenerateStrategy = { title, facts, fuero ->
                                        viewModel.support.generateStrategy(title, facts, fuero)
                                    },
                                    onAnalyzeMultimodalUri = { uri, isImg ->
                                        viewModel.support.analyzeMultimodalUri(context, uri, isImg)
                                    }
                                )
                            }

                            ScreenDestination.KNOWLEDGE -> {
                                val searchQuery by viewModel.lawSearchQuery.collectAsStateWithLifecycle()
                                val selectedField by viewModel.selectedLawField.collectAsStateWithLifecycle()
                                val selectedArticle by viewModel.selectedLawArticle.collectAsStateWithLifecycle()
                                val ragResults by viewModel.support.ragTestResults.collectAsStateWithLifecycle()

                                KnowledgeScreen(
                                    activeTab = knowledgeTab,
                                    activeRole = royalRole,
                                    selectedAgentId = selectedAgentId,
                                    laws = laws,
                                    lawSearchQuery = searchQuery,
                                    selectedLawField = selectedField,
                                    selectedLawArticle = selectedArticle,
                                    ragTestResults = ragResults,
                                    knowledgeArticles = knowledgeArticles,
                                    prompts = prompts,
                                    onSelectTab = { viewModel.selectKnowledgeTab(it) },
                                    onLawSearchQueryChanged = { viewModel.onLawSearchQueryChanged(it) },
                                    onLawFieldSelected = { viewModel.onLawFieldSelected(it) },
                                    onSelectLawArticle = { viewModel.selectLawArticle(it) },
                                    onAskAiAboutArticle = { prompt ->
                                        viewModel.navigateTo(ScreenDestination.CHAT)
                                        viewModel.sendChatMessage(prompt)
                                    },
                                    onRunRagTest = { q -> viewModel.support.runRagCollectionTest(q) },
                                    onProposeKnowledge = { t, col, fuero, jer, cont, fuente ->
                                        viewModel.support.proposeKnowledge(t, col, fuero, jer, cont, fuente)
                                    },
                                    onTransitionKnowledge = { art, st, reason ->
                                        viewModel.support.transitionKnowledge(art, st, reason)
                                    },
                                    onSavePrompt = { ex, t, m, f, ta, c, v, fav ->
                                        viewModel.support.savePrompt(ex, t, m, f, ta, c, v, fav)
                                    },
                                    onTogglePromptFavorite = { viewModel.support.togglePromptFavorite(it) },
                                    onLaunchPromptInChat = { p ->
                                        viewModel.navigateTo(ScreenDestination.CHAT)
                                        viewModel.onChatInputChanged(p.contenidoPrompt)
                                    }
                                )
                            }

                            ScreenDestination.GOVERNANCE -> {
                                val caseSearch by viewModel.caseSearchQuery.collectAsStateWithLifecycle()
                                val statusFilter by viewModel.caseStatusFilter.collectAsStateWithLifecycle()
                                val selectedCase by viewModel.selectedCaseDetail.collectAsStateWithLifecycle()
                                val showNewCaseDialog by viewModel.showNewCaseDialog.collectAsStateWithLifecycle()
                                val showNewDeadlineDialog by viewModel.showNewDeadlineDialog.collectAsStateWithLifecycle()
                                val caseDocuments by viewModel.selectedCaseDocuments.collectAsStateWithLifecycle()
                                val caseConversations by viewModel.selectedCaseConversations.collectAsStateWithLifecycle()
                                val selectedFindings by viewModel.selectedAnalysisFindings.collectAsStateWithLifecycle()
                                val isAnalyzingContract by viewModel.isAnalyzingContract.collectAsStateWithLifecycle()
                                val isGeneratingDocument by viewModel.isGeneratingDocument.collectAsStateWithLifecycle()
                                val backupPreview by viewModel.support.backupJsonPreview.collectAsStateWithLifecycle()

                                GovernanceScreen(
                                    activeTab = governanceTab,
                                    legalContextSubTab = legalContextSubTab,
                                    activeRole = royalRole,
                                    cases = cases,
                                    clients = clients,
                                    deadlines = deadlines,
                                    alerts = alerts,
                                    allDocuments = allDocuments,
                                    templates = templates,
                                    contractAnalyses = contractAnalyses,
                                    selectedFindings = selectedFindings,
                                    caseDocuments = caseDocuments,
                                    caseConversations = caseConversations,
                                    selectedCase = selectedCase,
                                    caseSearchQuery = caseSearch,
                                    caseStatusFilter = statusFilter,
                                    showNewCaseDialog = showNewCaseDialog,
                                    showNewDeadlineDialog = showNewDeadlineDialog,
                                    isAnalyzingContract = isAnalyzingContract,
                                    isGeneratingDocument = isGeneratingDocument,
                                    workflows = workflows,
                                    aiExecutionLogs = aiExecutionLogs,
                                    auditLogs = persistedAuditLogs,
                                    auditLogStrings = auditLogStrings,
                                    backupJsonPreview = backupPreview,
                                    onSelectTab = { viewModel.selectGovernanceTab(it) },
                                    onSelectContextSubTab = { sub ->
                                        viewModel.selectGovernanceTab(GovernanceTab.LEGAL_CONTEXT, sub)
                                    },
                                    onExportExcel = { ctx -> viewModel.exportExcel(ctx) },
                                    onExportPdf = { ctx -> viewModel.exportPrintablePdf(ctx) },
                                    onApproveWorkflow = { viewModel.support.approveWorkflow(it) },
                                    onExecuteWorkflow = { viewModel.support.executeWorkflow(it) },
                                    onSelectRole = { viewModel.setRoyalRole(it) },
                                    onExportBackupJson = { viewModel.support.exportBackupJson() },
                                    onRestoreBackupJson = { viewModel.support.restoreBackupJson(it) },
                                    onClearBackupPreview = { viewModel.support.clearBackupPreview() },
                                    onCaseSearchChanged = { viewModel.onCaseSearchQueryChanged(it) },
                                    onCaseStatusFilterSelected = { viewModel.onCaseStatusFilterSelected(it) },
                                    onSelectCase = { viewModel.selectCaseDetail(it) },
                                    onOpenNewCaseDialog = { viewModel.openNewCaseDialog() },
                                    onCloseNewCaseDialog = { viewModel.closeNewCaseDialog() },
                                    onCreateCase = { num, tit, juz, sec, jue, cid, cname, contr, fld, st, notes ->
                                        viewModel.createNewCase(num, tit, juz, sec, jue, cid, cname, contr, fld, st, notes)
                                    },
                                    onCloseCase = { viewModel.closeCase(it) },
                                    onDeleteCase = { viewModel.deleteCase(it) },
                                    onSaveClient = { id, nom, ape, doc, tel, mail, dir, tip, hon, crm ->
                                        viewModel.saveClient(id, nom, ape, doc, tel, mail, dir, tip, hon, crm)
                                    },
                                    onDeleteClient = { viewModel.deleteClient(it) },
                                    onAttachDocument = { cid, uri -> viewModel.attachDocumentToCase(context, cid, uri) },
                                    onGenerateCaseDocument = { c, tpl, vars, name, useAi ->
                                        viewModel.generateDocumentFromTemplate(c, tpl, vars, name, useAi)
                                    },
                                    onSaveDocumentVersion = { d, c -> viewModel.createNewDocumentVersion(d, c) },
                                    onRestoreDocumentVersion = { d, mv -> viewModel.restoreDocumentVersion(d, mv) },
                                    onApproveDocument = { viewModel.approveDocument(it) },
                                    onDeleteDocument = { viewModel.deleteDocument(it) },
                                    onExportDocPdf = { viewModel.exportDocumentPdf(context, it) },
                                    onExportDocx = { viewModel.exportDocumentDocx(context, it) },
                                    onSelectAnalysis = { viewModel.selectAnalysis(it) },
                                    onAnalyzeContractText = { did, dname, txt -> viewModel.analyzeContractText(did, dname, txt) },
                                    onMarkContractReviewed = { viewModel.markContractReviewed(it) },
                                    onOpenNewDeadlineDialog = { viewModel.openNewDeadlineDialog() },
                                    onCloseNewDeadlineDialog = { viewModel.closeNewDeadlineDialog() },
                                    onCreateDeadline = { cid, ctit, tit, desc, et, bd, fat, rem, hr ->
                                        viewModel.createNewDeadline(context, cid, ctit, tit, desc, et, bd, fat, rem, hr)
                                    },
                                    onDispatchPendingAlerts = { viewModel.dispatchPendingAlerts(context) },
                                    onToggleDeadline = { viewModel.toggleDeadline(it) },
                                    onDeleteDeadline = { viewModel.deleteDeadline(it) },
                                    cloudSyncStatus = cloudSyncStatus
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            query = globalSearchQuery,
            laws = laws,
            cases = cases,
            deadlines = deadlines,
            prompts = prompts,
            knowledgeArticles = knowledgeArticles,
            onQueryChanged = { viewModel.onGlobalSearchChanged(it) },
            onSelectAgent = { agent ->
                viewModel.selectAgent(agent.id)
                viewModel.navigateTo(ScreenDestination.CHAT)
                viewModel.closeGlobalSearch()
            },
            onSelectLaw = { article ->
                viewModel.selectLawArticle(article)
                viewModel.selectKnowledgeTab(KnowledgeTab.OFFICIAL_SOURCES)
                viewModel.closeGlobalSearch()
            },
            onSelectCase = { c ->
                viewModel.selectCaseDetail(c)
                viewModel.selectGovernanceTab(GovernanceTab.LEGAL_CONTEXT, LegalContextSubTab.CASES)
                viewModel.closeGlobalSearch()
            },
            onSelectPrompt = { p ->
                viewModel.onChatInputChanged(p.contenidoPrompt)
                viewModel.navigateTo(ScreenDestination.CHAT)
                viewModel.closeGlobalSearch()
            },
            onSelectKnowledge = {
                viewModel.selectKnowledgeTab(KnowledgeTab.WIKI)
                viewModel.closeGlobalSearch()
            },
            onDismiss = { viewModel.closeGlobalSearch() }
        )
    }

    if (showSecurityDialog) {
        SecurityDialog(
            userEmail = userEmail,
            userName = userName,
            currentRole = royalRole,
            isVaultUnlocked = isVaultUnlocked,
            onSelectRole = { viewModel.setRoyalRole(it) },
            onExportBackupJson = {
                viewModel.support.exportBackupJson()
                viewModel.selectGovernanceTab(GovernanceTab.SECURITY_INTEGRATIONS)
                viewModel.closeSecurityDialog()
            },
            onDismiss = { viewModel.closeSecurityDialog() },
            onUnlockWithPin = { pin -> viewModel.verifyPinAndUnlockVault(pin) },
            onLockVault = { viewModel.lockVault() },
            onSignOut = {
                viewModel.closeSecurityDialog()
                signOutWithCredentialManager(credentialManager, scope)
            }
        )
    }
}
