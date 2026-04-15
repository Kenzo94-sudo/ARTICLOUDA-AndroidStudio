package com.articloud

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.articloud.databinding.ActivityDetailBinding
import com.articloud.model.remote.CarritoAgregarRequest
import com.articloud.model.remote.FavoritoToggleRequest
import com.articloud.network.ApiClient
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private var obraId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadData()
        setupTabs()
        setupButtons()
    }

    private fun loadData() {
        obraId         = intent.getIntExtra("id", -1)
        val name       = intent.getStringExtra("name") ?: ""
        val artist     = intent.getStringExtra("artist") ?: ""
        val price      = intent.getDoubleExtra("price", 0.0)
        val image      = intent.getStringExtra("image")
        val desc       = intent.getStringExtra("desc") ?: ""
        val category   = intent.getStringExtra("category") ?: ""
        val size       = intent.getStringExtra("size") ?: ""
        val technique  = intent.getStringExtra("technique") ?: ""
        val year       = intent.getIntExtra("year", 2024)
        val rating     = intent.getFloatExtra("rating", 0f)
        val reviews    = intent.getIntExtra("reviewCount", 0)
        val freeShip   = intent.getBooleanExtra("hasFreeShipping", false)

        binding.txtMeta.text = "${category.uppercase()} · ${size.uppercase()} · ${technique.uppercase()}"
        binding.txtNameDetail.text = name
        binding.txtArtistDetail.text = "por $artist"
        binding.txtPriceDetail.text = "S/ ${String.format("%,.0f", price)}"
        binding.txtRatingDetail.text = rating.toString()
        binding.txtReviewsDetail.text = "($reviews)"
        binding.tagSize.text = "📐 $size"
        binding.tagTechnique.text = "🎨 $technique"
        binding.tagYear.text = "📅 $year"
        binding.layoutFreeShipping.visibility = if (freeShip) View.VISIBLE else View.GONE
        binding.txtDescription.text = desc

        // Tab Detalles
        binding.detailTechnique.text = technique
        binding.detailSize.text = size
        binding.detailYear.text = year.toString()
        binding.detailCategory.text = category
        binding.detailShipping.text = if (freeShip) "Gratis" else "A calcular"

        // Tab Reseñas
        binding.txtReviewScore.text = "$rating / 5.0"
        binding.txtReviewCount.text = "$reviews reseñas"

        Glide.with(this).load(image).centerCrop().into(binding.imgDetail)

        // Botón carrito según sesión
        if (SessionManager.isLogged(this)) {
            binding.btnAddCart.text = "Agregar al carrito · S/ ${String.format("%,.0f", price)}"
        } else {
            binding.btnAddCart.text = "🔒 Inicia sesión para comprar"
        }

        // Estado favorito
        checkFavorito()
    }

    private fun checkFavorito() {
        val idUsuario = SessionManager.getIdUsuario(this)
        if (idUsuario == -1 || obraId == -1) return

        lifecycleScope.launch {
            try {
                val response = ApiClient.service.checkFavorito(idUsuario, obraId)
                if (response.isSuccessful && response.body() != null) {
                    val esFav = response.body()!!["esFavorito"] ?: false
                    updateFavButton(esFav)
                }
            } catch (e: Exception) { /* ignorar */ }
        }
    }

    private fun updateFavButton(esFav: Boolean) {
        binding.btnShare.text = if (esFav) "♥" else "♡"
        binding.btnShare.setTextColor(
            if (esFav) Color.parseColor("#C8A96A") else Color.WHITE
        )
    }

    private fun setupTabs() {
        setActiveTab(binding.tabDescription)
        binding.tabDescription.setOnClickListener {
            setActiveTab(binding.tabDescription)
            binding.contentDescription.visibility = View.VISIBLE
            binding.contentDetails.visibility = View.GONE
            binding.contentReviews.visibility = View.GONE
        }
        binding.tabDetails.setOnClickListener {
            setActiveTab(binding.tabDetails)
            binding.contentDescription.visibility = View.GONE
            binding.contentDetails.visibility = View.VISIBLE
            binding.contentReviews.visibility = View.GONE
        }
        binding.tabReviews.setOnClickListener {
            setActiveTab(binding.tabReviews)
            binding.contentDescription.visibility = View.GONE
            binding.contentDetails.visibility = View.GONE
            binding.contentReviews.visibility = View.VISIBLE
        }
    }

    private fun setActiveTab(active: TextView) {
        listOf(binding.tabDescription, binding.tabDetails, binding.tabReviews).forEach { tab ->
            if (tab == active) {
                tab.setTextColor(Color.WHITE)
                tab.paintFlags = tab.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
            } else {
                tab.setTextColor(Color.parseColor("#666666"))
                tab.paintFlags = tab.paintFlags and android.graphics.Paint.UNDERLINE_TEXT_FLAG.inv()
            }
        }
    }

    private fun setupButtons() {
        binding.btnBack.setOnClickListener { finish() }

        // Botón favorito
        binding.btnShare.setOnClickListener {
            if (!SessionManager.isLogged(this)) {
                startActivity(android.content.Intent(this, LoginActivity::class.java))
                return@setOnClickListener
            }
            val idUsuario = SessionManager.getIdUsuario(this)
            if (obraId == -1) return@setOnClickListener

            lifecycleScope.launch {
                try {
                    val response = ApiClient.service.toggleFavorito(
                        FavoritoToggleRequest(idUsuario, obraId)
                    )
                    if (response.isSuccessful && response.body() != null) {
                        updateFavButton(response.body()!!.esFavorito)
                        val msg = if (response.body()!!.esFavorito) "♥ Agregado a favoritos"
                        else "Eliminado de favoritos"
                        Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@DetailActivity, "Error al actualizar favorito", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Botón carrito
        binding.btnAddCart.setOnClickListener {
            if (!SessionManager.isLogged(this)) {
                startActivity(android.content.Intent(this, LoginActivity::class.java))
                return@setOnClickListener
            }

            val idUsuario = SessionManager.getIdUsuario(this)
            if (obraId == -1) return@setOnClickListener

            binding.btnAddCart.isEnabled = false

            lifecycleScope.launch {
                try {
                    val response = ApiClient.service.agregarAlCarrito(
                        CarritoAgregarRequest(idUsuario, obraId, 1)
                    )
                    if (response.isSuccessful) {
                        binding.btnAddCart.text = "✓ En el carrito"
                        Toast.makeText(this@DetailActivity, "✓ Agregado al carrito", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@DetailActivity, "Error al agregar", Toast.LENGTH_SHORT).show()
                        binding.btnAddCart.isEnabled = true
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@DetailActivity, "Error de conexión", Toast.LENGTH_SHORT).show()
                    binding.btnAddCart.isEnabled = true
                }
            }
        }
    }
}