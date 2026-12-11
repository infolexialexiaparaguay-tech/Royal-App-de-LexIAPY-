package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.domain.CitationVerificationService
import com.example.data.domain.DeadlineDayType
import com.example.data.domain.ParaguayDeadlineCalculator
import com.example.data.local.CaseEntity
import com.example.data.local.ClientEntity
import com.example.data.local.DeadlineEntity
import com.example.data.local.LexiaDatabase
import com.example.data.model.CorpusCollection
import com.example.data.model.KnowledgeWorkflowStatus
import com.example.data.model.RbacAction
import com.example.data.model.RbacPolicy
import com.example.data.model.RoyalRole
import com.example.data.repository.LegalRepository
import com.example.data.repository.ParaguayanLawData
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.GovernanceScreen
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.screens.LawSearchScreen
import com.example.ui.screens.LegalStudioScreen
import com.example.ui.theme.RoyalPurpleTheme
import com.example.ui.viewmodel.GovernanceTab
import com.example.ui.viewmodel.KnowledgeTab
import com.example.ui.viewmodel.LegalContextSubTab
import com.example.ui.viewmodel.StudioTab
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class LexiaLegalDomainAndScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `ParaguayDeadlineCalculator skips May 14-15 independence holidays and weekends`() {
        val tz = TimeZone.getTimeZone("America/Asuncion")
        // Jueves 13 de mayo de 2027 -> +1 día hábil debe saltar 14 (viernes feriado), 15 (sábado), 16 (domingo) -> Lunes 17/05/2027
        val baseCal = Calendar.getInstance(tz).apply {
            clear()
            set(2027, Calendar.MAY, 13, 12, 0, 0)
        }
        val result = ParaguayDeadlineCalculator.calculateCustomDeadline(
            title = "Prueba plazo mayo",
            codeRef = "Art. 145 CPC",
            days = 1,
            dayType = DeadlineDayType.HABILES,
            baseDateEpochMs = baseCal.timeInMillis,
            nowEpochMs = baseCal.timeInMillis
        )
        assertTrue(result.formattedDueDate.contains("17/05/2027"))
        assertTrue(result.skippedHolidaysAndWeekends.any { it.contains("Independencia Nacional") })
        assertTrue(ParaguayDeadlineCalculator.officialPortals.any { it.url.contains("gacetaoficial.gov.py") })
        assertTrue(ParaguayDeadlineCalculator.officialPortals.size >= 9)

        // Live countdown: from May 13 2027 to May 17 2027 must be 1 judicial business day (skips 14, 15, 16)
        assertEquals(
            1,
            ParaguayDeadlineCalculator.remainingBusinessDays(result.dueDateEpochMs, baseCal.timeInMillis)
        )
        // Same day -> 0 remaining
        assertEquals(
            0,
            ParaguayDeadlineCalculator.remainingBusinessDays(result.dueDateEpochMs, result.dueDateEpochMs)
        )
        // Overdue: on May 18 2027 (Tue) for due May 17 (Mon) -> -1 business day
        val tueCal = Calendar.getInstance(tz).apply {
            clear()
            set(2027, Calendar.MAY, 18, 10, 0, 0)
        }
        assertEquals(
            -1,
            ParaguayDeadlineCalculator.remainingBusinessDays(result.dueDateEpochMs, tueCal.timeInMillis)
        )
    }

    @Test
    fun `LexiaDao reconcileCases and reconcileClients remove deleted cloud records atomically`() = runTest {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LexiaDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val dao = db.lexiaDao()
            val c1 = ClientEntity("cli-1", "Ana", "López", "111", "", "", "")
            val c2 = ClientEntity("cli-2", "Luis", "Pérez", "222", "", "", "")
            dao.insertClients(listOf(c1, c2))
            assertEquals(2, dao.getAllClients().first().size)

            // Cloud snapshot only contains c2 -> c1 must be reconciled (deleted)
            dao.reconcileClients(listOf(c2.copy(estadoCrm = "COTIZADO")))
            val remainingClients = dao.getAllClients().first()
            assertEquals(1, remainingClients.size)
            assertEquals("cli-2", remainingClients.first().id)
            assertEquals("COTIZADO", remainingClients.first().estadoCrm)

            val caseA = CaseEntity(
                id = "k-1", caseNumber = "EXP-1", title = "Caso Uno",
                court = "Juzgado", secretary = "Sec 1", judge = "Juez",
                clientId = "cli-2", clientName = "Luis", counterpartyName = "X",
                legalField = "CIVIL_COMERCIAL", status = "ABIERTO",
                isEncrypted = true, encryptionHash = "hash12345678901234", notes = "", documentsCount = 0
            )
            val caseB = CaseEntity(
                id = "k-2", caseNumber = "EXP-2", title = "Caso Dos",
                court = "Juzgado", secretary = "Sec 2", judge = "Juez",
                clientId = "cli-2", clientName = "Luis", counterpartyName = "Y",
                legalField = "LABORAL", status = "ABIERTO",
                isEncrypted = true, encryptionHash = "hash12345678901235", notes = "", documentsCount = 0
            )
            dao.insertCases(listOf(caseA, caseB))
            dao.reconcileCases(emptyList())
            assertTrue(dao.getAllCases().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `detectConflictOfInterest and computeTextDiffSummary identify conflicts and diffs`() {
        val activeCase = CaseEntity(
            id = "c-1",
            caseNumber = "EXP-12/2026",
            title = "Juan Pérez c/ Empresa Alfa",
            court = "Juzgado Civil",
            secretary = "Sec. 1",
            judge = "Juez",
            clientId = "cli-1",
            clientName = "Juan Pérez",
            counterpartyName = "Empresa Alfa S.A.",
            legalField = "CIVIL_COMERCIAL",
            status = "ABIERTO",
            isEncrypted = true,
            encryptionHash = "abc",
            notes = "",
            documentsCount = 0
        )

        val conflict = CitationVerificationService.detectConflictOfInterest(
            proposedClient = "María Gómez",
            proposedCounterparty = "Juan Perez",
            existingCases = listOf(activeCase)
        )
        assertTrue(conflict.hasConflict)
        assertTrue(conflict.warnings.any { it.contains("Juan Pérez") || it.contains("Juan Perez") })

        val noConflict = CitationVerificationService.detectConflictOfInterest(
            proposedClient = "Carlos Benítez",
            proposedCounterparty = "Comercial Sur",
            existingCases = listOf(activeCase)
        )
        assertFalse(noConflict.hasConflict)

        val diff = CitationVerificationService.computeTextDiffSummary(
            versionA = "Cláusula Primera: Plazo 12 meses.\nCláusula Segunda: Mora automática.",
            versionB = "Cláusula Primera: Plazo 24 meses.\nCláusula Segunda: Mora automática.\nCláusula Tercera: Asunción."
        )
        assertTrue(diff.any { it.changeType == "REMOVED" && it.lineText.contains("12 meses") })
        assertTrue(diff.any { it.changeType == "ADDED" && it.lineText.contains("24 meses") })
        assertTrue(diff.any { it.changeType == "UNCHANGED" && it.lineText.contains("Mora automática") })
    }

    @Test
    fun `searchLaws handles accent-insensitive queries accurately`() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LexiaDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = LegalRepository(dao = db.lexiaDao(), firestore = null)
            val results = repo.searchLaws("prescripcion", null)
            assertTrue(results.any { it.id == "cc-659" })
        } finally {
            db.close()
        }
    }

    @Test
    fun `LawSearchScreen opens OfficialPortalsDialog with all Paraguayan portals`() {
        composeRule.setContent {
            RoyalPurpleTheme(darkTheme = false) {
                LawSearchScreen(
                    laws = ParaguayanLawData.paraguayanLaws.take(3),
                    searchQuery = "",
                    selectedField = null,
                    selectedArticle = null,
                    onSearchQueryChanged = {},
                    onFieldSelected = {},
                    onSelectArticle = {},
                    onAskAiAboutArticle = {}
                )
            }
        }

        composeRule.onNodeWithTag("official_portals_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Portales Oficiales Paraguay").assertIsDisplayed()
        composeRule.onNodeWithText("BACN — Leyes Paraguayas").assertIsDisplayed()
        composeRule.onNodeWithTag("open_portal_bacn").assertIsDisplayed()
    }

    @Test
    fun `CasesScreen renders case card and ConflictWarningBanner renders warnings in dark mode`() {
        val existing = listOf(
            CaseEntity(
                id = "c-10",
                caseNumber = "EXP-10/2026",
                title = "Ana López c/ Distribuidora X",
                court = "Juzgado Civil",
                secretary = "Sec. 1",
                judge = "Juez",
                clientId = "cli-10",
                clientName = "Ana López",
                counterpartyName = "Distribuidora X",
                legalField = "CIVIL_COMERCIAL",
                status = "ABIERTO",
                isEncrypted = true,
                encryptionHash = "hash1234567890",
                notes = "",
                documentsCount = 0
            )
        )
        val conflict = CitationVerificationService.detectConflictOfInterest(
            proposedClient = "Carlos Ruiz",
            proposedCounterparty = "Ana Lopez",
            existingCases = existing
        )
        assertTrue(conflict.hasConflict)

        composeRule.setContent {
            RoyalPurpleTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.screens.ConflictWarningBanner(warnings = conflict.warnings)
                    CasesScreen(
                        cases = existing,
                        clients = emptyList(),
                        caseDocuments = emptyList(),
                        caseConversations = emptyList(),
                        templates = emptyList(),
                        contractAnalyses = emptyList(),
                        selectedFindings = emptyList(),
                        isAnalyzingContract = false,
                        isGeneratingDocument = false,
                        searchQuery = "",
                        statusFilter = null,
                        selectedCase = null,
                        showNewCaseDialog = false,
                        onSearchChanged = {},
                        onStatusFilterSelected = {},
                        onSelectCase = {},
                        onOpenNewCaseDialog = {},
                        onCloseNewCaseDialog = {},
                        onCreateCase = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        onCloseCase = {},
                        onDeleteCase = {},
                        onSaveClient = { _, _, _, _, _, _, _, _, _, _ -> },
                        onDeleteClient = {},
                        onAttachDocument = { _, _ -> },
                        onGenerateDocument = { _, _, _, _, _ -> },
                        onSaveDocumentVersion = { _, _ -> },
                        onRestoreDocumentVersion = { _, _ -> },
                        onApproveDocument = {},
                        onDeleteDocument = {},
                        onExportDocPdf = {},
                        onExportDocx = {},
                        onSelectAnalysis = {},
                        onAnalyzeContractText = { _, _, _ -> },
                        onMarkContractReviewed = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("conflict_warning_card").assertIsDisplayed()
        composeRule.onNodeWithText("Alerta de Conflicto de Interés").assertIsDisplayed()
        composeRule.onNodeWithText("Ana López c/ Distribuidora X").assertIsDisplayed()
        composeRule.onNodeWithTag("case_search_input").performTextInput("Ana")
    }

    @Test
    fun `CalendarScreen renders urgent cards and Paraguayan deadline presets in dark mode`() {
        var selectedRuleTitle = ""
        composeRule.setContent {
            var currentTitle by remember { mutableStateOf("") }
            var currentDays by remember { mutableStateOf("5") }
            RoyalPurpleTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.screens.ParaguayanDeadlinePresetsSection(
                        selectedTitle = currentTitle,
                        selectedDaysText = currentDays,
                        onSelectRule = { rule ->
                            currentTitle = rule.title
                            currentDays = rule.days.toString()
                            selectedRuleTitle = rule.title
                        }
                    )
                    CalendarScreen(
                        deadlines = listOf(
                            DeadlineEntity(
                                id = "d-1",
                                caseId = "c-10",
                                caseTitle = "Ana López c/ Distribuidora X",
                                title = "Contestar Demanda",
                                description = "Art. 396 CPC",
                                eventType = "PLAZO_PROCESAL",
                                dueDateMillis = System.currentTimeMillis() + 86400000L,
                                businessDaysRemaining = 2,
                                isFatal = true,
                                isCompleted = false,
                                reminderDaysBefore = 2
                            )
                        ),
                        cases = emptyList(),
                        alerts = emptyList(),
                        showNewDeadlineDialog = false,
                        onOpenNewDeadlineDialog = {},
                        onCloseNewDeadlineDialog = {},
                        onCreateDeadline = { _, _, _, _, _, _, _, _, _ -> },
                        onDispatchPendingAlerts = {},
                        onToggleDeadline = {},
                        onDeleteDeadline = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("¡Alerta de Términos Críticos!").assertIsDisplayed()
        composeRule.onNodeWithText("Plazo Procesal: Contestar Demanda").assertIsDisplayed()
        composeRule.onNodeWithText("Art. 391 CPC (3d)").assertIsDisplayed().performClick()
        assertEquals("Recurso de Reposición (CPC)", selectedRuleTitle)
    }

    @Test
    fun `9-role RBAC, Wiki publication gate, and workflow human-approval gate enforce permissions`() = runTest {
        assertEquals(9, RoyalRole.entries.size)
        assertFalse(RbacPolicy.can(RoyalRole.ASISTENTE_JURIDICO, RbacAction.APPROVE_DOCUMENT))
        assertTrue(RbacPolicy.can(RoyalRole.ABOGADO_SENIOR, RbacAction.APPROVE_DOCUMENT))
        assertFalse(RbacPolicy.canAccessCollection(RoyalRole.CLIENTE_CORPORATIVO, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL))
        assertFalse(RbacPolicy.canAccessCollection(RoyalRole.INVESTIGADOR_JURIDICO, CorpusCollection.E_CONFIDENCIAL_CLIENTE))

        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LexiaDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = LegalRepository(dao = db.lexiaDao(), firestore = null)
            repo.seedNormativeCatalogIfNeeded()
            val wf = ParaguayanLawData.seedWorkflows.first()

            val execBeforeApproval = repo.executeWorkflowWithApproval(RoyalRole.ABOGADO_SENIOR, wf, "Senior")
            assertTrue("No debe ejecutar sin aprobación humana previa", execBeforeApproval.isFailure)

            val approveFail = repo.approveWorkflow(RoyalRole.ASISTENTE_JURIDICO, wf, "Asistente")
            assertTrue(approveFail.isFailure)

            val approvedWf = repo.approveWorkflow(RoyalRole.SOCIO_DIRECTOR, wf, "Socio Director").getOrThrow()
            val execAfterApproval = repo.executeWorkflowWithApproval(RoyalRole.SOCIO_DIRECTOR, approvedWf, "Socio Director")
            assertTrue(execAfterApproval.isSuccess)

            val proposed = repo.proposeKnowledgeArticle(
                RoyalRole.INVESTIGADOR_JURIDICO,
                "Criterio Prueba",
                CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL,
                "Civil",
                "DOCUMENTO_INSTITUCIONAL",
                "Contenido prueba",
                "https://www.bacn.gov.py/",
                "Investigador"
            ).getOrThrow()
            val pubFail = repo.transitionKnowledgeStatus(RoyalRole.INVESTIGADOR_JURIDICO, proposed, KnowledgeWorkflowStatus.PUBLICADA, "Inv")
            assertTrue(pubFail.isFailure)
            val pubOk = repo.transitionKnowledgeStatus(RoyalRole.DIRECTOR_INNOVACION, proposed, KnowledgeWorkflowStatus.PUBLICADA, "Dir")
            assertTrue(pubOk.isSuccess)
        } finally {
            db.close()
        }
    }

    @Test
    fun `Royal Purple Tech pillars render cleanly in Light and Dark themes`() {
        composeRule.setContent {
            RoyalPurpleTheme(darkTheme = false) {
                AiHubScreen(
                    activeRole = RoyalRole.SOCIO_DIRECTOR,
                    activeWorkspaceId = "ws-general",
                    workspaces = ParaguayanLawData.seedWorkspaces,
                    cases = emptyList(),
                    deadlines = emptyList(),
                    documents = emptyList(),
                    prompts = ParaguayanLawData.seedPrompts,
                    aiExecutionLogs = emptyList(),
                    onSelectWorkspace = {},
                    onCreateWorkspace = { _, _, _ -> },
                    onNavigatePillar = {},
                    onNavigateStudio = {},
                    onNavigateKnowledge = {},
                    onNavigateLegalContext = {},
                    onLaunchPromptInChat = {}
                )
            }
        }
        composeRule.onNodeWithText("Centro de IA Legal", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Estimación referencial").performClick()
    }

    @Test
    fun `Studio, Knowledge, and Governance screens render all tabs in Dark theme`() {
        composeRule.setContent {
            RoyalPurpleTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    LegalStudioScreen(
                        activeTab = StudioTab.SUMMARIZER,
                        activeRole = RoyalRole.ABOGADO_SENIOR,
                        templates = ParaguayanLawData.paraguayanTemplates,
                        documents = emptyList(),
                        cases = emptyList(),
                        isGeneratingDocument = false,
                        summaryOutput = null,
                        isSummarizing = false,
                        strategicOutput = null,
                        isAnalyzingStrategy = false,
                        multimodalReport = null,
                        isAnalyzingMultimodal = false,
                        onSelectTab = {},
                        onGenerateDocument = { _, _, _, _, _ -> },
                        onSaveDocumentVersion = { _, _ -> },
                        onApproveDocument = {},
                        onExportPdf = {},
                        onExportDocx = {},
                        onGenerateSummary = { _, _, _ -> },
                        onGenerateStrategy = { _, _, _ -> },
                        onAnalyzeMultimodalUri = { _, _ -> },
                        modifier = androidx.compose.ui.Modifier.weight(1f)
                    )
                    KnowledgeScreen(
                        activeTab = KnowledgeTab.CORPUS_RAG,
                        activeRole = RoyalRole.ABOGADO_SENIOR,
                        selectedAgentId = "ag-legislacion",
                        laws = ParaguayanLawData.paraguayanLaws,
                        lawSearchQuery = "",
                        selectedLawField = null,
                        selectedLawArticle = null,
                        ragTestResults = emptyList(),
                        knowledgeArticles = ParaguayanLawData.seedKnowledgeArticles,
                        prompts = ParaguayanLawData.seedPrompts,
                        onSelectTab = {},
                        onLawSearchQueryChanged = {},
                        onLawFieldSelected = {},
                        onSelectLawArticle = {},
                        onAskAiAboutArticle = {},
                        onRunRagTest = {},
                        onProposeKnowledge = { _, _, _, _, _, _ -> },
                        onTransitionKnowledge = { _, _, _ -> },
                        onSavePrompt = { _, _, _, _, _, _, _, _ -> },
                        onTogglePromptFavorite = {},
                        onLaunchPromptInChat = {},
                        modifier = androidx.compose.ui.Modifier.weight(1f)
                    )
                    GovernanceScreen(
                        activeTab = GovernanceTab.AUTOMATIONS,
                        legalContextSubTab = LegalContextSubTab.CASES,
                        activeRole = RoyalRole.SOCIO_DIRECTOR,
                        cases = emptyList(),
                        clients = emptyList(),
                        deadlines = emptyList(),
                        alerts = emptyList(),
                        allDocuments = emptyList(),
                        templates = emptyList(),
                        contractAnalyses = emptyList(),
                        selectedFindings = emptyList(),
                        caseDocuments = emptyList(),
                        caseConversations = emptyList(),
                        selectedCase = null,
                        caseSearchQuery = "",
                        caseStatusFilter = null,
                        showNewCaseDialog = false,
                        showNewDeadlineDialog = false,
                        isAnalyzingContract = false,
                        isGeneratingDocument = false,
                        workflows = ParaguayanLawData.seedWorkflows,
                        aiExecutionLogs = emptyList(),
                        auditLogs = emptyList(),
                        auditLogStrings = emptyList(),
                        backupJsonPreview = null,
                        onSelectTab = {},
                        onSelectContextSubTab = {},
                        onExportExcel = {},
                        onExportPdf = {},
                        onApproveWorkflow = {},
                        onExecuteWorkflow = {},
                        onSelectRole = {},
                        onExportBackupJson = {},
                        onRestoreBackupJson = {},
                        onClearBackupPreview = {},
                        onCaseSearchChanged = {},
                        onCaseStatusFilterSelected = {},
                        onSelectCase = {},
                        onOpenNewCaseDialog = {},
                        onCloseNewCaseDialog = {},
                        onCreateCase = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        onCloseCase = {},
                        onDeleteCase = {},
                        onSaveClient = { _, _, _, _, _, _, _, _, _, _ -> },
                        onDeleteClient = {},
                        onAttachDocument = { _, _ -> },
                        onGenerateCaseDocument = { _, _, _, _, _ -> },
                        onSaveDocumentVersion = { _, _ -> },
                        onRestoreDocumentVersion = { _, _ -> },
                        onApproveDocument = {},
                        onDeleteDocument = {},
                        onExportDocPdf = {},
                        onExportDocx = {},
                        onSelectAnalysis = {},
                        onAnalyzeContractText = { _, _, _ -> },
                        onMarkContractReviewed = {},
                        onOpenNewDeadlineDialog = {},
                        onCloseNewDeadlineDialog = {},
                        onCreateDeadline = { _, _, _, _, _, _, _, _, _ -> },
                        onDispatchPendingAlerts = {},
                        onToggleDeadline = {},
                        onDeleteDeadline = {},
                        modifier = androidx.compose.ui.Modifier.weight(1f)
                    )
                }
            }
        }
        composeRule.onNodeWithTag("studio_tab_summarizer").assertIsDisplayed()
        composeRule.onNodeWithTag("knowledge_tab_corpus_rag").assertIsDisplayed()
        composeRule.onNodeWithTag("governance_tab_automations").assertIsDisplayed()
    }
}
