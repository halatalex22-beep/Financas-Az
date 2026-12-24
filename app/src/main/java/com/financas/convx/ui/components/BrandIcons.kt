package com.financas.convx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.Category
import java.text.Normalizer

enum class BrandKind(val accent: Color, val bg: Color) {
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
    SHOPEE(Color(0xFFEE4D2D), Color(0xFFEE4D2D)),
    STEAM(Color(0xFF38BDF8), Color(0xFF1B2838)),
    PLAYSTATION(Color(0xFF2563EB), Color(0xFF003791)),
    XBOX(Color(0xFF22C55E), Color(0xFF107C10)),
    OPENAI(Color(0xFF10A37F), Color(0xFF10A37F)),
    GOOGLE(Color(0xFF4285F4), Color(0xFF4285F4)),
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
        "inter" in t -> BrandKind.INTER
        "itau" in t -> BrandKind.ITAU
        "mercado pago" in t || "mercado livre" in t || "meli" in t -> BrandKind.MERCADO_PAGO
        "picpay" in t -> BrandKind.PICPAY
        "shopee" in t -> BrandKind.SHOPEE
        "steam" in t -> BrandKind.STEAM
        "playstation" in t || "psn" in t || "ps plus" in t -> BrandKind.PLAYSTATION
        "xbox" in t || "game pass" in t || "gamepass" in t -> BrandKind.XBOX
        "chatgpt" in t || "openai" in t || "gpt" in t -> BrandKind.OPENAI
        "google" in t || "gemini" in t -> BrandKind.GOOGLE
        "gasolina" in t || "combustivel" in t || "posto" in t || "etanol" in t || "shell" in t || "ipiranga" in t -> BrandKind.FUEL
        "energia" in t || "luz" in t || "enel" in t || "cemig" in t || "cpfl" in t -> BrandKind.ENERGY
        "agua" in t || "sabesp" in t || "sanepar" in t -> BrandKind.WATER
        "internet" in t || "wi-fi" in t || "wifi" in t || "vivo" in t || "claro" in t || "tim" in t -> BrandKind.INTERNET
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
            else -> BrandKind.GENERIC
        }
    }
}

/**
 * Badge com ícone SVG/vetorial da marca ou categoria em estilo vidro translúcido.
 */
@Composable
fun ServiceIconBadge(
    title: String,
    category: Category? = null,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val brand = detectBrand(title, category)
    val accent = if (brand == BrandKind.GENERIC && category != null) category.color else brand.accent
    val bgTint = if (brand == BrandKind.GENERIC && category != null) category.color else brand.bg
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        bgTint.copy(alpha = 0.26f),
                        bgTint.copy(alpha = 0.12f)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                color = accent.copy(alpha = 0.36f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        when (brand) {
            BrandKind.SPOTIFY -> SpotifyVector(color = brand.accent, modifier = Modifier.size(size * 0.56f))
            BrandKind.YOUTUBE -> YouTubeVector(color = brand.accent, modifier = Modifier.size(size * 0.58f))
            BrandKind.NETFLIX -> BrandMonogram("N", brand.accent, size)
            BrandKind.DISNEY -> BrandMonogram("D+", Color(0xFF60A5FA), size)
            BrandKind.PRIME -> PrimeVector(color = brand.accent, modifier = Modifier.size(size * 0.56f))
            BrandKind.APPLE -> AppleVector(color = Color.White, modifier = Modifier.size(size * 0.52f))
            BrandKind.MAX -> BrandMonogram("M", Color(0xFF60A5FA), size)
            BrandKind.TWITCH -> TwitchVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.UBER -> BrandMonogram("U", Color.White, size)
            BrandKind.NINETY_NINE -> BrandMonogram("99", brand.accent, size)
            BrandKind.IFOOD -> IfoodVector(color = brand.accent, modifier = Modifier.size(size * 0.56f))
            BrandKind.NUBANK -> BrandMonogram("Nu", Color(0xFFC084FC), size)
            BrandKind.INTER -> BrandMonogram("in", brand.accent, size)
            BrandKind.ITAU -> BrandMonogram("it", brand.accent, size)
            BrandKind.MERCADO_PAGO -> BrandMonogram("MP", brand.accent, size)
            BrandKind.PICPAY -> BrandMonogram("P", brand.accent, size)
            BrandKind.SHOPEE -> BrandMonogram("S", brand.accent, size)
            BrandKind.STEAM -> SteamVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.PLAYSTATION -> BrandMonogram("PS", Color(0xFF60A5FA), size)
            BrandKind.XBOX -> XboxVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.OPENAI -> OpenAiVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.GOOGLE -> BrandMonogram("G", brand.accent, size)
            BrandKind.FUEL -> FuelVector(color = brand.accent, modifier = Modifier.size(size * 0.52f))
            BrandKind.ENERGY -> BoltVector(color = brand.accent, modifier = Modifier.size(size * 0.52f))
            BrandKind.WATER -> DropVector(color = brand.accent, modifier = Modifier.size(size * 0.50f))
            BrandKind.INTERNET -> WifiVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.GYM -> HeartVector(color = brand.accent, modifier = Modifier.size(size * 0.52f))
            BrandKind.SALARY -> DollarVector(color = brand.accent, modifier = Modifier.size(size * 0.54f))
            BrandKind.HOME -> HomeVector(color = brand.accent, modifier = Modifier.size(size * 0.52f))
            BrandKind.GROCERY -> BagVector(color = brand.accent, modifier = Modifier.size(size * 0.52f))
            BrandKind.GENERIC -> TagVector(color = accent, modifier = Modifier.size(size * 0.50f))
        }
    }
}

