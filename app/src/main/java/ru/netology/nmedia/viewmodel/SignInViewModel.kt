package ru.netology.nmedia.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import ru.netology.nmedia.api.PostApi
import ru.netology.nmedia.authorization.AppAuth
import ru.netology.nmedia.error.ApiError
import ru.netology.nmedia.model.FeedModelState
import ru.netology.nmedia.util.SingleLiveEvent
import javax.inject.Inject

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val postApi: PostApi,
    private val appAuth: AppAuth,
) : ViewModel() {

    private val _state = MutableLiveData(FeedModelState())
    val state: LiveData<FeedModelState>
        get() = _state

    private val _signedIn = SingleLiveEvent<Unit>()
    val signedIn: LiveData<Unit>
        get() = _signedIn

    fun signIn(login: String, pass: String) {
        viewModelScope.launch {
            _state.value = FeedModelState(loading = true)
            try {
                val response = postApi.updateUser(login.trim(), pass.trim())
                if (!response.isSuccessful) {
                    throw ApiError(response.code(), response.message())
                }
                val body = response.body() ?: throw ApiError(response.code(), response.message())

                appAuth.setAuth(body.token, body.id)

                _state.value = FeedModelState()
                _signedIn.value = Unit
            } catch (e: Exception) {
                e.printStackTrace()
                _state.value = FeedModelState(error = true)
            }
        }
    }
}