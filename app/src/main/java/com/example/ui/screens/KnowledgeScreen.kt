package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.domain.ParaguayDeadlineCalculator
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.model.*
import com.example.data.remote.RagMatch
import com.example.ui.theme.LocalRoyalPurpleColors
import com.example.ui.viewmodel.KnowledgeTab

@Composable
fun KnowledgeScreen(
    activeTab: KnowledgeTab,
    activeRole: RoyalRole,
    selectedAgentId: String,
    laws: List<LawArticle>,
    lawSearchQuery: String,
    selectedLawField: LegalField?,
    selectedLawArticle: LawArticle?,
    ragTestResults: List<RagMatch>,
    knowledgeArticles: List<KnowledgeArticleEntity>,
    prompts: List<PromptTemplateEntity>,
    onSelectTab: (KnowledgeTab) -> Unit,
    onLawSearchQueryChanged: (String) -> Unit,
    onLawFieldSelected: (LegalField?) -> Unit,
    onSelectLawArticle: (LawArticle?) -> Unit,
    onAskAiAboutArticle: (String) -> Unit,
    onRunRagTest: (String) -> Unit,
    onProposeKnowledge: (String, CorpusCollection, String, String, String, String) -> Unit,
    onTransitionKnowledge: (KnowledgeArticleEntity, KnowledgeWorkflowStatus, String) -> Unit,
    onSavePrompt: (PromptTemplateEntity?, String, String, String, String, String, PromptVisibility, Boolean) -> Unit,
    onTogglePromptFavorite: (PromptTemplateEntity) -> Unit,
    onLaunchPromptInChat: (PromptTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val royalColors = LocalRoyalPurpleColors.current

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = KnowledgeTab.entries.indexOf(activeTab),
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            KnowledgeTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("knowledge_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            KnowledgeTab.OFFICIAL_SOURCES -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = royalColors.ambarRiesgo.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = royalColors.ambarRiesgo, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Control obligatorio: Ley N° 7593/25 en estado NO_VERIFICADO hasta contraste en Gaceta Oficial / BACN.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ParaguayDeadlineCalculator.officialPortals.forEach { portal ->
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portal.url)))
                                            }.onFailure {
                                                Toast.makeText(context, "Sin navegador para abrir ${portal.url}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(portal.title, fontSize = 10.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }

                    LawSearchScreen(
                        laws = laws,
                        searchQuery = lawSearchQuery,
                        selectedField = selectedLawField,
                        selectedArticle = selectedLawArticle,
                        onSearchQueryChanged = onLawSearchQueryChanged,
                        onFieldSelected = onLawFieldSelected,
                        onSelectArticle = onSelectLawArticle,
                        onAskAiAboutArticle = onAskAiAboutArticle,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            KnowledgeTab.CORPUS_RAG -> KnowledgeCorpusRagTab(
                activeRole = activeRole,
                selectedAgentId = selectedAgentId,
                ragTestResults = ragTestResults,
                onRunRagTest = onRunRagTest
            )

            KnowledgeTab.WIKI -> KnowledgeWikiTab(
                activeRole = activeRole,
                articles = knowledgeArticles,
                onPropose = onProposeKnowledge,
                onTransition = onTransitionKnowledge
            )

            KnowledgeTab.PROMPT_LAB -> KnowledgePromptLabTab(
                activeRole = activeRole,
                prompts = prompts,
                onSavePrompt = onSavePrompt,
                onToggleFavorite = onTogglePromptFavorite,
                onLaunchInChat = onLaunchPromptInChat
            )
        }
    }
}
