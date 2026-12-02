package com.billingpro.admin.presentation.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.UserStatus
import com.billingpro.admin.repositories.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UsersUiState(
    val users: List<AppUser> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: UserStatus? = null,
    val statusMessage: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow<UserStatus?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<UsersUiState> = combine(
        userRepository.observeUsers(),
        searchQuery,
        selectedFilter,
        statusMessage
    ) { users, query, filter, message ->
        val filtered = users.filter { user ->
            val matchesFilter = filter == null || user.status == filter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                user.fullName.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.phone.lowercase().contains(q) ||
                user.businessName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        UsersUiState(
            users = filtered,
            searchQuery = query,
            selectedFilter = filter,
            statusMessage = message,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsersUiState())

    fun onSearchChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(status: UserStatus?) {
        selectedFilter.value = status
    }

    fun clearMessage() {
        statusMessage.value = null
    }

    fun changeStatus(user: AppUser, newStatus: UserStatus, reason: String = "") {
        viewModelScope.launch {
            when (val res = userRepository.updateUserStatus(user, newStatus, reason)) {
                is AppResult.Success -> statusMessage.value = "Updated ${user.fullName.ifBlank { user.email }} to ${newStatus.name}"
                is AppResult.Error -> statusMessage.value = res.message
            }
        }
    }
}
