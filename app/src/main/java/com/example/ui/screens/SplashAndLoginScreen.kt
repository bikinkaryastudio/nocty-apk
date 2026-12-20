package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.R
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.rememberSupportsAdaptiveBlur
import com.example.ui.theme.NoctyFontFamily
import com.example.ui.theme.NoctyPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private data class CollageCoverSpec(
    val artworkUrl: String,
    val fallbackGradient: List<Color>,
    val rotationDeg: Float,
    val sizeDp: Dp
)

private val TopLeftCollageCovers = listOf(
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music123/v4/2a/da/57/2ada5765-472f-3193-11a3-861db06da99d/cover.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF9AA0A6), Color(0xFF3E424B)),
        rotationDeg = 12f,
        sizeDp = 152.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/b5/92/bb/b592bb72-52e3-e756-9b26-9f56d08f47ab/16UMGIM67864.rgb.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFFD91E2A), Color(0xFF192965)),
        rotationDeg = -14f,
        sizeDp = 136.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/2b/b9/fe/2bb9fef5-d7f3-8345-25a9-db0e79fde4e4/20UMGIM11048.rgb.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF5D3A29), Color(0xFF1C1615)),
        rotationDeg = 15f,
        sizeDp = 122.dp
    )
)

private val TopRightCollageCovers = listOf(
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music126/v4/91/7c/2b/917c2ba3-c97c-2807-2c18-b7794ebe5310/190296846489.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFFCBBBA8), Color(0xFF2B2D36)),
        rotationDeg = 15f,
        sizeDp = 154.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/6f/18/10/6f1810e0-2d6a-a456-1362-de607c70408a/cover.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFFF3F4F8), Color(0xFF1A46FF)),
        rotationDeg = -8f,
        sizeDp = 136.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music122/v4/40/4d/56/404d56f7-c856-f376-fc65-6b31bfd7866a/197187303724.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFFFF8C24), Color(0xFF476926)),
        rotationDeg = -14f,
        sizeDp = 126.dp
    )
)

private val BottomRefractedCollageCovers = listOf(
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/92/9f/69/929f69f1-9977-3a44-d674-11f70c852d1b/24UMGIM36186.rgb.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF144B6E), Color(0xFF071B2E)),
        rotationDeg = -14f,
        sizeDp = 172.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music221/v4/6f/e3/09/6fe30938-89fb-e4ae-d67a-648746c26db1/196871668248.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFFE7DFD8), Color(0xFF7D5C46)),
        rotationDeg = 15f,
        sizeDp = 166.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music122/v4/62/93/13/6293132e-20ff-67ab-3d1f-96bb6797a6ba/196589564955.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF1F639D), Color(0xFF0B2C4D)),
        rotationDeg = 12f,
        sizeDp = 156.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music211/v4/59/10/66/591066ea-3c85-3dfe-ef82-ffdbbcdfc8b9/12UMGIM00033.rgb.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF83B8E0), Color(0xFF243B4A)),
        rotationDeg = -8f,
        sizeDp = 152.dp
    ),
    CollageCoverSpec(
        artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Music124/v4/0a/da/17/0ada17e2-255a-1ed8-0eb5-c3d717540d5b/20UMGIM33837.rgb.jpg/600x600bb.jpg",
        fallbackGradient = listOf(Color(0xFF1F4BFF), Color(0xFF0A1452)),
        rotationDeg = -14f,
        sizeDp = 156.dp
    )
)

