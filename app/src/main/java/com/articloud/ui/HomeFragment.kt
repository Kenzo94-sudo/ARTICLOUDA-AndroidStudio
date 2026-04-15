package com.articloud.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.articloud.DetailActivity
import com.articloud.LoginActivity
import com.articloud.ProfileActivity
import com.articloud.R
import com.articloud.SessionManager
import com.articloud.adapter.ArtworkAdapter
import com.articloud.adapter.CategoryAdapter
import com.articloud.databinding.FragmentHomeBinding
import com.articloud.model.Artwork
import com.articloud.model.Category
import com.articloud.model.FavoritesManager
import com.articloud.model.MockData
import com.articloud.model.remote.ObraResponse
import com.articloud.network.ApiClient
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var artworkAdapter: ArtworkAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        setupCategories()
        setupArtworks()
        setupClicks()
        cargarObras()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        updateHeader()
        sincronizarFavoritos()
    }

    private fun sincronizarFavoritos() {
        val idUsuario = SessionManager.getIdUsuario(requireContext())
        if (idUsuario == -1) return

        lifecycleScope.launch {
            try {
                val response = ApiClient.service.favoritosPorUsuario(idUsuario)
                if (response.isSuccessful && response.body() != null) {
                    val obras = response.body()!!.map { it.toArtwork() }
                    FavoritesManager.syncFromBackend(obras)
                    // Refrescar cards para mostrar ♥ correctamente
                    if (_binding != null) artworkAdapter.notifyDataSetChanged()
                }
            } catch (e: Exception) { /* ignorar */ }
        }
    }

    private fun setupCategories() {
        val cats = listOf(
            Category(0, "Todos", "◉"),
            Category(1, "Abstracto", "●"),
            Category(2, "Paisaje", "▲"),
            Category(3, "Figurativo", "◆"),
            Category(4, "Urbano", "■")
        )
        val catAdapter = CategoryAdapter(cats) { category, _ ->
            if (category.id == 0) cargarObras()
            else cargarPorCategoria(category.id)
        }
        binding.recyclerCategories.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recyclerCategories.adapter = catAdapter
    }

    private fun setupArtworks() {
        artworkAdapter = ArtworkAdapter(
            list = emptyList(),
            onFavoriteClick = { artwork ->
                toggleFavoritoDesdeHome(artwork)
            },
            onClick = { artwork -> abrirDetalle(artwork) }
        )
        binding.recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerView.adapter = artworkAdapter
    }

    private fun toggleFavoritoDesdeHome(artwork: Artwork) {
        val idUsuario = SessionManager.getIdUsuario(requireContext())
        if (idUsuario == -1) {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            return
        }
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.toggleFavorito(
                    com.articloud.model.remote.FavoritoToggleRequest(idUsuario, artwork.id)
                )
                if (response.isSuccessful) {
                    // Resincronizar favoritos del backend
                    sincronizarFavoritos()
                }
            } catch (e: Exception) {
                FavoritesManager.toggle(artwork)
                if (_binding != null) artworkAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun cargarObras() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.listarObras()
                if (response.isSuccessful && response.body() != null) {
                    val obras = response.body()!!.map { it.toArtwork() }
                    artworkAdapter.updateList(obras)
                    obras.maxByOrNull { it.price }?.let { setupFeatured(it) }
                } else {
                    usarMockData()
                }
            } catch (e: Exception) {
                usarMockData()
            }
        }
    }

    private fun cargarPorCategoria(idCategoria: Int) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.listarPorCategoria(idCategoria)
                if (response.isSuccessful) {
                    artworkAdapter.updateList(response.body()?.map { it.toArtwork() } ?: emptyList())
                }
            } catch (e: Exception) { /* ignorar */ }
        }
    }

    private fun usarMockData() {
        if (_binding == null) return
        artworkAdapter.updateList(MockData.artworks)
        setupFeatured(MockData.featuredArtwork)
    }

    private fun setupFeatured(artwork: Artwork) {
        if (_binding == null) return
        binding.txtFeaturedName.text = artwork.name
        binding.txtFeaturedArtist.text = "por ${artwork.artist}"
        binding.btnFeatured.text = "Ver obra · S/ ${String.format("%,.0f", artwork.price)}"
        Glide.with(this).load(artwork.image).centerCrop().into(binding.imgFeatured)
        binding.btnFeatured.setOnClickListener { abrirDetalle(artwork) }
    }

    private fun setupClicks() {
        binding.btnLogin.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.btnGuest.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.txtProfile.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
        }
        binding.txtVerTodas.setOnClickListener {
            (requireActivity() as? com.articloud.MainActivity)?.let {
                it.binding.bottomNav.selectedItemId = R.id.nav_explore
            }
        }
    }

    private fun updateHeader() {
        val isLogged = SessionManager.isLogged(requireContext())
        if (isLogged) {
            val name = SessionManager.getName(requireContext())
            binding.txtWelcome.text = "BIENVENIDO"
            binding.btnGuest.visibility = View.GONE
            binding.iconBell.visibility = View.VISIBLE
            binding.txtProfile.visibility = View.VISIBLE
            binding.txtProfile.text = name.first().uppercaseChar().toString()
            binding.layoutLogin.visibility = View.GONE
        } else {
            binding.txtWelcome.text = "EXPLORA SIN LÍMITES"
            binding.btnGuest.visibility = View.VISIBLE
            binding.iconBell.visibility = View.GONE
            binding.txtProfile.visibility = View.GONE
            binding.layoutLogin.visibility = View.VISIBLE
        }
    }

    private fun abrirDetalle(artwork: Artwork) {
        startActivity(Intent(requireContext(), DetailActivity::class.java).apply {
            putExtra("id", artwork.id)
            putExtra("name", artwork.name)
            putExtra("artist", artwork.artist)
            putExtra("price", artwork.price)
            putExtra("image", artwork.image)
            putExtra("desc", artwork.description)
            putExtra("category", artwork.category)
            putExtra("size", artwork.size)
            putExtra("technique", artwork.technique)
            putExtra("rating", artwork.rating)
            putExtra("reviewCount", artwork.reviewCount)
            putExtra("hasFreeShipping", artwork.hasFreeShipping)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

fun ObraResponse.toArtwork() = Artwork(
    id              = this.id,
    name            = this.titulo,
    artist          = "Artista",
    price           = this.precio.toDouble(),
    originalPrice   = null,
    image           = this.imageUrl ?: "",
    description     = this.descripcion ?: "",
    category        = this.categoria?.nombre ?: "",
    size            = "",
    technique       = "",
    year            = 2024,
    rating          = 4.5f,
    reviewCount     = 0,
    badge           = null,
    isFeatured      = false,
    hasFreeShipping = true
)