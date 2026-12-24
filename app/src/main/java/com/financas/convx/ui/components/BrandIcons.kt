package com.financas.convx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.Category
import com.financas.convx.ui.theme.ConvxColors
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BrandKind(val accent: Color, val bg: Color) {
    // IA & Dev Tools
    ANTIGRAVITY(Color(0xFF4285F4), Color(0xFF4285F4)),
    CLAUDE(Color(0xFFD97757), Color(0xFFD97757)),
    OPENCODE(Color(0xFF94A3B8), Color(0xFF27272A)),
    GEMINI(Color(0xFF4285F4), Color(0xFF8B5CF6)),
    OPENAI(Color(0xFF10A37F), Color(0xFF10A37F)),
    CURSOR(Color(0xFF94A3B8), Color(0xFF27272A)),
    COPILOT(Color(0xFF38BDF8), Color(0xFF27272A)),
    PERPLEXITY(Color(0xFF20B8CD), Color(0xFF20B8CD)),
    DEEPSEEK(Color(0xFF4D6BFE), Color(0xFF4D6BFE)),
    GROK(Color(0xFF94A3B8), Color(0xFF27272A)),
    MIDJOURNEY(Color(0xFF6366F1), Color(0xFF6366F1)),
    LOVABLE(Color(0xFFFF5C87), Color(0xFF8B5CF6)),
    WINDSURF(Color(0xFF09B6A2), Color(0xFF09B6A2)),
    REPLIT(Color(0xFFF26207), Color(0xFFF26207)),
    VERCEL(Color(0xFF94A3B8), Color(0xFF27272A)),

    // Streaming, Apps & Bancos
    SPOTIFY(Color(0xFF1DB954), Color(0xFF1DB954)),
    YOUTUBE(Color(0xFFFF0033), Color(0xFFFF0033)),
    NETFLIX(Color(0xFFE50914), Color(0xFFE50914)),
    DISNEY(Color(0xFF113CCF), Color(0xFF113CCF)),
    PRIME(Color(0xFF00A8E1), Color(0xFF00A8E1)),
    APPLE(Color(0xFFE5E7EB), Color(0xFF52525B)),
    MAX(Color(0xFF2563EB), Color(0xFF1D4ED8)),
    TWITCH(Color(0xFF9146FF), Color(0xFF9146FF)),
    UBER(Color(0xFFFFFFFF), Color(0xFF27272A)),
    NINETY_NINE(Color(0xFFFFC107), Color(0xFFF59E0B)),
    IFOOD(Color(0xFFEA1D2C), Color(0xFFEA1D2C)),
    NUBANK(Color(0xFF9333EA), Color(0xFF820AD1)),
    INTER(Color(0xFFFF7A00), Color(0xFFFF7A00)),
    ITAU(Color(0xFFFF6200), Color(0xFFEC7000)),
    MERCADO_PAGO(Color(0xFF00B1EA), Color(0xFF009EE3)),
    PICPAY(Color(0xFF21C25E), Color(0xFF11C76F)),
    C6(Color(0xFF94A3B8), Color(0xFF27272A)),
    SANTANDER(Color(0xFFEC0000), Color(0xFFEC0000)),
    BRADESCO(Color(0xFFCC092F), Color(0xFFCC092F)),
    BB(Color(0xFFEAB308), Color(0xFFEAB308)),
    CAIXA(Color(0xFF005CA9), Color(0xFF005CA9)),
    BTG(Color(0xFF2563EB), Color(0xFF1E3A8A)),
    XP(Color(0xFFF59E0B), Color(0xFF18181B)),
    SHOPEE(Color(0xFFEE4D2D), Color(0xFFEE4D2D)),
    STEAM(Color(0xFF38BDF8), Color(0xFF1B2838)),
    PLAYSTATION(Color(0xFF2563EB), Color(0xFF003791)),
    XBOX(Color(0xFF22C55E), Color(0xFF107C10)),
    GOOGLE(Color(0xFF4285F4), Color(0xFF4285F4)),

    // Categorias genéricas
    EDUCATION(Color(0xFF7C3AED), Color(0xFF6D28D9)),
    FUEL(Color(0xFF38BDF8), Color(0xFF0284C7)),
    ENERGY(Color(0xFFFACC15), Color(0xFFEAB308)),
    WATER(Color(0xFF38BDF8), Color(0xFF0EA5E9)),
    INTERNET(Color(0xFF818CF8), Color(0xFF6366F1)),
    GYM(Color(0xFF2DD4BF), Color(0xFF0D9488)),
    SALARY(Color(0xFF10B981), Color(0xFF10B981)),
    HOME(Color(0xFF38BDF8), Color(0xFF0A84FF)),
    GROCERY(Color(0xFFF59E0B), Color(0xFFF59E0B)),
    GENERIC(Color(0xFF94A3B8), Color(0xFF64748B))
}

