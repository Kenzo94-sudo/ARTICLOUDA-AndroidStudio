package com.articloud.model.remote

import com.google.gson.annotations.SerializedName

// ===== AUTH =====

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class LoginResponse(
    @SerializedName("idUsuario") val idUsuario: Int,
    @SerializedName("nombre")    val nombre: String,
    @SerializedName("email")     val email: String,
    @SerializedName("mensaje")   val mensaje: String
)

// ===== OBRAS =====

data class CategoriaResponse(
    @SerializedName("id_categoria") val id: Int,
    @SerializedName("nombre")       val nombre: String,
    @SerializedName("descripcion")  val descripcion: String?
)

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

// ===== PEDIDOS =====

data class PedidoRequest(
    val idUsuario: Int,
    val idObra: Int
)

data class PedidoResponse(
    @SerializedName("id_pedidos")   val id: Int,
    @SerializedName("total")        val total: Float,
    @SerializedName("estado")       val estado: String?,
    @SerializedName("fechaPedido")  val fechaPedido: String?,
    @SerializedName("obra")         val obra: ObraResponse?,
)