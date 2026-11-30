package com.logix.optiflow.presentation.staff.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavController
import com.logix.optiflow.R
import com.logix.optiflow.data.demo.ProductionStage
import com.logix.optiflow.presentation.navigation.Routes
import com.logix.optiflow.presentation.patient.components.image
import com.logix.optiflow.presentation.shared.components.Divider
import com.logix.optiflow.presentation.shared.components.HSpace
import com.logix.optiflow.presentation.shared.components.LIcon
import com.logix.optiflow.presentation.shared.components.StaffBackTopBar
import com.logix.optiflow.presentation.shared.components.Txt
import com.logix.optiflow.presentation.shared.components.VSpace
import com.logix.optiflow.presentation.shared.components.tap
import com.logix.optiflow.presentation.staff.FrameStockViewModel
import com.logix.optiflow.presentation.staff.InventoryViewModel
import com.logix.optiflow.presentation.staff.MOVEMENT_DAYS
import com.logix.optiflow.presentation.staff.NewFrameViewModel
import com.logix.optiflow.presentation.staff.ReplenishViewModel
import com.logix.optiflow.presentation.staff.StaffFeature
import com.logix.optiflow.presentation.staff.can
import com.logix.optiflow.presentation.staff.components.BarcodeScanner
import com.logix.optiflow.presentation.staff.components.StaffButton
import com.logix.optiflow.presentation.staff.components.StaffChip
import com.logix.optiflow.presentation.staff.components.StaffHero
import com.logix.optiflow.presentation.staff.components.StaffIconTile
import com.logix.optiflow.presentation.staff.components.StaffIndigoText
import com.logix.optiflow.presentation.staff.components.StaffInput
import com.logix.optiflow.presentation.staff.components.StaffLabel
import com.logix.optiflow.presentation.staff.components.StaffPill
import com.logix.optiflow.presentation.staff.components.StaffScreen
import com.logix.optiflow.presentation.staff.components.StaffSectionTitle
import com.logix.optiflow.presentation.staff.components.StaffSelect
import com.logix.optiflow.presentation.staff.components.StaffSoft
import com.logix.optiflow.presentation.staff.components.staffCard
import com.logix.optiflow.presentation.staff.components.staffViewModel
import com.logix.optiflow.presentation.staff.movementReason
import com.logix.optiflow.presentation.staff.movementTime
import com.logix.optiflow.presentation.staff.soles
import com.logix.optiflow.presentation.theme.Electric
import com.logix.optiflow.presentation.theme.ErrorBg
import com.logix.optiflow.presentation.theme.ErrorRed
import com.logix.optiflow.presentation.theme.Inter
import com.logix.optiflow.presentation.theme.Lavender
import com.logix.optiflow.presentation.theme.ScreenBg
import com.logix.optiflow.presentation.theme.Slate300
import com.logix.optiflow.presentation.theme.Slate400
import com.logix.optiflow.presentation.theme.Slate500
import com.logix.optiflow.presentation.theme.StaffAccent
import com.logix.optiflow.presentation.theme.StaffBorder
import com.logix.optiflow.presentation.theme.StaffChip
import com.logix.optiflow.presentation.theme.StaffGreen
import com.logix.optiflow.presentation.theme.StaffInk
import com.logix.optiflow.presentation.theme.White
import com.logix.optiflow.i18n.tr

private val ScanBg = Color(0xFF1F3A6D)
private val ScanPanel = Color(0xFF1E4383)

/** Los SKU del catálogo solo tienen letras, números y guiones; otros códigos (QR con enlaces, etc.) se ignoran. */
private val SKU_PATTERN = Regex("[A-Z0-9-]{1,100}")

