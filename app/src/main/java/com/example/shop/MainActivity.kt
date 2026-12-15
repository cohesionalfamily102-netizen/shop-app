package com.example.shop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.POST

data class Product(val id: String, val name: String, val description: String, val priceCents: Int, val category: String, val imageUrl: String = "")
data class ProductsResponse(val products: List<Product>)
data class OrderItem(val productId: String, val quantity: Int)
data class CreateOrderRequest(val customerId: String, val items: List<OrderItem>)
data class Order(val id: String, val customerId: String = "", val items: List<OrderItem> = emptyList(), val totalCents: Int, val status: String, val createdAt: String = "")
data class OrdersResponse(val orders: List<Order>)

interface ShopApi {
    @GET("products") suspend fun products(): ProductsResponse
    @GET("products/{id}") suspend fun product(@Path("id") id: String): Product
    @GET("orders") suspend fun orders(): OrdersResponse
    @POST("orders") suspend fun createOrder(@Body request: CreateOrderRequest): Order
}

enum class AppPage { HOME, CATEGORIES, CATEGORY_DETAIL, PRODUCT_DETAIL, ORDERS, CART }

class ShopViewModel : ViewModel() {
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).addConverterFactory(GsonConverterFactory.create()).build().create(ShopApi::class.java)
    private val scope = CoroutineScope(Dispatchers.Main)
    var products by mutableStateOf<List<Product>>(emptyList()); private set
    var cart by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var orders by mutableStateOf<List<Order>>(emptyList()); private set
    var page by mutableStateOf(AppPage.HOME); private set
    var selectedCategory by mutableStateOf(""); private set
    var selectedProduct by mutableStateOf<Product?>(null); private set
    var previousPage by mutableStateOf(AppPage.HOME); private set
    var message by mutableStateOf("Loading products…"); private set
    var orderSuccessMessage by mutableStateOf<String?>(null); private set
    var ordersLoading by mutableStateOf(false); private set
    var ordersError by mutableStateOf<String?>(null); private set

    init { refresh() }

    private fun refresh() { scope.launch { runCatching { products = api.products().products; message = "" }.onFailure { message = it.message ?: "Unable to load products" } } }
    fun open(page: AppPage) { this.page = page; if (page == AppPage.ORDERS) refreshOrders() }
    fun openCategory(category: String) { selectedCategory = category; page = AppPage.CATEGORY_DETAIL }
    fun openProduct(product: Product) {
        previousPage = page
        selectedProduct = product
        page = AppPage.PRODUCT_DETAIL
        scope.launch {
            runCatching { api.product(product.id) }
                .onSuccess { selectedProduct = it }
                .onFailure { message = it.message ?: "Unable to load product" }
        }
    }
    fun add(product: Product) { cart = cart + (product.id to ((cart[product.id] ?: 0) + 1)); message = "Added to cart" }
    fun remove(product: Product) { val next = (cart[product.id] ?: 0) - 1; cart = if (next > 0) cart + (product.id to next) else cart - product.id }
    fun refreshOrders() { ordersLoading = true; ordersError = null; scope.launch { runCatching { api.orders().orders }.onSuccess { orders = it }.onFailure { ordersError = it.message ?: "Unable to load orders" }.also { ordersLoading = false } } }
    fun checkout() { if (cart.isEmpty()) return; scope.launch { runCatching { api.createOrder(CreateOrderRequest("customer-1", cart.map { OrderItem(it.key, it.value) })) }.onSuccess { cart = emptyMap(); page = AppPage.ORDERS; refreshOrders(); message = "Order created"; orderSuccessMessage = "Order created successfully" }.onFailure { message = it.message ?: "Checkout failed" } } }
    fun clearOrderSuccess() { orderSuccessMessage = null }
    fun cartCount() = cart.values.sum()
    fun cartProducts() = cart.keys.mapNotNull { id -> products.find { it.id == id } }
    fun categoryProducts() = products.filter { it.category == selectedCategory }
    fun relatedProducts(product: Product) = products.filter { it.category == product.category && it.id != product.id }.take(6)
    fun categories() = products.map { it.category }.distinct()
}

