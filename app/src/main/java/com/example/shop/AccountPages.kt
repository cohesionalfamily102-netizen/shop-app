package com.example.shop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable fun PersonalPage(vm: ShopViewModel) { val user = vm.currentUser ?: return; LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { item { Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) { Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(18.dp)) { Icon(Icons.Default.Person, null, modifier = Modifier.padding(14.dp), tint = Color.White) }; Spacer(Modifier.width(14.dp)); Column { Text(user.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant) } } } }; item { Text("Account", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Card(Modifier.fillMaxWidth().clickable { vm.open(AppPage.MONEY) }, shape = MaterialTheme.shapes.medium) { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.AccountBalanceWallet, null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.secondary) }; Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("My money", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("View your balance and transactions", color = MaterialTheme.colorScheme.onSurfaceVariant) }; Icon(Icons.Default.ChevronRight, "Open", tint = MaterialTheme.colorScheme.primary) } } }; item { OutlinedButton(onClick = vm::logout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp)); Text("Log out") } } } }
@Composable fun MoneyPage() { LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { item { Text("Your balance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(8.dp)); Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) { Column(Modifier.padding(24.dp)) { Text("Available money", color = Color.White.copy(alpha = 0.8f)); Text("$0.00", style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold); Text("Your balance will appear here.", color = Color.White.copy(alpha = 0.8f)) } } }; item { Text("Recent activity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.ReceiptLong, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Column { Text("No transactions yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("Your money activity will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant) } } } } } }
