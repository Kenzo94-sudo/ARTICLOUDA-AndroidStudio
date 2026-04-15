package com.articloud.network

import com.articloud.model.remote.CarritoActualizarRequest
import com.articloud.model.remote.CarritoAgregarRequest
import com.articloud.model.remote.CarritoDetalleResponse
import com.articloud.model.remote.CategoriaResponse
import com.articloud.model.remote.FavoritoToggleRequest
import com.articloud.model.remote.FavoritoToggleResponse
import com.articloud.model.remote.LoginRequest
import com.articloud.model.remote.LoginResponse
import com.articloud.model.remote.ObraResponse
import com.articloud.model.remote.PedidoRequest
import com.articloud.model.remote.PedidoResponse
import com.articloud.model.remote.RegisterRequest
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ===== AUTH =====
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<LoginResponse>

    // ===== OBRAS =====
    @GET("api/obra")
    suspend fun listarObras(): Response<List<ObraResponse>>

    @GET("api/obra/{id}")
    suspend fun buscarObraPorId(@Path("id") id: Int): Response<ObraResponse>

    @GET("api/obra/titulo")
    suspend fun buscarPorTitulo(@Query("titulo") titulo: String): Response<List<ObraResponse>>

    @GET("api/obra/precio")
    suspend fun filtrarPorPrecio(
        @Query("min") min: Float,
        @Query("max") max: Float
    ): Response<List<ObraResponse>>

    @GET("api/obra/categoria/{id}")
    suspend fun listarPorCategoria(@Path("id") id: Int): Response<List<ObraResponse>>

    // ===== CATEGORÍAS =====
    @GET("api/categoria")
    suspend fun listarCategorias(): Response<List<CategoriaResponse>>

    // ===== FAVORITOS =====
    @GET("api/favorito/usuario/{id}")
    suspend fun favoritosPorUsuario(@Path("id") id: Int): Response<List<ObraResponse>>

    @POST("api/favorito/toggle")
    suspend fun toggleFavorito(@Body request: FavoritoToggleRequest): Response<FavoritoToggleResponse>

    @GET("api/favorito/check")
    suspend fun checkFavorito(
        @Query("idUsuario") idUsuario: Int,
        @Query("idObra") idObra: Int
    ): Response<Map<String, Boolean>>

    // ===== CARRITO =====
    @GET("api/carrito/{idUsuario}")
    suspend fun obtenerCarrito(@Path("idUsuario") idUsuario: Int): Response<List<CarritoDetalleResponse>>

    @POST("api/carrito/agregar")
    suspend fun agregarAlCarrito(@Body request: CarritoAgregarRequest): Response<CarritoDetalleResponse>

    @PUT("api/carrito/actualizar")
    suspend fun actualizarCarrito(@Body request: CarritoActualizarRequest): Response<Any>

    @DELETE("api/carrito/item/{idDetalle}")
    suspend fun eliminarItemCarrito(@Path("idDetalle") idDetalle: Int): Response<Void>

    @DELETE("api/carrito/vaciar/{idUsuario}")
    suspend fun vaciarCarrito(@Path("idUsuario") idUsuario: Int): Response<Void>

    // ===== PEDIDOS =====
    @GET("api/pedido/usuario/{id}")
    suspend fun pedidosPorUsuario(@Path("id") id: Int): Response<List<PedidoResponse>>

    @POST("api/pedido/crear")
    suspend fun crearPedido(@Body request: PedidoRequest): Response<PedidoResponse>
}