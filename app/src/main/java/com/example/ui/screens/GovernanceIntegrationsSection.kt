package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AuditLogEntity
import com.example.data.local.WorkflowAutomationEntity
import com.example.data.model.*
import com.example.data.repository.ParaguayanLawData
import com.example.ui.theme.LocalRoyalPurpleColors

@Composable
fun GovernanceAutomationsTab(
    activeRole: RoyalRole,
    workflows: List<WorkflowAutomationEntity>,
    onApproveWorkflow: (WorkflowAutomationEntity) -> Unit,
    onExecuteWorkflow: (WorkflowAutomationEntity) -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    val canApprove = RbacPolicy.can(activeRole, RbacAction.APPROVE_CRITICAL_AUTOMATION)
    val canExecute = activeRole != RoyalRole.CLIENTE_CORPORATIVO && activeRole != RoyalRole.AUDITOR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Automatizaciones Jurídicas con Aprobación Humana", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            "Ningún flujo crítico o de comunicación puede ejecutarse sin aprobación explícita, presupuesto disponible y trazabilidad.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        workflows.forEach { wf ->
            val statusColor = when (wf.estado) {
                WorkflowExecutionStatus.APROBADA.name -> royalColors.esmeraldaSeguro
                WorkflowExecutionStatus.EJECUTADA.name -> royalColors.azulNeon
                WorkflowExecutionStatus.PENDIENTE_APROBACION.name -> royalColors.ambarRiesgo
                WorkflowExecutionStatus.FALLIDA.name,
                WorkflowExecutionStatus.RECHAZADA.name -> royalColors.carmesiAlerta
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workflow_card_${wf.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(wf.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                            Text(
                                text = wf.estado,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(wf.descripcion, fontSize = 12.sp)
                    Text(
                        text = "Programación: ${wf.programacion} · Presupuesto: ${wf.ejecucionesRealizadas}/${wf.maxEjecucionesMes} · Aprobación humana: ${if (wf.requiereAprobacionHumana) "Obligatoria" else "Opcional"}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Creado por: ${wf.creadoPor} | Aprobado por: ${wf.aprobadoPor.ifBlank { "Pendiente" }} | Ejecutado por: ${wf.ultimaEjecucionPor.ifBlank { "—" }}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (wf.ultimoResultado.isNotBlank()) {
                        Text("Resultado: ${wf.ultimoResultado}", fontSize = 11.sp, color = royalColors.esmeraldaSeguro)
                    }
                    if (wf.ultimoError.isNotBlank()) {
                        Text("Error: ${wf.ultimoError}", fontSize = 11.sp, color = royalColors.carmesiAlerta)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (wf.requiereAprobacionHumana && wf.aprobadoPor.isBlank()) {
                            OutlinedButton(
                                onClick = { onApproveWorkflow(wf) },
                                enabled = canApprove,
                                modifier = Modifier.testTag("workflow_approve_${wf.id}")
                            ) {
                                Text(if (canApprove) "Aprobar" else "Requiere Senior/Socio", fontSize = 11.sp)
                            }
                        }
                        Button(
                            onClick = { onExecuteWorkflow(wf) },
                            enabled = canExecute,
                            modifier = Modifier.testTag("workflow_execute_${wf.id}")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ejecutar", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GovernanceSecurityAndConnectorsTab(
    activeRole: RoyalRole,
    auditLogs: List<AuditLogEntity>,
    backupJsonPreview: Pair<String, String>?,
    onSelectRole: (RoyalRole) -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onClearBackupPreview: () -> Unit
) {
    val royalColors = LocalRoyalPurpleColors.current
    val clipboard = LocalClipboardManager.current
    var restoreInput by remember { mutableStateOf("") }
    var showRestoreBox by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Gobernanza RBAC (9 Roles)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RoyalRole.entries.forEach { role ->
                FilterChip(
                    selected = activeRole == role,
                    onClick = { onSelectRole(role) },
                    label = { Text(role.label, fontSize = 11.sp) },
                    modifier = Modifier.testTag("gov_role_${role.name.lowercase()}")
                )
            }
        }
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Permisos activos para ${activeRole.label}:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    RbacAction.entries.filter { RbacPolicy.can(activeRole, it) }
                        .joinToString(" · ") { it.name.replace('_', ' ').lowercase() },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Respaldo y Restauración JSON SHA-256
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Respaldo Integral y Restauración JSON (SHA-256)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportBackupJson,
                        modifier = Modifier.testTag("gov_export_backup_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar JSON", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showRestoreBox = !showRestoreBox },
                        enabled = RbacPolicy.can(activeRole, RbacAction.RESTORE_BACKUP),
                        modifier = Modifier.testTag("gov_toggle_restore_button")
                    ) {
                        Text(if (showRestoreBox) "Cerrar restauración" else "Restaurar JSON", fontSize = 12.sp)
                    }
                }
                backupJsonPreview?.let { (json, sha) ->
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SHA-256: $sha", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text(json.take(360) + if (json.length > 360) "\n..." else "", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { clipboard.setText(AnnotatedString(json)) }) { Text("Copiar JSON", fontSize = 11.sp) }
                                TextButton(onClick = onClearBackupPreview) { Text("Ocultar", fontSize = 11.sp) }
                            }
                        }
                    }
                }
                if (showRestoreBox) {
                    OutlinedTextField(
                        value = restoreInput,
                        onValueChange = { restoreInput = it },
                        label = { Text("Pegar respaldo JSON verificado") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Button(
                        onClick = { onRestoreBackupJson(restoreInput); showRestoreBox = false; restoreInput = "" },
                        enabled = restoreInput.isNotBlank()
                    ) {
                        Text("Ejecutar restauración")
                    }
                }
            }
        }

        // Conectores e integraciones reales vs pendientes
        Text("Conectores e Integraciones (Estado Real §13.3)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        ParaguayanLawData.honestConnectorStatuses.forEach { conn ->
            val badgeColor = if (conn.isActive) royalColors.esmeraldaSeguro else royalColors.ambarRiesgo
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(conn.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.15f)) {
                            Text(conn.statusBadge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text("${conn.category} · ${conn.technicalDetail}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Auditoría reciente
        Text("Registro de Auditoría (${auditLogs.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        auditLogs.take(15).forEach { log ->
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "[${log.modulo}] ${log.accion} — ${log.detalle}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}
