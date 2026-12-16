package com.example.shop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable fun CartPage(vm: ShopViewModel) { val cartProducts = vm.cartProducts(); Column(Modifier.fillMaxSize().padding(16.dp)) { if (cartProducts.isEmpty()) { Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall); Text("Add something delicious from the List.") } else { LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(cartProducts) { product -> val quantity = vm.cart[product.id] ?: 0; Card(shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, fontWeight = FontWeight.Bold); Text("${'$'}${product.priceCents / 100}.${(product.priceCents % 100).toString().padStart(2, '0')} × $quantity", color = MaterialTheme.colorScheme.onSurfaceVariant) }; IconButton(onClick = { vm.remove(product) }) { Icon(Icons.Default.Remove, "Remove") }; Text(quantity.toString(), fontWeight = FontWeight.Bold); IconButton(onClick = { vm.add(product) }) { Icon(Icons.Default.Add, "Add") } } } } }; Button(onClick = vm::checkout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("Place order") } } } }
