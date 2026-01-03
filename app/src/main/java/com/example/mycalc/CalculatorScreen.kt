package com.example.mycalc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mycalc.ui.theme.DarkThemeSwitcherBg
import com.example.mycalc.ui.theme.DarkThemeSwitcherFg
import com.example.mycalc.ui.theme.LightThemeSwitcherBg
import com.example.mycalc.ui.theme.LightThemeSwitcherFg
import com.example.mycalc.ui.theme.MyCalcTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

// data class Coordinate is no longer needed for animation positioning


@Composable
fun CalculatorScreen(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    viewModel: CalculatorViewModel = viewModel(),
    drawerState: DrawerState,
    scope: CoroutineScope,
    onNavigateToSettings: () -> Unit
) {
    var showScientific by remember { mutableStateOf(false) }
    var isClearing by remember { mutableStateOf(false) }

    // Wave Animation State
    val waveAnimationProgress = remember { Animatable(0f) }
    var waveCenter by remember { mutableStateOf(Offset.Zero) }
    var containerOffset by remember { mutableStateOf(Offset.Zero) }

    fun triggerWave(offset: Offset) {
        waveCenter = offset - containerOffset
        scope.launch {
            waveAnimationProgress.snapTo(0f)
            waveAnimationProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
        }
    }

    val state = viewModel.state
    val colorScheme = MaterialTheme.colorScheme

    val displayTopPadding by animateDpAsState(
        targetValue = if (showScientific) 16.dp else 20.dp, 
        animationSpec = tween(durationMillis = 300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "displayAnimation"
    )

    val displayBottomPadding by animateDpAsState(
        targetValue = if (showScientific) 10.dp else 18.dp, 
        animationSpec = tween(durationMillis = 300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "displayAnimation"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeSwitcher(isDarkTheme = isDarkTheme, onThemeChange = { onThemeChange(!isDarkTheme) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "History",
                            tint = colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = { showScientific = !showScientific },
                        modifier = Modifier
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (showScientific) Icons.Default.Calculate else Icons.Default.Functions,
                            contentDescription = if (showScientific) "Standard Mode" else "Scientific Mode",
                            tint = if (showScientific) colorScheme.primary else colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Display
            Display(
                state = state,
                isClearing = isClearing,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = displayTopPadding, bottom = displayBottomPadding)
            )

            // Buttons
            val buttonFontSize = if (showScientific) 20.sp else 32.sp
            val arrangementSpacing = if (showScientific) 8.dp else 16.dp
            val columnWeight = if (showScientific) 4f else 3f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (showScientific) 3.4f else 2.8f)
                    .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                    .onGloballyPositioned { coords ->
                        containerOffset = coords.positionInRoot()
                    }
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (isDarkTheme) {
                                listOf(colorScheme.primary.copy(alpha = 0.2f), colorScheme.primary.copy(alpha = 0.6f))
                            } else {
                                listOf(colorScheme.primary.copy(alpha = 0.4f), colorScheme.primary)
                            }
                        )
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
                ) {
                    Column(
                        modifier = Modifier.weight(columnWeight),
                        verticalArrangement = Arrangement.spacedBy(arrangementSpacing)
                    ) {
                        // Top Row (AC, +/-, %, PI)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 30.dp,
                                        bottomStart = 30.dp,
                                        topEnd = 10.dp,
                                        bottomEnd = 10.dp
                                    )
                                )
                                .background(colorScheme.secondary),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ActionButton(
                                text = "AC",
                                onClick = { offset ->
                                    triggerWave(offset)
                                    scope.launch { 
                                        isClearing = true 
                                        delay(300) 
                                        viewModel.onAction("AC")
                                        isClearing = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                fontSize = buttonFontSize
                            )
                            ActionButton(
                                text = "+/-",
                                onClick = { offset ->
                                    triggerWave(offset)
                                    viewModel.onAction("+/-") 
                                },
                                modifier = Modifier.weight(1f),
                                fontSize = buttonFontSize
                            )
                            ActionButton(
                                text = "%",
                                onClick = { offset ->
                                    triggerWave(offset)
                                    viewModel.onAction("%") 
                                },
                                modifier = Modifier.weight(1f),
                                fontSize = buttonFontSize
                            )
                            AnimatedVisibility(
                                visible = showScientific,
                                enter = fadeIn(animationSpec = tween(300)),
                                exit = fadeOut(animationSpec = tween(300)),
                                modifier = Modifier.weight(1f)
                            ) {
                                ActionButton(
                                    text = "π",
                                    onClick = { offset ->
                                        triggerWave(offset)
                                        viewModel.onAction("π")
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    fontSize = buttonFontSize
                                )
                            }
                        }

                        // Scientific Rows
                        AnimatedVisibility(
                            visible = showScientific,
                            enter = fadeIn(animationSpec = tween(300, delayMillis = 100)),
                            exit = fadeOut(animationSpec = tween(150)),
                            modifier = Modifier.weight(if (showScientific) 3f else 0.00001f)
                        ) {
                            // Assign Coords for Sci rows: Cols 0-3, Rows 1-3
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(arrangementSpacing)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
                                ) {
                                    listOf("MC", "M+", "M-", "MR").forEachIndexed { index, text ->
                                        CalculatorButton(
                                            text = text,
                                            onClick = { offset ->
                                                triggerWave(offset)
                                                viewModel.onAction(text)
                                            },
                                            modifier = Modifier.weight(1f),
                                            fontSize = 18.sp
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
                                ) {
                                    listOf("(", ")", "x²", "xʸ").forEachIndexed { index, text ->
                                        CalculatorButton(
                                            text = text,
                                            onClick = { offset ->
                                                triggerWave(offset)
                                                viewModel.onAction(text)
                                            },
                                            modifier = Modifier.weight(1f),
                                            fontSize = buttonFontSize
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
                                ) {
                                    listOf("sin", "cos", "tan", "log").forEachIndexed { index, text ->
                                        CalculatorButton(
                                            text = text,
                                            onClick = { offset ->
                                                triggerWave(offset)
                                                viewModel.onAction(text)
                                            },
                                            modifier = Modifier.weight(1f),
                                            fontSize = buttonFontSize
                                        )
                                    }
                                }
                            }
                        }

                        // Number Pad
                        // Base Grid starts at Row 4
                        NumberPad(
                            showScientific = showScientific,
                            viewModel = viewModel,
                            buttonFontSize = buttonFontSize,
                            arrangementSpacing = arrangementSpacing,
                            onTriggerWave = ::triggerWave,
                            modifier = Modifier.weight(4f)
                        )

                    }
                    // Operator Column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(
                                RoundedCornerShape(
                                    topStart = 10.dp,
                                    topEnd = 10.dp,
                                    bottomEnd = 30.dp,
                                    bottomStart = 30.dp
                                )
                            )
                            .background(colorScheme.secondary),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(arrangementSpacing)
                    ) {
                        val opsCol = 4
                        // Sci Ops
                        if(showScientific) {
                             listOf("1/x", "mod", "abs").forEachIndexed { index, text ->
                                 AnimatedVisibility(
                                    visible = true,
                                    modifier = Modifier.weight(1f),
                                    enter = fadeIn(animationSpec = tween(300, delayMillis = index * 50)),
                                 ) {
                                     ActionButton(
                                        text = text,
                                        onClick = { offset ->
                                            triggerWave(offset)
                                            viewModel.onAction(text)
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        fontSize = buttonFontSize
                                    )
                                 }
                             }
                        }
                        
                        // Standard Ops
                        listOf("÷", "×", "-", "+").forEachIndexed { index, text ->
                            ActionButton(
                                text = text,
                                onClick = { offset ->
                                    triggerWave(offset)
                                    viewModel.onAction(text)
                                },
                                modifier = Modifier.weight(1f),
                                fontSize = buttonFontSize
                            )
                        }
                        
                         Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(color = colorScheme.background),
                        ) {
                            ActionButton(
                                text = "=",
                                onClick = { offset ->
                                    triggerWave(offset)
                                    viewModel.onAction("=")
                                },
                                contentColor = colorScheme.tertiary,
                                fontSize = buttonFontSize
                            )
                        }
                    }
                }

                WaveAnimation(
                    waveCenter,
                    waveAnimationProgress.value
                )
            }
        }
    }
}

