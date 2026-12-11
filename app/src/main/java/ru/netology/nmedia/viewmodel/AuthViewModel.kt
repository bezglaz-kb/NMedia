package ru.netology.nmedia.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import ru.netology.nmedia.authorization.AppAuth

class AuthViewModel: ViewModel() {
    private val appAuth = AppAuth.getInstance()
    val state = appAuth.state.asLiveData()
    val isAuthorized: Boolean
        get() = (appAuth.state.value?.id ?: 0L) != 0L
}