package com.example.data.repository

import com.example.data.local.DeadlineEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LexiaDao
import com.example.data.local.NormativaEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.WorkflowAutomationEntity
import com.example.data.local.WorkspaceEntity
import com.example.data.model.SourceVerificationState
import com.example.data.security.SecurityManager
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * Helper modular para ejecución real de automatizaciones locales y respaldo/restauración JSON
 * con verificación de integridad SHA-256 (Documento Maestro §16.17).
 */
internal object LegalGovernanceHelper {

    suspend fun runLocalWorkflowTask(
        workflow: WorkflowAutomationEntity,
        dao: LexiaDao
    ): String {
        return when (workflow.tipo) {
            "VIGILANCIA_PLAZOS" -> {
                val deadlines: List<DeadlineEntity> = dao.getAllDeadlines().first()
                val pending = deadlines.filter { !it.isCompleted }
                val critical = pending.filter { it.isFatal || it.businessDaysRemaining <= 3 }
                if (pending.isEmpty()) {
                    "Revisión completada: 0 plazos pendientes en agenda local."
                } else {
                    "Revisión completada: ${pending.size} plazos activos (${critical.size} fatales o ≤3 días). Próximo: ${pending.first().title}."
                }
            }
            "VERIFICACION_CORPUS" -> {
                val norms: List<NormativaEntity> = dao.getAllNormativas().first()
                val docs = dao.getAllDocuments().first()
                val unverified = norms.count {
                    it.fecha.contains("NO VERIFICADO", ignoreCase = true) ||
                        it.fecha.contains("MODIFICADA", ignoreCase = true) ||
                        it.fecha == SourceVerificationState.NO_VERIFICADO.name
                }
                val draftDocs = docs.count { it.estadoRevision == "BORRADOR_IA" }
                "Auditoría local: ${norms.size} normas indexadas ($unverified requieren control oficial en Gaceta/BACN) y $draftDocs borradores IA pendientes de firma profesional."
            }
            else -> {
                val cases = dao.getAllCases().first()
                "Control operativo completado sobre ${cases.size} expedientes registrados en el espacio ${workflow.workspaceId}."
            }
        }
    }