@Composable
fun WaveAnimation(center: Offset, progress: Float) {
    if (progress <= 0f || progress >= 1f) return
    
    val radius = 2000f * progress
    val alpha = 1f - progress
    val waveColor = com.example.mycalc.ui.theme.WaveColor

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = waveColor.copy(alpha = waveColor.alpha * alpha),
            radius = radius,
            center = center
        )
    }
}


@Composable
private fun NumberPad(
    showScientific: Boolean,
    viewModel: CalculatorViewModel,
    buttonFontSize: TextUnit,
    arrangementSpacing: androidx.compose.ui.unit.Dp,
    onTriggerWave: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val targetWeight = if (showScientific) 1f else 0.75f
    val numberWeight by animateFloatAsState(targetValue = targetWeight, animationSpec = tween(300), label = "numberWeight")
    
    val numbers = listOf("7", "8", "9", "4", "5", "6", "1", "2", "3")
    
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(arrangementSpacing)
    ) {
        numbers.chunked(3).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
            ) {
                row.forEachIndexed { colIndex, number ->
                    CalculatorButton(
                        text = number,
                        onClick = { offset ->
                            onTriggerWave(offset)
                            viewModel.onAction(number)
                        },
                        modifier = Modifier.weight(numberWeight),
                        fontSize = buttonFontSize
                    )
                }
                AnimatedVisibility(
                    visible = showScientific,
                    enter = fadeIn(animationSpec = tween(300, delayMillis = 100)),
                    exit = fadeOut(animationSpec = tween(150)),
                    modifier = Modifier.weight(1f)
                ) {
                    val scientificButton = when(rowIndex) {
                        0 -> "ln"
                        1 -> "e"
                        2 -> "√"
                        else -> ""
                    }
                    CalculatorButton(
                        text = scientificButton,
                        onClick = { offset ->
                             onTriggerWave(offset)
                             viewModel.onAction(scientificButton)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = buttonFontSize,
                        glow = true
                    )
                }
            }
        }
        // Bottom Row (0, ., del)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(arrangementSpacing)
        ) {
             CalculatorButton(
                text = ".",
                onClick = { offset ->
                    onTriggerWave(offset)
                    viewModel.onAction(".")
                },
                modifier = Modifier.weight(numberWeight),
                fontSize = buttonFontSize
            )
            CalculatorButton(
                text = "0",
                onClick = { offset ->
                    onTriggerWave(offset)
                    viewModel.onAction("0")
                },
                modifier = Modifier.weight(numberWeight),
                fontSize = buttonFontSize
            )

            // Del / Factorial
            if (showScientific) {
                CalculatorButton(
                    text = "!",
                    onClick = { offset ->
                        onTriggerWave(offset)
                        viewModel.onAction("!")
                    },
                    modifier = Modifier.weight(numberWeight),
                    fontSize = buttonFontSize,
                )
            } else {
                 CalculatorButton(
                    text = "⌫",
                    onClick = { offset ->
                        onTriggerWave(offset)
                        viewModel.onAction("⌫")
                    },
                    modifier = Modifier.weight(numberWeight),
                    fontSize = buttonFontSize
                )
            }
            
            AnimatedVisibility(
                visible = showScientific,
                enter = fadeIn(animationSpec = tween(300, delayMillis = 150)),
                exit = fadeOut(animationSpec = tween(150)),
                modifier = Modifier.weight(1f)
            ) {
                 CalculatorButton(
                    text = "⌫",
                    onClick = { offset ->
                        onTriggerWave(offset)
                        viewModel.onAction("⌫")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = buttonFontSize,
                    glow = true
                )
            }
        }
    }
}


