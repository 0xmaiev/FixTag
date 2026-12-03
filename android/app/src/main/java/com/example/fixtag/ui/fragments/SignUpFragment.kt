package com.example.fixtag.ui.fragments

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fixtag.AppViewModelFactory
import com.example.fixtag.FixTag
import com.example.fixtag.R
import com.example.fixtag.ui.login.LoginViewModel
import com.example.fixtag.ui.login.LoginViewModelFactory
import com.example.fixtag.ui.viewmodels.SignUpViewModel
import com.example.fixtag.ui.viewmodels.SignUpViewModel.State
import kotlinx.coroutines.launch

// a citizen's own account, opened from the login screen (full app only)
class SignUpFragment : Fragment(R.layout.fragment_sign_up) {

    private val viewModel: SignUpViewModel by viewModels {
        AppViewModelFactory((requireContext().applicationContext as FixTag).repository)
    }

    // the activity's, which opens the app once the citizen is signed in
    private val loginViewModel: LoginViewModel by activityViewModels {
        LoginViewModelFactory((requireContext().applicationContext as FixTag).repository)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = view.findViewById<EditText>(R.id.name)
        val email = view.findViewById<EditText>(R.id.email)
        val password = view.findViewById<EditText>(R.id.password)
        val signUp = view.findViewById<Button>(R.id.signUp)
        val loading = view.findViewById<ProgressBar>(R.id.loading)
        val failed = view.findViewById<TextView>(R.id.failed)

        fun submit() = viewModel.submit(name.text.toString(), email.text.toString(), password.text.toString())
        signUp.setOnClickListener { submit() }
        password.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) submit()
            false
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    // the button stays enabled: submit() checks again, and typing clears an error
                    viewModel.form.collect { form ->
                        name.error = form.nameError?.let { getString(it) }
                        email.error = form.emailError?.let { getString(it) }
                        password.error = form.passwordError?.let { getString(it) }
                    }
                }
                launch {
                    viewModel.state.collect { state ->
                        signUp.isEnabled = state != State.Saving
                        loading.isVisible = state == State.Saving
                        // on the screen rather than a toast, so it's still there after a rotation
                        failed.isVisible = state == State.Failed
                        if (state is State.SignedUp) {
                            Toast.makeText(requireContext(), getString(R.string.welcome, state.user.name),
                                Toast.LENGTH_LONG).show()
                            loginViewModel.signedIn(state.user)
                        }
                    }
                }
            }
        }
    }
}
