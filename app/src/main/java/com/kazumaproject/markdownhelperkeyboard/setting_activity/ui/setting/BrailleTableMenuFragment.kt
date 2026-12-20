package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kazumaproject.markdownhelperkeyboard.R

class BrailleTableMenuFragment : Fragment() {

    companion object {
        const val ARG_CLOSE_ON_BACK = "close_on_back"
    }

    private data class ModeMenuItem(
        val modeKey: String,
        @StringRes val titleRes: Int,
        @StringRes val summaryRes: Int
    )

    private var recyclerView: RecyclerView? = null
    private var closeOnBack: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_braille_gesture_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        closeOnBack = arguments?.getBoolean(ARG_CLOSE_ON_BACK, false) == true

        val items = listOf(
            ModeMenuItem(
                modeKey = BrailleTableDetailFragment.MODE_JAPANESE,
                titleRes = R.string.braille_table_mode_japanese_title,
                summaryRes = R.string.braille_table_mode_japanese_summary
            ),
            ModeMenuItem(
                modeKey = BrailleTableDetailFragment.MODE_ENGLISH,
                titleRes = R.string.braille_table_mode_english_title,
                summaryRes = R.string.braille_table_mode_english_summary
            ),
            ModeMenuItem(
                modeKey = BrailleTableDetailFragment.MODE_NUMBER,
                titleRes = R.string.braille_table_mode_number_title,
                summaryRes = R.string.braille_table_mode_number_summary
            )
        )

        recyclerView = view.findViewById<RecyclerView>(R.id.braille_gesture_recycler_view).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = ModeMenuAdapter(items) { item ->
                val args = Bundle().apply {
                    putString(BrailleTableDetailFragment.ARG_MODE, item.modeKey)
                    putBoolean(BrailleTableDetailFragment.ARG_CLOSE_ON_BACK, closeOnBack)
                }
                findNavController().navigate(
                    R.id.action_brailleTableMenuFragment_to_brailleTableDetailFragment,
                    args
                )
            }
        }

        val closeContainer = view.findViewById<View>(R.id.braille_gesture_close_container)
        val closeButton = view.findViewById<Button>(R.id.braille_gesture_close_button)
        if (closeOnBack) {
            closeContainer.visibility = View.VISIBLE
            closeButton.setOnClickListener {
                requireActivity().finish()
            }
            requireActivity().findViewById<View>(R.id.nav_view)?.visibility = View.GONE
            requireActivity().onBackPressedDispatcher.addCallback(
                viewLifecycleOwner,
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        requireActivity().finish()
                    }
                }
            )
        } else {
            closeContainer.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        recyclerView?.adapter = null
        recyclerView = null
        super.onDestroyView()
    }

    private class ModeMenuAdapter(
        private val items: List<ModeMenuItem>,
        private val onClick: (ModeMenuItem) -> Unit
    ) : RecyclerView.Adapter<ModeMenuAdapter.MenuViewHolder>() {

        class MenuViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.braille_table_menu_title)
            val summary: TextView = view.findViewById(R.id.braille_table_menu_summary)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_braille_table_menu, parent, false)
            return MenuViewHolder(view)
        }

        override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
            val item = items[position]
            val titleText = holder.itemView.context.getString(item.titleRes)
            val summaryText = holder.itemView.context.getString(item.summaryRes)
            holder.title.text = titleText
            holder.summary.text = summaryText
            holder.itemView.contentDescription = "$titleText、$summaryText"
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
