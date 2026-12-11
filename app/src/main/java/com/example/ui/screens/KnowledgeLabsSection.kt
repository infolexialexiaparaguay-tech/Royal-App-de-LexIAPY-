package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.model.*
import com.example.data.remote.RagMatch
import com.example.ui.theme.LocalRoyalPurpleColors

@Composable
fun KnowledgeCorpusRagTab(
    activeRole: RoyalRole,
    selectedAgentId: String,
    ragTestResults: List<RagMatch>,
    onRunRagTest: (String) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    val agentSpec = LegalAgentRegistry.findById(selectedAgentId)
    var query by remember { mutableStateOf("Plazo Art. 145 CPC contestación demanda ordinaria") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Entrenamiento & Corpus Aislado (Colecciones A–E)",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Text(
            text = "El motor RAG híbrido filtra por rol RBAC (${activeRole.label}) y por colección permitida para ${agentSpec.name}.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CorpusCollection.entries.forEach { col ->
            val allowedByRole = RbacPolicy.canAccessCollection(activeRole, col)
            val allowedByAgent = col in agentSpec.allowedCollections
            val active = allowedByRole && allowedByAgent
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (active) royalColors.violetaPremium.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("corpus_card_${col.code.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${col.code} · ${col.label}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Sensibilidad: ${col.sensitivity}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (active) royalColors.esmeraldaSeguro.copy(alpha = 0.16f)
                        else royalColors.carmesiAlerta.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = when {
                                active -> "ACTIVA"
                                !allowedByRole -> "BLOQUEO RBAC"
                                else -> "FUERA DE AGENTE"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) royalColors.esmeraldaSeguro else royalColors.carmesiAlerta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Probador de Recuperación Híbrida (BM25 + Similitud)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Consulta de prueba RAG") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rag_test_query_input"),
                    singleLine = true
                )
                Button(
                    onClick = { onRunRagTest(query) },
                    enabled = query.isNotBlank(),
                    modifier = Modifier.testTag("rag_test_run_button")
                ) {
                    Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ejecutar prueba RAG")
                }
            }
        }

        ragTestResults.forEach { match ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(match.citationLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(
                            text = "Col. ${match.collectionCode} · ${(match.score * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = royalColors.violetaPremium
                        )
                    }
                    Text("${match.fuero} · ${match.sourceUrlOrOrg}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(match.snippet, fontSize = 12.sp, maxLines = 4)
                }
            }
        }
    }
}

