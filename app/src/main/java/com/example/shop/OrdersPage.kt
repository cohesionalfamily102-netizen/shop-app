package com.example.shop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable fun OrdersPage(vm: ShopViewModel) { LaunchedEffect(Unit) { vm.refreshOrders() }; when { vm.ordersLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; vm.ordersError != null -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("Unable to load orders", style = MaterialTheme.typography.headlineSmall); Text(vm.ordersError ?: ""); Button(onClick = vm::refreshOrders) { Text("Try again") } }; vm.orders.isEmpty() -> Column(Modifier.fillMaxSize().padding(16.dp)) { Text("No orders yet", style = MaterialTheme.typography.headlineSmall); Text("Your completed orders will appear here.") }; else -> LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(vm.orders.reversed()) { order -> val firstItem = order.items.firstOrNull(); val firstProduct = firstItem?.let { item -> vm.products.find { it.id == item.productId } }; Card(Modifier.fillMaxWidth().clickable { vm.openOrder(order) }, shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { if (firstProduct != null) AsyncImage(model = firstProduct.imageUrl, contentDescription = firstProduct.name, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop) else Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Icon(Icons.Default.ShoppingBag, null, tint = MaterialTheme.colorScheme.primary) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text("Order ${order.id.take(8)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text(firstProduct?.name ?: "${order.items.size} products", maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(order.status.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium) }; Text("${'$'}${order.totalCents / 100}.${(order.totalCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) } } } } } }