private fun String.normalized(): String {
    val nfd = Normalizer.normalize(this.lowercase().trim(), Normalizer.Form.NFD)
    return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

fun detectBrand(title: String, fallbackCategory: Category? = null): BrandKind {
    val t = title.normalized()
    return when {
        // IA & Dev Tools
        "antigravity" in t || t == "agy" || "agy " in t -> BrandKind.ANTIGRAVITY
        "claude" in t || "anthropic" in t -> BrandKind.CLAUDE
        "opencode" in t || "open code" in t -> BrandKind.OPENCODE
        "gemini" in t -> BrandKind.GEMINI
        "chatgpt" in t || "openai" in t || "gpt" in t -> BrandKind.OPENAI
        "cursor" in t -> BrandKind.CURSOR
        "copilot" in t || "github" in t -> BrandKind.COPILOT
        "perplexity" in t -> BrandKind.PERPLEXITY
        "deepseek" in t -> BrandKind.DEEPSEEK
        "grok" in t || "xai" in t || "x.ai" in t -> BrandKind.GROK
        "midjourney" in t -> BrandKind.MIDJOURNEY
        "lovable" in t -> BrandKind.LOVABLE
        "windsurf" in t || "codeium" in t -> BrandKind.WINDSURF
        "replit" in t -> BrandKind.REPLIT
        t == "v0" || "v0 " in t || " v0" in t || "vercel" in t -> BrandKind.VERCEL

        // Streaming, Apps & Bancos
        "spotify" in t -> BrandKind.SPOTIFY
        "youtube" in t || "yt " in t || t == "yt" -> BrandKind.YOUTUBE
        "netflix" in t -> BrandKind.NETFLIX
        "disney" in t -> BrandKind.DISNEY
        "prime" in t || "amazon" in t -> BrandKind.PRIME
        "apple" in t || "icloud" in t || "iphone" in t -> BrandKind.APPLE
        "hbo" in t || "max" == t || "hbo max" in t -> BrandKind.MAX
        "twitch" in t -> BrandKind.TWITCH
        "uber" in t -> BrandKind.UBER
        "99" in t -> BrandKind.NINETY_NINE
        "ifood" in t || "rappi" in t -> BrandKind.IFOOD
        "nubank" in t || "nu " in t || t == "nu" || "roxinho" in t -> BrandKind.NUBANK
        "internet" in t || "wi-fi" in t || "wifi" in t || "vivo" in t || "claro" in t || "tim" in t -> BrandKind.INTERNET
        "inter" in t -> BrandKind.INTER
        "itau" in t -> BrandKind.ITAU
        "mercado pago" in t || "mercado livre" in t || "meli" in t -> BrandKind.MERCADO_PAGO
        "picpay" in t -> BrandKind.PICPAY
        "c6" in t -> BrandKind.C6
        "santander" in t -> BrandKind.SANTANDER
        "bradesco" in t -> BrandKind.BRADESCO
        "banco do brasil" in t || t == "bb" || " bb" in t || "bb " in t -> BrandKind.BB
        "caixa" in t -> BrandKind.CAIXA
        "btg" in t -> BrandKind.BTG
        t == "xp" || "xp " in t || " xp" in t -> BrandKind.XP
        "shopee" in t -> BrandKind.SHOPEE
        "steam" in t -> BrandKind.STEAM
        "playstation" in t || "psn" in t || "ps plus" in t -> BrandKind.PLAYSTATION
        "xbox" in t || "game pass" in t || "gamepass" in t -> BrandKind.XBOX
        "google" in t -> BrandKind.GOOGLE

        // Categorias
        "faculdade" in t || "mensalidade" in t || "universidade" in t || "curso" in t || "escola" in t ||
            "colegio" in t || "graduacao" in t || "pos " in t || "estudo" in t || "unip" in t ||
            "estacio" in t || "anhanguera" in t || "puc" in t || "fiap" in t || "alura" in t ||
            "udemy" in t || "rocketseat" in t || "ingles" in t -> BrandKind.EDUCATION
        "gasolina" in t || "combustivel" in t || "posto" in t || "etanol" in t || "shell" in t || "ipiranga" in t -> BrandKind.FUEL
        "energia" in t || "luz" in t || "enel" in t || "cemig" in t || "cpfl" in t -> BrandKind.ENERGY
        "agua" in t || "sabesp" in t || "sanepar" in t -> BrandKind.WATER
        "academia" in t || "smartfit" in t || "smart fit" in t || "gym" in t || "treino" in t -> BrandKind.GYM
        "salario" in t || "renda" in t || "freela" in t || "pix" in t || "pagamento" in t -> BrandKind.SALARY
        "aluguel" in t || "condominio" in t || "casa" in t || "apto" in t -> BrandKind.HOME
        "mercado" in t || "supermercado" in t || "padaria" in t || "cafe" in t || "almoco" in t || "lanche" in t -> BrandKind.GROCERY
        else -> when (fallbackCategory) {
            Category.RENDA -> BrandKind.SALARY
            Category.MORADIA -> BrandKind.HOME
            Category.ALIMENTACAO -> BrandKind.GROCERY
            Category.TRANSPORTE -> BrandKind.FUEL
            Category.SAUDE -> BrandKind.GYM
            Category.ASSINATURAS -> BrandKind.INTERNET
            Category.FACULDADE -> BrandKind.EDUCATION
            else -> BrandKind.GENERIC
        }
    }
}

/**
 * Ícone SVG/vetorial limpo da marca ou categoria (sem caixinha/badge em volta).
 */
@Composable
fun ServiceIconBadge(
    title: String,
    category: Category? = null,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val brand = detectBrand(title, category)
    val accent = if (brand == BrandKind.GENERIC && category != null) category.color else brand.accent
    val monoColor = ConvxColors.TextPrimary
    val isDark = ConvxColors.IsDark
    val iconSize = size * 0.84f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when (brand) {
            // IA & Dev Tools
            BrandKind.ANTIGRAVITY -> AntigravityVector(modifier = Modifier.size(iconSize))
            BrandKind.CLAUDE -> ClaudeVector(color = brand.accent, modifier = Modifier.size(iconSize))
            BrandKind.OPENCODE -> OpenCodeVector(color = monoColor, isDark = isDark, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.GEMINI -> GeminiVector(modifier = Modifier.size(iconSize))
            BrandKind.OPENAI -> OpenAiVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.96f))
            BrandKind.CURSOR -> CursorVector(color = monoColor, isDark = isDark, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.COPILOT -> CopilotVector(color = monoColor, modifier = Modifier.size(iconSize * 0.96f))
            BrandKind.PERPLEXITY -> PerplexityVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.DEEPSEEK -> DeepSeekVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.96f))
            BrandKind.GROK -> GrokVector(color = monoColor, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.MIDJOURNEY -> MidjourneyVector(color = monoColor, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.LOVABLE -> LovableVector(modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.WINDSURF -> WindsurfVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.REPLIT -> ReplitVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.VERCEL -> VercelVector(color = monoColor, modifier = Modifier.size(iconSize * 0.88f))

            // Streaming, Apps & Bancos
            BrandKind.SPOTIFY -> SpotifyVector(modifier = Modifier.size(iconSize))
            BrandKind.YOUTUBE -> YouTubeVector(color = brand.accent, modifier = Modifier.size(iconSize))
            BrandKind.NETFLIX -> BrandMonogram("N", brand.accent, size)
            BrandKind.DISNEY -> BrandMonogram("D+", Color(0xFF2563EB), size)
            BrandKind.PRIME -> PrimeVector(color = brand.accent, modifier = Modifier.size(iconSize))
            BrandKind.APPLE -> AppleVector(color = monoColor, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.MAX -> BrandMonogram("M", Color(0xFF2563EB), size)
            BrandKind.TWITCH -> TwitchVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.UBER -> BrandMonogram("U", monoColor, size)
            BrandKind.NINETY_NINE -> BrandMonogram("99", brand.accent, size)
            BrandKind.IFOOD -> IfoodVector(color = brand.accent, modifier = Modifier.size(iconSize))
            BrandKind.NUBANK -> BrandMonogram("Nu", Color(0xFF9333EA), size)
            BrandKind.INTER -> BrandMonogram("in", brand.accent, size)
            BrandKind.ITAU -> BrandMonogram("it", brand.accent, size)
            BrandKind.MERCADO_PAGO -> BrandMonogram("MP", brand.accent, size)
            BrandKind.PICPAY -> BrandMonogram("P", brand.accent, size)
            BrandKind.C6 -> BrandMonogram("C6", monoColor, size)
            BrandKind.SANTANDER -> BrandMonogram("S", brand.accent, size)
            BrandKind.BRADESCO -> BrandMonogram("Br", brand.accent, size)
            BrandKind.BB -> BrandMonogram("BB", brand.accent, size)
            BrandKind.CAIXA -> BrandMonogram("CX", brand.accent, size)
            BrandKind.BTG -> BrandMonogram("BTG", brand.accent, size)
            BrandKind.XP -> BrandMonogram("XP", brand.accent, size)
            BrandKind.SHOPEE -> BrandMonogram("S", brand.accent, size)
            BrandKind.STEAM -> SteamVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.PLAYSTATION -> BrandMonogram("PS", Color(0xFF2563EB), size)
            BrandKind.XBOX -> XboxVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.94f))
            BrandKind.GOOGLE -> BrandMonogram("G", brand.accent, size)

            // Categorias
            BrandKind.EDUCATION -> EducationVector(modifier = Modifier.size(iconSize * 0.96f))
            BrandKind.FUEL -> FuelVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.90f))
            BrandKind.ENERGY -> BoltVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.90f))
            BrandKind.WATER -> DropVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.88f))
            BrandKind.INTERNET -> WifiVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.GYM -> HeartVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.90f))
            BrandKind.SALARY -> DollarVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.92f))
            BrandKind.HOME -> HomeVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.90f))
            BrandKind.GROCERY -> BagVector(color = brand.accent, modifier = Modifier.size(iconSize * 0.90f))
            BrandKind.GENERIC -> TagVector(color = accent, modifier = Modifier.size(iconSize * 0.88f))
        }
    }
}

