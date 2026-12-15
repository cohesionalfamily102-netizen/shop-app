package com.example.shop

import android.os.Bundle
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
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
data class OrderItem(val productId: String, val quantity: Int, val name: String = "", val unitPriceCents: Int = 0)
data class CreateOrderRequest(val customerId: String, val items: List<OrderItem>)
data class Order(val id: String, val customerId: String = "", val items: List<OrderItem> = emptyList(), val totalCents: Int, val status: String, val createdAt: String = "")
data class OrdersResponse(val orders: List<Order>)
data class User(val id: String, val name: String, val email: String, val createdAt: String = "")
data class AuthResponse(val user: User)
data class AuthRequest(val name: String? = null, val email: String, val password: String)

interface ShopApi {
    @POST("auth/login") suspend fun login(@Body request: AuthRequest): AuthResponse
    @POST("auth/register") suspend fun register(@Body request: AuthRequest): AuthResponse
    @GET("products") suspend fun products(): ProductsResponse
    @GET("products/{id}") suspend fun product(@Path("id") id: String): Product
    @GET("orders") suspend fun orders(): OrdersResponse
    @POST("orders") suspend fun createOrder(@Body request: CreateOrderRequest): Order
}

enum class AppPage { HOME, CATEGORIES, CATEGORY_DETAIL, PRODUCT_DETAIL, ORDERS, CART }

class ShopViewModel(application: Application) : AndroidViewModel(application) {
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
    fun openProduct(product: Product) {
        if (page != AppPage.PRODUCT_DETAIL) previousPage = page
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
    fun checkout() { if (cart.isEmpty() || currentUser == null) return; scope.launch { runCatching { api.createOrder(CreateOrderRequest(currentUser!!.id, cart.map { OrderItem(it.key, it.value) })) }.onSuccess { cart = emptyMap(); page = AppPage.ORDERS; refreshOrders(); message = "Order created"; orderSuccessMessage = "Order created successfully" }.onFailure { message = it.message ?: "Checkout failed" } } }
    fun clearOrderSuccess() { orderSuccessMessage = null }
    fun cartCount() = cart.values.sum()
    fun cartProducts() = cart.keys.mapNotNull { id -> products.find { it.id == id } }
    fun categoryProducts() = products.filter { it.category == selectedCategory }
    fun relatedProducts(product: Product) = products.filter { it.category == product.category && it.id != product.id }.take(6)
    fun categories() = products.map { it.category }.distinct()
}

class MainActivity : ComponentActivity() { override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { ShopApp() } } }

private val ShopCream = Color(0xFFFFFBF5)
private val ShopTomato = Color(0xFFE45B3F)
private val ShopTomatoDark = Color(0xFFB63D2B)
private val ShopInk = Color(0xFF2D2926)
private val ShopSage = Color(0xFFEAF2E6)

