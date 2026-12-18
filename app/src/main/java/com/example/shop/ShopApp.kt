package com.example.shop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val ShopCream = Color(0xFFFFFBF5)
private val ShopTomato = Color(0xFFE45B3F)
private val ShopTomatoDark = Color(0xFFB63D2B)
private val ShopInk = Color(0xFF2D2926)
private val ShopSage = Color(0xFFEAF2E6)

@Composable
fun ShopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ShopTomato, onPrimary = Color.White, primaryContainer = Color(0xFFFFE1D8),
            onPrimaryContainer = ShopTomatoDark, secondary = Color(0xFF73926B),
            secondaryContainer = ShopSage, background = ShopCream, surface = Color.White,
            onSurface = ShopInk, onBackground = ShopInk
        ),
        shapes = Shapes(small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp)),
        content = content
    )
}

@Composable
fun ShopApp(vm: ShopViewModel = viewModel()) {
    ShopTheme {
        if (vm.currentUser == null) {
            LoginPage(vm)
            return@ShopTheme
        }
        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(vm.orderSuccessMessage) { vm.orderSuccessMessage?.let { snackbarHostState.showSnackbar(it); vm.clearOrderSuccess() } }
        Scaffold(topBar = { ShopTopBar(vm) }, bottomBar = { BottomNav(vm) }, snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Box(Modifier
                .fillMaxSize()
                .padding(padding)) {
                when (vm.page) {
                    AppPage.HOME -> HomePage(vm)
                    AppPage.CATEGORIES -> CategoriesPage(vm)
                    AppPage.CATEGORY_DETAIL -> CategoryDetailPage(vm)
                    AppPage.PRODUCT_DETAIL -> ProductDetailPage(vm)
                    AppPage.ORDERS -> OrdersPage(vm)
                    AppPage.ORDER_DETAIL -> OrderDetailPage(vm)
                    AppPage.CART -> CartPage(vm)
                    AppPage.PERSONAL -> PersonalPage(vm)
                    AppPage.MONEY -> MoneyPage()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopTopBar(vm: ShopViewModel) {
    val detail = vm.page == AppPage.CATEGORY_DETAIL || vm.page == AppPage.PRODUCT_DETAIL || vm.page == AppPage.ORDER_DETAIL || vm.page == AppPage.CART || vm.page == AppPage.PERSONAL || vm.page == AppPage.MONEY
    val title = when (vm.page) {
        AppPage.HOME -> "Shop"; AppPage.CATEGORIES -> "Categories"; AppPage.CATEGORY_DETAIL -> vm.selectedCategory
        AppPage.PRODUCT_DETAIL -> "Product"; AppPage.ORDERS -> "Orders"; AppPage.ORDER_DETAIL -> "Order details"; AppPage.CART -> "Cart"
        AppPage.PERSONAL -> "Personal"; AppPage.MONEY -> "My money"
    }
    TopAppBar(
        title = { Text(title) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        navigationIcon = { if (detail) IconButton(onClick = { vm.open(when (vm.page) { AppPage.PRODUCT_DETAIL -> vm.previousPage; AppPage.ORDER_DETAIL -> AppPage.ORDERS; AppPage.CART -> AppPage.HOME; AppPage.MONEY -> AppPage.PERSONAL; AppPage.PERSONAL -> AppPage.HOME; else -> AppPage.CATEGORIES }) }) { Icon(Icons.Default.ArrowBack, "Back") } },
        actions = {
            if (vm.page != AppPage.CART && vm.page != AppPage.PERSONAL && vm.page != AppPage.MONEY) {
                val count = vm.cartCount()
                Box(Modifier.size(48.dp)) {
                    IconButton(onClick = { vm.open(AppPage.CART) }) {
                        Icon(Icons.Default.ShoppingCart, "Cart")
                    }
                    if (count > 0) Surface(
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 1.dp, y = (-1).dp).size(22.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (vm.page != AppPage.PERSONAL && vm.page != AppPage.MONEY) IconButton(onClick = { vm.open(AppPage.PERSONAL) }) { Icon(Icons.Default.AccountCircle, "Personal") }
        }
    )
}

@Composable
private fun BottomNav(vm: ShopViewModel) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        val colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.onPrimary, selectedTextColor = MaterialTheme.colorScheme.primary, indicatorColor = MaterialTheme.colorScheme.primary)
        NavigationBarItem(selected = vm.page == AppPage.HOME, onClick = { vm.open(AppPage.HOME) }, icon = { Icon(Icons.Default.Home, "Home") }, label = { Text("Home") }, colors = colors)
        NavigationBarItem(selected = vm.page == AppPage.CATEGORIES || vm.page == AppPage.CATEGORY_DETAIL, onClick = { vm.open(AppPage.CATEGORIES) }, icon = { Icon(Icons.Default.List, "List") }, label = { Text("List") }, colors = colors)
        NavigationBarItem(selected = vm.page == AppPage.ORDERS, onClick = { vm.open(AppPage.ORDERS) }, icon = { Icon(Icons.Default.ShoppingBag, "Orders") }, label = { Text("Orders") }, colors = colors)
    }
}