class MainActivity : ComponentActivity() { override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ShopApp() } } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ShopApp(vm: ShopViewModel = viewModel()) {
    MaterialTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(vm.orderSuccessMessage) { vm.orderSuccessMessage?.let { snackbarHostState.showSnackbar(it); vm.clearOrderSuccess() } }
        Scaffold(
            topBar = { ShopTopBar(vm) },
            bottomBar = { BottomNav(vm) },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) { when (vm.page) {
                AppPage.HOME -> HomePage(vm)
                AppPage.CATEGORIES -> CategoriesPage(vm)
                AppPage.CATEGORY_DETAIL -> CategoryDetailPage(vm)
                AppPage.PRODUCT_DETAIL -> ProductDetailPage(vm)
                AppPage.ORDERS -> OrdersPage(vm)
                AppPage.CART -> CartPage(vm)
            } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ShopTopBar(vm: ShopViewModel) {
    val detail = vm.page == AppPage.CATEGORY_DETAIL || vm.page == AppPage.PRODUCT_DETAIL || vm.page == AppPage.CART
    val title = when (vm.page) { AppPage.HOME -> "Shop"; AppPage.CATEGORIES -> "Categories"; AppPage.CATEGORY_DETAIL -> vm.selectedCategory; AppPage.PRODUCT_DETAIL -> "Product"; AppPage.ORDERS -> "Orders"; AppPage.CART -> "Cart" }
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { if (detail) IconButton(onClick = { vm.open(if (vm.page == AppPage.PRODUCT_DETAIL) vm.previousPage else if (vm.page == AppPage.CART) AppPage.HOME else AppPage.CATEGORIES) }) { Icon(Icons.Default.ArrowBack, "Back") } },
        actions = { if (vm.page != AppPage.CART) IconButton(onClick = { vm.open(AppPage.CART) }) { BadgedBox(badge = { if (vm.cartCount() > 0) Badge { Text(vm.cartCount().toString()) } }) { Icon(Icons.Default.ShoppingCart, "Cart") } } }
    )
}

@Composable private fun BottomNav(vm: ShopViewModel) {
    NavigationBar {
        NavigationBarItem(selected = vm.page == AppPage.HOME, onClick = { vm.open(AppPage.HOME) }, icon = { Icon(Icons.Default.Home, "Home") }, label = { Text("Home") })
        NavigationBarItem(selected = vm.page == AppPage.CATEGORIES || vm.page == AppPage.CATEGORY_DETAIL, onClick = { vm.open(AppPage.CATEGORIES) }, icon = { Icon(Icons.Default.List, "List") }, label = { Text("List") })
        NavigationBarItem(selected = vm.page == AppPage.ORDERS, onClick = { vm.open(AppPage.ORDERS) }, icon = { Icon(Icons.Default.ShoppingBag, "Orders") }, label = { Text("Orders") })
    }
}

@Composable private fun HomePage(vm: ShopViewModel) {
    val popular = vm.products.take(5)
    val newProducts = vm.products.drop(5).take(10)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { popular.size.coerceAtLeast(1) })
    LaunchedEffect(popular.size) { if (popular.isNotEmpty()) while (true) { delay(4000); pagerState.animateScrollToPage((pagerState.currentPage + 1) % popular.size) } }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Good food, ready for you", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("Browse fresh meals and pantry favorites.") }
        item {
            Text("Popular products", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (popular.isNotEmpty()) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(230.dp)) { page ->
                    val product = popular[page]
                    Card(Modifier.fillMaxSize().clickable { vm.openProduct(product) }) {
                        Box(Modifier.fillMaxSize()) {
                            AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f)).padding(14.dp)) { Text(product.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", color = MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
            }
        }
        item { Text("New products", style = MaterialTheme.typography.titleLarge) }
        items(newProducts.chunked(2)) { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { product -> Box(Modifier.weight(1f)) { ProductCard(product, vm::openProduct, vm::add, isNew = true) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
    }
}

@Composable private fun CategoriesPage(vm: ShopViewModel) { LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { item { Text("What are you craving?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }; items(vm.categories()) { category -> Card(Modifier.fillMaxWidth().clickable { vm.openCategory(category) }) { Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Restaurant, null); Spacer(Modifier.width(14.dp)); Column { Text(category, style = MaterialTheme.typography.titleMedium); Text("${vm.products.count { it.category == category }} products") }; Spacer(Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, "Open") } } } } }

@Composable private fun CategoryDetailPage(vm: ShopViewModel) { ProductGrid(vm.categoryProducts(), vm::openProduct, vm::add) }

@Composable private fun ProductGrid(products: List<Product>, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit) { LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(products) { ProductCard(it, onOpen, onAdd) } } }

@Composable private fun ProductCard(product: Product, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit, isNew: Boolean = false) { Card(Modifier.fillMaxWidth().height(280.dp).clickable { onOpen(product) }) { Column(Modifier.fillMaxWidth().padding(10.dp)) { Box(Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }; Spacer(Modifier.height(8.dp)); if (isNew) Badge { Text("NEW") }; Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 2); Spacer(Modifier.weight(1f)); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}"); Button(onClick = { onAdd(product) }, modifier = Modifier.fillMaxWidth()) { Text("Add") } } } }

@Composable private fun ProductDetailPage(vm: ShopViewModel) { val product = vm.selectedProduct ?: return; val related = vm.relatedProducts(product); LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { item { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(240.dp), contentScale = ContentScale.Crop); Spacer(Modifier.height(14.dp)); Text(product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text(product.category, color = MaterialTheme.colorScheme.primary); Text(product.description); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.titleLarge); Button(onClick = { vm.add(product) }, modifier = Modifier.fillMaxWidth()) { Text("Add to cart") } }; if (related.isNotEmpty()) item { Text("Related products", style = MaterialTheme.typography.titleLarge); LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(related) { relatedProduct -> RelatedProductCard(relatedProduct, onOpen = { vm.openProduct(relatedProduct) }, onAdd = { vm.add(relatedProduct) }) } } } } }

@Composable private fun RelatedProductCard(product: Product, onOpen: () -> Unit, onAdd: () -> Unit) { Card(Modifier.width(180.dp).clickable(onClick = onOpen)) { Column(Modifier.padding(10.dp)) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(100.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop); Spacer(Modifier.height(8.dp)); Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 2); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}"); TextButton(onClick = onAdd) { Text("Add") } } } }

@Composable private fun CartPage(vm: ShopViewModel) { val cartProducts = vm.cartProducts(); Column(Modifier.fillMaxSize().padding(16.dp)) { if (cartProducts.isEmpty()) { Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall); Text("Add something delicious from the List.") } else { LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(cartProducts) { product -> val quantity = vm.cart[product.id] ?: 0; Card { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(product.name, style = MaterialTheme.typography.titleMedium); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')} × $quantity") }; IconButton(onClick = { vm.remove(product) }) { Icon(Icons.Default.Remove, "Remove") }; Text(quantity.toString()); IconButton(onClick = { vm.add(product) }) { Icon(Icons.Default.Add, "Add") } } } } }; Button(onClick = vm::checkout, modifier = Modifier.fillMaxWidth()) { Text("Place order") } } } }

@Composable private fun OrdersPage(vm: ShopViewModel) { LaunchedEffect(Unit) { vm.refreshOrders() }; when { vm.ordersLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; vm.ordersError != null -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("Unable to load orders", style = MaterialTheme.typography.headlineSmall); Text(vm.ordersError ?: ""); Button(onClick = vm::refreshOrders) { Text("Try again") } }; vm.orders.isEmpty() -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("No orders yet", style = MaterialTheme.typography.headlineSmall); Text("Your completed orders will appear here.") }; else -> LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(vm.orders.reversed()) { order -> Card(Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Order ${order.id.take(8)}", style = MaterialTheme.typography.titleMedium); Text(order.status.replaceFirstChar { it.uppercase() }) }; Text("${'$'}${order.totalCents / 100}.${(order.totalCents % 100).toString().padStart(2, '0')}") } } } } } }
