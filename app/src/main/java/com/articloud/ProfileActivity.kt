package com.articloud

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.articloud.databinding.ActivityProfileBinding
import com.articloud.model.CartManager
import com.articloud.model.FavoritesManager
import com.articloud.network.ApiClient
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    private val menuItems = listOf(
        Triple(R.id.menuOrders,        "📦", "Mis pedidos"),
        Triple(R.id.menuNotifications, "🔔", "Notificaciones"),
        Triple(R.id.menuPayment,       "💳", "Métodos de pago"),
        Triple(R.id.menuAddresses,     "📍", "Direcciones guardadas"),
        Triple(R.id.menuReferrals,     "🎁", "Programa de referidos"),
        Triple(R.id.menuReviews,       "⭐", "Mis reseñas"),
        Triple(R.id.menuSecurity,      "🔒", "Seguridad")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.parseColor("#0D0D0D")
        window.decorView.systemUiVisibility = 0

        loadUserData()
        setupMenu()
        setupButtons()
        cargarPedidos()
    }

    override fun onResume() {
        super.onResume()
        loadUserData()
    }

    private fun loadUserData() {
        val name  = SessionManager.getName(this)
        val email = SessionManager.getEmail(this)

        binding.txtName.text    = name
        binding.txtEmail.text   = email
        binding.txtInitial.text = if (name.isNotEmpty()) name.first().uppercaseChar().toString() else "?"
        binding.txtFavCount.text    = FavoritesManager.getCount().toString()
        binding.txtPurchaseCount.text = "0"
        binding.txtReviewCount.text   = "0"
    }

    private fun cargarPedidos() {
        val idUsuario = SessionManager.getIdUsuario(this)
        if (idUsuario == -1) return

        lifecycleScope.launch {
            try {
                val response = ApiClient.service.pedidosPorUsuario(idUsuario)
                if (response.isSuccessful && response.body() != null) {
                    val pedidos = response.body()!!
                    binding.txtPurchaseCount.text = pedidos.size.toString()
                }
            } catch (e: Exception) { /* ignorar */ }
        }
    }

    private fun setupMenu() {
        menuItems.forEach { (viewId, icon, label) ->
            val menuView = findViewById<View>(viewId)
            menuView?.let {
                it.findViewById<TextView>(R.id.txtMenuIcon)?.text  = icon
                it.findViewById<TextView>(R.id.txtMenuLabel)?.text = label
                it.setOnClickListener {
                    Toast.makeText(this, "$label — próximamente", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupButtons() {
        binding.btnEdit.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            SessionManager.logout(this)
            CartManager.clear()
            FavoritesManager.syncFromBackend(emptyList())
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            })
            finish()
        }
    }
}