@Composable
private fun BrandMonogram(text: String, color: Color, badgeSize: Dp) {
    val sp = if (text.length == 1) (badgeSize.value * 0.60f).sp else (badgeSize.value * 0.46f).sp
    Text(
        text = text,
        fontSize = sp,
        fontWeight = FontWeight.Black,
        color = color,
        letterSpacing = (-0.5).sp
    )
}

// ---------------------------------------------------------------------------
// Vetores de IA & Dev Tools
// ---------------------------------------------------------------------------

/** Antigravity: arco ascendente em forma de "A" fluido com gradiente Google */
@Composable
private fun AntigravityVector(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF4285F4),
                Color(0xFF34A853),
                Color(0xFFFBBC05),
                Color(0xFFEA4335)
            ),
            start = Offset(w * 0.10f, h * 0.85f),
            end = Offset(w * 0.90f, h * 0.15f)
        )
        val arch = Path().apply {
            moveTo(w * 0.18f, h * 0.82f)
            cubicTo(w * 0.30f, h * 0.22f, w * 0.70f, h * 0.22f, w * 0.82f, h * 0.82f)
            cubicTo(w * 0.68f, h * 0.64f, w * 0.32f, h * 0.64f, w * 0.18f, h * 0.82f)
            close()
        }
        drawPath(arch, brush = brush)
        // Brilho orbital superior característico
        drawPath(
            path = Path().apply {
                moveTo(w * 0.24f, h * 0.76f)
                cubicTo(w * 0.36f, h * 0.14f, w * 0.64f, h * 0.14f, w * 0.76f, h * 0.76f)
            },
            brush = brush,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Claude / Anthropic: starburst radial terracota (#D97757) */
@Composable
private fun ClaudeVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val rays = 12
        val innerR = w * 0.11f
        val strokeW = w * 0.085f

        drawCircle(color = color, radius = innerR * 1.15f, center = Offset(cx, cy))
        for (i in 0 until rays) {
            val angle = (i * (360.0 / rays) - 90.0) * PI / 180.0
            val outerR = if (i % 2 == 0) w * 0.44f else w * 0.34f
            val start = Offset(
                cx + (cos(angle) * innerR).toFloat(),
                cy + (sin(angle) * innerR).toFloat()
            )
            val end = Offset(
                cx + (cos(angle) * outerR).toFloat(),
                cy + (sin(angle) * outerR).toFloat()
            )
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

/** OpenCode: bloco geométrico aninhado (marca oficial OpenCode) */
@Composable
private fun OpenCodeVector(color: Color, isDark: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.13f
        // Moldura externa geométrica
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.76f, h * 0.76f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = strokeW, join = StrokeJoin.Miter)
        )
        // Bloco interno inferior característico do OpenCode
        drawRoundRect(
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            topLeft = Offset(w * 0.31f, h * 0.44f),
            size = Size(w * 0.38f, h * 0.27f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

/** Gemini: estrela de 4 pontas côncava com gradiente azul-violeta-ciano */
@Composable
private fun GeminiVector(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF4285F4),
                Color(0xFF8B5CF6),
                Color(0xFF38BDF8)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val star = Path().apply {
            moveTo(cx, h * 0.06f)
            quadraticTo(cx, cy, w * 0.94f, cy)
            quadraticTo(cx, cy, cx, h * 0.94f)
            quadraticTo(cx, cy, w * 0.06f, cy)
            quadraticTo(cx, cy, cx, h * 0.06f)
            close()
        }
        drawPath(star, brush = brush)
    }
}

/** OpenAI / ChatGPT: nó hexagonal com 6 pétalas entrelaçadas */
@Composable
private fun OpenAiVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val orbitR = w * 0.21f
        val petalR = w * 0.185f
        val stroke = Stroke(width = w * 0.075f)
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            val px = cx + (cos(angle) * orbitR).toFloat()
            val py = cy + (sin(angle) * orbitR).toFloat()
            drawCircle(color = color, radius = petalR, center = Offset(px, py), style = stroke)
        }
    }
}

