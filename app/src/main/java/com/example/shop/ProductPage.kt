package com.example.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable fun ProductDetailPage(vm: ShopViewModel) { val product = vm.selectedProduct ?: return; val related = vm.relatedProducts(product); LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { item { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(240.dp).clip(MaterialTheme.shapes.large), contentScale = ContentScale.Crop); Spacer(Modifier.height(14.dp)); Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) { Text(product.category, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(4.dp)); Text(product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text(product.description, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(product.price(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Button(onClick = { vm.add(product) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.AddShoppingCart, null); Spacer(Modifier.width(8.dp)); Text("Add to cart") } }; if (related.isNotEmpty()) item { Text("You may also like", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(related) { relatedProduct -> RelatedProductCard(relatedProduct, onOpen = { vm.openProduct(relatedProduct) }, onAdd = { vm.add(relatedProduct) }) } } } } }
@Composable private fun RelatedProductCard(product: Product, onOpen: () -> Unit, onAdd: () -> Unit) { Card(Modifier.width(180.dp).height(240.dp).clickable(onClick = onOpen), shape = MaterialTheme.shapes.medium, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Column(Modifier.fillMaxSize().padding(10.dp)) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentScale = ContentScale.Crop); Spacer(Modifier.height(8.dp)); Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, fontWeight = FontWeight.Bold); Text(product.price(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Add to cart") } } } }