private const val SAME_CODE_PAUSE_MS = 3_000L

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
fun ScannerScreen(nav: NavController) {
    com.logix.optiflow.presentation.shared.components.StatusBarIcons(lightIcons = true)
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf("") }
    var hasCamera by remember { mutableStateOf(hasCameraPermission(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    LaunchedEffect(Unit) { if (!hasCamera) permission.launch(Manifest.permission.CAMERA) }
    // Al volver del detalle la montura suele seguir frente a la cámara: ese mismo código se ignora unos segundos.
    var lastCode by rememberSaveable { mutableStateOf<String?>(null) }
    var resumedAt by remember { mutableLongStateOf(0L) }
    LifecycleResumeEffect(Unit) {
        resumedAt = SystemClock.elapsedRealtime()
        // Por si el permiso se dio desde Ajustes.
        hasCamera = hasCameraPermission(context)
        onPauseOrDispose {}
    }
    val onScanned: (String) -> Unit = { raw ->
        val sku = raw.uppercase()
        val repeated = sku == lastCode && SystemClock.elapsedRealtime() - resumedAt < SAME_CODE_PAUSE_MS
        if (SKU_PATTERN.matches(sku) && !repeated && nav.currentDestination?.route == Routes.S_SCANNER) {
            lastCode = sku
            nav.navigate(Routes.product(sku))
        }
    }
    Column(Modifier.fillMaxSize().background(ScanBg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            LIcon(R.drawable.lucide_ic_chevron_left, White, 24.dp, Modifier.tap { nav.popBackStack() })
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(tr(R.string.scanProduct), 14, color = White, family = Inter)
                Txt(tr(R.string.pointAtTheFrameSCode), 9, color = White.copy(alpha = 0.8f), family = Inter)
            }
            LIcon(R.drawable.lucide_ic_circle_question_mark, White, 22.dp)
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ScanPanel),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCamera) {
                BarcodeScanner(onCode = onScanned, modifier = Modifier.fillMaxSize())
            } else {
                Txt(
                    tr(R.string.tapHereToAllowCameraAccessOrEnable2),
                    12,
                    color = White,
                    family = Inter,
                    align = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter).padding(20.dp).tap { permission.launch(Manifest.permission.CAMERA) },
                )
            }
            Canvas(Modifier.size(width = 250.dp, height = 180.dp)) {
                val len = 34.dp.toPx()
                val stroke = 3.dp.toPx()
                val w = size.width
                val h = size.height
                listOf(
                    Offset(0f, 0f) to Pair(1f, 1f),
                    Offset(w, 0f) to Pair(-1f, 1f),
                    Offset(0f, h) to Pair(1f, -1f),
                    Offset(w, h) to Pair(-1f, -1f),
                ).forEach { (corner, dir) ->
                    drawLine(White, corner, Offset(corner.x + len * dir.first, corner.y), stroke, StrokeCap.Round)
                    drawLine(White, corner, Offset(corner.x, corner.y + len * dir.second), stroke, StrokeCap.Round)
                }
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Color(0x66FFFFFF), White, Color(0x66FFFFFF))),
                    start = Offset(0f, h / 2),
                    end = Offset(w, h / 2),
                    strokeWidth = 3.dp.toPx(),
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
            StaffInput(
                code,
                { code = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(100) },
                tr(R.string.skuEGRb5154Blk),
                icon = R.drawable.lucide_ic_pencil,
            )
            VSpace(12.dp)
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(if (code.isBlank()) StaffAccent.copy(alpha = 0.5f) else StaffAccent).tap {
                    if (code.isNotBlank()) nav.navigate(Routes.product(code.trim()))
                },
                contentAlignment = Alignment.Center,
            ) {
                Txt(tr(R.string.viewProduct), 15, weight = FontWeight.SemiBold, color = White, family = Inter)
            }
        }
    }
}

