package ru.netology.nmedia.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import dagger.hilt.android.AndroidEntryPoint
import ru.netology.nmedia.R
import ru.netology.nmedia.databinding.FragmentSignInBinding
import ru.netology.nmedia.util.AndroidUtils
import ru.netology.nmedia.viewmodel.SignInViewModel

@AndroidEntryPoint
class SignInFragment : Fragment() {

    private val viewModel: SignInViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentSignInBinding.inflate(inflater, container, false)

        binding.signInButton.setOnClickListener {
            val login = binding.login.text.toString()
            val pass = binding.password.text.toString()

            if (login.isBlank() || pass.isBlank()) {
                Toast.makeText(
                    requireContext(),
                    R.string.error_empty_fields,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            AndroidUtils.hideKeyboard(requireView())
            viewModel.signIn(login, pass)
        }

        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progress.isVisible = state.loading
            binding.signInButton.isEnabled = !state.loading
            if (state.error) {
                Toast.makeText(
                    requireContext(),
                    R.string.auth_error,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        viewModel.signedIn.observe(viewLifecycleOwner) {
            findNavController().navigateUp()
        }

        return binding.root
    }
}