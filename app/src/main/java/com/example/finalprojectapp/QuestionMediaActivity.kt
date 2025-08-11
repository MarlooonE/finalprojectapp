package com.example.finalprojectapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.finalprojectapp.databinding.ActivityQuestionMediaBinding
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.Calendar

class QuestionMediaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuestionMediaBinding
    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private var userData: Map<String, Any>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuestionMediaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinner()
        fetchUserData()


        binding.btnBack.setOnClickListener { finish() }
        binding.btnViewMap.setOnClickListener { navigateToMap() }
        binding.btnNext.setOnClickListener { navigateToMap() } // El 'Next' de esta página también va al mapa
        binding.btnRecordVideo.setOnClickListener {
            startActivity(Intent(this, VideoRecordingActivity::class.java))
        }


        binding.spinnerQuestions.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) { // "Select a question"
                    binding.tvAnswer.text = "The answer will be shown here"
                    return
                }

                if (userData == null) {
                    Toast.makeText(this@QuestionMediaActivity, "User data not loaded yet.", Toast.LENGTH_SHORT).show()
                    return
                }

                val selectedQuestion = parent?.getItemAtPosition(position).toString()
                displayAnswer(selectedQuestion)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {

            }
        }
    }

    private fun setupSpinner() {
        ArrayAdapter.createFromResource(
            this,
            R.array.questions_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerQuestions.adapter = adapter
        }
    }

    private fun fetchUserData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    userData = document.data
                } else {
                    Toast.makeText(this, "No user data found.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error fetching data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayAnswer(question: String) {
        val firstName = userData?.get("firstName") as? String ?: "N/A"
        val familyName = userData?.get("familyName") as? String ?: "N/A"
        val ageStr = userData?.get("age") as? String ?: "0"
        val city = userData?.get("city") as? String ?: "N/A"
        val country = userData?.get("country") as? String ?: "N/A"

        val answer = when (question) {
            "What is my name?" -> firstName
            "What is my family name?" -> familyName
            "What is my full name?" -> "$firstName $familyName"
            "What year was I born?" -> {
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                val age = ageStr.toIntOrNull() ?: 0
                (currentYear - age).toString()
            }
            "What city am I living in?" -> city
            "What country am I living in?" -> country
            else -> "Select a question to see the answer."
        }
        binding.tvAnswer.text = answer
    }

    private fun navigateToMap() {
        startActivity(Intent(this, MapActivity::class.java))
    }
}