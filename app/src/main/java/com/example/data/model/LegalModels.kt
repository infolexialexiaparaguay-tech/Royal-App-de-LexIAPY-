package com.example.data.model

import android.graphics.Bitmap

enum class UserProfile(val label: String, val subtitle: String) {
    ABOGADO("Perfil Abogado", "Herramientas procesales, expedientes y citas técnicas"),
    CIUDADANO("Perfil Ciudadano", "Derechos cotidianos, trámites claros y liquidaciones")
}

enum class PlatformRole(val label: String, val permissionsSummary: String) {
    ADMINISTRADOR("Administrador", "Configuración total y auditoría"),
    SOCIO("Socio", "Control estratégico y BI"),
    ABOGADO("Abogado", "Gestión completa de casos, documentos y análisis"),
    ASISTENTE("Asistente", "Operaciones diarias, agenda y carga documental"),
    CLIENTE("Cliente", "Portal de seguimiento en solo lectura")
}

// 9 Roles RBAC/ABAC Royal Purple Tech (Documento Maestro §5)
enum class RoyalRole(
    val label: String,
    val summary: String,
    val firestoreFallbackRole: String
) {
    DIRECTOR_INNOVACION(
        label = "Director de Innovación Legal",
        summary = "Configuración IA, modelos, políticas y supervisión sin acceso automático a secretos de clientes",
        firestoreFallbackRole = "Administrador"
    ),
    SOCIO_DIRECTOR(
        label = "Socio Director",
        summary = "BI agregado, aprobación de automatizaciones críticas y conocimiento institucional",
        firestoreFallbackRole = "Socio"
    ),
    ABOGADO_SENIOR(
        label = "Abogado Senior",
        summary = "Asistentes especializados, redacción, análisis, flujos y aprobación de borradores",
        firestoreFallbackRole = "Abogado"
    ),
    ABOGADO_ASOCIADO(
        label = "Abogado Asociado",
        summary = "Uso de asistentes autorizados, consultas, resúmenes y documentos asignados",
        firestoreFallbackRole = "Abogado"
    ),
    INVESTIGADOR_JURIDICO(
        label = "Investigador Jurídico",
        summary = "Corpus A-D, fuentes oficiales y propuesta de conocimiento (sin clientes por defecto)",
        firestoreFallbackRole = "Abogado"
    ),
    ASISTENTE_JURIDICO(
        label = "Asistente Jurídico",
        summary = "Borradores, resúmenes y organización documental sin aprobación ni actos externos",
        firestoreFallbackRole = "Asistente"
    ),
    ADMINISTRADOR_IA(
        label = "Administrador IA",
        summary = "Infraestructura, cuotas y monitoreo técnico auditado (sin lectura privada por defecto)",
        firestoreFallbackRole = "Administrador"
    ),
    CLIENTE_CORPORATIVO(
        label = "Cliente Corporativo",
        summary = "Acceso exclusivo a informes y documentos compartidos de su espacio",
        firestoreFallbackRole = "Cliente"
    ),
    AUDITOR(
        label = "Auditor",
        summary = "Lectura autorizada de registros, versiones, aprobaciones y reportes sin modificar",
        firestoreFallbackRole = "Cliente"
    );

    fun toPlatformRole(): PlatformRole = when (this) {
        DIRECTOR_INNOVACION, ADMINISTRADOR_IA -> PlatformRole.ADMINISTRADOR
        SOCIO_DIRECTOR -> PlatformRole.SOCIO
        ABOGADO_SENIOR, ABOGADO_ASOCIADO, INVESTIGADOR_JURIDICO -> PlatformRole.ABOGADO
        ASISTENTE_JURIDICO -> PlatformRole.ASISTENTE
        CLIENTE_CORPORATIVO, AUDITOR -> PlatformRole.CLIENTE
    }
}

enum class RbacAction {
    CONFIGURE_MODELS,
    CREATE_OR_PROMOTE_AGENT,
    GENERATE_DOCUMENT,
    APPROVE_DOCUMENT,
    ACCESS_CASE_WORKSPACE,
    EDIT_CASE_OR_CRM,
    MANAGE_CORPUS_PROPOSE,
    APPROVE_KNOWLEDGE_PUBLICATION,
    APPROVE_CRITICAL_AUTOMATION,
    MANAGE_INSTITUTIONAL_PROMPTS,
    EXPORT_REPORTS,
    VIEW_EXECUTIVE_BI,
    READ_AUDIT_LOGS,
    RESTORE_BACKUP
}

