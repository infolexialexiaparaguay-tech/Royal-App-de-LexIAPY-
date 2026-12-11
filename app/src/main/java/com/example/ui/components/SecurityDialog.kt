package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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
import com.example.data.model.RbacAction
import com.example.data.model.RbacPolicy
import com.example.data.model.RoyalRole
import com.example.data.security.SecurityManager

@Composable
fun SecurityDialog(
    userEmail: String,
    userName: String,
    currentRole: RoyalRole,
    isVaultUnlocked: Boolean,
    onSelectRole: (RoyalRole) -> Unit,
    onExportBackupJson: () -> Unit,
    onDismiss: () -> Unit,
    onUnlockWithPin: (String) -> Boolean,
    onLockVault: () -> Unit,
    onSignOut: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var testMfaInput by remember { mutableStateOf("") }
    var mfaVerifiedMessage by remember { mutableStateOf<String?>(null) }
    val currentTotpCode by remember { mutableStateOf(SecurityManager.generateMfaCode()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RBAC (9 Roles), Seguridad & Cuenta", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(userName.ifBlank { "Profesional Verificado" }, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Text(userEmail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Rol RBAC: ${currentRole.label}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(currentRole.summary, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Text("Selector de 9 Roles RBAC/ABAC:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoyalRole.entries.forEach { role ->
                        FilterChip(
                            selected = currentRole == role,
                            onClick = { onSelectRole(role) },
                            label = { Text(role.label, fontSize = 10.sp) },
                            modifier = Modifier.testTag("role_chip_${role.name.lowercase()}")
                        )
                    }
                }

                // Active RBAC capabilities summary
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val checks = listOf(
                        "Aprobar escritos/borradores" to RbacPolicy.can(currentRole, RbacAction.APPROVE_DOCUMENT),
                        "Publicar conocimiento Wiki" to RbacPolicy.can(currentRole, RbacAction.APPROVE_KNOWLEDGE_PUBLICATION),
                        "Aprobar flujos críticos" to RbacPolicy.can(currentRole, RbacAction.APPROVE_CRITICAL_AUTOMATION),
                        "Acceder expedientes/clientes" to RbacPolicy.can(currentRole, RbacAction.ACCESS_CASE_WORKSPACE),
                        "Leer logs de auditoría" to RbacPolicy.can(currentRole, RbacAction.READ_AUDIT_LOGS),
                        "Restaurar backup JSON" to RbacPolicy.can(currentRole, RbacAction.RESTORE_BACKUP)
                    )
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Permisos efectivos del rol:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        checks.forEach { (label, allowed) ->
                            Text(
                                text = "${if (allowed) "✓" else "✕"} $label",
                                fontSize = 10.sp,
                                color = if (allowed) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Vault Lock / Unlock
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isVaultUnlocked) Color(0xFF10B981).copy(alpha = 0.14f) else Color(0xFFEF4444).copy(alpha = 0.14f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isVaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isVaultUnlocked) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVaultUnlocked) "Bóveda Judicial: DESBLOQUEADA" else "Bóveda Judicial: BLOQUEADA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                if (!isVaultUnlocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6) { pinInput = it; pinError = false } },
                            placeholder = { Text("PIN (1234)") },
                            singleLine = true,
                            isError = pinError,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { if (!onUnlockWithPin(pinInput)) pinError = true else pinInput = "" }) {
                            Text("Acceder")
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onLockVault,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bloquear Bóveda")
                    }
                }

                // Strict TOTP MFA verification (no hardcoded backdoor)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Token TOTP Activo:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${currentTotpCode.take(3)} ${currentTotpCode.takeLast(3)}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = testMfaInput,
                                onValueChange = { testMfaInput = it; mfaVerifiedMessage = null },
                                placeholder = { Text("Código TOTP 6 dígitos") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = {
                                val ok = SecurityManager.verifyMfaCode(testMfaInput, currentTotpCode)
                                mfaVerifiedMessage = if (ok) "MFA verificado correctamente" else "Código TOTP inválido"
                            }) { Text("Validar") }
                        }
                        mfaVerifiedMessage?.let { msg ->
                            Text(msg, fontSize = 11.sp, color = if (msg.contains("correctamente")) Color(0xFF10B981) else Color(0xFFEF4444))
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onExportBackupJson()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generar Respaldo JSON + SHA-256")
                }

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cerrar Sesión de Google")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
