package com.example.finalprojectapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.finalprojectapp.databinding.ActivityMainBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.facebook.CallbackManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore



import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginResult


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val auth = Firebase.auth
    private lateinit var callbackManager: CallbackManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- Botón de Login con Email ---
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()
            if (email.isNotEmpty() && password.isNotEmpty()) {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            navigateToNextPage()
                        } else {
                            Toast.makeText(this, "Invalid email or password. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                    }
            }
        }


        binding.btnSignupEmail.setOnClickListener {
            startActivity(Intent(this, SignupEmailActivity::class.java))
        }


        val googleSignInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        val googleSignInClient = GoogleSignIn.getClient(this, googleSignInOptions)

        val googleAuthLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)!!
                val credential = GoogleAuthProvider.getCredential(account.idToken!!, null)
                auth.signInWithCredential(credential)
                    .addOnCompleteListener {
                        if (it.isSuccessful) {
                            navigateToNextPage()
                        } else {
                            Toast.makeText(this, "Google Sign-In failed.", Toast.LENGTH_SHORT).show()
                        }
                    }
            } catch (e: ApiException) {
                Toast.makeText(this, "Google Sign-In failed.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnGoogle.setOnClickListener {
            googleAuthLauncher.launch(googleSignInClient.signInIntent)
        }

        callbackManager = CallbackManager.Factory.create()
        binding.btnFacebook.setOnClickListener {

            Toast.makeText(this, "Facebook Login requires further setup.", Toast.LENGTH_SHORT).show()
        }

        binding.btnAnonymous.setOnClickListener {
            auth.signInAnonymously()
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        navigateToNextPage()
                    } else {
                        Toast.makeText(this, "Anonymous Sign-In failed.", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    private fun navigateToNextPage() {
        val intent = Intent(this, PersonalInformationActivity::class.java)
        startActivity(intent)
        finish() // Finaliza esta actividad para que el usuario no pueda volver con el botón de atrás
    }
}