@Composable
fun ProductDetailScreen(nav: NavController) {
    val staff by staffViewModel().uiState.collectAsState()
    val vm: FrameStockViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    val role = staff.role
    LifecycleResumeEffect(staff.storeId) {
        vm.load(staff.storeId, withMovements = false)
        onPauseOrDispose {}
    }
    val frame = state.frame

    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(tr(R.string.productDetails), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(16.dp)
        if (frame == null) {
            Txt(if (state.isLoading) tr(R.string.loading) else state.errorMessage.orEmpty(), 12, color = Slate400, family = Inter)
            return@StaffScreen
        }
        Column(Modifier.fillMaxWidth().staffCard(radius = 20.dp, border = White).padding(12.dp)) {
            Image(
                painter = painterResource(frame.image),
                contentDescription = frame.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)),
            )
        }
        VSpace(16.dp)
        val quantity = frame.quantity ?: 0
        StaffPill(if (quantity == 0) tr(R.string.outOfStockAtYourOpticalStore) else tr(R.string.unitsAvailable, quantity))
        VSpace(12.dp)
        Txt(frame.name, 22, color = StaffInk, family = Inter)
        VSpace(6.dp)
        Txt(listOfNotNull(frame.sku, frame.color, frame.material).joinToString(" · "), 12, color = Slate400, family = Inter)
        VSpace(14.dp)
        Txt(soles(frame.price), 20, color = StaffInk, family = Inter)
        VSpace(18.dp)
        Column(Modifier.fillMaxWidth().staffCard(radius = 14.dp, background = Color(0xFFF7F9FF), border = Lavender)) {
            Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                InfoCell(tr(R.string.material), frame.material ?: "—", Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(Lavender))
                InfoCell(tr(R.string.shape), frame.shape ?: "—", Modifier.weight(1f))
            }
            Divider(Lavender)
            Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                InfoCell(tr(R.string.color), frame.color ?: "—", Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(Lavender))
                InfoCell(tr(R.string.minimumStock), frame.minimumStock?.toString() ?: "—", Modifier.weight(1f))
            }
        }
        if (state.editingPrice) {
            VSpace(18.dp)
            StaffLabel(tr(R.string.newPriceS))
            VSpace(8.dp)
            StaffInput(state.priceInput, vm::setPrice, "0.00", keyboardType = KeyboardType.Decimal)
            VSpace(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaffButton(tr(R.string.cancel), { vm.editPrice(false) }, background = White, contentColor = StaffInk, border = StaffBorder, modifier = Modifier.weight(1f))
                StaffButton(if (state.isSaving) tr(R.string.saving2) else tr(R.string.savePrice), { vm.savePrice() }, modifier = Modifier.weight(1f))
            }
        }
        state.message?.let {
            VSpace(12.dp)
            Txt(it, 12, color = StaffGreen, family = Inter)
        }
        state.errorMessage?.let {
            VSpace(12.dp)
            Txt(it, 12, color = ErrorRed, family = Inter)
        }
        VSpace(22.dp)
        val canStock = role.can(StaffFeature.INVENTORY)
        val canPrice = role.can(StaffFeature.CATALOG) && !state.editingPrice
        if (canStock || canPrice) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (canStock) {
                    StaffButton(
                        tr(R.string.viewStock),
                        { nav.navigate(Routes.stock(frame.sku)) },
                        background = White,
                        contentColor = StaffInk,
                        border = StaffBorder,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (canPrice) {
                    StaffButton(tr(R.string.changePrice), { vm.editPrice(true) }, background = White, contentColor = StaffInk, border = StaffBorder, modifier = Modifier.weight(1f))
                }
            }
            VSpace(12.dp)
        }
        if (role.can(StaffFeature.QUOTES)) StaffButton(tr(R.string.createQuotation), { nav.navigate(Routes.S_QUOTE) })
        VSpace(24.dp)
    }
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(14.dp)) {
        Txt(label, 9, color = StaffInk, family = Inter)
        VSpace(6.dp)
        Txt(value, 11, color = StaffInk, family = Inter)
    }
}

@Composable
fun StockManagementScreen(nav: NavController) {
    val staff by staffViewModel().uiState.collectAsState()
    val vm: FrameStockViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    LifecycleResumeEffect(staff.storeId) {
        vm.load(staff.storeId, withMovements = true)
        onPauseOrDispose {}
    }
    val frame = state.frame

    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(tr(R.string.detailsAndStockManagement), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(16.dp)
        if (frame == null) {
            Txt(if (state.isLoading) tr(R.string.loading) else state.errorMessage.orEmpty(), 12, color = Slate400, family = Inter)
            return@StaffScreen
        }
        val stock = frame.quantity ?: 0
        val minimum = frame.minimumStock
        val low = minimum != null && stock <= minimum
        StaffHero(radius = 20.dp, padding = PaddingValues(16.dp, 18.dp)) {
            Txt(tr(R.string.stockAt, staff.storeName.uppercase()), 8, color = Slate300, family = Inter, maxLines = 1)
            VSpace(14.dp)
            Txt(frame.name, 20, color = White, family = Inter)
            Txt(listOfNotNull(frame.color, frame.material, frame.shape).joinToString(" · "), 9, color = Slate300, family = Inter)
            VSpace(16.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(frame.image),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(width = 68.dp, height = 44.dp).clip(RoundedCornerShape(8.dp)),
                )
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    Txt("SKU", 7, color = Slate300, family = Inter)
                    Txt(frame.sku, 16, color = White, family = Inter)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Txt(tr(R.string.price), 7, color = Slate300, family = Inter)
                    Txt(soles(frame.price), 12, color = White, family = Inter)
                }
            }
        }
        VSpace(12.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StockStat(
                R.drawable.lucide_ic_box,
                if (low) ErrorBg else Color(0xFFEEF2FF),
                if (low) ErrorRed else StaffAccent,
                if (low) tr(R.string.low) else "OK",
                "$stock",
                if (low) ErrorRed else StaffInk,
                tr(R.string.currentStock),
                tr(R.string.unitsAtYourOpticalStore),
                Modifier.weight(1f),
            )
            StockStat(
                R.drawable.lucide_ic_file_text,
                Color(0xFFEEF2FF),
                StaffAccent,
                tr(R.string.minimum),
                minimum?.toString() ?: "—",
                StaffInk,
                tr(R.string.minimumStock),
                when {
                    minimum == null -> tr(R.string.setDuringTheFirstReplenishment)
                    low -> tr(R.string.moreUnitsNeededToClearTheAlert, minimum - stock + 1)
                    else -> tr(R.string.unitsAboveTheMinimum, stock - minimum)
                },
                Modifier.weight(1f),
            )
        }
        VSpace(24.dp)
        StaffSectionTitle(tr(R.string.movementsLast1Days, MOVEMENT_DAYS))
        VSpace(12.dp)
        if (state.movements.isEmpty()) {
            Txt(tr(R.string.noMovementsInThisPeriod), 12, color = Slate400, family = Inter)
        }
        state.movements.forEach { movement ->
            MovementRow(
                if (movement.isEntry) R.drawable.lucide_ic_box else R.drawable.lucide_ic_credit_card,
                movementReason(movement),
                movementTime(movement.createdAt),
                (if (movement.isEntry) "+" else "-") + "${movement.quantity} ud" + (if (movement.quantity == 1) "" else "s"),
                if (movement.isEntry) StaffGreen else ErrorRed,
            )
            VSpace(10.dp)
        }
        VSpace(16.dp)
        StaffButton(tr(R.string.recordReplenishment), { nav.navigate(Routes.movement(frame.sku)) }, R.drawable.lucide_ic_plus)
        VSpace(24.dp)
    }
}

