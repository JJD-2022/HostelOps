package com.example.hostelops.auth.student

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.student.StudentHomeActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.button.MaterialButton
import com.google.android.gms.auth.api.signin.*
import com.google.firebase.auth.GoogleAuthProvider

class StudentSignupActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var googleClient: GoogleSignInClient
    private val RC_SIGN_IN = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_signup)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etName = findViewById<EditText>(R.id.etName)
        val etRollNo = findViewById<EditText>(R.id.etRollNo)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnSignup = findViewById<Button>(R.id.btnSignup)
        val btnGoogle = findViewById<MaterialButton>(R.id.btnGoogle)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleClient = GoogleSignIn.getClient(this, gso)

        btnSignup.setOnClickListener {
            val name = etName.text.toString().trim()
            val rollNo = etRollNo.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString().trim()

            if (name.isEmpty() || rollNo.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!email.endsWith(".psgtech.ac.in")) {
                Toast.makeText(this, "Please use your institutional email (...@psgtech.ac.in)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener {
                    val user = auth.currentUser
                    val userData = hashMapOf(
                        "uid" to user?.uid,
                        "name" to name,
                        "rollNo" to rollNo,
                        "email" to email,
                        "role" to "student"
                    )

                    user?.uid?.let { uid ->
                        db.collection("users").document(uid)
                            .set(userData)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Account Created", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, StudentHomeActivity::class.java))
                                finish()
                            }
                    }
                }
                .addOnFailureListener { e ->
                    if (e is FirebaseAuthUserCollisionException) {
                        Toast.makeText(this, "User already exists with this email", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Signup Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }

        btnGoogle.setOnClickListener {
            startActivityForResult(googleClient.signInIntent, RC_SIGN_IN)
        }

        tvLogin.setOnClickListener {
            finish()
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

                        val map = hashMapOf(
                            "uid" to user.uid,
                            "name" to (user.displayName ?: ""),
                            "email" to (user.email ?: ""),
                            "role" to "student"
                        )

                        db.collection("users").document(user.uid).set(map)
                        startActivity(Intent(this, StudentHomeActivity::class.java))
                        finish()
                    }
            }
        }
    }
}