/** Cursor: cubo isométrico 3D com faceta de ponteiro */
@Composable
private fun CursorVector(color: Color, isDark: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val top = Offset(w * 0.50f, h * 0.08f)
        val rightTop = Offset(w * 0.86f, h * 0.29f)
        val rightBot = Offset(w * 0.86f, h * 0.71f)
        val bot = Offset(w * 0.50f, h * 0.92f)
        val leftBot = Offset(w * 0.14f, h * 0.71f)
        val leftTop = Offset(w * 0.14f, h * 0.29f)
        val center = Offset(w * 0.50f, h * 0.50f)

        // Face direita (mais clara/escura conforme tema)
        drawPath(Path().apply {
            moveTo(top.x, top.y)
            lineTo(rightTop.x, rightTop.y)
            lineTo(rightBot.x, rightBot.y)
            lineTo(bot.x, bot.y)
            lineTo(center.x, center.y)
            close()
        }, color = color.copy(alpha = if (isDark) 0.92f else 0.88f))

        // Face esquerda (sombreada)
        drawPath(Path().apply {
            moveTo(top.x, top.y)
            lineTo(leftTop.x, leftTop.y)
            lineTo(leftBot.x, leftBot.y)
            lineTo(bot.x, bot.y)
            lineTo(center.x, center.y)
            close()
        }, color = color.copy(alpha = if (isDark) 0.42f else 0.46f))

        // Contorno geométrico nítido
        val hex = Path().apply {
            moveTo(top.x, top.y)
            lineTo(rightTop.x, rightTop.y)
            lineTo(rightBot.x, rightBot.y)
            lineTo(bot.x, bot.y)
            lineTo(leftBot.x, leftBot.y)
            lineTo(leftTop.x, leftTop.y)
            close()
        }
        drawPath(hex, color = color, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
    }
}

