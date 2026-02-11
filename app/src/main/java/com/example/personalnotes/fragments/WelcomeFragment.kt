package com.example.personalnotes.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.text.InputType
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.personalnotes.NotesViewModel
import com.example.personalnotes.R
import com.example.personalnotes.databinding.FragmentWelcomeBinding

class WelcomeFragment : Fragment() {
    private var mBinding: FragmentWelcomeBinding? = null
    private val viewModel: NotesViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        mBinding = FragmentWelcomeBinding.inflate(inflater, container, false)
        return mBinding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (viewModel.isFirstLaunch()) {
            mBinding?.btnGetStarted?.text = "Get Started"
            showNameDialog()
            viewModel.setFirstLaunchComplete()
        } else {
//            mBinding?.btnGetStarted?.text = "Continue Journey"
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, NotesListFragment())
                .addToBackStack(null)
                .commit()
        }

        displayWelcomeMessage()

        mBinding?.btnGetStarted?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, NotesListFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun showNameDialog() {
        val editText = EditText(requireContext())
        editText.hint = "Enter your name"
        editText.inputType = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        val padding = 50
        editText.setPadding(padding, padding, padding, padding)

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Welcome :)")
            .setMessage("What should we call you?")
            .setView(editText)
            .setPositiveButton("OK") { dialog, _ ->
                val name = editText.text.toString().trim()
                if (name.isNotEmpty()) {
                    viewModel.setUserName(name)
                    displayWelcomeMessage()
                }
                dialog.dismiss()
            }
            .setCancelable(false)
            .create()
            .show()
    }

    private fun displayWelcomeMessage() {
        val userName = viewModel.getUserName()
        mBinding?.textWelcome?.text = "Welcome, $userName!"
        mBinding?.textDescription?.text = "Keep track of your thoughts and ideas."
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mBinding = null
    }
}