/**
 * Minimalist Apple-style Splash: ONLY the white NOCTY wave mark with smooth fade-in on dark canvas.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "splashFade"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.90f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splashScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050507)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .alpha(alpha * 0.7f)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        )
        Image(
            painter = painterResource(id = R.drawable.img_nocty_wave_white),
            contentDescription = "NOCTY",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(116.dp)
                .alpha(alpha)
                .scale(scale)
        )
    }
}

@Composable
fun WelcomeAuthGateScreen(
    isLoading: Boolean,
    errorMessage: String?,
    currentLanguage: NoctyLanguage,
    onToggleLanguage: (NoctyLanguage) -> Unit,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onGuestSignIn: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    var showEmailDialog by remember { mutableStateOf(false) }
    val welcomeHazeState = remember { HazeState() }
    val supportsBlur = rememberSupportsAdaptiveBlur()
    val density = LocalDensity.current

    // ONLY the bottom Liquid Glass Sheet receives the bouncy "plung" bubble pop-up animation.
    val initialSlidePx = with(density) { 180.dp.toPx() }
    val sheetTranslateY = remember { Animatable(initialSlidePx) }
    val sheetScale = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        val bubbleSpring = spring<Float>(dampingRatio = 0.62f, stiffness = 340f)
        launch { sheetTranslateY.animateTo(0f, animationSpec = bubbleSpring) }
        launch { sheetScale.animateTo(1f, animationSpec = bubbleSpring) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0E10))
    ) {
        val screenHeight = maxHeight
        val isCompactHeight = screenHeight < 680.dp

        // Layer 1 (Instant, NO entrance animation): Atmospheric dark backdrop + real album collage + white NOCTY wave mark
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = welcomeHazeState)
                .background(Color(0xFF16181D))
        ) {
            // Atmospheric radial gradient (#16181D -> #0D0E10)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF242730),
                            Color(0xFF16181D),
                            Color(0xFF0D0E10)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.30f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }

            // Bottom album cover collage (peeks cleanly behind the frosted Liquid Glass sheet for live refraction)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 280.dp else 330.dp)
                    .align(Alignment.BottomCenter)
            ) {
                // Bottom-left upper (deep ocean blue)
                AlbumCollageTile(
                    spec = BottomRefractedCollageCovers[0],
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-22).dp, y = (-6).dp)
                )
                // Bottom-right upper (warm sunlit portrait)
                AlbumCollageTile(
                    spec = BottomRefractedCollageCovers[1],
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 26.dp, y = 24.dp)
                )
                // Bottom-left lower (ocean horizon)
                AlbumCollageTile(
                    spec = BottomRefractedCollageCovers[2],
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-18).dp, y = 26.dp)
                )
                // Bottom-right lower (electric cobalt silhouette)
                AlbumCollageTile(
                    spec = BottomRefractedCollageCovers[4],
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 24.dp, y = 28.dp)
                )
                // Bottom-center overlap (sky-blue portrait)
                AlbumCollageTile(
                    spec = BottomRefractedCollageCovers[3],
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = 6.dp, y = 34.dp)
                )
            }

            // Top-left tilted album cover cluster (instant frame 1)
            AlbumCollageTile(
                spec = TopLeftCollageCovers[2],
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-42).dp, y = 148.dp)
            )
            AlbumCollageTile(
                spec = TopLeftCollageCovers[0],
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-12).dp, y = (-26).dp)
            )
            AlbumCollageTile(
                spec = TopLeftCollageCovers[1],
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-24).dp, y = 52.dp)
            )

            // Top-right tilted album cover cluster (instant frame 1)
            AlbumCollageTile(
                spec = TopRightCollageCovers[0],
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 26.dp, y = (-16).dp)
            )
            AlbumCollageTile(
                spec = TopRightCollageCovers[1],
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 28.dp, y = 84.dp)
            )
            AlbumCollageTile(
                spec = TopRightCollageCovers[2],
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = 184.dp)
            )

            // Soft vignette scrim around center-top so white NOCTY wave logo pops crisply
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isCompactHeight) 118.dp else 156.dp)
                    .size(180.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF16181D).copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Crisp pure white NOCTY wave logo centered in the upper open area (instant from frame 1)
            Image(
                painter = painterResource(id = R.drawable.img_nocty_wave_white),
                contentDescription = "NOCTY",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (isCompactHeight) 118.dp else 154.dp)
                    .size(width = 104.dp, height = 74.dp)
                    .testTag("welcome_nocty_logo")
            )
        }

        // Layer 2: Top-Right Language Switcher (ID / EN) — instant, accessible, clear of collage
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF14161B).copy(alpha = 0.68f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                        val next = if (currentLanguage == NoctyLanguage.INDONESIAN) {
                            NoctyLanguage.ENGLISH
                        } else {
                            NoctyLanguage.INDONESIAN
                        }
                        onToggleLanguage(next)
                    }
                    .testTag("login_language_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = strings.appLanguageLabel,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = currentLanguage.code.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Layer 3: Liquid Glass Bottom Sheet with bouncy "plung" bubble pop-up animation
        val sheetShape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)
        val sheetGlassModifier = if (supportsBlur) {
            Modifier.hazeEffect(
                state = welcomeHazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xFF14161B),
                    tint = HazeTint(Color(0xFF14161B).copy(alpha = 0.72f)),
                    blurRadius = 20.dp,
                    noiseFactor = 0f
                )
            )
        } else {
            Modifier.background(Color(0xE814161B))
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .graphicsLayer {
                    translationY = sheetTranslateY.value
                    scaleX = sheetScale.value
                    scaleY = sheetScale.value
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .clip(sheetShape)
                .then(sheetGlassModifier)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.35f),
                        0.45f to Color.White.copy(alpha = 0.12f),
                        1.0f to Color.Transparent
                    ),
                    shape = sheetShape
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 14.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // iOS Grabber Pill
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 24.dp))

                // Title & concise subtitle inside glass sheet
                Text(
                    text = strings.loginHeadline,
                    fontFamily = NoctyFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.6).sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.loginSubtitle,
                    fontFamily = NoctyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NoctyPalette.ErrorRose.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, NoctyPalette.ErrorRose.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Primary CTA — Lanjutkan dengan Google (56.dp full capsule, white #FFFFFF + colorful Google G)
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isLoading,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF111215),
                        disabledContainerColor = Color.White.copy(alpha = 0.65f),
                        disabledContentColor = Color(0xFF111215).copy(alpha = 0.6f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 2.dp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    GoogleColoredGIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.continueWithGoogle,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = (-0.2).sp,
                        color = Color(0xFF111215)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Secondary CTA — Masuk dengan Email (56.dp full capsule, translucent dark glass + 1dp border)
                OutlinedButton(
                    onClick = {
                        onClearError()
                        showEmailDialog = true
                    },
                    enabled = !isLoading,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("email_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signInWithEmail,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = (-0.2).sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action — Masuk Mode Tamu
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(enabled = !isLoading, onClick = onGuestSignIn)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("guest_mode_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.continueAsGuest,
                        fontFamily = NoctyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
            }
        }
    }

    if (showEmailDialog) {
        EmailAuthDialog(
            onDismiss = { showEmailDialog = false },
            onSignIn = { email, pass ->
                showEmailDialog = false
                onEmailSignIn(email, pass)
            },
            onSignUp = { email, pass, name ->
                showEmailDialog = false
                onEmailSignUp(email, pass, name)
            }
        )
    }
}

@Composable
private fun AlbumCollageTile(
    spec: CollageCoverSpec,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(24.dp)
    val request = remember(context, spec.artworkUrl) {
        ImageRequest.Builder(context)
            .data(spec.artworkUrl)
            .size(256)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = modifier
            .rotate(spec.rotationDeg)
            .size(spec.sizeDp)
            .clip(shape)
            .background(Brush.linearGradient(spec.fallbackGradient))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), shape)
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Multi-color Google "G" mark rendered directly via Canvas strokes and arcs.
 */