/** GitHub Copilot: visor arredondado com olhos luminosos */
@Composable
private fun CopilotVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Capacete / visor
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.26f),
            size = Size(w * 0.76f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = s
        )
        // Ponte superior
        drawPath(Path().apply {
            moveTo(w * 0.26f, h * 0.26f)
            quadraticTo(w * 0.50f, h * 0.10f, w * 0.74f, h * 0.26f)
        }, color = color, style = s)
        // Olhos do Copilot
        drawLine(Color(0xFF38BDF8), Offset(w * 0.36f, h * 0.44f), Offset(w * 0.36f, h * 0.58f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
        drawLine(Color(0xFF38BDF8), Offset(w * 0.64f, h * 0.44f), Offset(w * 0.64f, h * 0.58f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
    }
}

/** Perplexity: prisma geométrico turquesa (#20B8CD) */
@Composable
private fun PerplexityVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Eixo central vertical
        drawLine(color, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.90f), strokeWidth = s.width, cap = StrokeCap.Round)
        // Caixa/prisma central
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.32f),
            size = Size(w * 0.64f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = s
        )
        // Diagonais do prisma
        drawLine(color, Offset(w * 0.24f, h * 0.16f), Offset(w * 0.50f, h * 0.36f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.16f), Offset(w * 0.50f, h * 0.36f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.24f, h * 0.84f), Offset(w * 0.50f, h * 0.64f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.84f), Offset(w * 0.50f, h * 0.64f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

/** DeepSeek: silhueta azul de baleia/onda estilizada (#4D6BFE) */
@Composable
private fun DeepSeekVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.60f)
            cubicTo(w * 0.14f, h * 0.24f, w * 0.66f, h * 0.20f, w * 0.84f, h * 0.46f)
            cubicTo(w * 0.90f, h * 0.56f, w * 0.82f, h * 0.76f, w * 0.52f, h * 0.78f)
            cubicTo(w * 0.30f, h * 0.78f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.60f)
            close()
        }
        drawPath(body, color = color)
        // Cauda estilizada
        drawPath(Path().apply {
            moveTo(w * 0.16f, h * 0.56f)
            lineTo(w * 0.06f, h * 0.36f)
            lineTo(w * 0.24f, h * 0.44f)
            close()
        }, color = color)
        // Olho branco
        drawCircle(Color.White, radius = w * 0.055f, center = Offset(w * 0.66f, h * 0.48f))
    }
}

/** Grok / xAI: anel orbital cortado por barra diagonal */
@Composable
private fun GrokVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = s)
        drawLine(
            color = color,
            start = Offset(w * 0.22f, h * 0.82f),
            end = Offset(w * 0.82f, h * 0.18f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }
}

/** Midjourney: barco à vela sobre onda */
@Composable
private fun MidjourneyVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Vela maior
        drawPath(Path().apply {
            moveTo(w * 0.46f, h * 0.16f)
            quadraticTo(w * 0.74f, h * 0.36f, w * 0.66f, h * 0.64f)
            lineTo(w * 0.44f, h * 0.64f)
            close()
        }, color = color, style = s)
        // Vela menor
        drawPath(Path().apply {
            moveTo(w * 0.36f, h * 0.30f)
            quadraticTo(w * 0.22f, h * 0.46f, w * 0.24f, h * 0.64f)
            lineTo(w * 0.38f, h * 0.64f)
            close()
        }, color = color, style = s)
        // Onda
        drawPath(Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            quadraticTo(w * 0.36f, h * 0.68f, w * 0.54f, h * 0.78f)
            quadraticTo(w * 0.72f, h * 0.88f, w * 0.88f, h * 0.74f)
        }, color = Color(0xFF6366F1), style = s)
    }
}