@Composable
private fun StockStat(
    icon: Int,
    tileBg: Color,
    tint: Color,
    pill: String,
    value: String,
    valueColor: Color,
    title: String,
    subtitle: String,
    modifier: Modifier,
) {
    Column(modifier.staffCard().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StaffIconTile(icon, size = 32.dp, background = tileBg, tint = tint, radius = 10.dp)
            Spacer(Modifier.weight(1f))
            StaffPill(pill, size = 8)
        }
        VSpace(16.dp)
        Txt(value, 24, color = valueColor, family = Inter)
        Txt(title, 13, color = StaffInk, family = Inter)
        Txt(subtitle, 8, color = Slate400, family = Inter)
    }
}

@Composable
private fun MovementRow(icon: Int, title: String, subtitle: String, delta: String, color: Color) {
    Row(Modifier.fillMaxWidth().staffCard().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        StaffIconTile(icon, size = 32.dp, background = Color(0xFFEEF2FF), radius = 10.dp)
        HSpace(12.dp)
        Column(Modifier.weight(1f)) {
            Txt(title, 10, color = StaffInk, family = Inter)
            Txt(subtitle, 7, color = StaffInk, family = Inter)
        }
        Txt(delta, 11, color = color, family = Inter)
    }
}

@Composable
fun NewMovementScreen(nav: NavController) {
    val staff by staffViewModel().uiState.collectAsState()
    val vm: ReplenishViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(staff.storeId) { vm.load(staff.storeId) }
    LaunchedEffect(state.done) {
        if (state.done) {
            Toast.makeText(context, tr(R.string.replenishmentRecorded), Toast.LENGTH_SHORT).show()
            nav.popBackStack()
        }
    }
    val selected = state.selected
    val current = selected?.stock?.quantity ?: 0

    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(tr(R.string.stockReplenishment), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(24.dp)
        if (state.isLoading) {
            Txt(tr(R.string.loading), 12, color = Slate400, family = Inter)
            return@StaffScreen
        }
        Txt(tr(R.string.frame4), 13, color = StaffInk, family = Inter)
        VSpace(10.dp)
        StaffSelect(selected?.let { "${it.frame.name} · ${it.frame.sku}" } ?: tr(R.string.chooseAFrame), null, onClick = {
            val rows = state.rows
            if (rows.isNotEmpty()) {
                val index = rows.indexOfFirst { it.frame.sku == state.sku }
                vm.selectSku(rows[(index + 1) % rows.size].frame.sku)
            }
        })
        VSpace(22.dp)
        Txt(tr(R.string.supplier), 13, color = StaffInk, family = Inter)
        VSpace(10.dp)
        StaffSelect(state.supplier?.name ?: tr(R.string.noSuppliers), null, onClick = {
            val suppliers = state.suppliers
            if (suppliers.isNotEmpty()) {
                val index = suppliers.indexOfFirst { it.id == state.supplierId }
                vm.selectSupplier(suppliers[(index + 1) % suppliers.size].id)
            }
        })
        VSpace(22.dp)
        Txt(tr(R.string.unitsBeingAdded), 13, color = StaffInk, family = Inter)
        VSpace(10.dp)
        Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(StaffSoft).border(1.dp, Lavender, RoundedCornerShape(14.dp))) {
            Box(Modifier.width(48.dp).fillMaxHeight().tap { vm.changeQuantity(-1) }, contentAlignment = Alignment.Center) {
                Txt("−", 18, color = StaffAccent, family = Inter)
            }
            Box(Modifier.weight(1f).fillMaxHeight().background(White.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                Txt("${state.quantity}", 16, color = StaffInk, family = Inter)
            }
            Box(Modifier.width(48.dp).fillMaxHeight().tap { vm.changeQuantity(1) }, contentAlignment = Alignment.Center) {
                Txt("+", 18, color = StaffAccent, family = Inter)
            }
        }
        VSpace(22.dp)
        StaffLabel(tr(R.string.minimumStock), tr(R.string.optional))
        VSpace(8.dp)
        StaffInput(
            state.minimumInput,
            vm::setMinimum,
            selected?.stock?.let { tr(R.string.current, it.minimumStock) } ?: tr(R.string.value5ByDefault),
            keyboardType = KeyboardType.Number,
        )
        VSpace(18.dp)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(StaffSoft).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            StaffIconTile(R.drawable.lucide_ic_layout_grid, size = 36.dp, background = Lavender, tint = Electric, radius = 10.dp)
            HSpace(12.dp)
            Column {
                Txt(tr(R.string.resultingStockUnits, current + state.quantity), 11, color = StaffInk, family = Inter)
                Txt(tr(R.string.currentStockUnits, current), 9, color = StaffIndigoText, family = Inter)
            }
        }
        state.errorMessage?.let {
            VSpace(12.dp)
            Txt(it, 12, color = ErrorRed, family = Inter)
        }
        VSpace(32.dp)
        StaffButton(if (state.isSaving) tr(R.string.registering) else tr(R.string.recordReplenishment), { vm.submit() })
        VSpace(24.dp)
    }
}

