package app.pixelpigeon.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.pixelpigeon.R
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

private val AirmailRed = Color(0xFFC9432B)
private val AirmailBlue = Color(0xFF2C5698)

/** The slanted red and blue edge of an airmail envelope. */
@Composable
fun AirmailStripe(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val bar = 18.dp.toPx()
        val gap = 10.dp.toPx()
        val slant = size.height
        clipRect {
            var x = -slant
            var i = 0
            while (x < size.width + slant) {
                val path = Path().apply {
                    moveTo(x, size.height)
                    lineTo(x + slant, 0f)
                    lineTo(x + slant + bar, 0f)
                    lineTo(x + bar, size.height)
                    close()
                }
                drawPath(path, if (i % 2 == 0) AirmailRed else AirmailBlue)
                x += bar + gap
                i++
            }
        }
    }
}

/** A postage-stamp outline: a rectangle with half circles punched out along every edge. */
class StampShape(private val toothDp: Float = 5f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = toothDp * density.density
        val body = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val holes = Path()
        fun punch(x: Float, y: Float) = holes.addOval(Rect(x - r, y - r, x + r, y + r))
        fun along(length: Float, at: (Float) -> Unit) {
            val n = max(1, floor(length / (r * 3.2f)).roundToInt())
            val step = length / n
            for (i in 0..n) at(i * step)
        }
        along(size.width) { punch(it, 0f); punch(it, size.height) }
        along(size.height) { punch(0f, it); punch(size.width, it) }
        return Outline.Generic(Path.combine(PathOperation.Difference, body, holes))
    }
}

@Composable
fun PixelPigeon(modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(16f / 14f)) {
        val cell = floor(size.width / 16f)
        val left = (size.width - cell * 16) / 2
        PIGEON_GRID.forEachIndexed { y, row ->
            row.forEachIndexed { x, key ->
                val color = when (key) {
                    'X' -> Color(0xFF6474A3)
                    'W' -> Color(0xFFA9B6D6)
                    'G' -> Color(0xFF2F8F7A)
                    'O' -> Color(0xFFE0662F)
                    'K' -> Color(0xFF141A30)
                    else -> null
                }
                if (color != null) drawRect(color, Offset(left + x * cell, y * cell), Size(cell, cell))
            }
        }
    }
}

@Composable
fun IconAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(painterResource(icon), contentDescription = label)
    }
}

/** Standard page: back button, large title, scrolling body, readable width on big screens. */
@Composable
fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.padding(4.dp))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            (if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null) {
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, shape = RoundedCornerShape(12.dp)) {
        ButtonContent(text, icon)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    OutlinedButton(
        onClick,
        modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)),
    ) {
        ButtonContent(text, icon)
    }
}

@Composable
private fun ButtonContent(text: String, @DrawableRes icon: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text)
    }
}

/** The big home actions, drawn as postage stamps. */
@Composable
fun StampButton(title: String, hint: String, @DrawableRes icon: Int, container: Color, content: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = StampShape(), color = container, contentColor = content, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(hint, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(12.dp))
            Icon(painterResource(icon), null, Modifier.size(32.dp))
        }
    }
}
