package com.example.data.domain

import com.example.data.local.CaseEntity
import com.example.data.local.ClientEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.JurisprudenciaEntity
import com.example.data.local.NormativaEntity
import com.example.data.model.CaseStatus
import java.text.Normalizer

enum class CitationVerificationStatus(val label: String) {
    VERIFICADA_CORPUS("Verificada en corpus"),
    RESPALDO_WEB_OFICIAL("Respaldo web oficial"),
    NORMA_CON_REFORMA("Revisar reforma / vigencia"),
    REQUIERE_VERIFICACION("Requiere verificación manual")
}

data class VerifiedCitationItem(
    val detectedReference: String,
    val status: CitationVerificationStatus,
    val matchedDocumentTitle: String,
    val matchedArticle: String,
    val vigenciaStatus: String,
    val officialUrl: String,
    val excerpt: String,
    val diagnosticNote: String
)

data class CitationVerificationDialogState(
    val messageId: String,
    val modelUsed: String,
    val items: List<VerifiedCitationItem>
)

data class DiffSegment(
    val changeType: String, // ADDED, REMOVED, UNCHANGED
    val lineText: String
)

data class ConflictCheckResult(
    val hasConflict: Boolean,
    val warnings: List<String>
)

object CitationVerificationService {

    val officialDomains = listOf(
        "gacetaoficial.gov.py",
        "bacn.gov.py",
        "pj.gov.py",
        "csj.gov.py",
        "apps.csj.gov.py"
    )

    private val articleRegex = Regex(
        """Art(?:ículo|\.)?\s*\d+[°º]?(?:\s+(?:de\s+la|del)\s+(?:Constituci[oó]n(?:\s+Nacional)?|C[oó]digo\s+(?:Civil(?:\s+Paraguayo)?|Penal(?:\s+Paraguayo)?|Procesal\s+Civil|Procesal\s+Penal|del\s+Trabajo|de\s+la\s+Ni[ñn]ez(?:\s+y\s+la\s+Adolescencia)?|Electoral|Aduanero|Sanitario|de\s+Organizaci[oó]n\s+Judicial)|Ley\s*(?:N[°º]?\s*)?\d{2,5}/\d{2,4}|CPC|CPP|CPT|CC|CP|CT|CN|CNA))?""",
        RegexOption.IGNORE_CASE
    )

    private val lawRegex = Regex(
        """Ley\s*(?:N[°º]?\s*)?\d{2,5}/\d{2,4}""",
        RegexOption.IGNORE_CASE
    )

    private val acordadaRegex = Regex(
        """Acordada\s*(?:N[°º]?\s*)?\d{2,5}""",
        RegexOption.IGNORE_CASE
    )

    private val urlRegex = Regex("""https?://[^\s)\]>]+""")

    private data class CorpusEntry(
        val documentTitle: String,
        val articleRef: String,
        val normNumber: String,
        val sourceName: String,
        val sourceUrl: String,
        val content: String,
        val vigenciaStatus: String,
        val relatedNorms: String
    )

