package com.example.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun OrderDetailPage(vm: ShopViewModel) {
    val order = vm.selectedOrder ?: return
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Order ${order.id.take(8)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(order.status.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.primary)
            }
        }
        item { Text("Products", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(order.items) { item ->
            val product = vm.products.find { it.id == item.productId }
            val name = product?.name ?: item.name.ifBlank { "Product" }
            val unitPrice = if (item.unitPriceCents > 0) item.unitPriceCents else product?.priceCents ?: 0
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (product != null) AsyncImage(model = product.imageUrl, contentDescription = name, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                    else Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Icon(Icons.Default.ShoppingBag, null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, fontWeight = FontWeight.Bold)
                        Text("${'$'}${unitPrice / 100}.${(unitPrice % 100).toString().padStart(2, '0')} × ${item.quantity}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${'$'}${unitPrice * item.quantity / 100}.${((unitPrice * item.quantity) % 100).toString().padStart(2, '0')}", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${'$'}${order.totalCents / 100}.${(order.totalCents % 100).toString().padStart(2, '0')}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
