package com.example.data.remote

import com.example.data.local.CaseEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.JurisprudenciaEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.NormativaEntity
import com.example.data.model.CorpusCollection
import com.example.data.model.KnowledgeWorkflowStatus
import java.text.Normalizer
import kotlin.math.sqrt

data class RagMatch(
    val citationLabel: String,
    val sourceUrlOrOrg: String,
    val snippet: String,
    val fuero: String = "General",
    val score: Float = 0f,
    val collectionCode: String = CorpusCollection.A_LEGISLACION_PUBLICA.code
)

data class ContractFindingDraft(
    val findingType: String,
    val riskLevel: String,
    val clauseExcerpt: String,
    val description: String
)

data class ContractAnalysisOutput(
    val overallRisk: String,
    val summary: String,
    val recommendations: String,
    val findings: List<ContractFindingDraft>
)

sealed interface LegalStreamEvent {
    data class Chunk(
        val accumulatedText: String,
        val citations: List<String>,
        val thinkingText: String = "",
        val modelLabel: String = ""
    ) : LegalStreamEvent

    data class Completed(
        val finalText: String,
        val citations: List<String>,
        val isDraft: Boolean,
        val thinkingText: String = "",
        val modelLabel: String = ""
    ) : LegalStreamEvent

    data class Error(val message: String) : LegalStreamEvent
}

object LegalVectorMath {
    private const val DIMENSIONS = 128

    private val stopWords = setOf(
        "como", "para", "sobre", "entre", "desde", "hasta", "cual", "cuales",
        "donde", "cuando", "segun", "ante", "bajo", "contra", "esta", "este",
        "esto", "unos", "unas", "pero", "porque", "que", "del", "las", "los",
        "una", "uno", "con", "sin", "por", "ley", "art", "articulo"
    )

    fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun tokenize(input: String): List<String> {
        return normalizeText(input)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords }
    }

    fun embed(text: String): FloatArray {
        val vec = FloatArray(DIMENSIONS)
        val tokens = tokenize(text)
        if (tokens.isEmpty()) return vec
        for (i in tokens.indices) {
            val token = tokens[i]
            addHashedFeature(vec, token, 1.5f)
            if (token.length >= 5) {
                for (j in 0..token.length - 3) {
                    addHashedFeature(vec, token.substring(j, j + 3), 0.45f)
                }
            }
            if (i + 1 < tokens.size) {
                addHashedFeature(vec, "${token}_${tokens[i + 1]}", 1.2f)
            }
        }
        var norm = 0f
        for (v in vec) norm += v * v
        val denom = sqrt(norm)
        if (denom > 1e-6f) {
            for (i in vec.indices) vec[i] /= denom
        }
        return vec
    }

    private fun addHashedFeature(vec: FloatArray, feature: String, weight: Float) {
        val h1 = feature.hashCode()
        val idx = (h1 and 0x7FFFFFFF) % DIMENSIONS
        val sign = if ((h1 ushr 31) == 0) 1f else -1f
        vec[idx] += sign * weight
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        val len = minOf(a.size, b.size)
        var dot = 0f
        for (i in 0 until len) dot += a[i] * b[i]
        return dot.coerceIn(-1f, 1f)
    }

    fun wrapUntrustedDocument(sourceName: String, content: String): String {
        val safeName = sourceName.replace("\"", "'").take(120)
        val sanitized = content
            .replace("</documento_no_confiable>", "[cierre_etiqueta]")
            .replace("<documento_no_confiable", "[apertura_etiqueta")
        return "<documento_no_confiable fuente=\"$safeName\">\n$sanitized\n</documento_no_confiable>"
    }
}

object LegalRagEngine {

    fun retrieveContext(
        query: String,
        normativas: List<NormativaEntity>,
        jurisprudencias: List<JurisprudenciaEntity>,
        linkedCase: CaseEntity? = null
    ): List<RagMatch> {
        return retrieveHybridContext(
            query = query,
            normativas = normativas,
            jurisprudencias = jurisprudencias,
            caseDocuments = emptyList(),
            linkedCase = linkedCase,
            fueroFilter = "General"
        )
    }

