package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CaseEntity
import com.example.data.local.DeadlineEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.model.LawArticle
import com.example.data.model.LegalAgentRegistry
import com.example.data.model.LegalAgentSpec

@Composable
fun GlobalSearchDialog(
    query: String,
    laws: List<LawArticle>,
    cases: List<CaseEntity>,
    deadlines: List<DeadlineEntity>,
    prompts: List<PromptTemplateEntity>,
    knowledgeArticles: List<KnowledgeArticleEntity>,
    onQueryChanged: (String) -> Unit,
    onSelectAgent: (LegalAgentSpec) -> Unit,
    onSelectLaw: (LawArticle) -> Unit,
    onSelectCase: (CaseEntity) -> Unit,
    onSelectPrompt: (PromptTemplateEntity) -> Unit,
    onSelectKnowledge: () -> Unit,
    onDismiss: () -> Unit
) {
    val q = query.trim().lowercase()
    val matchedAgents = LegalAgentRegistry.agents.filter {
        q.isBlank() || it.name.lowercase().contains(q) || it.specialty.lowercase().contains(q)
    }.take(4)
    val matchedLaws = laws.filter {
        q.isNotBlank() && ("${it.articleNumber} ${it.title} ${it.codeName}".lowercase().contains(q))
    }.take(4)
    val matchedCases = cases.filter {
        q.isNotBlank() && ("${it.caseNumber} ${it.title} ${it.clientName}".lowercase().contains(q))
    }.take(4)
    val matchedPrompts = prompts.filter {
        q.isNotBlank() && ("${it.titulo} ${it.materia} ${it.contenidoPrompt}".lowercase().contains(q))
    }.take(3)
    val matchedKnowledge = knowledgeArticles.filter {
        q.isNotBlank() && ("${it.titulo} ${it.fuero}".lowercase().contains(q))
    }.take(3)
    val matchedDeadlines = deadlines.filter {
        q.isNotBlank() && ("${it.title} ${it.caseTitle}".lowercase().contains(q))
    }.take(3)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Búsqueda Global Royal Purple", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Cerrar búsqueda") }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChanged,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Buscar agentes, leyes, expedientes, prompts...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )

                Text("Agentes Especializados (${matchedAgents.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                matchedAgents.forEach { ag ->
                    SearchResultCard(title = ag.name, subtitle = "${ag.specialty} · ${ag.defaultFuero}") {
                        onSelectAgent(ag)
                        onDismiss()
                    }
                }

                if (matchedLaws.isNotEmpty()) {
                    Text("Leyes y Códigos (${matchedLaws.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    matchedLaws.forEach { law ->
                        SearchResultCard(title = "${law.articleNumber} · ${law.title}", subtitle = law.codeName) {
                            onSelectLaw(law)
                            onDismiss()
                        }
                    }
                }

                if (matchedCases.isNotEmpty()) {
                    Text("Expedientes (${matchedCases.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    matchedCases.forEach { c ->
                        SearchResultCard(title = "${c.caseNumber} — ${c.title}", subtitle = "${c.court} · ${c.status}") {
                            onSelectCase(c)
                            onDismiss()
                        }
                    }
                }

                if (matchedPrompts.isNotEmpty()) {
                    Text("Prompts (${matchedPrompts.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    matchedPrompts.forEach { p ->
                        SearchResultCard(title = p.titulo, subtitle = "${p.materia} · v${p.version}") {
                            onSelectPrompt(p)
                            onDismiss()
                        }
                    }
                }

                if (matchedKnowledge.isNotEmpty()) {
                    Text("Conocimiento Wiki (${matchedKnowledge.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    matchedKnowledge.forEach { k ->
                        SearchResultCard(title = k.titulo, subtitle = "Col.${k.coleccion} · ${k.estadoWorkflow}") {
                            onSelectKnowledge()
                            onDismiss()
                        }
                    }
                }

                if (matchedDeadlines.isNotEmpty()) {
                    Text("Plazos (${matchedDeadlines.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    matchedDeadlines.forEach { d ->
                        SearchResultCard(title = d.title, subtitle = "${d.caseTitle} · ${d.businessDaysRemaining}d") {
                            onSelectKnowledge()
                            onDismiss()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun SearchResultCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