@Composable
private fun BrandMonogram(text: String, color: Color, badgeSize: Dp) {
    val sp = if (text.length == 1) (badgeSize.value * 0.44f).sp else (badgeSize.value * 0.34f).sp
    Text(
        text = text,
        fontSize = sp,
        fontWeight = FontWeight.Black,
        color = color,
        letterSpacing = (-0.5).sp
    )
}

@Composable
private fun SpotifyVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        // 3 ondas características do Spotify
        val s1 = Stroke(width = h * 0.13f, cap = StrokeCap.Round)
        val s2 = Stroke(width = h * 0.11f, cap = StrokeCap.Round)
        val s3 = Stroke(width = h * 0.095f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.12f, h * 0.30f)
            quadraticTo(w * 0.52f, h * 0.16f, w * 0.88f, h * 0.36f)
        }, color, style = s1)
        drawPath(Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            quadraticTo(w * 0.52f, h * 0.40f, w * 0.82f, h * 0.58f)
        }, color, style = s2)
        drawPath(Path().apply {
            moveTo(w * 0.24f, h * 0.74f)
            quadraticTo(w * 0.50f, h * 0.65f, w * 0.76f, h * 0.78f)
        }, color, style = s3)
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

@Composable
private fun OpenAiVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.09f)
        drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.34f), style = s)
        drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.36f, h * 0.60f), style = s)
        drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.64f, h * 0.60f), style = s)
    }
}

@Composable
private fun FuelVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.16f, h * 0.16f), Size(w * 0.46f, h * 0.70f), CornerRadius(w * 0.10f, w * 0.10f), style = s)
        drawLine(color, Offset(w * 0.24f, h * 0.42f), Offset(w * 0.54f, h * 0.42f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.62f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.70f)
            lineTo(w * 0.86f, h * 0.70f)
        }, color, style = s)
    }
}

@Composable
private fun BoltVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.56f, h * 0.10f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.90f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun DropVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.82f, h * 0.50f, w * 0.82f, h * 0.86f, w * 0.50f, h * 0.86f)
            cubicTo(w * 0.18f, h * 0.86f, w * 0.18f, h * 0.50f, w * 0.50f, h * 0.12f)
        }
        drawPath(p, color, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
    }
}

@Composable
private fun WifiVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.14f, h * 0.36f)
            quadraticTo(w * 0.50f, h * 0.12f, w * 0.86f, h * 0.36f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.28f, h * 0.56f)
            quadraticTo(w * 0.50f, h * 0.40f, w * 0.72f, h * 0.56f)
        }, color, style = s)
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.76f))
    }
}

@Composable
private fun HeartVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.82f)
            cubicTo(w * 0.14f, h * 0.58f, w * 0.14f, h * 0.24f, w * 0.36f, h * 0.24f)
            cubicTo(w * 0.45f, h * 0.24f, w * 0.50f, h * 0.32f, w * 0.50f, h * 0.36f)
            cubicTo(w * 0.50f, h * 0.32f, w * 0.55f, h * 0.24f, w * 0.64f, h * 0.24f)
            cubicTo(w * 0.86f, h * 0.24f, w * 0.86f, h * 0.58f, w * 0.50f, h * 0.82f)
        }
        drawPath(p, color, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
    }
}

@Composable
private fun DollarVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.88f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.68f, h * 0.30f)
            cubicTo(w * 0.68f, h * 0.20f, w * 0.32f, h * 0.20f, w * 0.32f, h * 0.36f)
            cubicTo(w * 0.32f, h * 0.50f, w * 0.68f, h * 0.50f, w * 0.68f, h * 0.64f)
            cubicTo(w * 0.68f, h * 0.80f, w * 0.32f, h * 0.80f, w * 0.32f, h * 0.70f)
        }, color, style = s)
    }
}

@Composable
private fun HomeVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.48f)
        }, color, style = s)
        drawPath(Path().apply {
            moveTo(w * 0.24f, h * 0.46f)
            lineTo(w * 0.24f, h * 0.82f)
            lineTo(w * 0.76f, h * 0.82f)
            lineTo(w * 0.76f, h * 0.46f)
        }, color, style = s)
    }
}

@Composable
private fun BagVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color, Offset(w * 0.18f, h * 0.32f), Size(w * 0.64f, h * 0.52f), CornerRadius(w * 0.12f, w * 0.12f), style = s)
        drawPath(Path().apply {
            moveTo(w * 0.36f, h * 0.32f)
            cubicTo(w * 0.36f, h * 0.14f, w * 0.64f, h * 0.14f, w * 0.64f, h * 0.32f)
        }, color, style = s)
    }
}

@Composable
private fun TagVector(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = s)
        drawCircle(color, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.50f))
    }
}
