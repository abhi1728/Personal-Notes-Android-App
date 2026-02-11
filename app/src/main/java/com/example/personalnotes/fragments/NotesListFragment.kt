package com.example.personalnotes.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.personalnotes.NotesAdapter
import com.example.personalnotes.NotesViewModel
import com.example.personalnotes.R
import com.example.personalnotes.databinding.DialogAddNoteBinding
import com.example.personalnotes.databinding.FragmentNotesListBinding
import com.example.personalnotes.model.Note

class NotesListFragment : Fragment() {

    private var mBinding: FragmentNotesListBinding? = null
    private val viewModel: NotesViewModel by activityViewModels()
    private lateinit var notesAdapter: NotesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        mBinding = FragmentNotesListBinding.inflate(inflater, container, false)
        return mBinding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mBinding?.textHeader?.text = "${viewModel.getUserName()}'s Notes"

        setUpRecyclerView()
        loadNotes()

        mBinding?.btnAddNote?.setOnClickListener {
            showAddNoteDialog()
        }

        // Handle back press only in this fragment
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showExitConfirmationDialog()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun setUpRecyclerView() {
        notesAdapter = NotesAdapter(emptyList(),
            onNoteClick = { note ->
                viewModel.selectedNote = note
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, NotesViewFragment())
                    .addToBackStack(null)
                    .commit()
            },
            onFavouriteClick = { note ->
                viewModel.toggleFavourite(note.id)
                loadNotes()
            },
            onDeleteClick = { note ->
                showDeleteConfirmation(note)
            }
        )

        mBinding?.recyclerNotes?.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun loadNotes() {
        val notes = viewModel.getAllNotes()
        notesAdapter.updateNotes(notes)

        if (notes.isEmpty()) {
            mBinding?.recyclerNotes?.visibility = View.GONE
            mBinding?.textHeader?.setText("Start adding notes!!")
            mBinding?.newnotesimg?.visibility = View.VISIBLE
        } else {
            mBinding?.newnotesimg?.visibility=View.GONE
            mBinding?.recyclerNotes?.visibility = View.VISIBLE
            mBinding?.textHeader?.text = "${viewModel.getUserName()}'s Notes"
        }
    }

    private fun showAddNoteDialog() {
        val dialogBinding = DialogAddNoteBinding.inflate(
            LayoutInflater.from(requireContext()),
            null,
            false
        )

        val editTitle = dialogBinding.editTextTitle
        val editDesc = dialogBinding.editTextDesc

        val dialog = AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setView(dialogBinding.root)
            .setPositiveButton("Add", null) // Set to null to override
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val title = editTitle.text.toString().trim()
                val desc = editDesc.text.toString().trim()

                if (title.isNotEmpty() && desc.isNotEmpty()) {
                    viewModel.addNote(title, desc)
                    loadNotes()
                    Toast.makeText(requireContext(), "Note Added", Toast.LENGTH_SHORT).show()
                    dialog.dismiss() // Dismiss only on success
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Please Fill all the fields",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteConfirmation(note: Note) {
        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Delete Note")
            .setMessage("Are you sure you want to delete\n'${note.title}'?")
            .setPositiveButton("Yes") { dialog, _ ->
                viewModel.deleteNote(note.id)
                loadNotes()
                Toast.makeText(requireContext(), "Note Deleted", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun showExitConfirmationDialog() {
        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Exit App")
            .setMessage("Are you sure you want to quit?")
            .setPositiveButton("Yes") { _, _ ->
                requireActivity().finish()
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mBinding = null
    }
}
