package ru.netology.nmedia.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.netology.nmedia.authorization.AppAuth
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val appAuth: AppAuth,
): ViewModel() {
    val state = appAuth.state.asLiveData()
    val isAuthorized: Boolean
        get() = (appAuth.state.value?.id ?: 0L) != 0L
}