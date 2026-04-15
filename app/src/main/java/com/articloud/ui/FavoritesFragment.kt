package com.articloud.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.articloud.DetailActivity
import com.articloud.LoginActivity
import com.articloud.R
import com.articloud.SessionManager
import com.articloud.adapter.ArtworkAdapter
import com.articloud.databinding.FragmentFavoritesBinding
import com.articloud.model.Artwork
import com.articloud.model.FavoritesManager
import com.articloud.model.remote.FavoritoToggleRequest
import com.articloud.network.ApiClient
import kotlinx.coroutines.launch

class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!
    private lateinit var favAdapter: ArtworkAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        setupRecycler()
        setupClicks()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        cargarFavoritos()
    }

    private fun setupRecycler() {
        favAdapter = ArtworkAdapter(
            list = emptyList(),
            onFavoriteClick = { artwork ->
                toggleFavorito(artwork)
            },
            onClick = { artwork -> abrirDetalle(artwork) }
        )
        binding.recyclerFavorites.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerFavorites.adapter = favAdapter
    }

    private fun setupClicks() {
        binding.btnLoginFav.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.btnExploreFavGuest.setOnClickListener { navegarExplorar() }
        binding.btnExploreFavEmpty.setOnClickListener { navegarExplorar() }
    }

    private fun cargarFavoritos() {
        if (_binding == null) return

        val isLogged = SessionManager.isLogged(requireContext())

        if (!isLogged) {
            binding.layoutGuest.visibility  = View.VISIBLE
            binding.layoutEmpty.visibility  = View.GONE
            binding.layoutContent.visibility = View.GONE
            return
        }

        val idUsuario = SessionManager.getIdUsuario(requireContext())

        lifecycleScope.launch {
            try {
                val response = ApiClient.service.favoritosPorUsuario(idUsuario)
                if (response.isSuccessful && response.body() != null) {
                    val obras = response.body()!!.map { it.toArtwork() }
                    // Sincronizar con FavoritesManager local
                    FavoritesManager.syncFromBackend(obras)
                    mostrarFavoritos(obras)
                } else {
                    mostrarFavoritos(FavoritesManager.getItems())
                }
            } catch (e: Exception) {
                mostrarFavoritos(FavoritesManager.getItems())
            }
        }
    }

    private fun mostrarFavoritos(obras: List<Artwork>) {
        if (_binding == null) return
        when {
            obras.isEmpty() -> {
                binding.layoutGuest.visibility   = View.GONE
                binding.layoutEmpty.visibility   = View.VISIBLE
                binding.layoutContent.visibility = View.GONE
            }
            else -> {
                binding.layoutGuest.visibility   = View.GONE
                binding.layoutEmpty.visibility   = View.GONE
                binding.layoutContent.visibility = View.VISIBLE
                favAdapter.updateList(obras)
                val count = obras.size
                binding.txtFavCount.text = "$count obra${if (count != 1) "s" else ""} guardada${if (count != 1) "s" else ""}"
            }
        }
    }

    private fun toggleFavorito(artwork: Artwork) {
        val idUsuario = SessionManager.getIdUsuario(requireContext())
        if (idUsuario == -1) return

        lifecycleScope.launch {
            try {
                ApiClient.service.toggleFavorito(
                    FavoritoToggleRequest(idUsuario, artwork.id)
                )
                // Recargar lista
                cargarFavoritos()
            } catch (e: Exception) {
                FavoritesManager.toggle(artwork)
                mostrarFavoritos(FavoritesManager.getItems())
            }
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

    private fun navegarExplorar() {
        (requireActivity() as? com.articloud.MainActivity)?.let {
            it.binding.bottomNav.selectedItemId = R.id.nav_explore
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}