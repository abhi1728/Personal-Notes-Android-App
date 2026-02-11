package com.example.personalnotes.fragments

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.personalnotes.ImageAdapter
import com.example.personalnotes.NotesViewModel
import com.example.personalnotes.R
import com.example.personalnotes.databinding.FragmentNotesViewBinding

class NotesViewFragment : Fragment() {

    private var mBinding: FragmentNotesViewBinding? = null
    private val viewModel: NotesViewModel by activityViewModels()
    private lateinit var imageAdapter: ImageAdapter
    private val currentImageUris = mutableListOf<String>()
    private var isFavorite = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        mBinding = FragmentNotesViewBinding.inflate(inflater, container, false)
        return mBinding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupInitialState()
        setupClickListeners()

        parentFragmentManager.setFragmentResultListener(
            "camera_result",
            viewLifecycleOwner
        ) { _, bundle ->
            bundle.getString("image_uri")?.let {
                currentImageUris.add(it)
                imageAdapter.updateImages(currentImageUris)
            }
        }
    }

    private fun setupRecyclerView() {
        imageAdapter = ImageAdapter(emptyList())
        mBinding?.imageRecyclerView?.apply {
            adapter = imageAdapter
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        }
    }

    private fun setupInitialState() {
        viewModel.selectedNote?.let { note ->
            mBinding?.editNoteTitle?.setText(note.title)
            mBinding?.editNoteDesc?.setText(note.description)
            isFavorite = note.isFavorite
            updateFavoriteIcon()

            currentImageUris.clear()
            currentImageUris.addAll(note.imageUris)
            imageAdapter.updateImages(currentImageUris)
        }
    }

    private fun setupClickListeners() {
        mBinding?.imgFav?.setOnClickListener {
            isFavorite = !isFavorite
            updateFavoriteIcon()
            saveNoteChanges(true) // Autosave favorite change
        }

        mBinding?.btnSaveNote?.setOnClickListener {
            saveNoteChanges(false) // Manual save
        }

        mBinding?.imageDelete?.setOnClickListener {
            showDeleteConfirmation()
        }

        mBinding?.cameraIcon?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CameraFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun saveNoteChanges(isAutosave: Boolean) {
        val title = mBinding?.editNoteTitle?.text.toString().trim()
        val description = mBinding?.editNoteDesc?.text.toString().trim()

        if (!isAutosave && (title.isEmpty() || description.isEmpty())) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.selectedNote?.let {
            viewModel.updateNote(it.id, title, description, isFavorite, currentImageUris)
            if (!isAutosave) {
                Toast.makeText(requireContext(), "Note updated", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun showDeleteConfirmation() {
        viewModel.selectedNote?.let { note ->
            AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
                .setTitle("Delete Note")
                .setMessage("Are you sure you want to delete '${note.title}'?")
                .setPositiveButton("Yes") { _, _ ->
                    viewModel.deleteNote(note.id)
                    Toast.makeText(requireContext(), "Note deleted", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    private fun updateFavoriteIcon() {
        mBinding?.imgFav?.setImageResource(
            if (isFavorite) R.drawable.star_on else R.drawable.star_off
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mBinding = null
    }
}