@Composable
private fun GoogleColoredGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Top-right -> Top-left Red arc (#EA4335)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -142f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Left Yellow arc (#FBBC05)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 142f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Bottom Green arc (#34A853)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Right Blue arc (#4285F4)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -4f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Horizontal Blue bar of the G
        val midY = size.height * 0.50f
        val barPath = Path().apply {
            moveTo(size.width * 0.52f, midY)
            lineTo(size.width * 0.96f, midY)
        }
        drawPath(
            path = barPath,
            color = Color(0xFF4285F4),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailAuthDialog(
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit
) {
    val strings = LocalNoctyStrings.current
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF214161B),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isSignUp) strings.emailAuthTitleSignUp else strings.emailAuthTitleSignIn,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            if (isSignUp) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_display_name_input")
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    localError = null
                },
                label = { Text(strings.emailLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                },
                label = { Text(strings.passwordLabel) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )
            if (localError != null) {
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoctyPalette.ErrorRose
                )
            }
            TextButton(
                onClick = { isSignUp = !isSignUp },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(if (isSignUp) strings.switchToSignIn else strings.switchToSignUp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        val validEmail = email.contains("@") && email.contains(".")
                        if (!validEmail || password.length < 6) {
                            localError = strings.authErrorInvalidInput
                        } else if (isSignUp) {
                            onSignUp(email, password, displayName)
                        } else {
                            onSignIn(email, password)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_submit_button")
                ) {
                    Text(if (isSignUp) strings.submitSignUp else strings.submitSignIn)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
