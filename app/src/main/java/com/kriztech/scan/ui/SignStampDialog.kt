package com.kriztech.scan.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kriztech.scan.scan.OverlayPlacement
import com.kriztech.scan.scan.OverlayRenderer
import com.kriztech.scan.scan.PageOverlay
import com.kriztech.scan.scan.SignatureStore

private val INK_COLORS = listOf(
    "Black" to AndroidColor.parseColor("#0F172A"),
    "Blue" to AndroidColor.parseColor("#1D4ED8"),
    "Teal" to AndroidColor.parseColor("#00A896"),
    "Red" to AndroidColor.parseColor("#DC2626")
)

private val PRESET_STAMPS = listOf(
    "APPROVED" to AndroidColor.parseColor("#00A896"),
    "CONFIDENTIAL" to AndroidColor.parseColor("#DC2626"),
    "PAID" to AndroidColor.parseColor("#16A34A"),
    "VERIFIED" to AndroidColor.parseColor("#2563EB"),
    "DRAFT" to AndroidColor.parseColor("#64748B")
)

@Composable
fun SignStampDialog(
    hasExistingOverlays: Boolean,
    pageCount: Int,
    onApply: (PageOverlay, Boolean) -> Unit,
    onClearAll: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Signature, 1 = Stamp
    var placement by remember { mutableStateOf(OverlayPlacement.BOTTOM_RIGHT) }
    var applyToAll by remember { mutableStateOf(false) }

    // Signature state
    val strokes = remember { mutableStateListOf<MutableList<Pair<Float, Float>>>() }
    var strokeRevision by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var inkColor by remember { mutableIntStateOf(INK_COLORS[0].second) }
    val savedSignature = remember { SignatureStore.load(context) }

    // Stamp state
    var stampLabel by remember { mutableStateOf("APPROVED") }
    var stampColor by remember { mutableIntStateOf(PRESET_STAMPS[0].second) }
    var includeDate by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    "Sign & Stamp",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Signature") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Office Stamp") })
                }

                Spacer(Modifier.height(12.dp))

                if (selectedTab == 0) {
                    Text(
                        "Draw your signature below",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            .onSizeChanged { canvasSize = it }
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(canvasSize) {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            if (canvasSize.width > 0 && canvasSize.height > 0) {
                                                val nx = (pos.x / canvasSize.width).coerceIn(0f, 1f)
                                                val ny = (pos.y / canvasSize.height).coerceIn(0f, 1f)
                                                strokes.add(mutableListOf(nx to ny))
                                                strokeRevision++
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            if (canvasSize.width > 0 && canvasSize.height > 0 && strokes.isNotEmpty()) {
                                                val nx = (change.position.x / canvasSize.width).coerceIn(0f, 1f)
                                                val ny = (change.position.y / canvasSize.height).coerceIn(0f, 1f)
                                                strokes.last().add(nx to ny)
                                                strokeRevision++
                                            }
                                        }
                                    )
                                }
                        ) {
                            val rev = strokeRevision
                            if (rev < 0) return@Canvas
                            // Baseline guide
                            drawLine(
                                color = Color(0xFFE2E8F0),
                                start = Offset(24f, size.height * 0.78f),
                                end = Offset(size.width - 24f, size.height * 0.78f),
                                strokeWidth = 2f
                            )
                            val c = Color(inkColor)
                            for (stroke in strokes) {
                                if (stroke.size < 2) continue
                                val path = Path()
                                path.moveTo(stroke[0].first * size.width, stroke[0].second * size.height)
                                for (i in 1 until stroke.size) {
                                    path.lineTo(stroke[i].first * size.width, stroke[i].second * size.height)
                                }
                                drawPath(
                                    path = path,
                                    color = c,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        if (strokes.isEmpty()) {
                            Text(
                                "Sign here with your finger",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            INK_COLORS.forEach { (_, cInt) ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(cInt))
                                        .border(
                                            width = if (inkColor == cInt) 2.5.dp else 1.dp,
                                            color = if (inkColor == cInt) MaterialTheme.colorScheme.primary else Color.LightGray,
                                            shape = CircleShape
                                        )
                                        .clickable { inkColor = cInt }
                                )
                            }
                        }
                        Row {
                            if (savedSignature.isNotEmpty() && strokes.isEmpty()) {
                                TextButton(onClick = {
                                    strokes.clear()
                                    savedSignature.forEach { strokes.add(it.toMutableList()) }
                                    strokeRevision++
                                }) { Text("Load Saved") }
                            }
                            TextButton(onClick = {
                                strokes.clear()
                                strokeRevision++
                            }) { Text("Clear") }
                        }
                    }
                } else {
                    Text(
                        "Choose a preset or type custom stamp text",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PRESET_STAMPS) { (label, colorInt) ->
                            FilterChip(
                                selected = stampLabel.equals(label, ignoreCase = true),
                                onClick = {
                                    stampLabel = label
                                    stampColor = colorInt
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = stampLabel,
                        onValueChange = { stampLabel = it },
                        singleLine = true,
                        label = { Text("Stamp label") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include today's date", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = includeDate, onCheckedChange = { includeDate = it })
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Placement", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OverlayPlacement.entries) { pos ->
                        FilterChip(
                            selected = placement == pos,
                            onClick = { placement = pos },
                            label = { Text(pos.label) }
                        )
                    }
                }

                if (pageCount > 1) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Apply to all $pageCount pages", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasExistingOverlays) {
                        OutlinedButton(
                            onClick = { onClearAll(applyToAll) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (selectedTab == 0) {
                                val immutable = strokes.map { it.toList() }.filter { it.size >= 2 }
                                if (immutable.isNotEmpty()) {
                                    SignatureStore.save(context, immutable)
                                    onApply(
                                        PageOverlay.Signature(
                                            strokes = immutable,
                                            colorInt = inkColor,
                                            placement = placement
                                        ),
                                        applyToAll
                                    )
                                }
                            } else if (stampLabel.isNotBlank()) {
                                onApply(
                                    PageOverlay.Stamp(
                                        label = stampLabel.trim(),
                                        sublabel = if (includeDate) OverlayRenderer.todayStampDate() else "",
                                        colorInt = stampColor,
                                        placement = placement
                                    ),
                                    applyToAll
                                )
                            }
                        },
                        enabled = (selectedTab == 0 && strokes.any { it.size >= 2 }) ||
                            (selectedTab == 1 && stampLabel.isNotBlank()),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Place")
                    }
                }
            }
        }
    }
}
