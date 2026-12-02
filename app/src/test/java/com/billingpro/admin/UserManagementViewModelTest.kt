package com.billingpro.admin

import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.UserStatus
import com.billingpro.admin.presentation.users.UsersViewModel
import com.billingpro.admin.repositories.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserManagementViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepository: UserRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        userRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filters users by status and approves pending user`() = runTest {
        val pendingUser = AppUser(uid = "u1", fullName = "Rohan Sharma", email = "rohan@test.com", status = UserStatus.PENDING)
        val approvedUser = AppUser(uid = "u2", fullName = "Anita Sen", email = "anita@test.com", status = UserStatus.APPROVED)
        every { userRepository.observeUsers() } returns MutableStateFlow(listOf(pendingUser, approvedUser))
        coEvery { userRepository.updateUserStatus(pendingUser, UserStatus.APPROVED, "Verified") } returns AppResult.Success(Unit)

        val viewModel = UsersViewModel(userRepository)
        viewModel.onFilterChange(UserStatus.PENDING)
        advanceUntilIdle()

        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(1, state.users.size)
        assertEquals("u1", state.users.first().uid)

        viewModel.changeStatus(pendingUser, UserStatus.APPROVED, "Verified")
        advanceUntilIdle()

        coVerify(exactly = 1) { userRepository.updateUserStatus(pendingUser, UserStatus.APPROVED, "Verified") }
    }
}