@Composable
fun NewFrameScreen(nav: NavController) {
    val staff by staffViewModel().uiState.collectAsState()
    val vm: NewFrameViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(staff.storeId, staff.role) { vm.load(staff.storeId, staff.role.can(StaffFeature.INVENTORY)) }
    LaunchedEffect(state.createdSku) {
        val sku = state.createdSku ?: return@LaunchedEffect
        Toast.makeText(context, state.errorMessage ?: tr(R.string.frameRegistered), Toast.LENGTH_LONG).show()
        nav.navigate(Routes.product(sku)) { popUpTo(Routes.S_NEW_FRAME) { inclusive = true } }
    }

    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(tr(R.string.newFrame), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(20.dp)
        FrameField("SKU", state.sku, vm::setSku, tr(R.string.eGRb2140Blk))
        FrameField(tr(R.string.name), state.name, vm::setName, tr(R.string.eGRayBanWayfarer))
        FrameField(tr(R.string.material), state.material, vm::setMaterial, tr(R.string.eGAcetate), optional = true)
        FrameField(tr(R.string.shape), state.shape, vm::setShape, tr(R.string.eGSquare), optional = true)
        FrameField(tr(R.string.color), state.color, vm::setColor, tr(R.string.eGBlack), optional = true)
        FrameField(tr(R.string.priceS), state.price, vm::setPrice, "0.00", keyboardType = KeyboardType.Decimal)
        if (state.withStock) {
            VSpace(8.dp)
            Txt(tr(R.string.initialStockAtYourOpticalStore), 16, weight = FontWeight.Bold, color = StaffInk, family = Inter)
            VSpace(14.dp)
            FrameField(tr(R.string.units), state.quantity, vm::setQuantity, tr(R.string.value0ToEnterThemLater), optional = true, keyboardType = KeyboardType.Number)
            FrameField(tr(R.string.minimumStock), state.minimum, vm::setMinimum, tr(R.string.value5ByDefault), optional = true, keyboardType = KeyboardType.Number)
            Txt(tr(R.string.supplier), 13, color = StaffInk, family = Inter)
            VSpace(8.dp)
            StaffSelect(state.supplier?.name ?: tr(R.string.noSuppliers), null, onClick = vm::nextSupplier)
            VSpace(16.dp)
        }
        if (state.createdSku == null) {
            state.errorMessage?.let {
                Txt(it, 12, color = ErrorRed, family = Inter)
                VSpace(12.dp)
            }
        }
        VSpace(12.dp)
        StaffButton(if (state.isSaving) tr(R.string.registering) else tr(R.string.registerFrame), { vm.submit() })
        VSpace(24.dp)
    }
}

