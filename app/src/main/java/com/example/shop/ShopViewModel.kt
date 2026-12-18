package com.example.shop

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ShopViewModel(application: Application) : AndroidViewModel(application) {
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).addConverterFactory(GsonConverterFactory.create()).build().create(ShopApi::class.java)
    private val scope = CoroutineScope(Dispatchers.Main)
    var products by mutableStateOf<List<Product>>(emptyList()); private set
    var cart by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var orders by mutableStateOf<List<Order>>(emptyList()); private set
    var page by mutableStateOf(AppPage.HOME); private set
    var selectedCategory by mutableStateOf(""); private set
    var selectedProduct by mutableStateOf<Product?>(null); private set
    var selectedOrder by mutableStateOf<Order?>(null); private set
    var previousPage by mutableStateOf(AppPage.HOME); private set
    var message by mutableStateOf("Loading products…"); private set
    var orderSuccessMessage by mutableStateOf<String?>(null); private set
    var ordersLoading by mutableStateOf(false); private set
    var ordersError by mutableStateOf<String?>(null); private set
    var currentUser by mutableStateOf<User?>(null); private set
    var authLoading by mutableStateOf(false); private set
    var authError by mutableStateOf<String?>(null); private set
    var showRegister by mutableStateOf(false); private set

    private val preferences = application.getSharedPreferences("shop_session", 0)

    init {
        val savedId = preferences.getString("id", null)
        if (savedId != null) currentUser = User(savedId, preferences.getString("name", "Customer") ?: "Customer", preferences.getString("email", "") ?: "")
        if (currentUser != null) refresh()
    }

    fun setRegisterMode(register: Boolean) { showRegister = register; authError = null }
    fun authenticate(name: String, email: String, password: String) {
        if (email.isBlank() || password.isBlank() || (showRegister && name.isBlank())) { authError = "Please complete all fields"; return }
        if (showRegister && password.length < 6) { authError = "Password must be at least 6 characters"; return }
        authLoading = true; authError = null
        scope.launch {
            runCatching { if (showRegister) api.register(AuthRequest(name, email, password)) else api.login(AuthRequest(email = email, password = password)) }
                .onSuccess { response -> currentUser = response.user; preferences.edit().putString("id", response.user.id).putString("name", response.user.name).putString("email", response.user.email).apply(); refresh() }
                .onFailure { authError = it.message ?: "Unable to sign in" }
                .also { authLoading = false }
        }
    }
    fun logout() { preferences.edit().clear().apply(); currentUser = null; cart = emptyMap(); orders = emptyList() }
    private fun refresh() { scope.launch { runCatching { products = api.products().products; message = "" }.onFailure { message = it.message ?: "Unable to load products" } } }
    fun open(page: AppPage) { this.page = page; if (page == AppPage.ORDERS) refreshOrders() }
    fun openCategory(category: String) { selectedCategory = category; page = AppPage.CATEGORY_DETAIL }
    fun openOrder(order: Order) { selectedOrder = order; page = AppPage.ORDER_DETAIL }
    fun openProduct(product: Product) {
        if (page != AppPage.PRODUCT_DETAIL) previousPage = page
        selectedProduct = product; page = AppPage.PRODUCT_DETAIL
        scope.launch { runCatching { api.product(product.id) }.onSuccess { selectedProduct = it }.onFailure { message = it.message ?: "Unable to load product" } }
    }
    fun add(product: Product) { cart = cart + (product.id to ((cart[product.id] ?: 0) + 1)); message = "Added to cart" }
    fun remove(product: Product) { val next = (cart[product.id] ?: 0) - 1; cart = if (next > 0) cart + (product.id to next) else cart - product.id }
    fun refreshOrders() { ordersLoading = true; ordersError = null; scope.launch { runCatching { api.orders().orders }.onSuccess { orders = it }.onFailure { ordersError = it.message ?: "Unable to load orders" }.also { ordersLoading = false } } }
    fun checkout() { if (cart.isEmpty() || currentUser == null) return; scope.launch { runCatching { api.createOrder(CreateOrderRequest(currentUser!!.id, cart.map { OrderItem(it.key, it.value) })) }.onSuccess { cart = emptyMap(); page = AppPage.ORDERS; refreshOrders(); message = "Order created"; orderSuccessMessage = "Order created successfully" }.onFailure { message = it.message ?: "Checkout failed" } } }
    fun clearOrderSuccess() { orderSuccessMessage = null }
    fun cartCount() = cart.values.sum()
    fun cartProducts() = cart.keys.mapNotNull { id -> products.find { it.id == id } }
    fun categoryProducts() = products.filter { it.category == selectedCategory }
    fun relatedProducts(product: Product) = products.filter { it.category == product.category && it.id != product.id }.take(6)
    fun categories() = products.map { it.category }.distinct()
}