@Composable
fun KnowledgeWikiTab(
    activeRole: RoyalRole,
    articles: List<KnowledgeArticleEntity>,
    onPropose: (titulo: String, col: CorpusCollection, fuero: String, jerarquia: String, contenido: String, fuenteOficial: String) -> Unit,
    onTransition: (KnowledgeArticleEntity, KnowledgeWorkflowStatus, String) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    val canApprove = RbacPolicy.can(activeRole, RbacAction.APPROVE_KNOWLEDGE_PUBLICATION)
    var showForm by remember { mutableStateOf(false) }
    var titulo by remember { mutableStateOf("") }
    var fuero by remember { mutableStateOf("Civil y Comercial") }
    val jerarquia by remember { mutableStateOf(SourceHierarchyType.DOCUMENTO_INSTITUCIONAL.label) }
    var fuente by remember { mutableStateOf("") }
    var contenido by remember { mutableStateOf("") }
    var selectedCol by remember { mutableStateOf(CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Conocimiento Institucional (Wiki)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Flujo gobernado: Propuesta -> En revisión -> Publicada -> Retirada", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = { showForm = !showForm },
                modifier = Modifier.testTag("wiki_new_proposal_toggle")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showForm) "Cerrar" else "Proponer")
            }
        }

        AnimatedVisibility(visible = showForm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título del criterio") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            CorpusCollection.C_DOCTRINA_LICENCIADA,
                            CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL
                        ).forEach { col ->
                            FilterChip(
                                selected = selectedCol == col,
                                onClick = { selectedCol = col },
                                label = { Text("Col. ${col.code}", fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = fuero, onValueChange = { fuero = it }, label = { Text("Fuero / Materia") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = fuente, onValueChange = { fuente = it }, label = { Text("Fuente oficial o expediente de respaldo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = contenido, onValueChange = { contenido = it }, label = { Text("Contenido jurídico verificado") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            onPropose(titulo, selectedCol, fuero, jerarquia, contenido, fuente)
                            titulo = ""; contenido = ""; fuente = ""; showForm = false
                        },
                        enabled = titulo.isNotBlank() && contenido.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("wiki_submit_proposal_button")
                    ) {
                        Text("Registrar propuesta en Wiki")
                    }
                }
            }
        }

        articles.forEach { article ->
            val statusColor = when (article.estadoWorkflow) {
                KnowledgeWorkflowStatus.PUBLICADA.name -> royalColors.esmeraldaSeguro
                KnowledgeWorkflowStatus.EN_REVISION.name -> royalColors.ambarRiesgo
                KnowledgeWorkflowStatus.RETIRADA.name -> royalColors.carmesiAlerta
                else -> royalColors.azulNeon
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().testTag("wiki_card_${article.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(article.titulo, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                            Text(article.estadoWorkflow, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text("${article.coleccion} · ${article.fuero} · ${article.jerarquiaFuente}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(article.contenido, fontSize = 12.sp)
                    if (article.fuenteOficial.isNotBlank()) {
                        Text("Fuente: ${article.fuenteOficial}", fontSize = 11.sp, color = royalColors.violetaPremium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (article.estadoWorkflow == KnowledgeWorkflowStatus.PROPUESTA.name) {
                            OutlinedButton(onClick = { onTransition(article, KnowledgeWorkflowStatus.EN_REVISION, "") }) {
                                Text("Enviar a revisión", fontSize = 11.sp)
                            }
                        }
                        if (canApprove && article.estadoWorkflow != KnowledgeWorkflowStatus.PUBLICADA.name) {
                            Button(onClick = { onTransition(article, KnowledgeWorkflowStatus.PUBLICADA, "") }) {
                                Text("Publicar", fontSize = 11.sp)
                            }
                        }
                        if (canApprove && article.estadoWorkflow == KnowledgeWorkflowStatus.PUBLICADA.name) {
                            TextButton(onClick = { onTransition(article, KnowledgeWorkflowStatus.RETIRADA, "Retiro preventivo de conocimiento") }) {
                                Text("Retirar", fontSize = 11.sp, color = royalColors.carmesiAlerta)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KnowledgePromptLabTab(
    activeRole: RoyalRole,
    prompts: List<PromptTemplateEntity>,
    onSavePrompt: (PromptTemplateEntity?, String, String, String, String, String, PromptVisibility, Boolean) -> Unit,
    onToggleFavorite: (PromptTemplateEntity) -> Unit,
    onLaunchInChat: (PromptTemplateEntity) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    var filterMateria by remember { mutableStateOf("Todas") }
    var showForm by remember { mutableStateOf(false) }
    var editingPrompt by remember { mutableStateOf<PromptTemplateEntity?>(null) }
    var titulo by remember { mutableStateOf("") }
    var materia by remember { mutableStateOf("Civil") }
    var fuero by remember { mutableStateOf("Civil y Comercial") }
    var tarea by remember { mutableStateOf("Análisis") }
    var contenido by remember { mutableStateOf("") }
    var visibilidad by remember { mutableStateOf(PromptVisibility.PRIVADO) }

    val materias = remember(prompts) { listOf("Todas") + prompts.map { it.materia }.distinct() }
    val filtered = prompts.filter { filterMateria == "Todas" || it.materia == filterMateria }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = royalColors.ambarRiesgo.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = royalColors.ambarRiesgo, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Resistencia a prompt injection activa: todo documento externo se encapsula como <documento_no_confiable>.",
                    fontSize = 11.sp
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Laboratorio de Prompts (${filtered.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            FilledTonalButton(
                onClick = {
                    editingPrompt = null; titulo = ""; contenido = ""
                    showForm = !showForm
                },
                modifier = Modifier.testTag("prompt_new_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showForm) "Cerrar" else "Nuevo prompt")
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            materias.forEach { m ->
                FilterChip(selected = filterMateria == m, onClick = { filterMateria = m }, label = { Text(m, fontSize = 11.sp) })
            }
        }

        AnimatedVisibility(visible = showForm) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título del prompt") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = materia, onValueChange = { materia = it }, label = { Text("Materia") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = tarea, onValueChange = { tarea = it }, label = { Text("Tarea") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = fuero, onValueChange = { fuero = it }, label = { Text("Fuero") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PromptVisibility.entries.forEach { v ->
                            val enabled = v != PromptVisibility.INSTITUCIONAL || RbacPolicy.can(activeRole, RbacAction.MANAGE_INSTITUTIONAL_PROMPTS)
                            FilterChip(
                                selected = visibilidad == v,
                                enabled = enabled,
                                onClick = { visibilidad = v },
                                label = { Text(v.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = contenido, onValueChange = { contenido = it }, label = { Text("Instrucción estructurada") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            onSavePrompt(editingPrompt, titulo, materia, fuero, tarea, contenido, visibilidad, editingPrompt?.esFavorito ?: false)
                            showForm = false
                        },
                        enabled = titulo.isNotBlank() && contenido.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("prompt_save_button")
                    ) {
                        Text(if (editingPrompt != null) "Guardar nueva versión" else "Guardar prompt")
                    }
                }
            }
        }

        filtered.forEach { p ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.titulo} (v${p.version})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${p.materia} · ${p.fuero} · ${p.visibilidad}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onToggleFavorite(p) }) {
                            Icon(
                                imageVector = if (p.esFavorito) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Marcar favorito",
                                tint = if (p.esFavorito) royalColors.ambarRiesgo else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(p.contenidoPrompt, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onLaunchInChat(p) }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Probar en Chat IA", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = {
                            editingPrompt = p; titulo = p.titulo; materia = p.materia; fuero = p.fuero
                            tarea = p.tarea; contenido = p.contenidoPrompt
                            visibilidad = PromptVisibility.entries.firstOrNull { it.name == p.visibilidad } ?: PromptVisibility.PRIVADO
                            showForm = true
                        }) {
                            Text("Nueva versión", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
