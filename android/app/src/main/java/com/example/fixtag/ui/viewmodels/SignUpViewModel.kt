package com.example.fixtag.ui.viewmodels

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fixtag.R
import com.example.fixtag.data.Repository
import com.example.fixtag.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SignUpFormState(
    val nameError: Int? = null,
    val emailError: Int? = null,
    val passwordError: Int? = null,
) : FormState() {
    val isDataValid get() = nameError == null && emailError == null && passwordError == null
}

// a citizen opening their own account, POST /citizens
class SignUpViewModel(private val repository: Repository) : ViewModel() {

    sealed interface State {
        data object Editing : State
        data object Saving : State
        data object Failed : State                     // no answer from the server: try again
        data class SignedUp(val user: User) : State    // and already logged in
    }

    private val _form = MutableStateFlow(SignUpFormState())
    val form: StateFlow<SignUpFormState> = _form.asStateFlow()

    private val _state = MutableStateFlow<State>(State.Editing)
    val state: StateFlow<State> = _state.asStateFlow()

    fun submit(name: String, email: String, password: String) {
        _form.value = validate(name, email, password)
        if (!_form.value.isDataValid || _state.value == State.Saving) return  // ignores double taps
        _state.value = State.Saving
        viewModelScope.launch {
            _state.value = when (val result = repository.signUp(name.trim(), email.trim(), password)) {
                is Repository.SignUp.SignedUp -> State.SignedUp(result.user)
                Repository.SignUp.EmailTaken -> {
                    _form.value = SignUpFormState(emailError = R.string.email_taken_error)
                    State.Editing
                }
                Repository.SignUp.Failed -> State.Failed
            }
        }
    }

    // the server's own rules, so the only 4xx it can still answer is an email already in use
    private fun validate(name: String, email: String, password: String) = SignUpFormState(
        nameError = if (name.isBlank()) R.string.empty_name_error else null,
        emailError = if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) R.string.invalid_email else null,
        // the server counts characters, and an emoji is two Chars in Kotlin
        passwordError =
            if (password.codePointCount(0, password.length) < PasswordChangeFragmentViewModel.MIN_PASSWORD_LENGTH)
                R.string.new_password_too_short_error
            else null,
    )
}
