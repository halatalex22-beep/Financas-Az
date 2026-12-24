package com.financas.convx.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.financas.convx.data.UserSettings
import com.financas.convx.model.*
import com.financas.convx.notifications.BankNotificationParser
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.components.ServiceIconBadge
import com.financas.convx.ui.theme.ConvxColors

@Composable
fun BankSyncScreen(
    settings: UserSettings,
    pendingCaptures: List<CapturedTransaction>,
    selectedImportWallet: WalletAccount,
    onSelectImportWallet: (WalletAccount) -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onApproveCapture: (CapturedTransaction) -> Unit,
    onEditCapture: (CapturedTransaction) -> Unit,
    onApproveAll: () -> Unit,
    onDismissCapture: (CapturedTransaction) -> Unit,
    onSimulateCapture: () -> Unit,
    onImportStatementClick: () -> Unit,
    onRefreshCaptures: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var listenerEnabled by remember { mutableStateOf(BankNotificationParser.isNotificationListenerEnabled(context)) }

    // Atualiza o status automaticamente ao voltar das Configurações do Android
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = BankNotificationParser.isNotificationListenerEnabled(context)
                onRefreshCaptures()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    FullScreenPage(
        title = "Automação Bancária",
        onBack = onBack
    ) {
        // 1. Captura automática de notificações bancárias
        Text(
            text = "NOTIFICAÇÕES DOS BANCOS (100% LOCAL)",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = ConvxColors.TextMuted,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp)
        )

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .background(
                                    if (listenerEnabled) ConvxColors.AccentEmerald else ConvxColors.AccentAmber,
                                    CircleShape
                                )
                        )
                        Text(
                            text = if (listenerEnabled) "Leitura de notificações ativa ✓" else "Acesso às notificações desativado",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ConvxColors.TextPrimary
                        )
                    }
                }

                Text(
                    text = "Lê localmente notificações de Pix e compras aprovadas sem enviar nada para servidores externos.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = ConvxColors.TextSecondary
                )

                Text(
                    text = "Bancos suportados: ${BankNotificationParser.SUPPORTED_BANKS.joinToString(" · ")}",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = ConvxColors.TextMuted
                )

                LiquidGlassButton(
                    onClick = { BankNotificationParser.openNotificationListenerSettings(context) },
                    isActive = !listenerEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (listenerEnabled) "Gerenciar permissão no Android" else "Ativar acesso às notificações",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!listenerEnabled) ConvxColors.ActiveText else ConvxColors.TextPrimary
                    )
                }

                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Lançar automaticamente", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                        Text("Desativado: vai para a fila de aprovação abaixo", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                    }
                    Switch(
                        checked = settings.autoSaveBankCaptures,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoSaveBankCaptures = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.Accent)
                    )
                }

                LiquidGlassButton(
                    onClick = onSimulateCapture,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simular notificação bancária (teste)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                }
            }
        }

        // 2. Fila de transações capturadas aguardando aprovação
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FILA DE APROVAÇÃO (${pendingCaptures.size})",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = ConvxColors.TextMuted
            )
            if (pendingCaptures.size > 1) {
                Text(
                    text = "Aprovar todas",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ConvxColors.AccentEmerald,
                    modifier = Modifier
                        .clickable(onClick = onApproveAll)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (pendingCaptures.isEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Nenhuma notificação pendente", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                    Text("Quando chegar um Pix ou compra no banco, ela aparecerá aqui para aprovar em 1 toque.", fontSize = 12.sp, color = ConvxColors.TextMuted)
                }
            }
        } else {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle
            ) {
                Column {
                    pendingCaptures.forEachIndexed { idx, cap ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ServiceIconBadge(title = cap.title, category = cap.category, size = 38.dp)
                                    Column {
                                        Text(cap.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                        Text(
                                            "${cap.sourceBank} · ${cap.category.label}",
                                            fontSize = 11.5.sp,
                                            color = ConvxColors.TextMuted
                                        )
                                    }
                                }
                                Text(
                                    text = formatBRL(cap.amount),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cap.type == EntryType.INCOME) ConvxColors.AccentEmerald else ConvxColors.TextPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassButton(
                                    onClick = { onApproveCapture(cap) },
                                    isActive = true,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Text("Aprovar ✓", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                }
                                LiquidGlassButton(
                                    onClick = { onEditCapture(cap) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text("Editar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                                }
                                LiquidGlassButton(
                                    onClick = { onDismissCapture(cap) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text("✕", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                                }
                            }
                        }
                        if (idx < pendingCaptures.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                    }
                }
            }
        }

        // 3. Importação de Extrato OFX / CSV
        Text(
            text = "IMPORTAR EXTRATO BANCÁRIO (.OFX / .CSV)",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = ConvxColors.TextMuted,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp)
        )

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Exporte o extrato em OFX ou CSV no app do seu banco (Nubank, Inter, Itaú, Bradesco, BB, etc.) e importe todas as transações automaticamente.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = ConvxColors.TextSecondary
                )
                Text("Conta / Cartão de destino", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletAccount.entries.forEach { w ->
                        LiquidGlassButton(
                            onClick = { onSelectImportWallet(w) },
                            isActive = selectedImportWallet == w,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                w.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedImportWallet == w) ConvxColors.ActiveText else ConvxColors.TextPrimary
                            )
                        }
                    }
                }
                LiquidGlassButton(
                    onClick = onImportStatementClick,
                    isActive = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Selecionar extrato (.ofx ou .csv)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }
    }
}
