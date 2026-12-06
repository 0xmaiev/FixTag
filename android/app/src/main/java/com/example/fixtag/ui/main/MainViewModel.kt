package com.example.fixtag.ui.main

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fixtag.data.Repository
import com.example.fixtag.data.SyncScheduler
import com.example.fixtag.data.model.User
import com.example.fixtag.data.model.UserRole
import com.example.fixtag.data.model.isCitizen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

class MainViewModel(
    private val repository: Repository,
    private val syncScheduler: SyncScheduler
) : ViewModel() {

    // Sealed class representing the possible navigation states
    sealed class NavigationState {
        object Loading : NavigationState()
        object GoToLogin : NavigationState()
        object GoToMachines : NavigationState()
        object GoToIncidents : NavigationState()
        object GoToMap : NavigationState()
    }

    private val _navigationState = MutableStateFlow<NavigationState>(NavigationState.Loading)
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _role = MutableStateFlow<UserRole?>(null)
    val role: StateFlow<UserRole?> = _role.asStateFlow()

    private val _organizationId = MutableStateFlow<Uuid?>(null)
    val organizationId: StateFlow<Uuid?> = _organizationId.asStateFlow()

    val pendingCount: StateFlow<Int> = repository.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        checkUserStatus()
    }

    fun switchProfile() {
        viewModelScope.launch {
            repository.logout()
            _navigationState.value = NavigationState.GoToLogin
        }
    }

    private fun checkUserStatus() {
        viewModelScope.launch {
            val user = repository.restoreSession()
            if (user != null && user.mustChangePassword) {
                // still on a temporary password: the server answers 403 to everything but the change,
                // and LoginActivity opens the change form for a signed-in user who needs it
                Log.d("MainViewModel", "${user.name} has to change the temporary password first")
                _navigationState.value = NavigationState.GoToLogin
            } else if (user != null) {
                _user.value = user
                _role.value = user.role
                _organizationId.value = user.organizationId
                Log.d("MainViewModel", "Found authentication details for ${user.role} ${user.name}")
                // operators route to machines view
                if (user.role == UserRole.Operador) {
                    _navigationState.value = NavigationState.GoToMachines
                } else if (user.isCitizen) {
                    // what's already reported around them, before they report something new
                    _navigationState.value = NavigationState.GoToMap
                } else {
                    // technicians and assistance route to incidents view
                    _navigationState.value = NavigationState.GoToIncidents
                }
                syncScheduler.syncNow()
            } else {
                Log.d("MainViewModel", "Could not find authentication details")
                _navigationState.value = NavigationState.GoToLogin
            }
        }
    }
}