package com.articloud.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.articloud.CheckoutActivity
import com.articloud.LoginActivity
import com.articloud.R
import com.articloud.SessionManager
import com.articloud.adapter.CartAdapter
import com.articloud.databinding.FragmentCartBinding
import com.articloud.model.CartManager
import com.articloud.model.remote.CarritoAgregarRequest
import com.articloud.model.remote.CarritoActualizarRequest
import com.articloud.model.remote.CarritoDetalleResponse
import com.articloud.network.ApiClient
import kotlinx.coroutines.launch

class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    private lateinit var cartAdapter: CartAdapter
    private var itemsBackend = mutableListOf<CarritoDetalleResponse>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        setupRecycler()
        setupClicks()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        cargarCarrito()
    }

    private fun setupRecycler() {
        cartAdapter = CartAdapter(
            items = CartManager.getItems(),
            onIncrease = { item ->
                val idUsuario = SessionManager.getIdUsuario(requireContext())
                if (idUsuario != -1) {
                    val backendItem = itemsBackend.find { it.obra?.id == item.artwork.id }
                    if (backendItem != null) {
                        actualizarCantidadBackend(backendItem.idDetalle, backendItem.cantidad + 1)
                    }
                } else {
                    CartManager.increaseQuantity(item.artwork.id)
                    refreshLocal()
                }
            },
            onDecrease = { item ->
                val idUsuario = SessionManager.getIdUsuario(requireContext())
                if (idUsuario != -1) {
                    val backendItem = itemsBackend.find { it.obra?.id == item.artwork.id }
                    if (backendItem != null) {
                        val nuevaCantidad = backendItem.cantidad - 1
                        if (nuevaCantidad <= 0) {
                            eliminarItemBackend(backendItem.idDetalle)
                        } else {
                            actualizarCantidadBackend(backendItem.idDetalle, nuevaCantidad)
                        }
                    }
                } else {
                    CartManager.decreaseQuantity(item.artwork.id)
                    refreshLocal()
                }
            },
            onRemove = { item ->
                val idUsuario = SessionManager.getIdUsuario(requireContext())
                if (idUsuario != -1) {
                    val backendItem = itemsBackend.find { it.obra?.id == item.artwork.id }
                    if (backendItem != null) eliminarItemBackend(backendItem.idDetalle)
                } else {
                    CartManager.removeItem(item.artwork.id)
                    refreshLocal()
                    Toast.makeText(requireContext(), "Obra eliminada", Toast.LENGTH_SHORT).show()
                }
            }
        )
        binding.recyclerCart.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerCart.adapter = cartAdapter
    }

    private fun setupClicks() {
        binding.btnLoginCart.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.btnExploreGuest.setOnClickListener { navegarExplorar() }
        binding.btnExploreEmpty.setOnClickListener { navegarExplorar() }
        binding.btnCheckout.setOnClickListener {
            startActivity(Intent(requireContext(), CheckoutActivity::class.java))
        }
    }

    private fun cargarCarrito() {
        if (_binding == null) return

        val isLogged = SessionManager.isLogged(requireContext())

        if (!isLogged) {
            mostrarEstado("guest")
            return
        }

        val idUsuario = SessionManager.getIdUsuario(requireContext())

        lifecycleScope.launch {
            try {
                val response = ApiClient.service.obtenerCarrito(idUsuario)
                if (response.isSuccessful && response.body() != null) {
                    itemsBackend = response.body()!!.toMutableList()
                    // Sincronizar CartManager local con datos del backend
                    sincronizarCartManager(itemsBackend)
                    refreshUI()
                } else {
                    refreshLocal()
                }
            } catch (e: Exception) {
                refreshLocal()
            }
        }
    }

    private fun sincronizarCartManager(items: List<CarritoDetalleResponse>) {
        CartManager.clear()
        items.forEach { detalle ->
            detalle.obra?.let { obra ->
                val artwork = obra.toArtwork()
                repeat(detalle.cantidad) {
                    CartManager.addItem(artwork)
                }
            }
        }
    }

    private fun actualizarCantidadBackend(idDetalle: Int, cantidad: Int) {
        lifecycleScope.launch {
            try {
                ApiClient.service.actualizarCarrito(CarritoActualizarRequest(idDetalle, cantidad))
                cargarCarrito()
            } catch (e: Exception) { cargarCarrito() }
        }
    }

    private fun eliminarItemBackend(idDetalle: Int) {
        lifecycleScope.launch {
            try {
                ApiClient.service.eliminarItemCarrito(idDetalle)
                Toast.makeText(requireContext(), "Obra eliminada", Toast.LENGTH_SHORT).show()
                cargarCarrito()
            } catch (e: Exception) { cargarCarrito() }
        }
    }

    private fun refreshLocal() {
        if (_binding == null) return
        cartAdapter.updateItems(CartManager.getItems())
        refreshUI()
    }

    private fun refreshUI() {
        if (_binding == null) return
        val items = CartManager.getItems()

        when {
            items.isEmpty() -> mostrarEstado("empty")
            else -> {
                mostrarEstado("content")
                cartAdapter.updateItems(items)

                val count = CartManager.getTotalCount()
                binding.txtItemCount.text = "$count obra${if (count != 1) "s" else ""}"

                val subtotal  = CartManager.getSubtotal()
                val freeShip  = CartManager.hasFreeShipping()
                binding.txtSubtotal.text = "S/ ${String.format("%,.0f", subtotal)}"
                binding.txtShipping.text = if (freeShip) "Gratis" else "A calcular"
                binding.txtTotal.text    = "S/ ${String.format("%,.0f", subtotal)}"
                binding.btnCheckout.text = "Proceder al pago · S/ ${String.format("%,.0f", subtotal)}"
                binding.layoutFreeShipping.visibility = if (freeShip) View.VISIBLE else View.GONE

                updateBadge(count)
            }
        }
    }

    private fun mostrarEstado(estado: String) {
        if (_binding == null) return
        binding.layoutGuest.visibility   = if (estado == "guest")   View.VISIBLE else View.GONE
        binding.layoutEmpty.visibility   = if (estado == "empty")   View.VISIBLE else View.GONE
        binding.layoutContent.visibility = if (estado == "content") View.VISIBLE else View.GONE
        if (estado != "content") updateBadge(0)
    }

    private fun updateBadge(count: Int) {
        val activity = requireActivity() as? com.articloud.MainActivity ?: return
        val badge = activity.binding.bottomNav.getOrCreateBadge(R.id.nav_cart)
        if (count > 0) {
            badge.isVisible = true
            badge.number = count
            badge.backgroundColor = requireContext().getColor(R.color.gold)
            badge.badgeTextColor  = requireContext().getColor(R.color.black_main)
        } else {
            badge.isVisible = false
        }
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