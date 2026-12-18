package com.example.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Restaurant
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
fun CategoriesPage(vm: ShopViewModel) { LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("EXPLORE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Text("What are you craving?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) } }; items(vm.categories()) { category -> Card(Modifier.fillMaxWidth().clickable { vm.openCategory(category) }, shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Restaurant, null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.secondary) }; Spacer(Modifier.width(14.dp)); Column { Text(category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("${vm.products.count { it.category == category }} products", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Spacer(Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, "Open", tint = MaterialTheme.colorScheme.primary) } } } } }
@Composable fun CategoryDetailPage(vm: ShopViewModel) { ProductGrid(vm.categoryProducts(), vm::openProduct, vm::add) }
@Composable private fun ProductGrid(products: List<Product>, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit) { LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(products) { ProductCard(it, onOpen, onAdd) } } }
@Composable fun ProductCard(product: Product, onOpen: (Product) -> Unit, onAdd: (Product) -> Unit, isNew: Boolean = false) { Card(Modifier.fillMaxWidth().height(280.dp).clickable { onOpen(product) }, shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) { Column(Modifier.fillMaxWidth().padding(10.dp)) { Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }; Spacer(Modifier.height(8.dp)); if (isNew) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) { Text("NEW", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }; Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 2); Spacer(Modifier.weight(1f)); Text(product.price(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Button(onClick = { onAdd(product) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Add to cart") } } } }
