package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// 1. usuarios
@Entity(tableName = "usuarios")
data class UserEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val apellido: String,
    val email: String,
    val rol: String,
    val estado: String = "ACTIVO",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 2. clientes
@Entity(tableName = "clientes")
data class ClientEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val apellido: String,
    val documento: String,
    val telefono: String,
    val email: String,
    val direccion: String,
    val tipoCliente: String = "PERSONA_FISICA",
    val honorariosGs: Long = 0L,
    val estadoCrm: String = "ACTIVO",
    val createdAt: Long = System.currentTimeMillis()
)

// 3. documentos (con versionado y estado de revisión profesional)
@Entity(tableName = "documentos")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val expedienteId: String,
    val nombre: String,
    val tipo: String,
    val version: Int = 1,
    val archivoUrl: String = "",
    val contenido: String = "",
    val estadoRevision: String = "BORRADOR_IA",
    val sha256Hash: String = "",
    val parentDocId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// 4. plantillas
@Entity(tableName = "plantillas")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val tipo: String,
    val variablesCsv: String,
    val contenidoTemplate: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 5. conversaciones
@Entity(tableName = "conversaciones")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val expedienteId: String,
    val usuarioId: String,
    val titulo: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 6. mensajes
@Entity(tableName = "mensajes")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversacionId: String,
    val rol: String,
    val contenido: String,
    val citasJoined: String = "",
    val esBorrador: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 7. normativas
@Entity(tableName = "normativas")
data class NormativaEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val tipo: String,
    val numero: String,
    val fecha: String,
    val materia: String,
    val texto: String,
    val fuente: String
)

// 8. jurisprudencias
@Entity(tableName = "jurisprudencias")
data class JurisprudenciaEntity(
    @PrimaryKey val id: String,
    val normativaId: String,
    val tribunal: String,
    val numeroExpediente: String,
    val fecha: String,
    val resumen: String,
    val texto: String,
    val fuente: String
)

// 9. alertas
@Entity(tableName = "alertas")
data class AlertEntity(
    @PrimaryKey val id: String,
    val eventoId: String,
    val usuarioId: String,
    val diasAntes: Int,
    val enviada: Boolean,
    val sentAt: Long = System.currentTimeMillis(),
    val mensaje: String = ""
)

// 10. analisis_contratos
@Entity(tableName = "analisis_contratos")
data class ContractAnalysisEntity(
    @PrimaryKey val id: String,
    val documentoId: String,
    val nombreDocumento: String,
    val riesgoGeneral: String,
    val resumen: String,
    val recomendaciones: String,
    val revisadoPorAbogado: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 11. hallazgos
@Entity(tableName = "hallazgos")
data class ContractFindingEntity(
    @PrimaryKey val id: String,
    val analisisId: String,
    val tipo: String,
    val nivelRiesgo: String,
    val clausulaFragmento: String,
    val descripcion: String
)

// 12. auditoria (registro persistente de acciones relevantes)
@Entity(tableName = "auditoria")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val usuarioId: String,
    val accion: String,
    val modulo: String,
    val detalle: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 13. workspaces (espacios de trabajo aislados por área/proyecto/cliente autorizado)
@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val nombre: String,
    val area: String,
    val descripcion: String,
    val linkedCaseId: String = "",
    val clientScope: String = "GENERAL",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// 14. prompts_lab (Laboratorio de Prompts con versionado, visibilidad y favoritos)
@Entity(tableName = "prompts_lab")
data class PromptTemplateEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val materia: String,
    val fuero: String,
    val tarea: String,
    val contenidoPrompt: String,
    val autor: String,
    val version: Int = 1,
    val visibilidad: String = "PRIVADO",
    val evaluacionScore: Int = 5,
    val esFavorito: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 15. conocimiento_institucional (Wiki + Corpus A-E con flujo de aprobación)
@Entity(tableName = "conocimiento_institucional")
data class KnowledgeArticleEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val coleccion: String,
    val fuero: String,
    val jerarquiaFuente: String,
    val contenido: String,
    val fuenteOficial: String,
    val autor: String,
    val revisor: String = "",
    val version: Int = 1,
    val estadoWorkflow: String = "PROPUESTA",
    val motivoRetiro: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 16. automatizaciones (Workflows con control de aprobación humana y presupuesto)
@Entity(tableName = "automatizaciones")
data class WorkflowAutomationEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val tipo: String,
    val descripcion: String,
    val workspaceId: String = "ws-general",
    val programacion: String = "Manual / Bajo demanda",
    val estado: String = "PENDIENTE_APROBACION",
    val requiereAprobacionHumana: Boolean = true,
    val creadoPor: String,
    val aprobadoPor: String = "",
    val ultimaEjecucionPor: String = "",
    val reintentos: Int = 0,
    val maxEjecucionesMes: Int = 50,
    val ejecucionesRealizadas: Int = 0,
    val ultimoResultado: String = "",
    val ultimoError: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

// 17. ejecuciones_ia (Observabilidad real del AI Gateway)
@Entity(tableName = "ejecuciones_ia")
data class AiExecutionLogEntity(
    @PrimaryKey val id: String,
    val usuarioId: String,
    val rol: String,
    val workspaceId: String,
    val agenteId: String,
    val modelo: String,
    val modulo: String,
    val latenciaMs: Long,
    val charsEntrada: Int,
    val charsSalida: Int,
    val fuentesUsadasCount: Int,
    val citasVerificablesCount: Int,
    val exito: Boolean,
    val errorMensaje: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