@Composable
private fun ShopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ShopTomato,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE1D8),
            onPrimaryContainer = ShopTomatoDark,
            secondary = Color(0xFF73926B),
            secondaryContainer = ShopSage,
            background = ShopCream,
            surface = Color.White,
            onSurface = ShopInk,
            onBackground = ShopInk
        ),
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ShopApp(vm: ShopViewModel = viewModel()) {
    ShopTheme {
        if (vm.currentUser == null) {
            LoginPage(vm)
            return@ShopTheme
        }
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

@Composable
private fun LoginPage(vm: ShopViewModel) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).align(Alignment.Center),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(22.dp)) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.padding(16.dp), tint = Color.White)
                }
                Text(if (vm.showRegister) "Create your account" else "Welcome back", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(if (vm.showRegister) "Join us for something delicious." else "Sign in to continue shopping.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (vm.showRegister) OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Person, null) })
                OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Email, null) })
                OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), leadingIcon = { Icon(Icons.Default.Lock, null) })
                vm.authError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { vm.authenticate(name, email, password) }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !vm.authLoading, shape = RoundedCornerShape(14.dp)) {
                    if (vm.authLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp) else Text(if (vm.showRegister) "Create account" else "Sign in")
                }
                TextButton(onClick = { vm.setRegisterMode(!vm.showRegister) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(if (vm.showRegister) "Already have an account? Sign in" else "New here? Create an account") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ShopTopBar(vm: ShopViewModel) {
    val detail = vm.page == AppPage.CATEGORY_DETAIL || vm.page == AppPage.PRODUCT_DETAIL || vm.page == AppPage.CART
    val title = when (vm.page) { AppPage.HOME -> "Shop"; AppPage.CATEGORIES -> "Categories"; AppPage.CATEGORY_DETAIL -> vm.selectedCategory; AppPage.PRODUCT_DETAIL -> "Product"; AppPage.ORDERS -> "Orders"; AppPage.CART -> "Cart" }
    TopAppBar(
        title = { Text(title) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        navigationIcon = { if (detail) IconButton(onClick = { vm.open(if (vm.page == AppPage.PRODUCT_DETAIL) vm.previousPage else if (vm.page == AppPage.CART) AppPage.HOME else AppPage.CATEGORIES) }) { Icon(Icons.Default.ArrowBack, "Back") } },
        actions = { if (vm.page != AppPage.CART) IconButton(onClick = { vm.open(AppPage.CART) }) { BadgedBox(badge = { if (vm.cartCount() > 0) Badge { Text(vm.cartCount().toString()) } }) { Icon(Icons.Default.ShoppingCart, "Cart") } } }
    )
}

@Composable private fun BottomNav(vm: ShopViewModel) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        val colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary
        )
        NavigationBarItem(selected = vm.page == AppPage.HOME, onClick = { vm.open(AppPage.HOME) }, icon = { Icon(Icons.Default.Home, "Home") }, label = { Text("Home") }, colors = colors)
        NavigationBarItem(selected = vm.page == AppPage.CATEGORIES || vm.page == AppPage.CATEGORY_DETAIL, onClick = { vm.open(AppPage.CATEGORIES) }, icon = { Icon(Icons.Default.List, "List") }, label = { Text("List") }, colors = colors)
        NavigationBarItem(selected = vm.page == AppPage.ORDERS, onClick = { vm.open(AppPage.ORDERS) }, icon = { Icon(Icons.Default.ShoppingBag, "Orders") }, label = { Text("Orders") }, colors = colors)
    }
}

@Composable private fun HomePage(vm: ShopViewModel) {
    val popular = vm.products.take(5)
    val newProducts = vm.products.drop(5).take(10)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { popular.size.coerceAtLeast(1) })
    LaunchedEffect(popular.size) { if (popular.isNotEmpty()) while (true) { delay(4000); pagerState.animateScrollToPage((pagerState.currentPage + 1) % popular.size) } }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("TODAY'S PICKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Text("Good food, ready for you", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("Browse fresh meals and pantry favorites.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item {
            Text("Popular products", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            if (popular.isNotEmpty()) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(230.dp)) { page ->
                    val product = popular[page]
                    Card(Modifier.fillMaxSize().clickable { vm.openProduct(product) }, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                        Box(Modifier.fillMaxSize()) {
                            AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.large), contentScale = ContentScale.Crop)
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.58f)).padding(14.dp)) { Text(product.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", color = Color.White) }
                        }
                    }
                }
            }
        }
        item { Text("New products", style = MaterialTheme.typography.titleLarge) }
        items(newProducts.chunked(2)) { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { product -> Box(Modifier.weight(1f)) { ProductCard(product, vm::openProduct, vm::add, isNew = true) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
    }
}

@Composable private fun CategoriesPage(vm: ShopViewModel) { LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("EXPLORE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Text("What are you craving?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) } }; items(vm.categories()) { category -> Card(Modifier.fillMaxWidth().clickable { vm.openCategory(category) }, shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Restaurant, null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.secondary) }; Spacer(Modifier.width(14.dp)); Column { Text(category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("${vm.products.count { it.category == category }} products", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Spacer(Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, "Open", tint = MaterialTheme.colorScheme.primary) } } } } }