    suspend fun buildBackupJson(dao: LexiaDao): Pair<String, String> {
        val workspaces = dao.getAllWorkspaces().first()
        val prompts = dao.getAllPrompts().first()
        val knowledge = dao.getAllKnowledgeArticles().first()
        val workflows = dao.getAllWorkflowAutomations().first()
        val cases = dao.getAllCases().first()
        val deadlines = dao.getAllDeadlines().first()

        val root = JSONObject().apply {
            put("app", "Royal Purple Tech — IA Generativa Jurídica")
            put("schemaVersion", 3)
            put("exportedAt", System.currentTimeMillis())
            put("workspaces", JSONArray().apply {
                workspaces.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("tenantId", w.tenantId)
                        put("nombre", w.nombre)
                        put("area", w.area)
                        put("descripcion", w.descripcion)
                        put("linkedCaseId", w.linkedCaseId)
                        put("clientScope", w.clientScope)
                        put("isActive", w.isActive)
                    })
                }
            })
            put("prompts", JSONArray().apply {
                prompts.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("titulo", p.titulo)
                        put("materia", p.materia)
                        put("fuero", p.fuero)
                        put("tarea", p.tarea)
                        put("contenidoPrompt", p.contenidoPrompt)
                        put("autor", p.autor)
                        put("version", p.version)
                        put("visibilidad", p.visibilidad)
                        put("evaluacionScore", p.evaluacionScore)
                        put("esFavorito", p.esFavorito)
                    })
                }
            })
            put("knowledgeArticles", JSONArray().apply {
                knowledge.forEach { k ->
                    put(JSONObject().apply {
                        put("id", k.id)
                        put("titulo", k.titulo)
                        put("coleccion", k.coleccion)
                        put("fuero", k.fuero)
                        put("jerarquiaFuente", k.jerarquiaFuente)
                        put("contenido", k.contenido)
                        put("fuenteOficial", k.fuenteOficial)
                        put("autor", k.autor)
                        put("revisor", k.revisor)
                        put("version", k.version)
                        put("estadoWorkflow", k.estadoWorkflow)
                        put("motivoRetiro", k.motivoRetiro)
                    })
                }
            })
            put("workflows", JSONArray().apply {
                workflows.forEach { wf ->
                    put(JSONObject().apply {
                        put("id", wf.id)
                        put("nombre", wf.nombre)
                        put("tipo", wf.tipo)
                        put("descripcion", wf.descripcion)
                        put("workspaceId", wf.workspaceId)
                        put("programacion", wf.programacion)
                        put("estado", wf.estado)
                        put("requiereAprobacionHumana", wf.requiereAprobacionHumana)
                        put("creadoPor", wf.creadoPor)
                        put("aprobadoPor", wf.aprobadoPor)
                        put("maxEjecucionesMes", wf.maxEjecucionesMes)
                        put("ejecucionesRealizadas", wf.ejecucionesRealizadas)
                    })
                }
            })
            put("summaryCounts", JSONObject().apply {
                put("casesCount", cases.size)
                put("deadlinesCount", deadlines.size)
            })
        }
        val json = root.toString(2)
        val sha256 = SecurityManager.generateSha256Checksum(json)
        return json to sha256
    }

    suspend fun restoreFromBackupJson(jsonContent: String, dao: LexiaDao): String {
        val root = JSONObject(jsonContent)
        var restoredWorkspaces = 0
        var restoredPrompts = 0
        var restoredKnowledge = 0

        root.optJSONArray("workspaces")?.let { arr ->
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        WorkspaceEntity(
                            id = id,
                            tenantId = o.optString("tenantId", "firma-py-principal"),
                            nombre = o.optString("nombre", "Espacio Restaurado"),
                            area = o.optString("area", "General"),
                            descripcion = o.optString("descripcion", ""),
                            linkedCaseId = o.optString("linkedCaseId", ""),
                            clientScope = o.optString("clientScope", "GENERAL"),
                            isActive = o.optBoolean("isActive", true)
                        )
                    )
                }
            }
            if (items.isNotEmpty()) {
                dao.insertWorkspaces(items)
                restoredWorkspaces = items.size
            }
        }

        root.optJSONArray("prompts")?.let { arr ->
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        PromptTemplateEntity(
                            id = id,
                            titulo = o.optString("titulo", "Prompt Restaurado"),
                            materia = o.optString("materia", "General"),
                            fuero = o.optString("fuero", "General"),
                            tarea = o.optString("tarea", "Consulta"),
                            contenidoPrompt = o.optString("contenidoPrompt", ""),
                            autor = o.optString("autor", "Backup"),
                            version = o.optInt("version", 1),
                            visibilidad = o.optString("visibilidad", "EQUIPO"),
                            evaluacionScore = o.optInt("evaluacionScore", 5),
                            esFavorito = o.optBoolean("esFavorito", false)
                        )
                    )
                }
            }
            if (items.isNotEmpty()) {
                dao.insertPrompts(items)
                restoredPrompts = items.size
            }
        }

        root.optJSONArray("knowledgeArticles")?.let { arr ->
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        KnowledgeArticleEntity(
                            id = id,
                            titulo = o.optString("titulo", "Artículo Restaurado"),
                            coleccion = o.optString("coleccion", "D"),
                            fuero = o.optString("fuero", "General"),
                            jerarquiaFuente = o.optString("jerarquiaFuente", "DOCUMENTO_INSTITUCIONAL"),
                            contenido = o.optString("contenido", ""),
                            fuenteOficial = o.optString("fuenteOficial", ""),
                            autor = o.optString("autor", "Backup"),
                            revisor = o.optString("revisor", ""),
                            version = o.optInt("version", 1),
                            estadoWorkflow = o.optString("estadoWorkflow", "EN_REVISION"),
                            motivoRetiro = o.optString("motivoRetiro", "")
                        )
                    )
                }
            }
            if (items.isNotEmpty()) {
                dao.insertKnowledgeArticles(items)
                restoredKnowledge = items.size
            }
        }

        return "Restauración completada: $restoredWorkspaces espacios, $restoredPrompts prompts y $restoredKnowledge artículos de conocimiento."
    }
}
