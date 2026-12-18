package com.example.shop

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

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

enum class AppPage { HOME, CATEGORIES, CATEGORY_DETAIL, PRODUCT_DETAIL, ORDERS, ORDER_DETAIL, CART, PERSONAL, MONEY }

fun Product.price() = "${'$'}${priceCents / 100}.${(priceCents % 100).toString().padStart(2, '0')}"