@Composable
fun Display(
    state: CalculatorState,
    isClearing: Boolean, // Trigger animation
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    
    // AC Animation: Fly to Top Right (approx History icon)
    // Using simple offset animation.
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(isClearing) {
        if (isClearing) {
            // Fly up and right
            launch { offsetX.animateTo(200f, animationSpec = tween(300)) }
            launch { offsetY.animateTo(-400f, animationSpec = tween(300)) }
            launch { scale.animateTo(0.2f, animationSpec = tween(300)) }
            launch { alpha.animateTo(0f, animationSpec = tween(300)) }
        } else {
            // Reset instantly
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            scale.snapTo(1f)
            alpha.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Bottom
        ) {
            SelectionContainer {
                AutoSizingText(
                    text = state.expression,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.End
                    ),
                    maxLines = 2,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                 SelectionContainer {
                    AutoSizingText(
                        text = state.result,
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = colorScheme.onSurface.copy(alpha = alpha.value),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1,
                        modifier = Modifier
                            .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                            .scale(scale.value)
                    )
                }
            }
        }
    }
}


@Composable
fun ThemeSwitcher(isDarkTheme: Boolean, onThemeChange: (Boolean) -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isDarkTheme) DarkThemeSwitcherBg else LightThemeSwitcherBg)
            .padding(4.dp)
            .clickable { onThemeChange(!isDarkTheme) }
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (!isDarkTheme) LightThemeSwitcherFg else Color.Transparent)
                .padding(6.dp)
        ) {
            Icon(
                Icons.Default.WbSunny,
                contentDescription = "Light Theme",
                tint = if (isDarkTheme) colorScheme.onSecondary else colorScheme.onPrimary
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isDarkTheme) DarkThemeSwitcherFg else Color.Transparent)
                .padding(6.dp)
        ) {
            Icon(
                Icons.Default.NightsStay,
                contentDescription = "Dark Theme",
                tint = if (isDarkTheme) colorScheme.onPrimary else colorScheme.onSecondary
            )
        }
    }
}

