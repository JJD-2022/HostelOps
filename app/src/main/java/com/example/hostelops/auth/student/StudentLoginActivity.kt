package com.example.hostelops.auth.student

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.student.StudentHomeActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.button.MaterialButton
import com.google.android.gms.auth.api.signin.*
import com.google.firebase.auth.GoogleAuthProvider

class StudentLoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var googleClient: GoogleSignInClient
    private val RC_SIGN_IN = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)

        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnGoogle = findViewById<MaterialButton>(R.id.btnGoogle)
        val tvSignup = findViewById<TextView>(R.id.tvSignup)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .requestProfile()
            .build()

        googleClient = GoogleSignIn.getClient(this, gso)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString().trim()

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!email.endsWith(".psgtech.ac.in")) {
                Toast.makeText(this, "Please use your institutional email (...@psgtech.ac.in)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener {
                    checkUserRoleAndLogin(auth.currentUser?.uid ?: "")
                }
                .addOnFailureListener { exception ->
                    // Check if user exists but with a different provider (like Google)
                    auth.fetchSignInMethodsForEmail(email).addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val providers = task.result?.signInMethods ?: emptyList<String>()
                            if (providers.contains(GoogleAuthProvider.PROVIDER_ID)) {
                                Toast.makeText(this, "This account uses Google Sign-In. Please use the Google button.", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(this, "Login Failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
        }

        btnGoogle.setOnClickListener {
            googleClient.signOut().addOnCompleteListener {
                startActivityForResult(googleClient.signInIntent, RC_SIGN_IN)
            }
        }

        tvSignup.setOnClickListener {
            startActivity(Intent(this, StudentSignupActivity::class.java))
        }
    }

    private fun checkUserRoleAndLogin(uid: String) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.getString("role") == "student") {
                    goHome()
                } else {
                    auth.signOut()
                    Toast.makeText(this, "Access Denied: Not a Student account", Toast.LENGTH_SHORT).show()
                }
            }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)

        if (req == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)

            if (task.isSuccessful) {
                val account = task.result

                val credential = GoogleAuthProvider.getCredential(account.idToken, null)

                auth.signInWithCredential(credential)
                    .addOnSuccessListener {
                        val user = auth.currentUser!!
                        val email = user.email ?: ""
                        
                        if (!email.endsWith(".psgtech.ac.in")) {
                            auth.signOut()
                            Toast.makeText(this, "Access restricted to institutional email (...@psgtech.ac.in)", Toast.LENGTH_LONG).show()
                            return@addOnSuccessListener
                        }

                        val rollNo = if (email.contains("@")) email.split("@")[0] else ""

                        db.collection("users").document(user.uid).get()
                            .addOnSuccessListener { doc ->
                                if (!doc.exists()) {
                                    val map = hashMapOf(
                                        "uid" to user.uid,
                                        "name" to (user.displayName ?: ""),
                                        "email" to email,
                                        "rollNo" to rollNo,
                                        "role" to "student"
                                    )
                                    db.collection("users").document(user.uid).set(map)
                                }
                                goHome()
                            }
                    }
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(this, StudentHomeActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