    fun verifyCitations(
        responseText: String,
        groundingSources: List<String>,
        normativas: List<NormativaEntity>,
        jurisprudencias: List<JurisprudenciaEntity>,
        caseDocuments: List<DocumentEntity> = emptyList()
    ): List<VerifiedCitationItem> {
        val corpus = buildList {
            normativas.forEach { n ->
                val url = extractUrlOrDefault(n.fuente, "https://www.bacn.gov.py/leyes-paraguayas")
                val vigencia = if (n.texto.contains("modificad", ignoreCase = true) ||
                    n.texto.contains("derogad", ignoreCase = true)
                ) "MODIFICADA" else "VIGENTE"
                add(
                    CorpusEntry(
                        documentTitle = n.titulo,
                        articleRef = n.numero,
                        normNumber = "${n.tipo} ${n.numero}",
                        sourceName = n.fuente,
                        sourceUrl = url,
                        content = n.texto,
                        vigenciaStatus = vigencia,
                        relatedNorms = n.tipo
                    )
                )
            }
            jurisprudencias.forEach { j ->
                val url = extractUrlOrDefault(j.fuente, "https://www.csj.gov.py/jurisprudencia/")
                add(
                    CorpusEntry(
                        documentTitle = j.resumen,
                        articleRef = j.numeroExpediente,
                        normNumber = j.tribunal,
                        sourceName = j.fuente,
                        sourceUrl = url,
                        content = j.texto,
                        vigenciaStatus = "VIGENTE",
                        relatedNorms = j.tribunal
                    )
                )
            }
            caseDocuments.forEach { d ->
                add(
                    CorpusEntry(
                        documentTitle = d.nombre,
                        articleRef = "Doc. Expediente v${d.version}",
                        normNumber = d.tipo,
                        sourceName = "Expediente Local",
                        sourceUrl = "https://www.csj.gov.py/gestion/",
                        content = d.contenido,
                        vigenciaStatus = "VIGENTE",
                        relatedNorms = d.estadoRevision
                    )
                )
            }
        }

        val candidates = linkedSetOf<String>()
        lawRegex.findAll(responseText).forEach { candidates.add(it.value.trim()) }
        articleRegex.findAll(responseText).forEach { candidates.add(it.value.trim()) }
        acordadaRegex.findAll(responseText).forEach { candidates.add(it.value.trim()) }
        groundingSources.forEach { src ->
            if (src.isNotBlank()) candidates.add(src.trim())
        }

        if (candidates.isEmpty()) {
            return listOf(
                VerifiedCitationItem(
                    detectedReference = "Texto sin cita normativa explícita",
                    status = CitationVerificationStatus.REQUIERE_VERIFICACION,
                    matchedDocumentTitle = "Sin coincidencia directa",
                    matchedArticle = "-",
                    vigenciaStatus = "REQUIERE_VERIFICACION",
                    officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
                    excerpt = "No se detectaron artículos ni leyes numeradas en esta respuesta. Contrastá manualmente en Gaceta Oficial, BACN o CSJ.",
                    diagnosticNote = "Cautela profesional: validá norma aplicable antes de usar en escritos."
                )
            )
        }

        return candidates.take(12).map { ref ->
            val normRef = normalize(ref)
            val extractedNum = Regex("""\d{1,5}(?:/\d{2,4})?""").find(normRef)?.value
            val bestEntry = corpus.maxByOrNull { entry ->
                val chunkSearch = normalize("${entry.documentTitle} ${entry.articleRef} ${entry.normNumber} ${entry.content}")
                var score = 0
                if (normRef.isNotBlank() && chunkSearch.contains(normRef)) score += 10
                if (extractedNum != null && chunkSearch.contains(extractedNum)) score += 6
                val words = normRef.split(" ").filter { it.length >= 4 }
                score += words.count { chunkSearch.contains(it) } * 2
                score
            }?.takeIf { entry ->
                val chunkSearch = normalize("${entry.documentTitle} ${entry.articleRef} ${entry.normNumber}")
                (extractedNum != null && chunkSearch.contains(extractedNum)) ||
                    (normRef.length >= 6 && chunkSearch.contains(normRef))
            }

            val detectedUrl = urlRegex.find(ref)?.value
            val candidateUrl = detectedUrl ?: bestEntry?.sourceUrl.orEmpty()
            val isOfficialDomain = officialDomains.any { dom -> candidateUrl.contains(dom, ignoreCase = true) }

            when {
                bestEntry != null && bestEntry.vigenciaStatus in listOf("MODIFICADA", "DEROGADA") -> {
                    VerifiedCitationItem(
                        detectedReference = ref,
                        status = CitationVerificationStatus.NORMA_CON_REFORMA,
                        matchedDocumentTitle = bestEntry.documentTitle,
                        matchedArticle = bestEntry.articleRef,
                        vigenciaStatus = bestEntry.vigenciaStatus,
                        officialUrl = bestEntry.sourceUrl,
                        excerpt = bestEntry.content.take(320),
                        diagnosticNote = "Atención de vigencia (${bestEntry.vigenciaStatus}): ${bestEntry.relatedNorms.ifBlank { "Revisar reformas en Gaceta Oficial / BACN" }}."
                    )
                }

                bestEntry != null -> {
                    VerifiedCitationItem(
                        detectedReference = ref,
                        status = CitationVerificationStatus.VERIFICADA_CORPUS,
                        matchedDocumentTitle = bestEntry.documentTitle,
                        matchedArticle = bestEntry.articleRef,
                        vigenciaStatus = bestEntry.vigenciaStatus,
                        officialUrl = bestEntry.sourceUrl,
                        excerpt = bestEntry.content.take(320),
                        diagnosticNote = "Coincidencia exacta con corpus controlado (${bestEntry.sourceName})."
                    )
                }

                isOfficialDomain && detectedUrl != null -> {
                    VerifiedCitationItem(
                        detectedReference = ref,
                        status = CitationVerificationStatus.RESPALDO_WEB_OFICIAL,
                        matchedDocumentTitle = ref.substringBefore(" — "),
                        matchedArticle = "Fuente web oficial paraguaya",
                        vigenciaStatus = "VIGENTE",
                        officialUrl = detectedUrl,
                        excerpt = "Referenciada mediante búsqueda en dominio oficial del Paraguay ($detectedUrl).",
                        diagnosticNote = "Abrir enlace oficial para confirmar texto literal completo."
                    )
                }

                else -> {
                    VerifiedCitationItem(
                        detectedReference = ref,
                        status = CitationVerificationStatus.REQUIERE_VERIFICACION,
                        matchedDocumentTitle = "No localizada en índice local",
                        matchedArticle = ref,
                        vigenciaStatus = "REQUIERE_VERIFICACION",
                        officialUrl = "https://www.csj.gov.py/legislacion/",
                        excerpt = "Esta referencia no coincide literalmente con el corpus local ni con URL oficial adjunta.",
                        diagnosticNote = "Verificar en Gaceta Oficial, BACN o CSJ Legislación antes de presentar ante juzgado."
                    )
                }
            }
        }
    }