enum class CorpusCollection(val code: String, val label: String, val sensitivity: String) {
    A_LEGISLACION_PUBLICA("A", "Legislación y normativa pública", "Pública"),
    B_JURISPRUDENCIA_PUBLICA("B", "Jurisprudencia pública", "Pública"),
    C_DOCTRINA_LICENCIADA("C", "Doctrina y bibliografía licenciada", "Licenciada"),
    D_CONOCIMIENTO_INSTITUCIONAL("D", "Conocimiento institucional interno", "Interna"),
    E_CONFIDENCIAL_CLIENTE("E", "Documentos confidenciales de clientes", "Confidencial")
}

object RbacPolicy {

    fun can(role: RoyalRole, action: RbacAction): Boolean = when (action) {
        RbacAction.CONFIGURE_MODELS -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.ADMINISTRADOR_IA
        )
        RbacAction.CREATE_OR_PROMOTE_AGENT -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR
        )
        RbacAction.GENERATE_DOCUMENT -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR,
            RoyalRole.ABOGADO_ASOCIADO,
            RoyalRole.INVESTIGADOR_JURIDICO,
            RoyalRole.ASISTENTE_JURIDICO
        )
        RbacAction.APPROVE_DOCUMENT -> role in setOf(
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR
        )
        RbacAction.ACCESS_CASE_WORKSPACE -> role !in setOf(
            RoyalRole.ADMINISTRADOR_IA,
            RoyalRole.INVESTIGADOR_JURIDICO
        )
        RbacAction.EDIT_CASE_OR_CRM -> role in setOf(
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR,
            RoyalRole.ABOGADO_ASOCIADO,
            RoyalRole.ASISTENTE_JURIDICO
        )
        RbacAction.MANAGE_CORPUS_PROPOSE -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR,
            RoyalRole.INVESTIGADOR_JURIDICO
        )
        RbacAction.APPROVE_KNOWLEDGE_PUBLICATION -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR
        )
        RbacAction.APPROVE_CRITICAL_AUTOMATION -> role in setOf(
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR
        )
        RbacAction.MANAGE_INSTITUTIONAL_PROMPTS -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ABOGADO_SENIOR
        )
        RbacAction.EXPORT_REPORTS -> role != RoyalRole.CLIENTE_CORPORATIVO
        RbacAction.VIEW_EXECUTIVE_BI -> role != RoyalRole.CLIENTE_CORPORATIVO
        RbacAction.READ_AUDIT_LOGS -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.SOCIO_DIRECTOR,
            RoyalRole.ADMINISTRADOR_IA,
            RoyalRole.AUDITOR
        )
        RbacAction.RESTORE_BACKUP -> role in setOf(
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.ADMINISTRADOR_IA
        )
    }

    fun canAccessCollection(
        role: RoyalRole,
        collection: CorpusCollection,
        hasExplicitClientAssignment: Boolean = false
    ): Boolean = when (collection) {
        CorpusCollection.A_LEGISLACION_PUBLICA,
        CorpusCollection.B_JURISPRUDENCIA_PUBLICA -> true
        CorpusCollection.C_DOCTRINA_LICENCIADA,
        CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL -> role != RoyalRole.CLIENTE_CORPORATIVO
        CorpusCollection.E_CONFIDENCIAL_CLIENTE -> when (role) {
            RoyalRole.ABOGADO_SENIOR,
            RoyalRole.ABOGADO_ASOCIADO,
            RoyalRole.ASISTENTE_JURIDICO,
            RoyalRole.SOCIO_DIRECTOR -> true
            RoyalRole.CLIENTE_CORPORATIVO -> hasExplicitClientAssignment
            RoyalRole.DIRECTOR_INNOVACION,
            RoyalRole.INVESTIGADOR_JURIDICO,
            RoyalRole.ADMINISTRADOR_IA,
            RoyalRole.AUDITOR -> hasExplicitClientAssignment
        }
    }
}

enum class SourceHierarchyType(val label: String) {
    PUBLICACION_OFICIAL("Publicación oficial"),
    REPOSITORIO_OFICIAL("Repositorio/compilación oficial"),
    TEXTO_CONSOLIDADO("Texto consolidado"),
    RESOLUCION_JURISPRUDENCIA("Resolución o jurisprudencia"),
    PROYECTO_NORMATIVO("Proyecto normativo"),
    DOCUMENTO_INSTITUCIONAL("Documento institucional"),
    FUENTE_SECUNDARIA("Fuente secundaria/doctrinal"),
    DOCUMENTO_USUARIO("Documento aportado por usuario")
}

