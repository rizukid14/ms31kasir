package com.mekarsari.kasir.ui.kasir

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mekarsari.kasir.data.local.entity.Product
import com.mekarsari.kasir.data.local.entity.Transaction
import com.mekarsari.kasir.data.local.entity.TransactionItem
import com.mekarsari.kasir.data.repository.ProductRepository
import com.mekarsari.kasir.data.repository.SettingRepository
import com.mekarsari.kasir.data.repository.TransactionRepository
import com.mekarsari.kasir.domain.model.CartItem
import com.mekarsari.kasir.domain.usecase.CalculateChangeUseCase
import com.mekarsari.kasir.domain.usecase.CalculateTotalUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class KasirViewModel(
    private val productRepository: ProductRepository,
    private val transactionRepository: TransactionRepository,
    private val settingRepository: SettingRepository
) : ViewModel() {

    enum class GroupSortOption {
        DEFAULT,
        ALPHABETICAL,
        TERLARIS
    }

    private val _groupSortOption = MutableStateFlow(GroupSortOption.DEFAULT)
    val groupSortOption: StateFlow<GroupSortOption> = _groupSortOption.asStateFlow()

    fun setGroupSortOption(option: GroupSortOption) {
        _groupSortOption.value = option
    }

    private val _nomorMeja = MutableStateFlow("")
    val nomorMeja: StateFlow<String> = _nomorMeja.asStateFlow()

    fun setNomorMeja(nomor: String) {
        _nomorMeja.value = nomor
    }

    private val _namaPelanggan = MutableStateFlow("")
    val namaPelanggan: StateFlow<String> = _namaPelanggan.asStateFlow()

    fun setNamaPelanggan(nama: String) {
        _namaPelanggan.value = nama
    }

    private val _editingTransactionId = MutableStateFlow<Int?>(null)
    val editingTransactionId: StateFlow<Int?> = _editingTransactionId.asStateFlow()

    private val _previousDpAmount = MutableStateFlow<Long?>(null)
    val previousDpAmount: StateFlow<Long?> = _previousDpAmount.asStateFlow()

    private var editingTransactionCreatedAt: Long = 0L

    fun startEditingTransaction(txWithItems: com.mekarsari.kasir.data.local.dao.TransactionWithItems) {
        _editingTransactionId.value = txWithItems.transaction.id
        editingTransactionCreatedAt = txWithItems.transaction.createdAt
        _previousDpAmount.value = if (txWithItems.transaction.bayar < txWithItems.transaction.total) {
            txWithItems.transaction.bayar
        } else {
            null
        }
        
        // Map Snapshot items to CartItems
        val newCart = txWithItems.items.map { item ->
            val isHalfOld = item.namaProdukSnapshot.contains("(1/2 Porsi)")
            val portionRegex = """\(([0-9.]+)\s*Porsi\)""".toRegex()
            val match = portionRegex.find(item.namaProdukSnapshot)
            val customPortion = item.porsiCustom ?: if (isHalfOld) 0.5 else match?.groupValues?.get(1)?.toDoubleOrNull()
            
            var cleanedName = item.namaProdukSnapshot.replace(" (1/2 Porsi)", "")
            val fallbackPortionStr = match?.groupValues?.get(1)
            if (fallbackPortionStr != null) {
                cleanedName = cleanedName.replace(" ($fallbackPortionStr Porsi)", "")
            }

            val matchedProduct = products.value.find { it.id == item.productId }
                ?: Product(
                    id = item.productId,
                    nama = cleanedName,
                    harga = item.hargaSaatItu,
                    kategori = ""
                )
            CartItem(
                product = matchedProduct,
                quantity = item.qty,
                customHarga = item.hargaSaatItu,
                customPortion = customPortion
            )
        }
        _cart.value = newCart
        _nomorMeja.value = txWithItems.transaction.nomorMeja ?: ""
        _namaPelanggan.value = txWithItems.transaction.namaPelanggan ?: ""
        _payAmount.value = txWithItems.transaction.bayar
    }

    fun cancelEditing() {
        _editingTransactionId.value = null
        _previousDpAmount.value = null
        clearCart()
        _nomorMeja.value = ""
        _namaPelanggan.value = ""
    }

    fun deleteEditingTransaction(onSuccess: () -> Unit) {
        val id = _editingTransactionId.value ?: return
        viewModelScope.launch {
            transactionRepository.deleteTransactionById(id)
            cancelEditing()
            onSuccess()
        }
    }

    private val calculateTotalUseCase = CalculateTotalUseCase()
    private val calculateChangeUseCase = CalculateChangeUseCase()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Full product list from repository
    val products: StateFlow<List<Product>> = productRepository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered products list based on search query
    val filteredProducts: StateFlow<List<Product>> = combine(products, _searchQuery) { productList, query ->
        if (query.isEmpty()) {
            productList
        } else {
            productList.filter {
                it.nama.contains(query, ignoreCase = true) ||
                        (it.kategori?.contains(query, ignoreCase = true) ?: false)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customProductOrder: StateFlow<List<Int>> = settingRepository.allSettings
        .map { list ->
            val orderStr = list.firstOrNull { it.key == "custom_product_order" }?.value ?: ""
            if (orderStr.isEmpty()) emptyList() else orderStr.split(",").mapNotNull { it.toIntOrNull() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularProductIds: StateFlow<List<Int>> = transactionRepository.getMostOrderedProductIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsMap: StateFlow<Map<String, String>> = settingRepository.allSettings
        .map { list -> list.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    val subtotal: StateFlow<Long> = _cart.map { calculateTotalUseCase(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val taxPercentage: StateFlow<Double> = settingRepository.allSettings
        .map { list ->
            list.firstOrNull { it.key == "pajak_persen" }?.value?.toDoubleOrNull() ?: 10.0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10.0)

    val taxAmount: StateFlow<Long> = combine(subtotal, taxPercentage) { sub, tax ->
        (sub * (tax / 100.0)).toLong()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val total: StateFlow<Long> = combine(subtotal, taxAmount) { sub, taxAmt ->
        sub + taxAmt
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _payAmount = MutableStateFlow(0L)
    val payAmount: StateFlow<Long> = _payAmount.asStateFlow()

    val change: StateFlow<Long> = combine(total, _payAmount) { totalVal, payVal ->
        calculateChangeUseCase(totalVal, payVal)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(product: Product) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val item = currentList[index]
            currentList[index] = item.copy(quantity = item.quantity + 1)
        } else {
            currentList.add(CartItem(product, 1))
        }
        _cart.value = currentList
    }

    fun incrementQuantity(item: CartItem) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == item.product.id }
        if (index >= 0) {
            currentList[index] = item.copy(quantity = item.quantity + 1)
            _cart.value = currentList
        }
    }

    fun decrementQuantity(item: CartItem) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == item.product.id }
        if (index >= 0) {
            if (item.quantity > 1) {
                currentList[index] = item.copy(quantity = item.quantity - 1)
            } else {
                currentList.removeAt(index)
            }
            _cart.value = currentList
        }
    }

    fun setPayAmount(amount: Long) {
        _payAmount.value = amount
    }

    fun updateItemPrice(item: CartItem, newPrice: Long) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == item.product.id }
        if (index >= 0) {
            currentList[index] = item.copy(
                customHarga = newPrice,
                customPortion = null // Reset custom portion if raw price is manually overridden
            )
            _cart.value = currentList
        }
    }

    fun updateItemPortion(item: CartItem, portion: Double?) {
        val currentList = _cart.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == item.product.id }
        if (index >= 0) {
            val targetPrice = if (portion != null) {
                (item.product.harga * portion).toLong()
            } else {
                item.product.harga
            }
            currentList[index] = item.copy(
                customPortion = portion,
                customHarga = targetPrice
            )
            _cart.value = currentList
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
        _payAmount.value = 0L
    }

    suspend fun checkout(
        customTaxPercentage: Double? = null,
        customNomorMeja: String? = null,
        customNamaPelanggan: String? = null
    ): Result<Int> {
        val cartItems = _cart.value
        if (cartItems.isEmpty()) {
            return Result.failure(Exception("Keranjang belanja kosong"))
        }
        val subtotalVal = cartItems.sumOf { it.subtotal }
        val taxRate = customTaxPercentage ?: taxPercentage.value
        val taxAmt = (subtotalVal * (taxRate / 100.0)).toLong()
        val totalVal = subtotalVal + taxAmt
        val payVal = _payAmount.value
        val changeVal = calculateChangeUseCase(totalVal, payVal)
        val mesa = customNomorMeja ?: _nomorMeja.value
        val pelanggan = (customNamaPelanggan ?: _namaPelanggan.value).trim().takeIf { it.isNotBlank() }

        if (payVal <= 0L) {
            return Result.failure(Exception("Nominal pembayaran harus lebih dari 0"))
        }

        try {
            val editId = _editingTransactionId.value
            // Read nama kasir at checkout time — this becomes the immutable snapshot
            val namaKasirSnapshot = settingRepository.getSettingValue("nama_kasir")?.takeIf { it.isNotBlank() }

            val items = cartItems.map { item ->
                TransactionItem(
                    transactionId = editId ?: 0,
                    productId = item.product.id,
                    namaProdukSnapshot = item.product.nama,
                    hargaSaatItu = item.customHarga,
                    qty = item.quantity,
                    subtotal = item.subtotal,
                    porsiCustom = item.customPortion
                )
            }

            val transactionId = if (editId != null) {
                val transaction = Transaction(
                    id = editId,
                    total = totalVal,
                    bayar = payVal,
                    kembalian = changeVal,
                    metodePembayaran = "cash",
                    nomorMeja = if (mesa.isBlank()) null else mesa,
                    namaKasir = namaKasirSnapshot,
                    namaPelanggan = pelanggan,
                    createdAt = editingTransactionCreatedAt
                )
                transactionRepository.updateTransactionWithItems(transaction, items)
                editId
            } else {
                val transaction = Transaction(
                    total = totalVal,
                    bayar = payVal,
                    kembalian = changeVal,
                    metodePembayaran = "cash",
                    nomorMeja = if (mesa.isBlank()) null else mesa,
                    namaKasir = namaKasirSnapshot,
                    namaPelanggan = pelanggan
                )
                transactionRepository.insertTransactionWithItems(transaction, items).toInt()
            }

            // Note: We clear the cart AFTER retrieving the ID to allow subsequent receipt generation if needed.
            // But let's clear it here as it represents checkout completion.
            clearCart()
            _nomorMeja.value = ""
            _namaPelanggan.value = ""
            _editingTransactionId.value = null
            _previousDpAmount.value = null

            return Result.success(transactionId)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    suspend fun getPrinterMac(): String {
        return settingRepository.getSettingValue("printer_mac") ?: ""
    }

    suspend fun getLogoUri(): String {
        return settingRepository.getSettingValue("logo_uri") ?: ""
    }

    suspend fun getStoreDetails(): Triple<String, String, String> {
        val name = settingRepository.getSettingValue("nama_toko")?.ifBlank { null } ?: "RM. Mekar Sari"
        val address = settingRepository.getSettingValue("alamat_toko")?.ifBlank { null } ?: "Jl. Gatot Subroto No. 31, Cilacap"
        val address2 = settingRepository.getSettingValue("alamat_toko2")?.ifBlank { null } ?: "HP  088 200 750 6424\nTelp. 0282 532487"
        return Triple(name, address, address2)
    }

    suspend fun getReceiptSettings(): Map<String, String> {
        return mapOf(
            "receipt_header" to (settingRepository.getSettingValue("receipt_header") ?: "Selamat Datang!"),
            "receipt_footer1" to (settingRepository.getSettingValue("receipt_footer1") ?: "Terima Kasih!"),
            "receipt_footer2" to (settingRepository.getSettingValue("receipt_footer2") ?: "RM. Mekar Sari Cilacap"),
            "receipt_spacing_top" to (settingRepository.getSettingValue("receipt_spacing_top") ?: "1"),
            "receipt_spacing_bottom" to (settingRepository.getSettingValue("receipt_spacing_bottom") ?: "4"),
            "show_logo" to (settingRepository.getSettingValue("show_logo") ?: "true"),
            "logo_width_char" to (settingRepository.getSettingValue("logo_width_char") ?: "12"),
            "show_receipt_code" to (settingRepository.getSettingValue("show_receipt_code") ?: "false"),
            "show_seq_number" to (settingRepository.getSettingValue("show_seq_number") ?: "false"),
            "show_unit_qty" to (settingRepository.getSettingValue("show_unit_qty") ?: "false"),
            "show_nomor_meja" to (settingRepository.getSettingValue("show_nomor_meja") ?: "true"),
            "show_receipt_number" to (settingRepository.getSettingValue("show_receipt_number") ?: "true"),
            "show_total_qty" to (settingRepository.getSettingValue("show_total_qty") ?: "false"),
            "show_signature_section" to (settingRepository.getSettingValue("show_signature_section") ?: "false"),
            "nama_kasir" to (settingRepository.getSettingValue("nama_kasir") ?: "Kasir 1"),
            "alamat_toko2" to (settingRepository.getSettingValue("alamat_toko2") ?: "HP  088 200 750 6424\nTelp. 0282 532487")
        )
    }

    val showSeedPrompt: StateFlow<Boolean> = combine(
        products,
        settingRepository.allSettings
    ) { prodList, settings ->
        val promptShown = settings.firstOrNull { it.key == "seed_prompt_shown" }?.value ?: "false"
        prodList.isEmpty() && promptShown == "false"
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun seedSampleProducts() {
        viewModelScope.launch {
            productRepository.seedSampleProducts()
            settingRepository.saveSetting("seed_prompt_shown", "true")
        }
    }

    fun skipSeeding() {
        viewModelScope.launch {
            settingRepository.saveSetting("seed_prompt_shown", "true")
        }
    }
}
