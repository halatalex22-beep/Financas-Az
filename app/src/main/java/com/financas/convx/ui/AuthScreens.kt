package com.financas.convx.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.ui.components.GlassChevronIcon
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.theme.ConvxColors

@Composable
fun AzBrandEmblem(size: Dp = 88.dp, modifier: Modifier = Modifier) {
    val isDark = ConvxColors.IsDark
    val glowBrush = Brush.linearGradient(
        colors = listOf(
            ConvxColors.Accent,
            Color(0xFF10B981)
        )
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(glowBrush)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.55f else 0.75f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Az",
            fontSize = (size.value * 0.40f).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.2).sp,
            color = Color.White
        )
    }
}

@Composable
fun WelcomeScreen(
    hasExistingAccount: Boolean,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit,
    onContinueGuest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(12.dp))

        // Hero central
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AzBrandEmblem(size = 96.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Finanças Az",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                color = ConvxColors.TextPrimary
            )
            Text(
                text = "Controle seu orçamento, gastos diários, parcelas e investimentos em um só lugar.",
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(8.dp))

            // Destaques limpos em cards sutis
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    WelcomeFeatureRow(
                        dotColor = ConvxColors.Accent,
                        title = "Visão mensal completa",
                        subtitle = "Saldo em tempo real, metas e ciclo configurável"
                    )
                    HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                    WelcomeFeatureRow(
                        dotColor = ConvxColors.AccentEmerald,
                        title = "Ícones automáticos",
                        subtitle = "Reconhece Spotify, YouTube, Antigravity, Claude e mais"
                    )
                    HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                    WelcomeFeatureRow(
                        dotColor = ConvxColors.AccentIndigo,
                        title = "100% salvo no aparelho",
                        subtitle = "Privacidade total, acesso rápido e offline"
                    )
                }
            }
        }

        // Botões Liquid Glass de entrada
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassButton(
                onClick = if (hasExistingAccount) onGoToLogin else onGoToRegister,
                isActive = true,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Text(
                    text = if (hasExistingAccount) "Entrar na minha conta" else "Começar agora",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ConvxColors.ActiveText
                )
            }

            LiquidGlassButton(
                onClick = if (hasExistingAccount) onGoToRegister else onGoToLogin,
                isActive = false,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Text(
                    text = if (hasExistingAccount) "Criar nova conta" else "Já tenho uma conta",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ConvxColors.TextPrimary
                )
            }

            Text(
                text = "Continuar sem login",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = ConvxColors.TextMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onContinueGuest)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun WelcomeFeatureRow(dotColor: Color, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, CircleShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
            Text(subtitle, fontSize = 12.sp, color = ConvxColors.TextMuted)
        }
    }
}

@Composable
fun LoginScreen(
    initialEmail: String,
    hasRegisteredAccount: Boolean,
    onBack: () -> Unit,
    onLogin: (email: String, password: String) -> String?,
    onGoToRegister: () -> Unit
) {
    var email by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = "Entrar", onBack = onBack) {
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AzBrandEmblem(size = 68.dp)
            Text(
                text = "Bem-vindo de volta",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = ConvxColors.TextPrimary
            )
            Text(
                text = if (hasRegisteredAccount) {
                    "Digite seu e-mail e senha para acessar sua conta."
                } else {
                    "Ainda não há uma conta cadastrada neste aparelho. Crie sua conta abaixo."
                },
                fontSize = 13.5.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(6.dp))

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "E-mail",
                    keyboardType = KeyboardType.Email
                )
                AuthPasswordField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Senha",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword }
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ConvxColors.AccentCoral
                    )
                }

                Spacer(Modifier.height(4.dp))

                LiquidGlassButton(
                    onClick = {
                        errorMsg = onLogin(email, password)
                    },
                    isActive = true,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 15.dp)
                ) {
                    Text("Entrar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Não tem conta? ", fontSize = 13.5.sp, color = ConvxColors.TextSecondary)
            Text(
                text = "Criar conta",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onGoToRegister)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegister: (name: String, email: String, password: String) -> String?,
    onGoToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AuthScaffold(title = "Criar conta", onBack = onBack) {
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AzBrandEmblem(size = 64.dp)
            Text(
                text = "Crie seu perfil",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = ConvxColors.TextPrimary
            )
            Text(
                text = "Seus dados financeiros ficam salvos localmente e protegidos na sua conta.",
                fontSize = 13.5.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(4.dp))

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AuthTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = "Seu nome"
                )
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "E-mail",
                    keyboardType = KeyboardType.Email
                )
                AuthPasswordField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Senha (mín. 4 caracteres)",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword }
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ConvxColors.AccentCoral
                    )
                }

                Spacer(Modifier.height(4.dp))

                LiquidGlassButton(
                    onClick = {
                        errorMsg = onRegister(name, email, password)
                    },
                    isActive = true,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 15.dp)
                ) {
                    Text("Criar conta e entrar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Já possui conta? ", fontSize = 13.5.sp, color = ConvxColors.TextSecondary)
            Text(
                text = "Entrar",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onGoToLogin)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AuthScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        // Cabeçalho fixo abaixo da status bar (nunca corta)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassButton(
                onClick = onBack,
                modifier = Modifier.size(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                GlassChevronIcon(pointsRight = false, color = ConvxColors.TextPrimary, size = 19.dp)
            }
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            content()
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ConvxColors.TextPrimary,
            unfocusedTextColor = ConvxColors.TextPrimary,
            focusedBorderColor = ConvxColors.Accent,
            unfocusedBorderColor = ConvxColors.GlassBorder,
            focusedLabelColor = ConvxColors.Accent,
            unfocusedLabelColor = ConvxColors.TextMuted
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            Text(
                text = if (visible) "Ocultar" else "Ver",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleVisible)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ConvxColors.TextPrimary,
            unfocusedTextColor = ConvxColors.TextPrimary,
            focusedBorderColor = ConvxColors.Accent,
            unfocusedBorderColor = ConvxColors.GlassBorder,
            focusedLabelColor = ConvxColors.Accent,
            unfocusedLabelColor = ConvxColors.TextMuted
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