enum class SourceVerificationState(val label: String) {
    NO_VERIFICADO("No verificado"),
    VIGENTE_VERIFICADO("Vigente verificado"),
    PARCIALMENTE_VIGENTE("Parcialmente vigente"),
    DEROGADO("Derogado"),
    MODIFICADO("Modificado"),
    HISTORICO("Histórico")
}

enum class LegalField(val displayName: String) {
    CIVIL_COMERCIAL("Civil y Comercial"),
    PENAL("Penal"),
    LABORAL("Laboral"),
    NINEZ_ADOLESCENCIA("Niñez y Adolescencia"),
    CONSTITUCIONAL("Constitucional"),
    CONTENCIOSO_ADMINISTRATIVO("Contencioso Admin.")
}

enum class CaseStatus(val label: String, val colorHex: Long) {
    ABIERTO("Abierto", 0xFF60A5FA),
    EN_TRAMITE("En Trámite", 0xFFF59E0B),
    AUTOS_PARA_SENTENCIA("Autos p/ Sentencia", 0xFF6246EA),
    APELACION("En Apelación", 0xFF9F7AEA),
    PLAZO_URGENTE("Plazo Urgente", 0xFFEF4444),
    CONCLUIDO("Concluido", 0xFF10B981)
}

enum class DocumentReviewStatus(val label: String) {
    BORRADOR_IA("Borrador generado por IA"),
    REVISADO_APROBADO("Revisado / Aprobado por Profesional"),
    ADJUNTO_ORIGINAL("Documento Adjunto Original")
}

enum class JudicialEventType(val label: String) {
    AUDIENCIA("Audiencia"),
    PLAZO_PROCESAL("Plazo Procesal"),
    ACTUACION("Actuación Judicial"),
    VENCIMIENTO("Vencimiento")
}

enum class RiskLevel(val label: String, val colorHex: Long) {
    ALTO("Alto", 0xFFEF4444),
    MEDIO("Medio", 0xFFF59E0B),
    BAJO("Bajo", 0xFF10B981)
}

enum class ClientType(val label: String) {
    PERSONA_FISICA("Persona Física"),
    PERSONA_JURIDICA("Persona Jurídica")
}

enum class CrmStatus(val label: String) {
    PROSPECTO("Prospecto"),
    COTIZADO("Cotizado"),
    ACTIVO("Activo"),
    CERRADO("Cerrado")
}

enum class LegalQueryMode(val label: String, val modelLabel: String) {
    SEARCH_GROUNDING("Verificación Web", "Gemini 4 Hydrogen · Grounding"),
    HIGH_THINKING("Razonamiento Profundo", "Gemini 4 Hydrogen · Análisis")
}

enum class AnalysisOption(
    val label: String,
    val description: String,
    val instruction: String,
    val queryMode: LegalQueryMode
) {
    WEB_SEARCH(
        label = "Búsqueda web",
        description = "Verifica leyes y jurisprudencia en fuentes oficiales Gaceta/BACN/CSJ",
        instruction = "Prioriza la verificación con fuentes web oficiales paraguayas (Gaceta Oficial, BACN, PJ, CSJ).",
        queryMode = LegalQueryMode.SEARCH_GROUNDING
    ),
    EXPLAIN(
        label = "Explicar",
        description = "Explica conceptos jurídicos de forma clara, didáctica y con ejemplos",
        instruction = "Explica de forma didáctica, clara y paso a paso, con ejemplos prácticos aplicados al derecho paraguayo.",
        queryMode = LegalQueryMode.SEARCH_GROUNDING
    ),
    DEEP_RESEARCH(
        label = "Investigación profunda",
        description = "Análisis doctrinal y procesal exhaustivo con razonamiento avanzado",
        instruction = "Realiza una investigación jurídica profunda, sistemática y exhaustiva con doctrina, artículos concordantes y análisis procesal.",
        queryMode = LegalQueryMode.HIGH_THINKING
    ),
    CONTRACT_REVIEW(
        label = "Analizar contrato",
        description = "Detecta cláusulas riesgosas, omisiones y riesgos bajo el Código Civil",
        instruction = "Analiza cláusula por cláusula señalando riesgos (CRÍTICO/ALTO/MEDIO/BAJO), desequilibrios y mejoras de redacción bajo derecho paraguayo.",
        queryMode = LegalQueryMode.HIGH_THINKING
    ),
    DRAFT_PREP(
        label = "Estructurar escrito",
        description = "Genera esquema forense con citas y [PENDIENTE] para datos faltantes",
        instruction = "Estructura un borrador procesal paraguayo completo con Objeto, Hechos, Derecho, Pruebas y Petitorio, marcando con [PENDIENTE] los datos que el usuario no proporcionó.",
        queryMode = LegalQueryMode.SEARCH_GROUNDING
    ),
    CASE_SUMMARY(
        label = "Resumir expediente",
        description = "Extrae partes, plazos, pretensiones, vacíos y riesgos del texto o caso",
        instruction = "Resume ejecutivamente hechos, partes, montos, plazos críticos, pretensiones, contradicciones o vacíos y riesgos procesales en derecho paraguayo.",
        queryMode = LegalQueryMode.SEARCH_GROUNDING
    )
}

