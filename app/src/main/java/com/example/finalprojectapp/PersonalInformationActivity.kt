package com.example.finalprojectapp

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.finalprojectapp.databinding.ActivityPersonalInformationBinding
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

class PersonalInformationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPersonalInformationBinding
    private val auth = Firebase.auth
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPersonalInformationBinding.inflate(layoutInflater)
        setContentView(binding.root)


        setupSpinners()


        binding.btnBack.setOnClickListener {

            auth.signOut()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        binding.btnNext.setOnClickListener {
            startActivity(Intent(this, QuestionMediaActivity::class.java))
        }

        binding.btnSubmit.setOnClickListener {
            showConfirmationDialog()
        }
    }

    private fun setupSpinners() {

        ArrayAdapter.createFromResource(
            this,
            R.array.age_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerAge.adapter = adapter
        }

        ArrayAdapter.createFromResource(
            this,
            R.array.country_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerCountry.adapter = adapter
        }

        ArrayAdapter.createFromResource(
            this,
            R.array.city_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerCity.adapter = adapter
        }
    }

    private fun showConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Confirm Submission")
            .setMessage("Are you sure you want to save this information?")
            .setPositiveButton("Yes") { _, _ ->
                saveDataToFirestore()
            }
            .setNegativeButton("Cancel", null) // Si presiona "Cancel", no hace nada
            .show()
    }

    private fun saveDataToFirestore() {
        val firstName = binding.etFirstName.text.toString()
        val familyName = binding.etFamilyName.text.toString()
        val age = binding.spinnerAge.selectedItem.toString()
        val city = binding.spinnerCity.selectedItem.toString()
        val country = binding.spinnerCountry.selectedItem.toString()
        val userId = auth.currentUser?.uid

        if (firstName.isNotEmpty() && familyName.isNotEmpty() && userId != null) {
            val userData = hashMapOf(
                "firstName" to firstName,
                "familyName" to familyName,
                "age" to age,
                "city" to city,
                "country" to country
            )


            db.collection("users").document(userId)
                .set(userData)
                .addOnSuccessListener {
                    Toast.makeText(this, "Information saved successfully!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Error saving data: ${e.message}", Toast.LENGTH_LONG).show()
                }
        } else {
            Toast.makeText(this, "Please fill all fields.", Toast.LENGTH_SHORT).show()
        }
    }
}