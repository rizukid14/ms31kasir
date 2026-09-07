package com.mekarsari.kasir.ui.kasir

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekarsari.kasir.data.local.entity.Transaction
import com.mekarsari.kasir.data.local.entity.TransactionItem
import com.mekarsari.kasir.printer.BluetoothPrinterManager
import com.mekarsari.kasir.printer.ReceiptFormatter
import com.mekarsari.kasir.util.CurrencyUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentBottomSheet(
    viewModel: KasirViewModel,
    onDismiss: () -> Unit,
    onPaymentSuccess: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val currentCart by viewModel.cart.collectAsState()
    val initialTaxPercentage by viewModel.taxPercentage.collectAsState()
    val nomorMeja by viewModel.nomorMeja.collectAsState()
    val namaPelanggan by viewModel.namaPelanggan.collectAsState()

    var applyTax by remember { mutableStateOf(true) }

    val isTaxInputError = false

    val activeTaxPercent = if (applyTax) {
        if (initialTaxPercentage > 0.0) initialTaxPercentage else 10.0
    } else {
        0.0
    }

    val activeSubtotal = currentCart.sumOf { it.subtotal }
    val activeTaxAmount = (activeSubtotal * (activeTaxPercent / 100.0)).toLong()
    val activeTotal = activeSubtotal + activeTaxAmount

    val payAmount by viewModel.payAmount.collectAsState()
    val previousDpAmount by viewModel.previousDpAmount.collectAsState()
    val isDp = payAmount < activeTotal
    val kekurangan = if (isDp) activeTotal - payAmount else 0L
    val activeChange = if (!isDp) payAmount - activeTotal else 0L

    LaunchedEffect(activeTotal) {
        viewModel.setPayAmount(activeTotal)
    }

    val settingsMap by viewModel.settingsMap.collectAsState()

    val storeLogoUri = settingsMap["logo_uri"] ?: ""
    val storeName = settingsMap["nama_toko"]?.ifBlank { null } ?: "RM. Mekar Sari"
    val storeAddress = settingsMap["alamat_toko"]?.ifBlank { null } ?: "Jl. Gatot Subroto No. 31, Cilacap"
    val storeAddress2 = settingsMap["alamat_toko2"]?.ifBlank { null } ?: "HP  088 200 750 6424\nTelp. 0282 532487"
    val rHeader = settingsMap["receipt_header"]?.ifBlank { null } ?: "Selamat Datang!"
    val rFooter1 = settingsMap["receipt_footer1"]?.ifBlank { null } ?: "Terima Kasih!"
    val rFooter2 = settingsMap["receipt_footer2"]?.ifBlank { null } ?: "RM. Mekar Sari Cilacap"
    val rSpacingTop = settingsMap["receipt_spacing_top"]?.toIntOrNull() ?: 1
    val rSpacingBottom = settingsMap["receipt_spacing_bottom"]?.toIntOrNull() ?: 4

    val printerManager = remember { BluetoothPrinterManager(context) }
    val formatter = remember { ReceiptFormatter() }

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Pesanan", "Pratinjau & Bayar")
    val canCheckout = payAmount > 0L && currentCart.isNotEmpty() && !isTaxInputError && nomorMeja.isNotEmpty()

    var showPrintConfirmDialog by remember { mutableStateOf(false) }

    // Generate receipt text reactively so it exactly matches printed receipt
    val receiptStr = remember(settingsMap, currentCart, activeSubtotal, activeTaxPercent, activeTaxAmount, activeTotal, payAmount, activeChange, nomorMeja, namaPelanggan) {
        val dummyTxId = 0
        val dummyTx = Transaction(
            id = dummyTxId,
            total = activeTotal,
            bayar = payAmount,
            kembalian = activeChange,
            nomorMeja = if (nomorMeja.isBlank()) null else nomorMeja,
            namaPelanggan = if (namaPelanggan.isBlank()) null else namaPelanggan,
            createdAt = System.currentTimeMillis()
        )
        val dummyItems = currentCart.map { item ->
            TransactionItem(
                transactionId = dummyTxId,
                productId = item.product.id,
                namaProdukSnapshot = item.product.nama,
                hargaSaatItu = item.customHarga,
                qty = item.quantity,
                subtotal = item.subtotal,
                porsiCustom = item.customPortion
            )
        }
        val txWithItems = com.mekarsari.kasir.data.local.dao.TransactionWithItems(dummyTx, dummyItems)
        
        formatter.format(
            shopName = storeName,
            shopAddress = storeAddress,
            shopAddress2 = storeAddress2,
            transactionWithItems = txWithItems,
            customHeader = rHeader,
            customFooter1 = rFooter1,
            customFooter2 = rFooter2,
            spacingTop = rSpacingTop,
            spacingBottom = rSpacingBottom,
            showLogo = settingsMap["show_logo"]?.toBoolean() ?: true,
            showReceiptCode = settingsMap["show_receipt_code"]?.toBoolean() ?: false,
            showSeqNumber = settingsMap["show_seq_number"]?.toBoolean() ?: false,
            showUnitQty = settingsMap["show_unit_qty"]?.toBoolean() ?: false,
            showNomorMeja = settingsMap["show_nomor_meja"]?.toBoolean() ?: true,
            showReceiptNumber = settingsMap["show_receipt_number"]?.toBoolean() ?: true,
            showTotalQty = settingsMap["show_total_qty"]?.toBoolean() ?: false,
            showSignatureSection = settingsMap["show_signature_section"]?.toBoolean() ?: false,
            namaKasir = settingsMap["nama_kasir"] ?: "Kasir 1",
            namaPelanggan = namaPelanggan
        )
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )

    var handleDragTotal by remember { mutableStateOf(0f) }
    val dismissThresholdPx = 200f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            if (delta > 0) handleDragTotal += delta
                        },
                        onDragStopped = {
                            if (handleDragTotal >= dismissThresholdPx) {
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                }
                            }
                            handleDragTotal = 0f
                        },
                        onDragStarted = { handleDragTotal = 0f }
                    ),
                contentAlignment = Alignment.Center
            ) {
                BottomSheetDefaults.DragHandle()
            }
        },
        modifier = Modifier.fillMaxHeight(0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            selectedTab = index
                        },
                        text = { Text(title, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Detail Pesanan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = applyTax,
                                        onCheckedChange = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            applyTax = it
                                        }
                                    )
                                    Text("Pajak", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                if (currentCart.isNotEmpty()) {
                                    IconButton(onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        viewModel.clearCart()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Kosongkan",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Nama Tamu:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BasicTextField(
                                value = namaPelanggan,
                                onValueChange = { viewModel.setNamaPelanggan(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (namaPelanggan.isEmpty()) {
                                            Text(
                                                text = "Nama tamu (opsional)...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            if (currentCart.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Keranjang Kosong")
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(currentCart) { item ->
                                        CartItemRow(
                                            item = item,
                                            onIncrement = { viewModel.incrementQuantity(item) },
                                            onDecrement = { viewModel.decrementQuantity(item) },
                                            onEditPrice = { newPrice -> viewModel.updateItemPrice(item, newPrice) },
                                            onEditPortion = { portion -> viewModel.updateItemPortion(item, portion) }
                                        )
                                        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val titleMeja = if (nomorMeja.isNotEmpty()) "Nomor Meja: $nomorMeja" else "Nomor Meja:"
                                    Text(titleMeja, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    val tables = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "SR", "SRL", "BKS")
                                    val selectedTables = remember(nomorMeja) {
                                        nomorMeja.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                                    }
                                    val chunks = tables.chunked(7)
                                    chunks.forEach { chunk ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            chunk.forEach { tableNum ->
                                                val isSelected = selectedTables.contains(tableNum)
                                                val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

                                                Surface(
                                                    onClick = {
                                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                        val newSelected = if (isSelected) {
                                                            selectedTables - tableNum
                                                        } else {
                                                            selectedTables + tableNum
                                                        }
                                                        val ordered = tables.filter { it in newSelected }.joinToString(", ")
                                                        viewModel.setNomorMeja(ordered)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(36.dp),
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = containerColor,
                                                    contentColor = contentColor,
                                                    border = BorderStroke(1.dp, borderColor)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        Text(
                                                            text = tableNum,
                                                            fontWeight = FontWeight.Bold,
                                                            style = MaterialTheme.typography.bodySmall
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(7 - chunk.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Pratinjau Struk & Pembayaran",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Nama Tamu:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BasicTextField(
                                value = namaPelanggan,
                                onValueChange = { viewModel.setNamaPelanggan(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (namaPelanggan.isEmpty()) {
                                            Text(
                                                text = "Nama tamu (opsional)...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        ReceiptPreview(
                            receiptText = receiptStr,
                            logoUri = storeLogoUri,
                            showLogo = settingsMap["show_logo"]?.toBoolean() ?: true,
                            logoWidthChar = settingsMap["logo_width_char"]?.toIntOrNull()?.let { if (it > 0) it else 12 } ?: 12
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (previousDpAmount != null) {
                                    val prevDp = previousDpAmount!!
                                    val sisaKekurangan = maxOf(0L, activeTotal - prevDp)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Sebelumnya DP: ${CurrencyUtil.formatRupiah(prevDp)} (Kekurangan: ${CurrencyUtil.formatRupiah(sisaKekurangan)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = if (payAmount == 0L) "" else payAmount.toString(),
                                        onValueChange = {
                                            val parsed = it.toLongOrNull() ?: 0L
                                            viewModel.setPayAmount(parsed)
                                        },
                                        label = { Text("Jumlah Tunai Diterima") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    if (isDp && payAmount > 0L) {
                                        Text(
                                            text = "Tunai kurang dari total tagihan. Transaksi akan dicatat sebagai DP.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val quickAmounts = listOf(null, 20000L, 50000L, 100000L)
                                    quickAmounts.forEach { amt ->
                                        val label = if (amt == null) "Uang Pas" else CurrencyUtil.formatRupiah(amt).replace("Rp ", "")
                                        val value = amt ?: activeTotal

                                        OutlinedButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                viewModel.setPayAmount(value)
                                            },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text(label, fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val labelText = if (isDp) "Kekurangan" else "Kembalian"
                                    val displayAmount = if (isDp) kekurangan else activeChange
                                    val amountColor = if (isDp) MaterialTheme.colorScheme.error else Color(0xFF1B5E20)

                                    Text(labelText, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = CurrencyUtil.formatRupiah(displayAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = amountColor
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        showPrintConfirmDialog = true
                    },
                    enabled = canCheckout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (isDp) "Cetak Struk DP" else "Bayar & Cetak Struk", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        scope.launch {
                            val result = viewModel.checkout(activeTaxPercent, nomorMeja, namaPelanggan)
                            if (result.isSuccess) {
                                onPaymentSuccess(result.getOrNull() ?: 0)
                            } else {
                                Toast.makeText(context, "Checkout gagal: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = canCheckout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (isDp) "Simpan Transaksi DP" else "Simpan Transaksi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPrintConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showPrintConfirmDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isDp) "Konfirmasi Cetak Struk DP" else "Konfirmasi Cetak Struk")
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showPrintConfirmDialog = false
                        }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Batal", tint = MaterialTheme.colorScheme.error)
                    }
                }
            },
            text = {
                Text(
                    if (isDp) "Apakah Anda yakin ingin menyimpan transaksi DP ini dan mencetak struknya?"
                    else "Apakah Anda yakin ingin menyelesaikan pembayaran dan mencetak struk transaksi? Pastikan kertas printer thermal tersedia."
                )
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showPrintConfirmDialog = false
                            scope.launch {
                                val logoUri = viewModel.getLogoUri()
                                val logoBitmap = com.mekarsari.kasir.printer.BitmapHelper.loadBitmapFromUri(context, logoUri)

                                val savedPayAmount = payAmount
                                val savedChange = activeChange
                                val savedNamaPelanggan = namaPelanggan
                                val cartSnapshot = currentCart.toList()

                                val result = viewModel.checkout(activeTaxPercent, nomorMeja, savedNamaPelanggan)
                                if (result.isSuccess) {
                                    val newTxId = result.getOrNull() ?: 0
                                    val finalTxWithItems = com.mekarsari.kasir.data.local.dao.TransactionWithItems(
                                        transaction = Transaction(
                                            id = newTxId,
                                            total = activeTotal,
                                            bayar = savedPayAmount,
                                            kembalian = savedChange,
                                            nomorMeja = if (nomorMeja.isBlank()) null else nomorMeja,
                                            namaPelanggan = if (savedNamaPelanggan.isBlank()) null else savedNamaPelanggan,
                                            createdAt = System.currentTimeMillis()
                                        ),
                                        items = cartSnapshot.map { item ->
                                            TransactionItem(
                                                transactionId = newTxId,
                                                productId = item.product.id,
                                                namaProdukSnapshot = item.product.nama,
                                                hargaSaatItu = item.customHarga,
                                                qty = item.quantity,
                                                subtotal = item.subtotal,
                                                porsiCustom = item.customPortion
                                            )
                                        }
                                    )
                                    val receiptStrFinal = formatter.format(
                                        shopName = storeName,
                                        shopAddress = storeAddress,
                                        shopAddress2 = storeAddress2,
                                        transactionWithItems = finalTxWithItems,
                                        customHeader = rHeader,
                                        customFooter1 = rFooter1,
                                        customFooter2 = rFooter2,
                                        spacingTop = rSpacingTop,
                                        spacingBottom = rSpacingBottom,
                                        showLogo = settingsMap["show_logo"]?.toBoolean() ?: true,
                                        showReceiptCode = settingsMap["show_receipt_code"]?.toBoolean() ?: false,
                                        showSeqNumber = settingsMap["show_seq_number"]?.toBoolean() ?: false,
                                        showUnitQty = settingsMap["show_unit_qty"]?.toBoolean() ?: false,
                                        showNomorMeja = settingsMap["show_nomor_meja"]?.toBoolean() ?: true,
                                        showReceiptNumber = settingsMap["show_receipt_number"]?.toBoolean() ?: true,
                                        showTotalQty = settingsMap["show_total_qty"]?.toBoolean() ?: false,
                                        showSignatureSection = settingsMap["show_signature_section"]?.toBoolean() ?: false,
                                        namaKasir = settingsMap["nama_kasir"] ?: "Kasir 1",
                                        namaPelanggan = savedNamaPelanggan
                                    )
                                    com.mekarsari.kasir.util.ReceiptSharingHelper.shareReceiptImage(
                                        context = context,
                                        txId = newTxId,
                                        receiptText = receiptStrFinal,
                                        logoBitmap = logoBitmap
                                    )
                                    onPaymentSuccess(newTxId)
                                } else {
                                    Toast.makeText(context, "Checkout gagal: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, shape = androidx.compose.foundation.shape.CircleShape)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Cetak Online", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }

                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showPrintConfirmDialog = false
                            scope.launch {
                                val macAddress = viewModel.getPrinterMac()
                                val logoUri = viewModel.getLogoUri()
                                val logoBitmap = com.mekarsari.kasir.printer.BitmapHelper.loadBitmapFromUri(context, logoUri)

                                val savedPayAmount = payAmount
                                val savedChange = activeChange
                                val savedNamaPelanggan = namaPelanggan
                                val cartSnapshot = currentCart.toList()

                                val result = viewModel.checkout(activeTaxPercent, nomorMeja, savedNamaPelanggan)
                                if (result.isSuccess) {
                                    val newTxId = result.getOrNull() ?: 0

                                    if (macAddress.isNotEmpty()) {
                                        val finalTxWithItems = com.mekarsari.kasir.data.local.dao.TransactionWithItems(
                                            transaction = Transaction(
                                                id = newTxId,
                                                total = activeTotal,
                                                bayar = savedPayAmount,
                                                kembalian = savedChange,
                                                nomorMeja = if (nomorMeja.isBlank()) null else nomorMeja,
                                                namaPelanggan = if (savedNamaPelanggan.isBlank()) null else savedNamaPelanggan,
                                                createdAt = System.currentTimeMillis()
                                            ),
                                            items = cartSnapshot.map { item ->
                                                TransactionItem(
                                                    transactionId = newTxId,
                                                    productId = item.product.id,
                                                    namaProdukSnapshot = item.product.nama,
                                                    hargaSaatItu = item.customHarga,
                                                    qty = item.quantity,
                                                    subtotal = item.subtotal,
                                                    porsiCustom = item.customPortion
                                                )
                                            }
                                        )
                                        val receiptStrFinal = formatter.format(
                                            shopName = storeName,
                                            shopAddress = storeAddress,
                                            shopAddress2 = storeAddress2,
                                            transactionWithItems = finalTxWithItems,
                                            customHeader = rHeader,
                                            customFooter1 = rFooter1,
                                            customFooter2 = rFooter2,
                                            spacingTop = rSpacingTop,
                                            spacingBottom = rSpacingBottom,
                                            showLogo = settingsMap["show_logo"]?.toBoolean() ?: true,
                                            showReceiptCode = settingsMap["show_receipt_code"]?.toBoolean() ?: false,
                                            showSeqNumber = settingsMap["show_seq_number"]?.toBoolean() ?: false,
                                            showUnitQty = settingsMap["show_unit_qty"]?.toBoolean() ?: false,
                                            showNomorMeja = settingsMap["show_nomor_meja"]?.toBoolean() ?: true,
                                            showReceiptNumber = settingsMap["show_receipt_number"]?.toBoolean() ?: true,
                                            showTotalQty = settingsMap["show_total_qty"]?.toBoolean() ?: false,
                                            showSignatureSection = settingsMap["show_signature_section"]?.toBoolean() ?: false,
                                            namaKasir = settingsMap["nama_kasir"] ?: "Kasir 1",
                                            namaPelanggan = savedNamaPelanggan
                                        )
                                        val logoWidth = settingsMap["logo_width_char"]?.toIntOrNull()?.let { if (it > 0) it else 12 } ?: 12
                                        printerManager.printReceipt(macAddress, receiptStrFinal, logoBitmap, logoWidth)
                                    } else {
                                        Toast.makeText(context, "Printer belum diatur, struk gagal dicetak", Toast.LENGTH_SHORT).show()
                                    }

                                    onPaymentSuccess(newTxId)
                                } else {
                                    Toast.makeText(context, "Checkout gagal: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, shape = androidx.compose.foundation.shape.CircleShape)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Cetak", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        )
    }
}