data class LegalAgentSpec(
    val id: String,
    val name: String,
    val specialty: String,
    val defaultFuero: String,
    val scope: String,
    val allowedCollections: List<CorpusCollection>,
    val systemDirective: String,
    val version: String = "v1.0"
)

object LegalAgentRegistry {
    val agents: List<LegalAgentSpec> = listOf(
        LegalAgentSpec(
            id = "ag-legislacion",
            name = "Investigador de Legislación PY",
            specialty = "Legislación y Vigencia",
            defaultFuero = "General",
            scope = "Consulta normativa positiva paraguaya en Gaceta Oficial, BACN y CSJ Legislación.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL),
            systemDirective = "Verifica número, año, órgano emisor y reformas posibles. Distingue texto original, modificatorio y consolidado."
        ),
        LegalAgentSpec(
            id = "ag-jurisprudencia",
            name = "Analista Jurisprudencial CSJ",
            specialty = "Jurisprudencia",
            defaultFuero = "Constitucional",
            scope = "Análisis de Acuerdos y Sentencias de Salas de la CSJ y Tribunales del Paraguay.",
            allowedCollections = listOf(CorpusCollection.B_JURISPRUDENCIA_PUBLICA, CorpusCollection.A_LEGISLACION_PUBLICA),
            systemDirective = "Cita tribunal, sala, número y fecha si constan en fuente; no inventes carátulas ni precedentes."
        ),
        LegalAgentSpec(
            id = "ag-redactor",
            name = "Redactor Jurídico Paraguayo",
            specialty = "Redacción Forense",
            defaultFuero = "Civil y Comercial",
            scope = "Borradores de demandas, contestaciones, recursos, dictámenes y actas.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL, CorpusCollection.E_CONFIDENCIAL_CLIENTE),
            systemDirective = "Marca todo dato faltante con [PENDIENTE]. No inventes hechos ni pretensiones no aportadas por el profesional."
        ),
        LegalAgentSpec(
            id = "ag-procesal",
            name = "Analista Procesal",
            specialty = "Plazos y Procedimiento",
            defaultFuero = "Civil y Comercial",
            scope = "Cómputo CPC/CPP/CPT, excepciones previas, recursos, caducidad e incidentes.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.B_JURISPRUDENCIA_PUBLICA, CorpusCollection.E_CONFIDENCIAL_CLIENTE),
            systemDirective = "Verifica plazos perentorios (Art. 145 CPC) y distingue días hábiles judiciales de corridos."
        ),
        LegalAgentSpec(
            id = "ag-contractual",
            name = "Analista Contractual",
            specialty = "Contratos y Riesgos",
            defaultFuero = "Civil y Comercial",
            scope = "Revisión de cláusulas bajo Código Civil Ley 1183/85, Ley 6534/20 y Defensa del Consumidor.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL, CorpusCollection.E_CONFIDENCIAL_CLIENTE),
            systemDirective = "Identifica cláusulas abusivas, penalidades, jurisdicción, confidencialidad y omisiones críticas."
        ),
        LegalAgentSpec(
            id = "ag-laboral",
            name = "Analista Laboral",
            specialty = "Trabajo y Seguridad Social",
            defaultFuero = "Laboral",
            scope = "Código del Trabajo Ley 213/93, CPT Ley 742/61, IPS, preaviso, indemnización y aguinaldo.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.B_JURISPRUDENCIA_PUBLICA),
            systemDirective = "Aplica estrictamente los Arts. 87, 91 y 243 del Código del Trabajo y plazos del CPT."
        ),
        LegalAgentSpec(
            id = "ag-tributario",
            name = "Analista Tributario",
            specialty = "Tributario / DNIT",
            defaultFuero = "Contencioso Admin.",
            scope = "Ley 6380/2019, Ley 125/91, resoluciones DNIT y procedimientos tributarios.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL),
            systemDirective = "Verifica normativa tributaria paraguaya en BACN/DNIT y señala cualquier dato numérico pendiente de comprobación."
        ),
        LegalAgentSpec(
            id = "ag-administrativo",
            name = "Analista Administrativo y Contencioso",
            specialty = "Derecho Administrativo",
            defaultFuero = "Contencioso Admin.",
            scope = "Actos administrativos, agotamiento de vía y acción contencioso-administrativa (Ley 1462/35).",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.B_JURISPRUDENCIA_PUBLICA),
            systemDirective = "Comprueba requisitos de admisibilidad y plazo perentorio de 18 días hábiles del Art. 4 Ley 1462/35."
        ),
        LegalAgentSpec(
            id = "ag-universitario",
            name = "Analista Universitario / Regulatorio",
            specialty = "Educación Superior y Regulación",
            defaultFuero = "Contencioso Admin.",
            scope = "Normativa institucional UNA, CONES, ANEAES, Ley de Educación Superior y reglamentos.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL),
            systemDirective = "Distingue ley nacional de reglamentos universitarios o resoluciones administrativas."
        ),
        LegalAgentSpec(
            id = "ag-resumidor",
            name = "Resumidor y Extractor Documental",
            specialty = "Síntesis y Cronología",
            defaultFuero = "General",
            scope = "Resumen ejecutivo, cronológico y probatorio de expedientes, leyes y documentos largos.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL, CorpusCollection.E_CONFIDENCIAL_CLIENTE),
            systemDirective = "Reporta siempre contradicciones, vacíos o datos no localizados sin completar ni adornar hechos."
        ),
        LegalAgentSpec(
            id = "ag-citas",
            name = "Revisor de Citas y Consistencia",
            specialty = "Control de Calidad Jurídica",
            defaultFuero = "General",
            scope = "Verificación de concordancia entre afirmaciones, artículos citados, nombres, fechas y montos.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.B_JURISPRUDENCIA_PUBLICA),
            systemDirective = "Advierte de inmediato toda cita no verificada, incoherencia entre hechos y derecho o posible reforma normativa."
        ),
        LegalAgentSpec(
            id = "ag-orquestador",
            name = "Orquestador de Tareas Jurídicas",
            specialty = "Coordinación Multi-Etapa",
            defaultFuero = "General",
            scope = "Descompone consultas complejas en investigación, análisis de riesgos y plan de trabajo verificable.",
            allowedCollections = listOf(CorpusCollection.A_LEGISLACION_PUBLICA, CorpusCollection.B_JURISPRUDENCIA_PUBLICA, CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL, CorpusCollection.E_CONFIDENCIAL_CLIENTE),
            systemDirective = "Separa la generación de propuestas de cualquier acción externa; exige confirmación humana."
        )
    )

    fun findById(id: String): LegalAgentSpec = agents.firstOrNull { it.id == id } ?: agents.first()
}