/** Lovable: coração preenchido com gradiente rosa-violeta-azul */
@Composable
private fun LovableVector(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFF5C87),
                Color(0xFFEC4899),
                Color(0xFF8B5CF6),
                Color(0xFF3B82F6)
            ),
            start = Offset(w * 0.15f, h * 0.15f),
            end = Offset(w * 0.85f, h * 0.88f)
        )
        val heart = Path().apply {
            moveTo(w * 0.50f, h * 0.86f)
            cubicTo(w * 0.10f, h * 0.58f, w * 0.10f, h * 0.20f, w * 0.34f, h * 0.20f)
            cubicTo(w * 0.44f, h * 0.20f, w * 0.50f, h * 0.28f, w * 0.50f, h * 0.34f)
            cubicTo(w * 0.50f, h * 0.28f, w * 0.56f, h * 0.20f, w * 0.66f, h * 0.20f)
            cubicTo(w * 0.90f, h * 0.20f, w * 0.90f, h * 0.58f, w * 0.50f, h * 0.86f)
            close()
        }
        drawPath(heart, brush = brush)
    }
}

/** Windsurf / Codeium: três curvas de vela em turquesa (#09B6A2) */
@Composable
private fun WindsurfVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.18f, h * 0.32f)
            quadraticTo(w * 0.50f, h * 0.16f, w * 0.82f, h * 0.34f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.14f, h * 0.54f)
            quadraticTo(w * 0.50f, h * 0.38f, w * 0.86f, h * 0.56f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.22f, h * 0.76f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.78f, h * 0.76f)
        }, color, style = s)
    }
}

/** Replit: 3 blocos em escada característicos (#F26207) */
@Composable
private fun ReplitVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val blockW = w * 0.36f
        val blockH = h * 0.24f
        val r = CornerRadius(w * 0.06f, w * 0.06f)
        drawRoundRect(color, Offset(w * 0.16f, h * 0.14f), Size(blockW, blockH), r)
        drawRoundRect(color, Offset(w * 0.48f, h * 0.38f), Size(blockW, blockH), r)
        drawRoundRect(color, Offset(w * 0.16f, h * 0.62f), Size(blockW, blockH), r)
    }
}

/** Vercel / v0: triângulo preenchido clássico */
@Composable
private fun VercelVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.90f, h * 0.84f)
            lineTo(w * 0.10f, h * 0.84f)
            close()
        }
        drawPath(tri, color = color)
    }
}

// ---------------------------------------------------------------------------
// Vetores de Streaming, Apps & Categorias
// ---------------------------------------------------------------------------

@Composable
private fun SpotifyVector(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val radius = size.minDimension / 2f
        val center = Offset(w / 2f, h / 2f)

        drawCircle(
            color = Color(0xFF1DB954),
            radius = radius,
            center = center
        )

        val waveColor = Color(0xFF0A0C10)
        val s1 = Stroke(width = h * 0.095f, cap = StrokeCap.Round)
        val s2 = Stroke(width = h * 0.082f, cap = StrokeCap.Round)
        val s3 = Stroke(width = h * 0.072f, cap = StrokeCap.Round)

        drawPath(Path().apply {
            moveTo(w * 0.22f, h * 0.37f)
            quadraticTo(w * 0.52f, h * 0.26f, w * 0.80f, h * 0.43f)
        }, waveColor, style = s1)

        drawPath(Path().apply {
            moveTo(w * 0.26f, h * 0.53f)
            quadraticTo(w * 0.52f, h * 0.44f, w * 0.75f, h * 0.58f)
        }, waveColor, style = s2)

        drawPath(Path().apply {
            moveTo(w * 0.30f, h * 0.68f)
            quadraticTo(w * 0.51f, h * 0.61f, w * 0.70f, h * 0.72f)
        }, waveColor, style = s3)
    }
}

@Composable
private fun YouTubeVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.04f, h * 0.18f),
            size = Size(w * 0.92f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
        )
        val play = Path().apply {
            moveTo(w * 0.41f, h * 0.35f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.41f, h * 0.65f)
            close()
        }
        drawPath(play, Color.White)
    }
}

@Composable
private fun PrimeVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val stroke = Stroke(width = h * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(w * 0.14f, h * 0.46f)
            quadraticTo(w * 0.50f, h * 0.82f, w * 0.84f, h * 0.48f)
        }, color, style = stroke)
        drawPath(Path().apply {
            moveTo(w * 0.72f, h * 0.44f)
            lineTo(w * 0.86f, h * 0.47f)
            lineTo(w * 0.81f, h * 0.62f)
        }, color, style = stroke)
    }
}

@Composable
private fun AppleVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawCircle(color, radius = w * 0.28f, center = Offset(w * 0.48f, h * 0.60f))
        drawPath(Path().apply {
            moveTo(w * 0.50f, h * 0.30f)
            quadraticTo(w * 0.56f, h * 0.10f, w * 0.70f, h * 0.14f)
            quadraticTo(w * 0.64f, h * 0.30f, w * 0.50f, h * 0.30f)
        }, color)
    }
}

