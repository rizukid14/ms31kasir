package com.mekarsari.kasir.data.repository

import com.mekarsari.kasir.data.local.dao.ProductDao
import com.mekarsari.kasir.data.local.entity.Product
import kotlinx.coroutines.flow.Flow

class ProductRepository(private val productDao: ProductDao) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()

    fun searchProducts(query: String): Flow<List<Product>> {
        return productDao.searchProducts(query)
    }

    suspend fun getProductById(id: Int): Product? {
        return productDao.getProductById(id)
    }

    suspend fun insertProduct(product: Product): Long {
        return productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
    }

    suspend fun deleteAllProducts() {
        productDao.deleteAllProducts()
    }

    suspend fun seedSampleProducts() {
        val samples = listOf(
            Product(nama = "Sate Kambing", harga = 55000L, kategori = "Makanan"),
            Product(nama = "Gule Kambing", harga = 30000L, kategori = "Makanan"),
            Product(nama = "Sop Kambing", harga = 35000L, kategori = "Makanan"),
            Product(nama = "Tongseng Kambing", harga = 55000L, kategori = "Makanan"),
            Product(nama = "Sate Ayam", harga = 20000L, kategori = "Makanan"),
            Product(nama = "Sop Ayam", harga = 30000L, kategori = "Makanan"),
            Product(nama = "Ayam Goreng", harga = 23000L, kategori = "Makanan"),
            Product(nama = "Ayam Bakar Manis", harga = 23000L, kategori = "Makanan"),
            Product(nama = "Ayam Bakar Pedas", harga = 23000L, kategori = "Makanan"),
            Product(nama = "Pepes Ayam", harga = 23000L, kategori = "Makanan"),
            Product(nama = "Pepes Jeroan", harga = 23000L, kategori = "Makanan"),
            Product(nama = "Rempela Ati Goreng", harga = 22000L, kategori = "Makanan"),
            Product(nama = "Kepala Ayam Goreng", harga = 10000L, kategori = "Makanan"),
            Product(nama = "Pepes Ikan Laut", harga = 20000L, kategori = "Makanan"),
            Product(nama = "Pepes Tahu", harga = 5000L, kategori = "Makanan"),
            Product(nama = "Tempe Tahu Goreng", harga = 5000L, kategori = "Makanan"),
            Product(nama = "Bandeng Presto", harga = 12000L, kategori = "Makanan"),
            Product(nama = "Telor Dadar / Mata Sapi", harga = 10000L, kategori = "Makanan"),
            Product(nama = "Sayur Asem", harga = 7000L, kategori = "Makanan"),
            Product(nama = "Ca Kangkung", harga = 15000L, kategori = "Makanan"),
            Product(nama = "Ca Tauge", harga = 15000L, kategori = "Makanan"),
            Product(nama = "Capcay Goreng", harga = 20000L, kategori = "Makanan"),
            Product(nama = "Capcay Kuah", harga = 20000L, kategori = "Makanan"),
            Product(nama = "Nasi Putih", harga = 7000L, kategori = "Makanan"),
            Product(nama = "Sambel Uleg", harga = 5000L, kategori = "Makanan"),
            Product(nama = "Sop Iga Sapi", harga = 45000L, kategori = "Makanan"),
            Product(nama = "Sop Iga Bakar", harga = 45000L, kategori = "Makanan"),
            Product(nama = "Tongseng Sapi", harga = 55000L, kategori = "Makanan"),
            Product(nama = "Paket Nasi Timbel", harga = 39000L, kategori = "Paket"),
            Product(nama = "Es Teh Manis", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Es Teh Tawar", harga = 3000L, kategori = "Minuman"),
            Product(nama = "Teh Manis Panas", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Teh Tawar Panas", harga = 2000L, kategori = "Minuman"),
            Product(nama = "Es Jeruk", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Jeruk Panas", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Es Soda Susu", harga = 10000L, kategori = "Minuman"),
            Product(nama = "Es Soda Gembira", harga = 10000L, kategori = "Minuman"),
            Product(nama = "Coca Cola", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Fanta", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Sprite", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Frestea", harga = 8000L, kategori = "Minuman"),
            Product(nama = "Air Mineral Kecil", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Air Mineral Besar", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Kopi", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Susu", harga = 5000L, kategori = "Minuman"),
            Product(nama = "Milo", harga = 8000L, kategori = "Minuman")
        )
        samples.forEach { productDao.insertProduct(it) }
    }
}
