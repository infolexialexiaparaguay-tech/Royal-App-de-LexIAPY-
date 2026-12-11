package com.example.ui.viewmodel

enum class ScreenDestination(val title: String, val subtitle: String) {
    AI_HUB("Centro IA", "Panel ejecutivo y espacios de trabajo"),
    CHAT("Chat IA", "12 agentes especializados y RAG jurídico"),
    STUDIO("Estudio IA", "Generador, resumidor, estrategia y multimodal"),
    KNOWLEDGE("Conocimiento", "Fuentes PY, Corpus A-E, Wiki y Prompts"),
    GOVERNANCE("Ejecutivo", "BI, automatizaciones, expedientes y RBAC")
}

enum class StudioTab(val label: String) {
    GENERATOR("Generador"),
    SUMMARIZER("Resumidor"),
    STRATEGIC("Estratégico"),
    MULTIMODAL("Multimodal")
}

enum class KnowledgeTab(val label: String) {
    OFFICIAL_SOURCES("Fuentes PY"),
    CORPUS_RAG("Corpus & RAG"),
    WIKI("Wiki"),
    PROMPT_LAB("Prompts")
}

enum class GovernanceTab(val label: String) {
    EXECUTIVE_BI("BI Ejecutivo"),
    AUTOMATIONS("Flujos"),
    LEGAL_CONTEXT("Expedientes & Plazos"),
    SECURITY_INTEGRATIONS("Seguridad & Conectores")
}

enum class LegalContextSubTab(val label: String) {
    CASES("Expedientes & CRM"),
    CALENDAR("Agenda & Plazos CPC")
}

data class RoyalDrawerModule(
    val id: String,
    val title: String,
    val description: String,
    val destination: ScreenDestination,
    val studioTab: StudioTab? = null,
    val knowledgeTab: KnowledgeTab? = null,
    val governanceTab: GovernanceTab? = null,
    val legalContextSubTab: LegalContextSubTab? = null
)

object RoyalDrawerRegistry {
    val modules: List<RoyalDrawerModule> = listOf(
        RoyalDrawerModule("m1", "1. Centro de IA Legal", "KPIs, estimación referencial y accesos", ScreenDestination.AI_HUB),
        RoyalDrawerModule("m2", "2. Chat Jurídico con 12 Agentes", "Consultas RAG, grounding, dictamen y TTS", ScreenDestination.CHAT),
        RoyalDrawerModule("m3", "3. Generador Jurídico", "Plantillas PY, [PENDIENTE], diff y DOCX/PDF", ScreenDestination.STUDIO, studioTab = StudioTab.GENERATOR),
        RoyalDrawerModule("m4", "4. Resumidor Legal (6 Perfiles)", "Ejecutivo, jurídico, cronológico y probatorio", ScreenDestination.STUDIO, studioTab = StudioTab.SUMMARIZER),
        RoyalDrawerModule("m5", "5. Análisis Estratégico (FODA)", "Cuestiones controvertidas y 3 escenarios", ScreenDestination.STUDIO, studioTab = StudioTab.STRATEGIC),
        RoyalDrawerModule("m6", "6. Analizador Multimodal", "Imagen, PDF, DOCX, TXT, audio e integridad", ScreenDestination.STUDIO, studioTab = StudioTab.MULTIMODAL),
        RoyalDrawerModule("m7", "7. Fuentes Oficiales del Paraguay", "Gaceta Oficial, BACN, PJ, CSJ y leyes", ScreenDestination.KNOWLEDGE, knowledgeTab = KnowledgeTab.OFFICIAL_SOURCES),
        RoyalDrawerModule("m8", "8. Conocimiento Institucional (Wiki)", "Flujo propuesta -> revisión -> publicación", ScreenDestination.KNOWLEDGE, knowledgeTab = KnowledgeTab.WIKI),
        RoyalDrawerModule("m9", "9. Entrenamiento y Corpus (A-E)", "Colecciones aisladas y prueba híbrida RAG", ScreenDestination.KNOWLEDGE, knowledgeTab = KnowledgeTab.CORPUS_RAG),
        RoyalDrawerModule("m10", "10. Laboratorio de Prompts", "Versiones, visibilidad, favoritos y test", ScreenDestination.KNOWLEDGE, knowledgeTab = KnowledgeTab.PROMPT_LAB),
        RoyalDrawerModule("m11", "11. Automatizaciones Jurídicas", "Aprobación humana, presupuesto y logs", ScreenDestination.GOVERNANCE, governanceTab = GovernanceTab.AUTOMATIONS),
        RoyalDrawerModule("m12", "12. Inteligencia Ejecutiva (BI)", "Telemetría IA, métricas y exportación", ScreenDestination.GOVERNANCE, governanceTab = GovernanceTab.EXECUTIVE_BI),
        RoyalDrawerModule("m13", "13. Expedientes, Plazos y RBAC", "Contexto procesal, roles y respaldo JSON", ScreenDestination.GOVERNANCE, governanceTab = GovernanceTab.LEGAL_CONTEXT, legalContextSubTab = LegalContextSubTab.CASES)
    )
}