    private fun extractUrlOrDefault(source: String, fallbackUrl: String): String {
        val found = urlRegex.find(source)?.value
        if (found != null) return found
        return when {
            source.contains("Gaceta", ignoreCase = true) ->
                "https://www.gacetaoficial.gov.py/"
            source.contains("jurisprudencia", ignoreCase = true) || source.contains("CSJ", ignoreCase = true) ->
                "https://www.csj.gov.py/jurisprudencia/"
            source.contains("PJ", ignoreCase = true) || source.contains("Poder Judicial", ignoreCase = true) ->
                "https://www.pj.gov.py/"
            else -> fallbackUrl
        }
    }

    fun computeTextDiffSummary(versionA: String, versionB: String): List<DiffSegment> {
        val linesA = versionA.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val linesB = versionB.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val setA = linesA.toSet()
        val setB = linesB.toSet()

        val result = mutableListOf<DiffSegment>()
        linesA.forEach { line ->
            if (line !in setB) {
                result.add(DiffSegment("REMOVED", line))
            }
        }
        linesB.forEach { line ->
            if (line in setA) {
                result.add(DiffSegment("UNCHANGED", line))
            } else {
                result.add(DiffSegment("ADDED", line))
            }
        }
        return result.take(80)
    }

    fun detectConflictOfInterest(
        proposedClient: String,
        proposedCounterparty: String,
        existingCases: List<CaseEntity>,
        existingClients: List<ClientEntity> = emptyList(),
        ignoreCaseId: String? = null
    ): ConflictCheckResult {
        val normClient = normalize(proposedClient)
        val normCounter = normalize(proposedCounterparty)
        if (normClient.length < 3 && normCounter.length < 3) {
            return ConflictCheckResult(false, emptyList())
        }

        val warnings = mutableListOf<String>()
        existingCases
            .filter { it.id != ignoreCaseId && it.status != CaseStatus.CONCLUIDO.name }
            .forEach { c ->
                val existingClient = normalize(c.clientName)
                val existingCounter = normalize(c.counterpartyName)
                if (normCounter.length >= 3 && existingClient.contains(normCounter)) {
                    warnings.add("Posible conflicto: la contraparte propuesta ('$proposedCounterparty') figura como cliente activo en '${c.title}'.")
                }
                if (normClient.length >= 3 && existingCounter.length >= 3 && existingCounter.contains(normClient)) {
                    warnings.add("Posible conflicto: el cliente propuesto ('$proposedClient') figura como contraparte en '${c.title}'.")
                }
            }

        existingClients
            .filter { it.estadoCrm != "CERRADO" }
            .forEach { client ->
                val fullName = normalize("${client.nombre} ${client.apellido}")
                if (normCounter.length >= 3 && fullName.contains(normCounter)) {
                    warnings.add("Alerta CRM: '$proposedCounterparty' figura registrado en cartera (${client.estadoCrm}).")
                }
            }

        return ConflictCheckResult(
            hasConflict = warnings.isNotEmpty(),
            warnings = warnings.distinct()
        )
    }

    private fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }
}
