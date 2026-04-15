package com.articloud.model.remote

import com.google.gson.annotations.SerializedName

// ===== AUTH =====
data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val nombre: String, val email: String, val password: String)
data class LoginResponse(
    @SerializedName("idUsuario") val idUsuario: Int,
    @SerializedName("nombre")    val nombre: String,
    @SerializedName("email")     val email: String,
    @SerializedName("mensaje")   val mensaje: String
)

// ===== CATEGORÍA =====
data class CategoriaResponse(
    @SerializedName("id_categoria") val id: Int,
    @SerializedName("nombre")       val nombre: String,
    @SerializedName("descripcion")  val descripcion: String?
)

// ===== OBRAS =====
data class ObraResponse(
    @SerializedName("id_obra")       val id: Int,
    @SerializedName("titulo")        val titulo: String,
    @SerializedName("descripcion")   val descripcion: String?,
    @SerializedName("precio")        val precio: Float,
    @SerializedName("stock")         val stock: Int,
    @SerializedName("image_url")     val imageUrl: String?,
    @SerializedName("fechaCreacion") val fechaCreacion: String?,
    @SerializedName("categoria")     val categoria: CategoriaResponse?
)

// ===== FAVORITOS =====
data class FavoritoToggleRequest(val idUsuario: Int, val idObra: Int)
data class FavoritoToggleResponse(
    @SerializedName("accion")     val accion: String,
    @SerializedName("esFavorito") val esFavorito: Boolean
)

// ===== CARRITO =====
data class CarritoAgregarRequest(
    val idUsuario: Int,
    val idObra: Int,
    val cantidad: Int = 1
)

data class CarritoActualizarRequest(
    val idDetalle: Int,
    val cantidad: Int
)

data class CarritoDetalleResponse(
    @SerializedName("id_detalle") val idDetalle: Int,
    @SerializedName("cantidad")   val cantidad: Int,
    @SerializedName("precio")     val precio: Float,
    @SerializedName("obras")      val obra: ObraResponse?,
    @SerializedName("carrito")    val carrito: CarritoResponse?
)

data class CarritoResponse(
    @SerializedName("id_carrito") val idCarrito: Int
)

// ===== PEDIDOS =====
data class PedidoRequest(val idUsuario: Int, val idObra: Int)
data class PedidoResponse(
    @SerializedName("id_pedidos")  val id: Int,
    @SerializedName("total")       val total: Float,
    @SerializedName("estado")      val estado: String?,
    @SerializedName("fechaPedido") val fechaPedido: String?,
    @SerializedName("obra")        val obra: ObraResponse?
)