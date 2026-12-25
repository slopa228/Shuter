package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.TacticalCornerBrackets
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBg

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPlayOffline: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val infinite = rememberInfiniteTransition(label = "auth_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_pulse"
    )
    val shimmer by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_shimmer"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        // Dramatic portrait pixel-art key art with slow Ken Burns drift & sparks
        AtmosphericBackdrop(
            imageRes = R.drawable.img_loading_bg,
            contentDescription = "Арена PixelStrike",
            scrimColors = listOf(
                VoidBg.copy(alpha = 0.56f),
                VoidBg.copy(alpha = 0.24f),
                VoidBg.copy(alpha = 0.62f),
                VoidBg.copy(alpha = 0.94f)
            ),
            emberCount = 30,
            amberAccentAlpha = 0.18f,
            cyanAccentAlpha = 0.10f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 28.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // --- TOP LOGO BLOCK ---
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(300)) + slideInVertically(
                    initialOffsetY = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.8f)
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 26.dp)
                ) {
                    Surface(
                        color = VoidBg.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.border(1.5.dp, AmberGold.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ZOMBIE SURVIVAL RPG",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "PIXELSTRIKE",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                            color = VoidBg.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.offset(x = 3.dp, y = 4.dp)
                        )
                        Text(
                            text = "PIXELSTRIKE",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                            color = AmberGold.copy(alpha = pulse),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.offset(y = 1.dp)
                        )
                        Text(
                            text = "PIXELSTRIKE",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Отбивайся от толп зомби, стреляющих скелетов и боссов. Играй онлайн с друзьями или без интернета!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // --- BOTTOM GLASS LOGIN DECK ---
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(320, delayMillis = 120)) + slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(dampingRatio = 0.82f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurface.copy(alpha = 0.86f))
                        .border(1.5.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                ) {
                    TacticalCornerBrackets(
                        color = AmberGold.copy(alpha = 0.78f),
                        cornerLengthPx = 22f,
                        strokeWidthPx = 3f,
                        modifier = Modifier.matchParentSize()
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FeatureChip(Icons.Default.Groups, "Онлайн", ElectricCyan, Modifier.weight(1f))
                            FeatureChip(Icons.Default.SportsEsports, "Боссы", AmberGold, Modifier.weight(1f))
                            FeatureChip(Icons.Default.Shield, "Облако", EmeraldHp, Modifier.weight(1f))
                        }

                        // Glowing beveled Google Sign-In CTA
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFFF6C453), AmberGold, Color(0xFFB7791F))
                                    )
                                )
                                .border(
                                    2.dp,
                                    Color(0xFFFEF08A).copy(alpha = 0.72f + pulse * 0.28f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = !isLoading) {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { detail ->
                                            isLoading = false
                                            errorMessage = if (detail != null) {
                                                "Вход отменён ($detail). Если окно закрылось сразу после выбора аккаунта — проверьте SHA-1 ключа и google-services.json в Firebase."
                                            } else {
                                                "Вход отменён. Если не заходит после выбора аккаунта — проверьте SHA-1 и google-services.json."
                                            }
                                        }
                                    )
                                }
                                .testTag("google_sign_in_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.26f),
                                    topLeft = Offset(0f, 0f),
                                    size = Size(size.width, 4f)
                                )
                                if (!isLoading) {
                                    val sx = size.width * shimmer
                                    val band = Path().apply {
                                        moveTo(sx - 40f, 0f)
                                        lineTo(sx + 18f, 0f)
                                        lineTo(sx - 18f, size.height)
                                        lineTo(sx - 76f, size.height)
                                        close()
                                    }
                                    drawPath(path = band, color = Color.White.copy(alpha = 0.22f))
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = VoidBg,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "ВХОД...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VoidBg,
                                        fontWeight = FontWeight.Black
                                    )
                                } else {
                                    Text(
                                        "ВОЙТИ ЧЕРЕЗ GOOGLE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VoidBg,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.7.sp
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onPlayOffline,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SlateRaised.copy(alpha = 0.78f),
                                contentColor = ElectricCyan
                            ),
                            border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("offline_play_button")
                        ) {
                            Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ИГРАТЬ БЕЗ ИНТЕРНЕТА (ОФЛАЙН)", style = MaterialTheme.typography.labelLarge)
                        }

                        if (errorMessage != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VoidBg.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
            .padding(vertical = 9.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = Color.White,
            maxLines = 1
        )
    }
}
