package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.model.LegalAgentRegistry
import com.example.data.model.RoyalRole
import com.example.ui.theme.LocalRoyalPurpleColors
import com.example.ui.viewmodel.GovernanceTab
import com.example.ui.viewmodel.KnowledgeTab
import com.example.ui.viewmodel.LegalContextSubTab
import java.util.Locale
import com.example.ui.viewmodel.ScreenDestination
import com.example.ui.viewmodel.StudioTab

@Composable
fun AiHubScreen(
    activeRole: RoyalRole,
    activeWorkspaceId: String,
    workspaces: List<WorkspaceEntity>,
    cases: List<CaseEntity>,
    deadlines: List<DeadlineEntity>,
    documents: List<DocumentEntity>,
    prompts: List<PromptTemplateEntity>,
    aiExecutionLogs: List<AiExecutionLogEntity>,
    onSelectWorkspace: (String) -> Unit,
    onCreateWorkspace: (nombre: String, area: String, descripcion: String) -> Unit,
    onNavigatePillar: (ScreenDestination) -> Unit,
    onNavigateStudio: (StudioTab) -> Unit,
    onNavigateKnowledge: (KnowledgeTab) -> Unit,
    onNavigateLegalContext: (LegalContextSubTab) -> Unit,
    onLaunchPromptInChat: (PromptTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val royalColors = LocalRoyalPurpleColors.current
    var showCreateWsForm by remember { mutableStateOf(false) }
    var wsName by remember { mutableStateOf("") }
    var wsArea by remember { mutableStateOf("") }
    var wsDesc by remember { mutableStateOf("") }

    val activeWs = workspaces.firstOrNull { it.id == activeWorkspaceId } ?: workspaces.firstOrNull()
    val pendingDeadlines = deadlines.count { !it.isCompleted }
    val criticalDeadlines = deadlines.count { !it.isCompleted && it.isFatal }
    val favoritePrompts = prompts.filter { it.esFavorito }.take(3)

    // Estimación referencial basada en ejecuciones reales registradas (sin cifras financieras ficticias)
    val successfulAiCalls = aiExecutionLogs.count { it.exito }
    val estimatedMinutesSaved = successfulAiCalls * 18

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner Royal Purple Tech
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_hub_hero_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(royalColors.moradoOscuro, royalColors.violetaPremium)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "FUTURE OF LEGAL INTELLIGENCE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = royalColors.azulNeon.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = activeRole.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Centro de IA Legal · Paraguay",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "12 agentes especializados, RAG aislado en colecciones A–E y control humano obligatorio en redacción y flujos.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f),
                        lineHeight = 17.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onNavigatePillar(ScreenDestination.CHAT) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = royalColors.moradoOscuro),
                            modifier = Modifier.testTag("hub_open_chat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir Chat IA", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onNavigateStudio(StudioTab.GENERATOR) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Text("Estudio IA", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Workspaces Selector + Inline Creator
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Espacio de Trabajo Activo", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = activeWs?.let { "${it.nombre} · ${it.area}" } ?: "Estudio Principal Paraguay",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = { showCreateWsForm = !showCreateWsForm },
                        modifier = Modifier.testTag("toggle_create_workspace_button")
                    ) {
                        Icon(if (showCreateWsForm) Icons.Default.Close else Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showCreateWsForm) "Cerrar" else "Nuevo Espacio", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workspaces.forEach { ws ->
                        FilterChip(
                            selected = ws.id == activeWorkspaceId,
                            onClick = { onSelectWorkspace(ws.id) },
                            label = { Text(ws.nombre, fontSize = 11.sp) }
                        )
                    }
                }

                AnimatedVisibility(visible = showCreateWsForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wsName,
                            onValueChange = { wsName = it },
                            label = { Text("Nombre del espacio") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = wsArea,
                            onValueChange = { wsArea = it },
                            label = { Text("Área / Fuero") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = wsDesc,
                            onValueChange = { wsDesc = it },
                            label = { Text("Descripción de aislamiento") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (wsName.isNotBlank()) {
                                    onCreateWorkspace(wsName, wsArea.ifBlank { "General" }, wsDesc)
                                    wsName = ""; wsArea = ""; wsDesc = ""; showCreateWsForm = false
                                }
                            },
                            enabled = wsName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Crear Espacio de Trabajo")
                        }
                    }
                }
            }
        }

        // KPI Row (Real database counts)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HubKpiCard(
                label = "Expedientes",
                value = cases.size.toString(),
                detail = "${cases.count { it.status != "CONCLUIDO" }} activos",
                icon = Icons.Default.Folder,
                accent = royalColors.violetaPremium,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateLegalContext(LegalContextSubTab.CASES) }
            )
            HubKpiCard(
                label = "Plazos CPC",
                value = pendingDeadlines.toString(),
                detail = "$criticalDeadlines fatales",
                icon = Icons.Default.EventAvailable,
                accent = if (criticalDeadlines > 0) royalColors.carmesiAlerta else royalColors.esmeraldaSeguro,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateLegalContext(LegalContextSubTab.CALENDAR) }
            )
            HubKpiCard(
                label = "Documentos",
                value = documents.size.toString(),
                detail = "${aiExecutionLogs.size} ejec. IA",
                icon = Icons.Default.Description,
                accent = royalColors.azulNeon,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateStudio(StudioTab.GENERATOR) }
            )
        }

        // Estimación referencial de ahorro (transparencia obligatoria §14)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(royalColors.lavandaIa.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Insights, contentDescription = null, tint = royalColors.violetaPremium)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tiempo de borrador agilizado", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(4.dp), color = royalColors.violetaPremium.copy(alpha = 0.14f)) {
                            Text(
                                text = "Estimación referencial",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = royalColors.violetaPremium,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (successfulAiCalls == 0) {
                            "0 min estimados aún · Base de cálculo: 18 min referenciales por cada consulta, resumen o borrador IA completado exitosamente."
                        } else {
                            "~$estimatedMinutesSaved min (${String.format(Locale.forLanguageTag("es-PY"), "%.1f", estimatedMinutesSaved / 60.0)} h) · Calculado sobre $successfulAiCalls ejecuciones IA reales x 18 min/tarea."
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Quick Module Launchers
        Text("Módulos Principales (13 capacidades)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickModuleCard("Generador Jurídico", "Plantillas PY y [PENDIENTE]", Icons.Default.EditNote, Modifier.weight(1f)) { onNavigateStudio(StudioTab.GENERATOR) }
                QuickModuleCard("Resumidor Legal", "6 perfiles estructurados", Icons.Default.Summarize, Modifier.weight(1f)) { onNavigateStudio(StudioTab.SUMMARIZER) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickModuleCard("Análisis Estratégico", "FODA y 3 escenarios", Icons.Default.TrackChanges, Modifier.weight(1f)) { onNavigateStudio(StudioTab.STRATEGIC) }
                QuickModuleCard("Multimodal", "Imagen, PDF, DOCX y audio", Icons.Default.DocumentScanner, Modifier.weight(1f)) { onNavigateStudio(StudioTab.MULTIMODAL) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickModuleCard("Fuentes PY & Leyes", "Gaceta Oficial, BACN, CSJ", Icons.AutoMirrored.Filled.MenuBook, Modifier.weight(1f)) { onNavigateKnowledge(KnowledgeTab.OFFICIAL_SOURCES) }
                QuickModuleCard("Corpus & Prompts", "Colecciones A-E y Lab", Icons.Default.Psychology, Modifier.weight(1f)) { onNavigateKnowledge(KnowledgeTab.PROMPT_LAB) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickModuleCard("Expedientes & CRM", "Casos, clientes y contratos", Icons.Default.FolderShared, Modifier.weight(1f)) { onNavigateLegalContext(LegalContextSubTab.CASES) }
                QuickModuleCard("Agenda Art. 145 CPC", "Plazos fatales y alertas", Icons.Default.CalendarMonth, Modifier.weight(1f)) { onNavigateLegalContext(LegalContextSubTab.CALENDAR) }
            }
        }

        // Favorite Prompts
        if (favoritePrompts.isNotEmpty()) {
            Text("Prompts Destacados", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            favoritePrompts.forEach { p ->
                Card(
                    onClick = { onLaunchPromptInChat(p) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = royalColors.ambarRiesgo, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.titulo, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${p.fuero} · ${p.tarea}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Probar →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Active 12 Agents Overview + Recent Telemetry
        Text("Agentes Especializados (${LegalAgentRegistry.agents.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LegalAgentRegistry.agents.forEach { agent ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .width(200.dp)
                        .clickable { onNavigatePillar(ScreenDestination.CHAT) }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(agent.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(agent.specialty, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(agent.scope, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubKpiCard(
    label: String,
    value: String,
    detail: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