@Composable private fun CategoryDetailPage(vm: ShopViewModel) { ProductGrid(vm.categoryProducts(), vm::openProduct, vm::add) }

@Composable private fun ProductGrid(products: List<Product>, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit) { LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(products) { ProductCard(it, onOpen, onAdd) } } }

@Composable private fun ProductCard(product: Product, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit, isNew: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth().height(280.dp).clickable { onOpen(product) },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Spacer(Modifier.height(8.dp))
            if (isNew) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) { Text("NEW", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
            Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Spacer(Modifier.weight(1f))
            Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = { onAdd(product) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Add to cart") }
        }
    }
}

@Composable private fun ProductDetailPage(vm: ShopViewModel) { val product = vm.selectedProduct ?: return; val related = vm.relatedProducts(product); LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { item { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(240.dp).clip(MaterialTheme.shapes.large), contentScale = ContentScale.Crop); Spacer(Modifier.height(14.dp)); Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) { Text(product.category, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(4.dp)); Text(product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text(product.description, color = MaterialTheme.colorScheme.onSurfaceVariant); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Button(onClick = { vm.add(product) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.AddShoppingCart, null); Spacer(Modifier.width(8.dp)); Text("Add to cart") } }; if (related.isNotEmpty()) item { Text("You may also like", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(related) { relatedProduct -> RelatedProductCard(relatedProduct, onOpen = { vm.openProduct(relatedProduct) }, onAdd = { vm.add(relatedProduct) }) } } } } }

@Composable private fun RelatedProductCard(product: Product, onOpen: () -> Unit, onAdd: () -> Unit) { Card(Modifier.width(180.dp).clickable(onClick = onOpen), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Column(Modifier.padding(10.dp)) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentScale = ContentScale.Crop); Spacer(Modifier.height(8.dp)); Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, fontWeight = FontWeight.Bold); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); TextButton(onClick = onAdd) { Text("Add") } } } }

@Composable private fun CartPage(vm: ShopViewModel) { val cartProducts = vm.cartProducts(); Column(Modifier.fillMaxSize().padding(16.dp)) { if (cartProducts.isEmpty()) { Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall); Text("Add something delicious from the List.") } else { LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(cartProducts) { product -> val quantity = vm.cart[product.id] ?: 0; Card { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(product.name, style = MaterialTheme.typography.titleMedium); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')} × $quantity") }; IconButton(onClick = { vm.remove(product) }) { Icon(Icons.Default.Remove, "Remove") }; Text(quantity.toString()); IconButton(onClick = { vm.add(product) }) { Icon(Icons.Default.Add, "Add") } } } } }; Button(onClick = vm::checkout, modifier = Modifier.fillMaxWidth()) { Text("Place order") } } } }

@Composable private fun OrdersPage(vm: ShopViewModel) {
    LaunchedEffect(Unit) { vm.refreshOrders() }
    when {
        vm.ordersLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        vm.ordersError != null -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("Unable to load orders", style = MaterialTheme.typography.headlineSmall); Text(vm.ordersError ?: ""); Button(onClick = vm::refreshOrders) { Text("Try again") } }
        vm.orders.isEmpty() -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("No orders yet", style = MaterialTheme.typography.headlineSmall); Text("Your completed orders will appear here.") }
        else -> LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(vm.orders.reversed()) { order ->
                val firstItem = order.items.firstOrNull()
                val firstProduct = firstItem?.let { item -> vm.products.find { it.id == item.productId } }
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (firstProduct != null) AsyncImage(model = firstProduct.imageUrl, contentDescription = firstProduct.name, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                        else Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Icon(Icons.Default.ShoppingBag, null, tint = MaterialTheme.colorScheme.primary) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Order ${order.id.take(8)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(firstProduct?.name ?: "${order.items.size} products", maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(order.status.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${'$'}${order.totalCents / 100}.${(order.totalCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