@Composable
private fun TwitchVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.12f, h * 0.14f), Size(w * 0.76f, h * 0.64f), CornerRadius(w * 0.14f, w * 0.14f), style = s)
        drawLine(color, Offset(w * 0.40f, h * 0.34f), Offset(w * 0.40f, h * 0.54f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.62f, h * 0.34f), Offset(w * 0.62f, h * 0.54f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun IfoodVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = h * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(w * 0.16f, h * 0.54f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.82f, h * 0.46f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.70f, h * 0.44f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.82f, h * 0.58f)
        }, color, style = s)
    }
}

@Composable
private fun SteamVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        drawCircle(color, radius = w * 0.20f, center = Offset(w * 0.66f, h * 0.36f), style = s)
        drawCircle(color, radius = w * 0.14f, center = Offset(w * 0.34f, h * 0.68f), style = s)
        drawLine(color, Offset(w * 0.44f, h * 0.58f), Offset(w * 0.54f, h * 0.48f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

@Composable
private fun XboxVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawCircle(color, radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.08f))
        drawLine(color, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.72f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.28f, h * 0.72f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

/** Faculdade / Mensalidade / Estudos: capelo preenchido em gradiente roxo-índigo com pingente dourado */
@Composable
private fun EducationVector(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val capBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)),
            start = Offset(w * 0.10f, h * 0.16f),
            end = Offset(w * 0.90f, h * 0.65f)
        )
        // Base inferior do capelo
        val base = Path().apply {
            moveTo(w * 0.24f, h * 0.48f)
            lineTo(w * 0.24f, h * 0.68f)
            quadraticTo(w * 0.50f, h * 0.84f, w * 0.76f, h * 0.68f)
            lineTo(w * 0.76f, h * 0.48f)
            close()
        }
        drawPath(base, color = Color(0xFF5B21B6))
        // Aba superior em losango (gradiente vibrante)
        val top = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.94f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.62f)
            lineTo(w * 0.06f, h * 0.40f)
            close()
        }
        drawPath(top, brush = capBrush)
        // Pingente / cordão dourado na direita
        val tasselStroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(w * 0.50f, h * 0.39f)
            lineTo(w * 0.84f, h * 0.45f)
            lineTo(w * 0.84f, h * 0.72f)
        }, color = Color(0xFFFBBF24), style = tasselStroke)
        drawCircle(Color(0xFFF59E0B), radius = w * 0.065f, center = Offset(w * 0.84f, h * 0.76f))
    }
}

@Composable
private fun FuelVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val bodyBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            start = Offset(w * 0.12f, h * 0.12f),
            end = Offset(w * 0.68f, h * 0.88f)
        )
        // Base da bomba
        drawRoundRect(
            color = Color(0xFF0369A1),
            topLeft = Offset(w * 0.08f, h * 0.80f),
            size = Size(w * 0.54f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Corpo preenchido da bomba de combustível
        drawRoundRect(
            brush = bodyBrush,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.46f, h * 0.70f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )
        // Visor digital branco translúcido
        drawRoundRect(
            color = Color.White.copy(alpha = 0.90f),
            topLeft = Offset(w * 0.20f, h * 0.24f),
            size = Size(w * 0.30f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Detalhe de gota no corpo
        val drop = Path().apply {
            moveTo(w * 0.35f, h * 0.52f)
            cubicTo(w * 0.44f, h * 0.62f, w * 0.44f, h * 0.72f, w * 0.35f, h * 0.72f)
            cubicTo(w * 0.26f, h * 0.72f, w * 0.26f, h * 0.62f, w * 0.35f, h * 0.52f)
            close()
        }
        drawPath(drop, Color.White.copy(alpha = 0.88f))
        // Mangueira + bico lateral moderno
        val hoseStroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(w * 0.58f, h * 0.44f)
            lineTo(w * 0.68f, h * 0.44f)
            quadraticTo(w * 0.76f, h * 0.44f, w * 0.76f, h * 0.54f)
            lineTo(w * 0.76f, h * 0.72f)
            quadraticTo(w * 0.76f, h * 0.80f, w * 0.83f, h * 0.80f)
            quadraticTo(w * 0.90f, h * 0.80f, w * 0.90f, h * 0.70f)
            lineTo(w * 0.90f, h * 0.36f)
            lineTo(w * 0.76f, h * 0.22f)
        }, color = Color(0xFF0EA5E9), style = hoseStroke)
    }
}

@Composable
private fun BoltVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B)),
            start = Offset(w * 0.3f, h * 0.08f),
            end = Offset(w * 0.7f, h * 0.92f)
        )
        val p = Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.20f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.40f, h * 0.92f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(p, brush = brush)
    }
}