@Composable
private fun FrameField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    optional: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    StaffLabel(label, if (optional) tr(R.string.optional) else null)
    VSpace(8.dp)
    StaffInput(value, onChange, placeholder, keyboardType = keyboardType)
    VSpace(16.dp)
}

private class AlertUi(val kind: String, val title: String, val message: String, val action: String, val icon: Int, val route: String)

@Composable
fun AlertsScreen(nav: NavController) {
    val staff by staffViewModel().uiState.collectAsState()
    val vm: InventoryViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    LifecycleResumeEffect(staff.storeId) {
        vm.loadAlerts(staff.storeId)
        onPauseOrDispose {}
    }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val open = staff.productionOrders.filter { it.stage != ProductionStage.DELIVERED }
    val ready = open.count { it.stage == ProductionStage.READY_FOR_DELIVERY }
    val all =
        state.alerts.map { item ->
            AlertUi(
                tr(R.string.inventory),
                if (item.quantity == 0) tr(R.string.outOfStock) else tr(R.string.lowStock),
                tr(R.string.hasMinimum, item.name, item.quantity, if (item.quantity == 1) tr(R.string.singleUnit) else tr(R.string.unitsPlural), item.minimumStock),
                tr(R.string.replenish),
                R.drawable.lucide_ic_bell,
                Routes.stock(item.sku),
            )
        } +
            open.filter { it.needsAttention && it.id != null }.map { order ->
                AlertUi(tr(R.string.production), tr(R.string.delayedOrder), tr(R.string.orderPatientDue, order.code, order.patient, order.due), tr(R.string.viewWorkOrder), R.drawable.lucide_ic_clock, Routes.workOrder(order.id!!))
            } +
            listOfNotNull(
                AlertUi(
                    tr(R.string.production),
                    tr(R.string.readyOrders),
                    if (ready == 1) tr(R.string.value1OrderIsWaitingForPickup) else tr(R.string.ordersAreWaitingForPickup, ready),
                    tr(R.string.viewOrders),
                    R.drawable.lucide_ic_box,
                    Routes.production(ProductionStage.READY_FOR_DELIVERY.name),
                ).takeIf { ready > 0 },
            )
    val alerts =
        all.filter {
            when (filter) {
                1 -> it.kind == tr(R.string.inventory)
                2 -> it.kind == tr(R.string.production)
                else -> true
            }
        }
    StaffScreen(
        nav = nav,
        tab = null,
        showBottomBar = false,
        topBar = { StaffBackTopBar(tr(R.string.alerts), onBack = { nav.popBackStack() }) },
    ) {
        VSpace(20.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(tr(R.string.all), tr(R.string.inventory), tr(R.string.production)).forEachIndexed { index, label ->
                StaffChip(label, filter == index) { filter = index }
            }
        }
        VSpace(20.dp)
        StaffSectionTitle(tr(R.string.pending2, alerts.size))
        VSpace(12.dp)
        when {
            state.isLoading -> Txt(tr(R.string.loading), 12, color = Slate400, family = Inter)
            state.errorMessage != null -> Txt(state.errorMessage.orEmpty(), 12, color = Slate400, family = Inter)
            alerts.isEmpty() -> Txt(tr(R.string.noAlertsYet2), 12, color = Slate400, family = Inter)
        }
        alerts.forEach { alert ->
            Row(
                Modifier.fillMaxWidth().staffCard().tap { nav.navigate(alert.route) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StaffIconTile(alert.icon, size = 40.dp, background = StaffSoft, radius = 12.dp)
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    Txt(alert.title, 13, weight = FontWeight.Bold, color = StaffInk, family = Inter)
                    VSpace(2.dp)
                    Txt(alert.message, 11, color = Slate500, family = Inter)
                    VSpace(6.dp)
                    Txt(alert.action, 11, color = StaffAccent, family = Inter)
                }
                HSpace(8.dp)
                LIcon(R.drawable.lucide_ic_chevron_right, StaffInk, 18.dp)
            }
            VSpace(10.dp)
        }
        VSpace(24.dp)
    }
}
