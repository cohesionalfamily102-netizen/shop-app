package com.example.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@Composable
fun HomePage(vm: ShopViewModel) {
    val popular = vm.products.take(5)
    val newProducts = vm.products.drop(5).take(10)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { popular.size.coerceAtLeast(1) })
    LaunchedEffect(popular.size) { if (popular.isNotEmpty()) while (true) { delay(4000); pagerState.animateScrollToPage((pagerState.currentPage + 1) % popular.size) } }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("TODAY'S PICKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold); Text("Good food, ready for you", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("Browse fresh meals and pantry favorites.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item {
            Text("Popular products", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(8.dp))
            if (popular.isNotEmpty()) HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(230.dp)) { page ->
                val product = popular[page]
                Card(Modifier.fillMaxSize().clickable { vm.openProduct(product) }, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                    Box(Modifier.fillMaxSize()) { AsyncImage(model = product.imageUrl, contentDescription = product.name, modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.large), contentScale = ContentScale.Crop); Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.58f)).padding(14.dp)) { Text(product.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text(product.price(), color = Color.White) } }
                }
            }
        }
        item { Text("New products", style = MaterialTheme.typography.titleLarge) }
        items(newProducts.chunked(2)) { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { product -> Box(Modifier.weight(1f)) { ProductCard(product, vm::openProduct, vm::add, isNew = true) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
    }
}