enum class SummaryProfile(val label: String, val focus: String) {
    EJECUTIVO("Ejecutivo", "Síntesis gerencial en 5 puntos, decisión principal y próximos pasos"),
    JURIDICO("Jurídico", "Encuadre normativo, fundamentos de derecho y cuestiones litigiosas"),
    CRONOLOGICO("Cronológico", "Línea de tiempo estricta con documento/página de origen"),
    PROBATORIO("Probatorio", "Hechos alegados, medios de prueba ofrecidos y carga probatoria"),
    COMERCIAL("Comercial", "Obligaciones económicas, montos, penalidades y riesgos de negocio"),
    ESTRATEGICO("Estratégico", "Ventajas procesales, vulnerabilidades y opciones de acción")
}

data class LegalSummaryOutput(
    val perfil: String,
    val resumenGeneral: String,
    val partes: List<String>,
    val fechasClaves: List<String>,
    val pretensionesYObligaciones: List<String>,
    val plazosYDecisiones: List<String>,
    val riesgosDetectados: List<String>,
    val cronologia: List<String>,
    val contradiccionesYVacios: List<String>,
    val fuentesCitadas: List<String>,
    val advertencia: String
)

data class StrategicAnalysisOutput(
    val fortalezas: List<String>,
    val debilidades: List<String>,
    val oportunidades: List<String>,
    val amenazas: List<String>,
    val cuestionesControvertidas: List<String>,
    val hechosPendientesPrueba: List<String>,
    val escenarioOptimista: String,
    val escenarioProbable: String,
    val escenarioAdverso: String,
    val nivelRiesgo: String,
    val consistenciaJuridica: String,
    val nivelConfianzaExplicable: String,
    val advertencia: String
)