@Composable
private fun DropVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            start = Offset(w * 0.3f, h * 0.1f),
            end = Offset(w * 0.7f, h * 0.9f)
        )
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            cubicTo(w * 0.86f, h * 0.48f, w * 0.86f, h * 0.88f, w * 0.50f, h * 0.88f)
            cubicTo(w * 0.14f, h * 0.88f, w * 0.14f, h * 0.48f, w * 0.50f, h * 0.10f)
            close()
        }
        drawPath(p, brush = brush)
        // Brilho especular branco na gota
        drawPath(Path().apply {
            moveTo(w * 0.36f, h * 0.54f)
            quadraticTo(w * 0.30f, h * 0.68f, w * 0.42f, h * 0.76f)
        }, Color.White.copy(alpha = 0.75f), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
    }
}

@Composable
private fun WifiVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.12f, h * 0.36f)
            quadraticTo(w * 0.50f, h * 0.10f, w * 0.88f, h * 0.36f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.26f, h * 0.56f)
            quadraticTo(w * 0.50f, h * 0.38f, w * 0.74f, h * 0.56f)
        }, color, style = s)
        drawCircle(color, radius = w * 0.095f, center = Offset(w * 0.50f, h * 0.76f))
    }
}

@Composable
private fun HeartVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFF2DD4BF), Color(0xFF0D9488)),
            start = Offset(w * 0.2f, h * 0.15f),
            end = Offset(w * 0.8f, h * 0.85f)
        )
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.86f)
            cubicTo(w * 0.10f, h * 0.58f, w * 0.10f, h * 0.20f, w * 0.34f, h * 0.20f)
            cubicTo(w * 0.44f, h * 0.20f, w * 0.50f, h * 0.28f, w * 0.50f, h * 0.34f)
            cubicTo(w * 0.50f, h * 0.28f, w * 0.56f, h * 0.20f, w * 0.66f, h * 0.20f)
            cubicTo(w * 0.90f, h * 0.20f, w * 0.90f, h * 0.58f, w * 0.50f, h * 0.86f)
            close()
        }
        drawPath(p, brush = brush)
    }
}

/** Dinheiro / Salário: moeda esmeralda preenchida com aro interno e cifrão branco */
@Composable
private fun DollarVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val radius = size.minDimension / 2f
        val center = Offset(w / 2f, h / 2f)
        val coinBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF34D399), Color(0xFF10B981), Color(0xFF059669)),
            start = Offset(w * 0.15f, h * 0.10f),
            end = Offset(w * 0.85f, h * 0.90f)
        )
        drawCircle(brush = coinBrush, radius = radius, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = radius * 0.82f,
            center = center,
            style = Stroke(width = w * 0.045f)
        )
        val s = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(Color.White, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), strokeWidth = s.width * 0.9f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.64f, h * 0.36f)
            cubicTo(w * 0.64f, h * 0.27f, w * 0.36f, h * 0.27f, w * 0.36f, h * 0.39f)
            cubicTo(w * 0.36f, h * 0.50f, w * 0.64f, h * 0.50f, w * 0.64f, h * 0.61f)
            cubicTo(w * 0.64f, h * 0.73f, w * 0.36f, h * 0.73f, w * 0.36f, h * 0.64f)
        }, Color.White, style = s)
    }
}

/** Moradia / Aluguel: casa preenchida moderna com telhado e porta branca */
@Composable
private fun HomeVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF2563EB)),
            start = Offset(w * 0.2f, h * 0.15f),
            end = Offset(w * 0.8f, h * 0.88f)
        )
        // Corpo da casa preenchido
        val house = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.84f)
            lineTo(w * 0.22f, h * 0.84f)
            lineTo(w * 0.22f, h * 0.48f)
            lineTo(w * 0.12f, h * 0.48f)
            close()
        }
        drawPath(house, brush = brush)
        // Porta arredondada branca
        drawRoundRect(
            color = Color.White.copy(alpha = 0.92f),
            topLeft = Offset(w * 0.41f, h * 0.56f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
    }
}

/** Mercado / Alimentação: sacola preenchida âmbar-laranja */
@Composable
private fun BagVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFBBF24), Color(0xFFEA580C)),
            start = Offset(w * 0.2f, h * 0.25f),
            end = Offset(w * 0.8f, h * 0.88f)
        )
        val handleStroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.34f, h * 0.34f)
            cubicTo(w * 0.34f, h * 0.12f, w * 0.66f, h * 0.12f, w * 0.66f, h * 0.34f)
        }, Color(0xFFF59E0B), style = handleStroke)
        drawRoundRect(
            brush = brush,
            topLeft = Offset(w * 0.16f, h * 0.32f),
            size = Size(w * 0.68f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.46f))
        drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.46f))
    }
}

/** Outros / Genérico: etiqueta preenchida moderna */
@Composable
private fun TagVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val tag = Path().apply {
            moveTo(w * 0.20f, h * 0.20f)
            lineTo(w * 0.54f, h * 0.20f)
            lineTo(w * 0.86f, h * 0.52f)
            lineTo(w * 0.52f, h * 0.86f)
            lineTo(w * 0.20f, h * 0.54f)
            close()
        }
        drawPath(tag, color = color)
        drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.37f, h * 0.37f))
    }
}
