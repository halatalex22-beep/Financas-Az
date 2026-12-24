package com.financas.convx.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.theme.ConvxColors
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Ícone Squircle estilo iOS 26 do Finanças Az com brilho especular de vidro.
 */
@Composable
fun AzBrandEmblem(size: Dp = 84.dp, modifier: Modifier = Modifier) {
    val isDark = ConvxColors.IsDark
    val corner = size * 0.28f
    val bgBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A84FF),
            Color(0xFF0EA5E9),
            Color(0xFF10B981)
        )
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.65f else 0.85f),
            Color.White.copy(alpha = 0.14f)
        )
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(bgBrush)
            .border(1.5.dp, rimBrush, RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        // Reflexo superior tipo lente de vidro
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                ),
                topLeft = Offset(this.size.width * 0.08f, -this.size.height * 0.12f),
                size = Size(this.size.width * 0.84f, this.size.height * 0.52f)
            )
        }
        Text(
            text = "Az",
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.4).sp,
            color = Color.White
        )
    }
}

@Composable
fun WelcomeScreen(
    hasExistingAccount: Boolean,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit,
    onContinueGuest: () -> Unit,
    onGoogleSignIn: () -> Unit = {},
    isGoogleLoading: Boolean = false
) {
    val isDark = ConvxColors.IsDark
    val accent = ConvxColors.Accent
    val heroBackdrop = rememberLayerBackdrop()

    val infinite = rememberInfiniteTransition(label = "welcome_aurora")
    val floatY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val orbShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_shift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Fundo com orbes luminosos sutis capturados pelo Liquid Glass
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(heroBackdrop)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = if (isDark) Color(0xFF05060A) else Color(0xFFF3F5FA))

                // Orbe superior azul/accent
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.36f else 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.20f + 0.14f * orbShift), h * 0.20f),
                        radius = w * 0.82f
                    ),
                    radius = w * 0.82f,
                    center = Offset(w * (0.20f + 0.14f * orbShift), h * 0.20f)
                )

                // Orbe central-direito esmeralda
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF10B981).copy(alpha = if (isDark) 0.30f else 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.86f - 0.10f * orbShift), h * 0.36f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * (0.86f - 0.10f * orbShift), h * 0.36f)
                )

                // Orbe inferior índigo para dar profundidade aos botões Liquid Glass
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6366F1).copy(alpha = if (isDark) 0.24f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.86f),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * 0.50f, h * 0.86f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Topo discreto com tag da versão
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF10B981), CircleShape)
                    )
                    Text(
                        text = "FINANÇAS AZ",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = ConvxColors.TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ConvxColors.Surface.copy(alpha = if (isDark) 0.65f else 0.85f))
                        .border(0.8.dp, ConvxColors.GlassBorderSubtle, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Liquid Glass",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ConvxColors.TextSecondary
                    )
                }
            }

            // Centro: Hero visual flutuante + Tipografia editorial
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ilustração Liquid Glass flutuante
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Anéis orbitais sutis
                    Canvas(modifier = Modifier.size(196.dp)) {
                        drawCircle(
                            color = (if (isDark) Color.White else accent).copy(alpha = 0.08f),
                            radius = size.minDimension * 0.48f,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        drawCircle(
                            color = (if (isDark) Color.White else Color(0xFF10B981)).copy(alpha = 0.12f),
                            radius = size.minDimension * 0.34f,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Emblema principal flutuando suavemente
                    AzBrandEmblem(
                        size = 92.dp,
                        modifier = Modifier.offset(y = floatY.dp)
                    )

                    // Pílula flutuante esquerda (gráfico / evolução)
                    FloatingShowcasePill(
                        label = "Saldo real",
                        accent = Color(0xFF10B981),
                        iconType = 0,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 8.dp, y = (18f - floatY * 0.6f).dp)
                    )

                    // Pílula flutuante direita (segurança)
                    FloatingShowcasePill(
                        label = "Privado",
                        accent = Color(0xFF0A84FF),
                        iconType = 1,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-8).dp, y = (-16f + floatY * 0.7f).dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Seu dinheiro,\ncom clareza.",
                    fontSize = 36.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.1).sp,
                    color = ConvxColors.TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Orçamento mensal, gastos diários, parcelas e investimentos reunidos em uma experiência fluida e offline.",
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = ConvxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }

            // Rodapé: Botões Liquid Glass de entrada
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassButton(
                    onClick = { if (!isGoogleLoading) onGoogleSignIn() },
                    backdrop = heroBackdrop,
                    isActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoogleGIcon(modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isGoogleLoading) "Conectando ao Google..." else "Continuar com Google",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ConvxColors.ActiveText
                        )
                    }
                }

                LiquidGlassButton(
                    onClick = if (hasExistingAccount) onGoToLogin else onGoToRegister,
                    backdrop = heroBackdrop,
                    isActive = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(
                        text = if (hasExistingAccount) "Entrar com e-mail local" else "Criar conta local",
                        fontSize = 14.5.sp,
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
                        .clip(CircleShape)
                        .clickable(onClick = onContinueGuest)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.19f, cap = StrokeCap.Butt)
        val inset = w * 0.12f
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        val topLeft = Offset(inset, inset)
        // Vermelho (topo)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Amarelo (esquerda)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 155f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Verde (baixo)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Azul (direita)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -8f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Barra horizontal do G
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(w * 0.52f, h * 0.50f),
            end = Offset(w * 0.90f, h * 0.50f),
            strokeWidth = w * 0.18f,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun FloatingShowcasePill(
    label: String,
    accent: Color,
    iconType: Int,
    modifier: Modifier = Modifier
) {
    val isDark = ConvxColors.IsDark
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (isDark) Color(0xCC161820) else Color(0xE8FFFFFF)
            )
            .border(
                width = 0.9.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White,
                shape = CircleShape
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width; val h = size.height
            val s = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (iconType == 0) {
                drawPath(Path().apply {
                    moveTo(w * 0.12f, h * 0.72f)
                    lineTo(w * 0.40f, h * 0.44f)
                    lineTo(w * 0.60f, h * 0.58f)
                    lineTo(w * 0.88f, h * 0.24f)
                }, color = accent, style = s)
            } else {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.20f, h * 0.44f),
                    size = Size(w * 0.60f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                drawPath(Path().apply {
                    moveTo(w * 0.34f, h * 0.44f)
                    cubicTo(w * 0.34f, h * 0.16f, w * 0.66f, h * 0.16f, w * 0.66f, h * 0.44f)
                }, color = accent, style = s)
            }
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = ConvxColors.TextPrimary
        )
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
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AzBrandEmblem(size = 64.dp)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Bem-vindo de volta",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = ConvxColors.TextPrimary
            )
            Text(
                text = if (hasRegisteredAccount) {
                    "Acesse sua conta para continuar acompanhando suas finanças."
                } else {
                    "Nenhuma conta cadastrada neste aparelho ainda. Crie a sua abaixo."
                },
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "E-mail",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
                AuthPasswordField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Senha",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword }
                )

                if (errorMsg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ConvxColors.AccentCoral.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = errorMsg!!,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ConvxColors.AccentCoral
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                LiquidGlassButton(
                    onClick = { errorMsg = onLogin(email, password) },
                    isActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Entrar na conta", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ainda não tem conta? ", fontSize = 13.5.sp, color = ConvxColors.TextSecondary)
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
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Crie seu perfil",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = ConvxColors.TextPrimary
            )
            Text(
                text = "Seus dados ficam protegidos e salvos localmente no seu dispositivo.",
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AuthTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = "Seu nome",
                    imeAction = ImeAction.Next
                )
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "E-mail",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
                AuthPasswordField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Senha (mín. 4 caracteres)",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword }
                )

                if (errorMsg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ConvxColors.AccentCoral.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = errorMsg!!,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ConvxColors.AccentCoral
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                LiquidGlassButton(
                    onClick = { errorMsg = onRegister(name, email, password) },
                    isActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Criar conta e começar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
    FullScreenPage(
        title = title,
        onBack = onBack,
        content = content
    )
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.5.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ConvxColors.TextPrimary,
            unfocusedTextColor = ConvxColors.TextPrimary,
            focusedContainerColor = ConvxColors.SurfaceElevated.copy(alpha = 0.45f),
            unfocusedContainerColor = ConvxColors.SurfaceElevated.copy(alpha = 0.30f),
            focusedBorderColor = ConvxColors.Accent,
            unfocusedBorderColor = ConvxColors.GlassBorderSubtle,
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
        label = { Text(label, fontSize = 12.5.sp) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        trailingIcon = {
            Text(
                text = if (visible) "Ocultar" else "Ver",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleVisible)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        },
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ConvxColors.TextPrimary,
            unfocusedTextColor = ConvxColors.TextPrimary,
            focusedContainerColor = ConvxColors.SurfaceElevated.copy(alpha = 0.45f),
            unfocusedContainerColor = ConvxColors.SurfaceElevated.copy(alpha = 0.30f),
            focusedBorderColor = ConvxColors.Accent,
            unfocusedBorderColor = ConvxColors.GlassBorderSubtle,
            focusedLabelColor = ConvxColors.Accent,
            unfocusedLabelColor = ConvxColors.TextMuted
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun BiometricLockScreen(
    userName: String,
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AzBrandEmblem(size = 88.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Finanças Az bloqueado",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = ConvxColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Olá, $userName. Confirme sua identidade para visualizar seus saldos.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = ConvxColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ConvxColors.AccentCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = errorMessage,
                        fontSize = 12.5.sp,
                        color = ConvxColors.AccentCoral,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        LiquidGlassButton(
            onClick = onUnlockClick,
            isActive = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Desbloquear com biometria",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ConvxColors.ActiveText
            )
        }
    }
}