enum class MultimodalProcessingStatus(val label: String) {
    PENDIENTE("Pendiente"),
    CARGANDO("Cargando"),
    RECIBIDO("Recibido"),
    EN_ANALISIS("En análisis"),
    COMPLETADO("Completado"),
    COMPLETADO_CON_ADVERTENCIAS("Completado con advertencias"),
    FALLIDO("Fallido"),
    BLOQUEADO("Bloqueado"),
    ELIMINADO("Eliminado")
}

data class MultimodalAnalysisReport(
    val fileName: String,
    val mimeType: String,
    val sha256Hash: String,
    val status: MultimodalProcessingStatus,
    val pagesProcessed: Int,
    val pagesSkipped: Int,
    val qualityWarnings: List<String>,
    val extractedFieldsOrTables: List<String>,
    val summary: String,
    val rawExcerpt: String
)

enum class KnowledgeWorkflowStatus(val label: String) {
    PROPUESTA("Propuesta"),
    EN_REVISION("En revisión"),
    PUBLICADA("Publicada"),
    RETIRADA("Retirada")
}

enum class PromptVisibility(val label: String) {
    PRIVADO("Privado"),
    EQUIPO("Equipo"),
    INSTITUCIONAL("Institucional")
}

enum class WorkflowExecutionStatus(val label: String) {
    PENDIENTE_APROBACION("Pendiente de aprobación humana"),
    APROBADA("Aprobada"),
    EJECUTADA("Ejecutada"),
    FALLIDA("Fallida"),
    RECHAZADA("Rechazada")
}

data class IntegrationConnectorStatus(
    val id: String,
    val name: String,
    val category: String,
    val isActive: Boolean,
    val statusBadge: String,
    val technicalDetail: String
)

data class StructuredLegalAnswer(
    val titulo: String,
    val resumenEjecutivo: String,
    val normativaAplicable: List<String>,
    val analisisJuridico: String,
    val fuentesOficiales: List<String>,
    val advertenciaAcademica: String
)

data class PendingChatAttachment(
    val name: String,
    val textContent: String? = null,
    val imageBitmap: Bitmap? = null,
    val binaryBytes: ByteArray? = null,
    val mimeType: String? = null
)

data class TtsPlaybackState(
    val activeMessageId: String? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false
)

data class LawArticle(
    val id: String,
    val codeName: String,
    val articleNumber: String,
    val title: String,
    val field: LegalField,
    val content: String,
    val jurisprudenceQuote: String? = null,
    val source: String = "BACN / CSJ Paraguay",
    val vigenciaStatus: String = "VIGENTE",
    val officialUrl: String = "https://www.bacn.gov.py/leyes-paraguayas",
    val hierarchyType: SourceHierarchyType = SourceHierarchyType.REPOSITORIO_OFICIAL,
    val verificationState: SourceVerificationState = SourceVerificationState.VIGENTE_VERIFICADO,
    val lastVerifiedDate: String = "2026-12-10"
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val citations: List<String> = emptyList(),
    val isDraftTemplate: Boolean = false,
    val suggestedFollowUps: List<String> = emptyList(),
    val isError: Boolean = false,
    val fuero: String = "General",
    val analysisMode: String = "",
    val modelUsed: String = "",
    val thinkingSummary: String? = null,
    val attachmentName: String? = null,
    val isStructured: Boolean = false,
    val structuredAnswer: StructuredLegalAnswer? = null,
    val agentName: String = "",
    val workspaceId: String = "ws-general",
    val languageMode: String = "es-PY"
)

enum class CloudSyncStatus(val label: String, val detail: String) {
    LOCAL("Local", "Solo caché local (sin sesión nube)"),
    SYNCING("Sincronizando", "Conectando streams en tiempo real con Firestore..."),
    LIVE("En vivo", "Sincronización Firestore en tiempo real activa"),
    ERROR("Reintentando", "Error temporal en nube; respaldo local activo")
}
