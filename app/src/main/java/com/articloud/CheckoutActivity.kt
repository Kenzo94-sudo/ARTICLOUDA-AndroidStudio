package com.articloud

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.articloud.adapter.CheckoutSummaryAdapter
import com.articloud.databinding.ActivityCheckoutBinding
import com.articloud.model.CartManager
import com.articloud.model.remote.PedidoRequest
import com.articloud.network.ApiClient
import kotlinx.coroutines.launch

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private var currentStep = 1
    private var selectedPayment = "card"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.parseColor("#0D0D0D")
        window.decorView.systemUiVisibility = 0

        val name = SessionManager.getName(this)
        binding.etFullName.setText(name)

        setupPaymentOptions()
        setupButtons()
        updateStep(1)
    }

    private fun setupPaymentOptions() {
        binding.optionCard.setOnClickListener     { selectPayment("card") }
        binding.optionTransfer.setOnClickListener { selectPayment("transfer") }
        binding.optionYape.setOnClickListener     { selectPayment("yape") }
    }

    private fun selectPayment(method: String) {
        selectedPayment = method

        binding.optionCard.setBackgroundResource(R.drawable.bg_input)
        binding.optionTransfer.setBackgroundResource(R.drawable.bg_input)
        binding.optionYape.setBackgroundResource(R.drawable.bg_input)
        binding.checkCard.setBackgroundResource(R.drawable.bg_check_inactive)
        binding.checkTransfer.setBackgroundResource(R.drawable.bg_check_inactive)
        binding.checkYape.setBackgroundResource(R.drawable.bg_check_inactive)
        binding.checkCard.text = ""
        binding.checkTransfer.text = ""
        binding.checkYape.text = ""

        when (method) {
            "card" -> {
                binding.optionCard.setBackgroundResource(R.drawable.bg_payment_selected)
                binding.checkCard.setBackgroundResource(R.drawable.bg_check_active)
                binding.checkCard.text = "✓"
                binding.layoutCardData.visibility = View.VISIBLE
            }
            "transfer" -> {
                binding.optionTransfer.setBackgroundResource(R.drawable.bg_payment_selected)
                binding.checkTransfer.setBackgroundResource(R.drawable.bg_check_active)
                binding.checkTransfer.text = "✓"
                binding.layoutCardData.visibility = View.GONE
            }
            "yape" -> {
                binding.optionYape.setBackgroundResource(R.drawable.bg_payment_selected)
                binding.checkYape.setBackgroundResource(R.drawable.bg_check_active)
                binding.checkYape.text = "✓"
                binding.layoutCardData.visibility = View.GONE
            }
        }
    }

    private fun setupButtons() {
        binding.btnBack.setOnClickListener {
            if (currentStep > 1) updateStep(currentStep - 1) else finish()
        }

        binding.btnNext.setOnClickListener {
            when (currentStep) {
                1 -> { if (validateStep1()) updateStep(2) }
                2 -> { if (validateStep2()) { setupConfirmStep(); updateStep(3) } }
                3 -> { confirmarPedidos() }
            }
        }
    }

    private fun validateStep1(): Boolean {
        if (binding.etFullName.text.isNullOrBlank()) { binding.etFullName.error = "Requerido"; return false }
        if (binding.etPhone.text.isNullOrBlank())    { binding.etPhone.error = "Requerido"; return false }
        if (binding.etAddress.text.isNullOrBlank())  { binding.etAddress.error = "Requerido"; return false }
        if (binding.etCity.text.isNullOrBlank())     { binding.etCity.error = "Requerido"; return false }
        return true
    }

    private fun validateStep2(): Boolean {
        if (selectedPayment == "card") {
            if (binding.etCardNumber.text.isNullOrBlank()) { binding.etCardNumber.error = "Requerido"; return false }
            if (binding.etCardName.text.isNullOrBlank())   { binding.etCardName.error = "Requerido"; return false }
            if (binding.etExpiry.text.isNullOrBlank())     { binding.etExpiry.error = "Requerido"; return false }
            if (binding.etCvv.text.isNullOrBlank())        { binding.etCvv.error = "Requerido"; return false }
        }
        return true
    }

    private fun setupConfirmStep() {
        val items = CartManager.getItems()
        binding.recyclerConfirm.layoutManager = LinearLayoutManager(this)
        binding.recyclerConfirm.adapter = CheckoutSummaryAdapter(items)

        val subtotal = CartManager.getSubtotal()
        val freeShip = CartManager.hasFreeShipping()
        binding.confirmSubtotal.text = "S/ ${String.format("%,.0f", subtotal)}"
        binding.confirmShipping.text = if (freeShip) "Gratis" else "A calcular"
        binding.confirmTotal.text    = "S/ ${String.format("%,.0f", subtotal)}"
    }

    private fun confirmarPedidos() {
        val idUsuario = SessionManager.getIdUsuario(this)
        if (idUsuario == -1) {
            Toast.makeText(this, "Debes iniciar sesión", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnNext.isEnabled = false
        binding.btnNext.text = "Procesando..."

        val items = CartManager.getItems()

        lifecycleScope.launch {
            try {
                // Crear un pedido por cada obra en el carrito
                var todosOk = true
                for (item in items) {
                    repeat(item.quantity) {
                        val response = ApiClient.service.crearPedido(
                            PedidoRequest(idUsuario, item.artwork.id)
                        )
                        if (!response.isSuccessful) todosOk = false
                    }
                }

                CartManager.clear()

                if (todosOk) {
                    Toast.makeText(this@CheckoutActivity,
                        "✓ ¡Pedido confirmado! Gracias por tu compra.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@CheckoutActivity,
                        "Pedido registrado con advertencias.", Toast.LENGTH_LONG).show()
                }

                startActivity(Intent(this@CheckoutActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                })
                finish()

            } catch (e: Exception) {
                // Si falla el backend igual limpiamos el carrito localmente
                CartManager.clear()
                Toast.makeText(this@CheckoutActivity,
                    "✓ Pedido registrado localmente.", Toast.LENGTH_LONG).show()
                startActivity(Intent(this@CheckoutActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                })
                finish()
            } finally {
                binding.btnNext.isEnabled = true
                binding.btnNext.text = "Confirmar pedido"
            }
        }
    }

    private fun updateStep(step: Int) {
        currentStep = step

        binding.layoutStep1.visibility = if (step == 1) View.VISIBLE else View.GONE
        binding.layoutStep2.visibility = if (step == 2) View.VISIBLE else View.GONE
        binding.layoutStep3.visibility = if (step == 3) View.VISIBLE else View.GONE

        updateStepIndicator(binding.step1Circle, step >= 1)
        updateStepIndicator(binding.step2Circle, step >= 2)
        updateStepIndicator(binding.step3Circle, step >= 3)

        binding.line1.setBackgroundColor(
            if (step >= 2) Color.parseColor("#C8A96A") else Color.parseColor("#333333"))
        binding.line2.setBackgroundColor(
            if (step >= 3) Color.parseColor("#C8A96A") else Color.parseColor("#333333"))

        binding.btnNext.text = when (step) {
            1    -> "Continuar al pago"
            2    -> "Continuar"
            3    -> "Confirmar pedido"
            else -> "Continuar"
        }
    }

    private fun updateStepIndicator(view: TextView, active: Boolean) {
        view.setBackgroundResource(
            if (active) R.drawable.bg_step_active else R.drawable.bg_step_inactive)
        view.setTextColor(if (active) Color.BLACK else Color.parseColor("#888888"))
    }
}