@Composable
fun CalculatorButton(
    text: String,
    onClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 32.sp,
    glow: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.92f else 1f, label = "scale")

    var buttonCenter by remember { mutableStateOf(Offset.Zero) }
    val elevation by animateDpAsState(if (isPressed) 4.dp else if (glow) 8.dp else 2.dp, label = "elevation")
    
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            com.example.mycalc.ui.theme.ButtonGradientStart,
            com.example.mycalc.ui.theme.ButtonGradientEnd.copy(alpha = 0.8f),
            com.example.mycalc.ui.theme.ButtonGradientEnd
        )
    )

    Card(
        modifier = modifier
            .scale(scale)
            .fillMaxHeight()
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                buttonCenter = Offset(
                    position.x + coordinates.size.width / 2f,
                    position.y + coordinates.size.height / 2f
                )
            }
            .clickable(interactionSource = interactionSource, indication = null) { onClick(buttonCenter) },
        shape = CircleShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPressed) Color.Transparent else MaterialTheme.colorScheme.surface,
            contentColor = if (isPressed) Color.White else MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPressed) Modifier.background(gradientBrush) 
                    else Modifier.background(MaterialTheme.colorScheme.surface)
                )
                .then(
                    if (!isPressed) Modifier.background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.1f), Color.Transparent)
                        ),
                        alpha = 0.5f
                    ) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text, 
                fontSize = fontSize, 
                fontWeight = FontWeight.Bold,
                color = if (isPressed) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    onClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSecondary,
    fontSize: TextUnit = 32.sp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.92f else 1f, label = "scale")
    
    var buttonCenter by remember { mutableStateOf(Offset.Zero) }
    
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            com.example.mycalc.ui.theme.ActionGradientStart,
            com.example.mycalc.ui.theme.ActionGradientEnd.copy(alpha = 0.8f),
            com.example.mycalc.ui.theme.ActionGradientEnd
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .fillMaxSize() 
            .clip(CircleShape) 
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                buttonCenter = Offset(
                    position.x + coordinates.size.width / 2f,
                    position.y + coordinates.size.height / 2f
                )
            }
            .clickable(interactionSource = interactionSource, indication = null) { onClick(buttonCenter) }
            .then(
                if (isPressed) Modifier.background(gradientBrush) 
                else Modifier.background(Color.Transparent)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = if (isPressed) Color.White else contentColor
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CalculatorScreenPreview() {
    MyCalcTheme(darkTheme = false) {
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        CalculatorScreen(
            isDarkTheme = false,
            onThemeChange = { },
            drawerState = drawerState,
            scope = scope,
            onNavigateToSettings = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CalculatorScreenDarkPreview() {
    MyCalcTheme(darkTheme = true) {
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        CalculatorScreen(
            isDarkTheme = true,
            onThemeChange = { },
            drawerState = drawerState,
            scope = scope,
            onNavigateToSettings = {}
        )
    }
}

