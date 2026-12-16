package com.example.shop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginPage(vm: ShopViewModel) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(22.dp)) { Icon(Icons.Default.Restaurant, null, modifier = Modifier.padding(16.dp), tint = Color.White) }
                Text(if (vm.showRegister) "Create your account" else "Welcome back", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(if (vm.showRegister) "Join us for something delicious." else "Sign in to continue shopping.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (vm.showRegister) OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Person, null) })
                OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Email, null) })
                OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), leadingIcon = { Icon(Icons.Default.Lock, null) })
                vm.authError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                Button(onClick = { vm.authenticate(name, email, password) }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !vm.authLoading, shape = RoundedCornerShape(14.dp)) {
                    if (vm.authLoading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp) else Text(if (vm.showRegister) "Create account" else "Sign in")
                }
                TextButton(onClick = { vm.setRegisterMode(!vm.showRegister) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(if (vm.showRegister) "Already have an account? Sign in" else "New here? Create an account") }
            }
        }
    }
}
