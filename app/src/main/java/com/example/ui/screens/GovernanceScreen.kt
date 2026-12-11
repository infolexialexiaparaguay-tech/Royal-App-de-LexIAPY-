package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.model.*
import com.example.ui.theme.LocalRoyalPurpleColors
import com.example.ui.viewmodel.GovernanceTab
import com.example.ui.viewmodel.LegalContextSubTab

@Composable
fun GovernanceScreen(
    activeTab: GovernanceTab,
    legalContextSubTab: LegalContextSubTab,
    activeRole: RoyalRole,
    cases: List<CaseEntity>,
    clients: List<ClientEntity>,
    deadlines: List<DeadlineEntity>,
    alerts: List<AlertEntity>,
    allDocuments: List<DocumentEntity>,
    templates: List<TemplateEntity>,
    contractAnalyses: List<ContractAnalysisEntity>,
    selectedFindings: List<ContractFindingEntity>,
    caseDocuments: List<DocumentEntity>,
    caseConversations: List<ConversationEntity>,
    selectedCase: CaseEntity?,
    caseSearchQuery: String,
    caseStatusFilter: CaseStatus?,
    showNewCaseDialog: Boolean,
    showNewDeadlineDialog: Boolean,
    isAnalyzingContract: Boolean,
    isGeneratingDocument: Boolean,
    workflows: List<WorkflowAutomationEntity>,
    aiExecutionLogs: List<AiExecutionLogEntity>,
    auditLogs: List<AuditLogEntity>,
    auditLogStrings: List<String>,
    backupJsonPreview: Pair<String, String>?,
    onSelectTab: (GovernanceTab) -> Unit,
    onSelectContextSubTab: (LegalContextSubTab) -> Unit,
    onExportExcel: (android.content.Context) -> Unit,
    onExportPdf: (android.content.Context) -> Unit,
    onApproveWorkflow: (WorkflowAutomationEntity) -> Unit,
    onExecuteWorkflow: (WorkflowAutomationEntity) -> Unit,
    onSelectRole: (RoyalRole) -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onClearBackupPreview: () -> Unit,
    // Cases & Calendar callbacks
    onCaseSearchChanged: (String) -> Unit,
    onCaseStatusFilterSelected: (CaseStatus?) -> Unit,
    onSelectCase: (CaseEntity?) -> Unit,
    onOpenNewCaseDialog: () -> Unit,
    onCloseNewCaseDialog: () -> Unit,
    onCreateCase: (String, String, String, String, String, String, String, String, LegalField, CaseStatus, String) -> Unit,
    onCloseCase: (CaseEntity) -> Unit,
    onDeleteCase: (CaseEntity) -> Unit,
    onSaveClient: (String?, String, String, String, String, String, String, String, Long, String) -> Unit,
    onDeleteClient: (ClientEntity) -> Unit,
    onAttachDocument: (String, Uri) -> Unit,
    onGenerateCaseDocument: (CaseEntity, TemplateEntity, Map<String, String>, String, Boolean) -> Unit,
    onSaveDocumentVersion: (DocumentEntity, String) -> Unit,
    onRestoreDocumentVersion: (DocumentEntity, Int) -> Unit,
    onApproveDocument: (DocumentEntity) -> Unit,
    onDeleteDocument: (DocumentEntity) -> Unit,
    onExportDocPdf: (DocumentEntity) -> Unit,
    onExportDocx: (DocumentEntity) -> Unit,
    onSelectAnalysis: (String) -> Unit,
    onAnalyzeContractText: (String, String, String) -> Unit,
    onMarkContractReviewed: (ContractAnalysisEntity) -> Unit,
    onOpenNewDeadlineDialog: () -> Unit,
    onCloseNewDeadlineDialog: () -> Unit,
    onCreateDeadline: (String, String, String, String, JudicialEventType, Int, Boolean, Int, Int) -> Unit,
    onDispatchPendingAlerts: () -> Unit,
    onToggleDeadline: (DeadlineEntity) -> Unit,
    onDeleteDeadline: (DeadlineEntity) -> Unit,
    modifier: Modifier = Modifier,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.LOCAL
) {
    val royalColors = LocalRoyalPurpleColors.current

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = GovernanceTab.entries.indexOf(activeTab),
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            GovernanceTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("governance_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            GovernanceTab.EXECUTIVE_BI -> {
                val totalCalls = aiExecutionLogs.size
                val successRate = if (totalCalls > 0) (aiExecutionLogs.count { it.exito } * 100) / totalCalls else 100
                val avgLatency = if (totalCalls > 0) aiExecutionLogs.map { it.latenciaMs }.average().toLong() else 0L
                val totalCitations = aiExecutionLogs.sumOf { it.citasVerificablesCount }

                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TelemetryKpiPill("Consultas IA", "$totalCalls", royalColors.violetaPremium, Modifier.weight(1f))
                            TelemetryKpiPill("Éxito IA", "$successRate%", royalColors.esmeraldaSeguro, Modifier.weight(1f))
                            TelemetryKpiPill("Latencia med.", "${avgLatency}ms", royalColors.azulNeon, Modifier.weight(1f))
                            TelemetryKpiPill("Citas", "$totalCitations", royalColors.ambarRiesgo, Modifier.weight(1f))
                        }
                    }
                    AnalyticsScreen(
                        cases = cases,
                        clients = clients,
                        documents = allDocuments,
                        deadlines = deadlines,
                        alerts = alerts,
                        contractAnalyses = contractAnalyses,
                        auditLogs = auditLogStrings,
                        onExportExcel = onExportExcel,
                        onExportPdf = onExportPdf,
                        modifier = Modifier.weight(1f),
                        cloudSyncStatus = cloudSyncStatus
                    )
                }
            }

            GovernanceTab.AUTOMATIONS -> GovernanceAutomationsTab(
                activeRole = activeRole,
                workflows = workflows,
                onApproveWorkflow = onApproveWorkflow,
                onExecuteWorkflow = onExecuteWorkflow
            )

            GovernanceTab.LEGAL_CONTEXT -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LegalContextSubTab.entries.forEach { sub ->
                            FilterChip(
                                selected = legalContextSubTab == sub,
                                onClick = { onSelectContextSubTab(sub) },
                                label = { Text(sub.label, fontSize = 12.sp) },
                                modifier = Modifier.testTag("context_subtab_${sub.name.lowercase()}")
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (legalContextSubTab == LegalContextSubTab.CASES) {
                            CasesScreen(
                                cases = cases,
                                clients = clients,
                                caseDocuments = caseDocuments,
                                caseConversations = caseConversations,
                                templates = templates,
                                contractAnalyses = contractAnalyses,
                                selectedFindings = selectedFindings,
                                isAnalyzingContract = isAnalyzingContract,
                                isGeneratingDocument = isGeneratingDocument,
                                searchQuery = caseSearchQuery,
                                statusFilter = caseStatusFilter,
                                selectedCase = selectedCase,
                                showNewCaseDialog = showNewCaseDialog,
                                onSearchChanged = onCaseSearchChanged,
                                onStatusFilterSelected = onCaseStatusFilterSelected,
                                onSelectCase = onSelectCase,
                                onOpenNewCaseDialog = onOpenNewCaseDialog,
                                onCloseNewCaseDialog = onCloseNewCaseDialog,
                                onCreateCase = onCreateCase,
                                onCloseCase = onCloseCase,
                                onDeleteCase = onDeleteCase,
                                onSaveClient = onSaveClient,
                                onDeleteClient = onDeleteClient,
                                onAttachDocument = onAttachDocument,
                                onGenerateDocument = onGenerateCaseDocument,
                                onSaveDocumentVersion = onSaveDocumentVersion,
                                onRestoreDocumentVersion = onRestoreDocumentVersion,
                                onApproveDocument = onApproveDocument,
                                onDeleteDocument = onDeleteDocument,
                                onExportDocPdf = onExportDocPdf,
                                onExportDocx = onExportDocx,
                                onSelectAnalysis = onSelectAnalysis,
                                onAnalyzeContractText = onAnalyzeContractText,
                                onMarkContractReviewed = onMarkContractReviewed
                            )
                        } else {
                            CalendarScreen(
                                deadlines = deadlines,
                                cases = cases,
                                alerts = alerts,
                                showNewDeadlineDialog = showNewDeadlineDialog,
                                onOpenNewDeadlineDialog = onOpenNewDeadlineDialog,
                                onCloseNewDeadlineDialog = onCloseNewDeadlineDialog,
                                onCreateDeadline = onCreateDeadline,
                                onDispatchPendingAlerts = onDispatchPendingAlerts,
                                onToggleDeadline = onToggleDeadline,
                                onDeleteDeadline = onDeleteDeadline
                            )
                        }
                    }
                }
            }

            GovernanceTab.SECURITY_INTEGRATIONS -> GovernanceSecurityAndConnectorsTab(
                activeRole = activeRole,
                auditLogs = auditLogs,
                backupJsonPreview = backupJsonPreview,
                onSelectRole = onSelectRole,
                onExportBackupJson = onExportBackupJson,
                onRestoreBackupJson = onRestoreBackupJson,
                onClearBackupPreview = onClearBackupPreview
            )
        }
    }
}

@Composable
private fun TelemetryKpiPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = accent)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