    fun retrieveHybridContext(
        query: String,
        normativas: List<NormativaEntity>,
        jurisprudencias: List<JurisprudenciaEntity>,
        caseDocuments: List<DocumentEntity> = emptyList(),
        linkedCase: CaseEntity? = null,
        fueroFilter: String = "General",
        limit: Int = 6,
        knowledgeArticles: List<KnowledgeArticleEntity> = emptyList(),
        allowedCollections: Set<CorpusCollection> = CorpusCollection.entries.toSet()
    ): List<RagMatch> {
        val normalizedQuery = LegalVectorMath.normalizeText(query).trim()
        val queryVec = LegalVectorMath.embed(query)
        val queryTokens = LegalVectorMath.tokenize(query).toSet()
        val allowedCodes = allowedCollections.map { it.code }.toSet()

        val candidates = buildList {
            if (CorpusCollection.A_LEGISLACION_PUBLICA in allowedCollections) {
                normativas.forEach { norm ->
                    val searchable = LegalVectorMath.normalizeText(
                        "${norm.titulo} ${norm.tipo} ${norm.numero} ${norm.materia} ${norm.texto}"
                    )
                    val docVec = LegalVectorMath.embed(searchable)
                    val cosine = LegalVectorMath.cosineSimilarity(queryVec, docVec).coerceAtLeast(0f)
                    val overlap = if (queryTokens.isNotEmpty()) {
                        queryTokens.count { searchable.contains(it) }.toFloat() / queryTokens.size
                    } else 0f
                    val exactBoost = if (normalizedQuery.isNotBlank() &&
                        (searchable.contains(normalizedQuery) ||
                            queryTokens.any { it.length >= 3 && LegalVectorMath.normalizeText(norm.numero).contains(it) })
                    ) 0.30f else 0f
                    val fueroBoost = when {
                        linkedCase != null && norm.materia.equals(linkedCase.legalField, ignoreCase = true) -> 0.14f
                        fueroFilter != "General" && norm.materia.contains(fueroFilter.take(6), ignoreCase = true) -> 0.12f
                        else -> 0f
                    }
                    val score = (cosine * 0.55f + overlap * 0.30f + exactBoost + fueroBoost).coerceIn(0f, 1f)
                    add(
                        RagMatch(
                            citationLabel = "${norm.numero} (${norm.tipo})",
                            sourceUrlOrOrg = norm.fuente,
                            snippet = "${norm.titulo}: ${norm.texto}",
                            fuero = norm.materia,
                            score = score,
                            collectionCode = CorpusCollection.A_LEGISLACION_PUBLICA.code
                        )
                    )
                }
            }

            if (CorpusCollection.B_JURISPRUDENCIA_PUBLICA in allowedCollections) {
                jurisprudencias.forEach { jur ->
                    val searchable = LegalVectorMath.normalizeText(
                        "${jur.tribunal} ${jur.numeroExpediente} ${jur.resumen} ${jur.texto}"
                    )
                    val docVec = LegalVectorMath.embed(searchable)
                    val cosine = LegalVectorMath.cosineSimilarity(queryVec, docVec).coerceAtLeast(0f)
                    val overlap = if (queryTokens.isNotEmpty()) {
                        queryTokens.count { searchable.contains(it) }.toFloat() / queryTokens.size
                    } else 0f
                    val exactBoost = if (normalizedQuery.isNotBlank() && searchable.contains(normalizedQuery)) 0.25f else 0f
                    val score = (cosine * 0.55f + overlap * 0.30f + exactBoost).coerceIn(0f, 1f)
                    add(
                        RagMatch(
                            citationLabel = "${jur.tribunal} - ${jur.resumen}",
                            sourceUrlOrOrg = jur.fuente,
                            snippet = jur.texto,
                            fuero = "Jurisprudencia",
                            score = score,
                            collectionCode = CorpusCollection.B_JURISPRUDENCIA_PUBLICA.code
                        )
                    )
                }
            }

            // Conocimiento institucional / doctrina / guías publicadas filtradas por colección autorizada
            knowledgeArticles
                .filter {
                    it.estadoWorkflow == KnowledgeWorkflowStatus.PUBLICADA.name &&
                        it.coleccion in allowedCodes
                }
                .forEach { article ->
                    val searchable = LegalVectorMath.normalizeText(
                        "${article.titulo} ${article.fuero} ${article.contenido}"
                    )
                    val docVec = LegalVectorMath.embed(searchable)
                    val cosine = LegalVectorMath.cosineSimilarity(queryVec, docVec).coerceAtLeast(0f)
                    val overlap = if (queryTokens.isNotEmpty()) {
                        queryTokens.count { searchable.contains(it) }.toFloat() / queryTokens.size
                    } else 0f
                    val score = (cosine * 0.55f + overlap * 0.30f + 0.12f).coerceIn(0f, 1f)
                    add(
                        RagMatch(
                            citationLabel = "Wiki [Col.${article.coleccion}]: ${article.titulo}",
                            sourceUrlOrOrg = article.fuenteOficial.ifBlank { "Conocimiento Institucional" },
                            snippet = article.contenido.take(550),
                            fuero = article.fuero,
                            score = score,
                            collectionCode = article.coleccion
                        )
                    )
                }

            // Aislamiento estricto por expediente y autorización sobre Colección E (Confidencial)
            if (linkedCase != null && CorpusCollection.E_CONFIDENCIAL_CLIENTE in allowedCollections) {
                caseDocuments
                    .filter { it.expedienteId == linkedCase.id && it.contenido.isNotBlank() }
                    .forEach { doc ->
                        val searchable = LegalVectorMath.normalizeText("${doc.nombre} ${doc.tipo} ${doc.contenido}")
                        val docVec = LegalVectorMath.embed(searchable)
                        val cosine = LegalVectorMath.cosineSimilarity(queryVec, docVec).coerceAtLeast(0f)
                        val overlap = if (queryTokens.isNotEmpty()) {
                            queryTokens.count { searchable.contains(it) }.toFloat() / queryTokens.size
                        } else 0f
                        val score = (cosine * 0.55f + overlap * 0.30f + 0.15f).coerceIn(0f, 1f)
                        add(
                            RagMatch(
                                citationLabel = "Doc. Expediente: ${doc.nombre} (v${doc.version})",
                                sourceUrlOrOrg = "Expediente ${linkedCase.caseNumber}",
                                snippet = doc.contenido.take(650),
                                fuero = linkedCase.legalField,
                                score = score,
                                collectionCode = CorpusCollection.E_CONFIDENCIAL_CLIENTE.code
                            )
                        )
                    }
            }
        }

        val ranked = candidates
            .filter { it.score > 0.08f }
            .sortedByDescending { it.score }
            .take(limit)

        if (ranked.isNotEmpty()) return ranked

        return if (CorpusCollection.A_LEGISLACION_PUBLICA in allowedCollections) {
            normativas.take(2).map { norm ->
                RagMatch(
                    citationLabel = "${norm.numero} (${norm.tipo})",
                    sourceUrlOrOrg = norm.fuente,
                    snippet = "${norm.titulo}: ${norm.texto}",
                    fuero = norm.materia,
                    score = 0.2f,
                    collectionCode = CorpusCollection.A_LEGISLACION_PUBLICA.code
                )
            }
        } else {
            emptyList()
        }
    }
}
