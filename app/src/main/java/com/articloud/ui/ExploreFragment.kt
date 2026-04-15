package com.articloud.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.articloud.DetailActivity
import com.articloud.R
import com.articloud.adapter.ArtworkAdapter
import com.articloud.databinding.FragmentExploreBinding
import com.articloud.model.Artwork
import com.articloud.model.MockData
import com.articloud.model.remote.ObraResponse
import com.articloud.network.ApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private lateinit var artworkAdapter: ArtworkAdapter
    private var currentFilter = FilterState()
    private var currentQuery = ""
    private var searchJob: Job? = null

    private val chipCategories = listOf("Todos", "Abstracto", "Paisaje", "Figurativo", "Urbano")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        setupChips()
        setupRecycler()
        setupSearch()
        cargarTodasLasObras()
        return binding.root
    }

    private fun setupChips() {
        binding.chipGroup.removeAllViews()
        chipCategories.forEach { label ->
            val chip = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.chipGroup, false) as TextView
            chip.text = label
            updateChipStyle(chip, label == currentFilter.category)
            chip.setOnClickListener {
                currentFilter = currentFilter.copy(category = label)
                refreshChips()
                if (label == "Todos") {
                    cargarTodasLasObras()
                } else {
                    cargarPorCategoriaNombre(label)
                }
            }
            binding.chipGroup.addView(chip)
        }
    }

    private fun refreshChips() {
        for (i in 0 until binding.chipGroup.childCount) {
            val chip = binding.chipGroup.getChildAt(i) as TextView
            updateChipStyle(chip, chip.text == currentFilter.category)
        }
    }

    private fun updateChipStyle(chip: TextView, isSelected: Boolean) {
        chip.setBackgroundResource(
            if (isSelected) R.drawable.bg_chip_selected else R.drawable.bg_chip_normal
        )
        chip.setTextColor(
            requireContext().getColor(
                if (isSelected) R.color.black_main else android.R.color.darker_gray
            )
        )
    }

    private fun setupRecycler() {
        artworkAdapter = ArtworkAdapter(
            list = emptyList(),
            onClick = { artwork -> abrirDetalle(artwork) }
        )
        binding.recyclerExplore.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerExplore.adapter = artworkAdapter

        binding.btnFilter.setOnClickListener {
            val sheet = FilterBottomSheet(currentFilter) { newFilter ->
                currentFilter = newFilter
                refreshChips()
                aplicarFiltros(newFilter)
            }
            sheet.show(parentFragmentManager, "filter")
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s.toString().trim()
                // Debounce de 500ms para no spamear el backend
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(500)
                    if (currentQuery.isEmpty()) {
                        cargarTodasLasObras()
                    } else {
                        buscarPorTitulo(currentQuery)
                    }
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun cargarTodasLasObras() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.listarObras()
                if (response.isSuccessful && response.body() != null) {
                    mostrarObras(response.body()!!.map { it.toArtwork() })
                } else {
                    mostrarObras(MockData.artworks)
                }
            } catch (e: Exception) {
                mostrarObras(MockData.artworks)
            }
        }
    }

    private fun buscarPorTitulo(titulo: String) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.buscarPorTitulo(titulo)
                if (response.isSuccessful && response.body() != null) {
                    mostrarObras(response.body()!!.map { it.toArtwork() })
                } else {
                    mostrarObras(emptyList())
                }
            } catch (e: Exception) {
                // Fallback: filtrar localmente
                val local = MockData.artworks.filter {
                    it.name.contains(titulo, ignoreCase = true) ||
                            it.artist.contains(titulo, ignoreCase = true)
                }
                mostrarObras(local)
            }
        }
    }

    private fun cargarPorCategoriaNombre(nombre: String) {
        lifecycleScope.launch {
            try {
                // Primero obtenemos todas las obras y filtramos por categoría
                val response = ApiClient.service.listarObras()
                if (response.isSuccessful && response.body() != null) {
                    val filtradas = response.body()!!
                        .filter { it.categoria?.nombre?.equals(nombre, ignoreCase = true) == true }
                        .map { it.toArtwork() }
                    mostrarObras(filtradas)
                } else {
                    mostrarObras(emptyList())
                }
            } catch (e: Exception) {
                mostrarObras(MockData.artworks.filter { it.category == nombre })
            }
        }
    }

    private fun aplicarFiltros(filter: FilterState) {
        lifecycleScope.launch {
            try {
                var obras = ApiClient.service.listarObras().body()?.map { it.toArtwork() }
                    ?: MockData.artworks

                if (filter.category != "Todos") {
                    obras = obras.filter { it.category == filter.category }
                }

                if (filter.technique != "Todos") {
                    obras = obras.filter { it.technique == filter.technique }
                }

                obras = when (filter.priceRange) {
                    "Hasta S/500"  -> obras.filter { it.price <= 500 }
                    "S/500-1K"     -> obras.filter { it.price in 500.0..1000.0 }
                    "S/1K-2K"      -> obras.filter { it.price in 1000.0..2000.0 }
                    "S/2K+"        -> obras.filter { it.price > 2000 }
                    else           -> obras
                }

                mostrarObras(obras)
            } catch (e: Exception) {
                mostrarObras(emptyList())
            }
        }
    }

    private fun mostrarObras(obras: List<Artwork>) {
        if (_binding == null) return
        artworkAdapter.updateList(obras)
        val count = obras.size
        binding.txtResultCount.text = "$count obra${if (count != 1) "s" else ""} encontrada${if (count != 1) "s" else ""}"
        binding.recyclerExplore.visibility = if (obras.isEmpty()) View.GONE else View.VISIBLE
        binding.layoutEmpty.visibility = if (obras.isEmpty()) View.VISIBLE else View.GONE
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