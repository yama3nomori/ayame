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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kazumaproject.markdownhelperkeyboard.R

class BrailleGestureListFragment : Fragment() {

    companion object {
        const val ARG_CLOSE_ON_BACK = "close_on_back"
        const val ARG_GESTURE_TYPE = "gesture_type"
        const val GESTURE_TYPE_BRAILLE = "braille"
        const val GESTURE_TYPE_TENKEY = "tenkey"
    }

    private sealed class GestureListItem {
        data class Header(@StringRes val titleRes: Int) : GestureListItem()
        data class Entry(
            @StringRes val operationRes: Int,
            @StringRes val descriptionRes: Int
        ) : GestureListItem()
    }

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

        val gestureType = arguments?.getString(ARG_GESTURE_TYPE) ?: GESTURE_TYPE_BRAILLE
        val items = if (gestureType == GESTURE_TYPE_TENKEY) {
            buildTenKeyGestureItems()
        } else {
            buildBrailleGestureItems()
        }

        recyclerView = view.findViewById<RecyclerView>(R.id.braille_gesture_recycler_view).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = BrailleGestureListAdapter(items)
        }

        closeOnBack = arguments?.getBoolean(ARG_CLOSE_ON_BACK, false) == true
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
        if (closeOnBack) {
            activity?.findViewById<View>(R.id.nav_view)?.visibility = View.VISIBLE
        }
        recyclerView?.adapter = null
        recyclerView = null
        super.onDestroyView()
    }

    private fun buildBrailleGestureItems(): List<GestureListItem> = listOf(
        GestureListItem.Header(R.string.braille_gesture_section_one_finger),
        GestureListItem.Entry(R.string.braille_gesture_1f_left_op, R.string.braille_gesture_1f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_1f_right_op, R.string.braille_gesture_1f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_1f_down_op, R.string.braille_gesture_1f_down_desc),
        GestureListItem.Entry(R.string.braille_gesture_1f_up_op, R.string.braille_gesture_1f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_1f_left_hold_op, R.string.braille_gesture_1f_left_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_1f_right_hold_op, R.string.braille_gesture_1f_right_hold_desc),

        GestureListItem.Header(R.string.braille_gesture_section_two_finger),
        GestureListItem.Entry(R.string.braille_gesture_2f_left_op, R.string.braille_gesture_2f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_right_op, R.string.braille_gesture_2f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_down_op, R.string.braille_gesture_2f_down_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_up_op, R.string.braille_gesture_2f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_long_press_op, R.string.braille_gesture_2f_long_press_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_left_hold_op, R.string.braille_gesture_2f_left_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_right_hold_op, R.string.braille_gesture_2f_right_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_up_hold_op, R.string.braille_gesture_2f_up_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_2f_down_hold_op, R.string.braille_gesture_2f_down_hold_desc),

        GestureListItem.Header(R.string.braille_gesture_section_hold_and_swipe),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_left_op, R.string.braille_gesture_hold_1f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_right_op, R.string.braille_gesture_hold_1f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_up_op, R.string.braille_gesture_hold_1f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_down_op, R.string.braille_gesture_hold_1f_down_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_left_hold_op, R.string.braille_gesture_hold_1f_left_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_right_hold_op, R.string.braille_gesture_hold_1f_right_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_up_hold_op, R.string.braille_gesture_hold_1f_up_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_down_hold_op, R.string.braille_gesture_hold_1f_down_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_then_hold_op, R.string.braille_gesture_hold_then_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_left_op, R.string.braille_gesture_hold_2f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_right_op, R.string.braille_gesture_hold_2f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_up_op, R.string.braille_gesture_hold_2f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_down_op, R.string.braille_gesture_hold_2f_down_desc),

        GestureListItem.Header(R.string.braille_gesture_section_three_finger),
        GestureListItem.Entry(R.string.braille_gesture_3f_long_press_op, R.string.braille_gesture_3f_long_press_desc),
        GestureListItem.Entry(R.string.braille_gesture_3f_left_op, R.string.braille_gesture_3f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_3f_up_op, R.string.braille_gesture_3f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_3f_right_op, R.string.braille_gesture_3f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_3f_down_op, R.string.braille_gesture_3f_down_desc),

        GestureListItem.Header(R.string.braille_gesture_section_four_finger),
        GestureListItem.Entry(R.string.braille_gesture_4f_long_press_op, R.string.braille_gesture_4f_long_press_desc),
        GestureListItem.Entry(R.string.braille_gesture_4f_up_op, R.string.braille_gesture_4f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_4f_down_op, R.string.braille_gesture_4f_down_desc),
    )

    private fun buildTenKeyGestureItems(): List<GestureListItem> = listOf(
        GestureListItem.Header(R.string.braille_gesture_section_hold_and_swipe),
        GestureListItem.Entry(R.string.tenkey_gesture_split_tap_op, R.string.tenkey_gesture_split_tap_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_left_op, R.string.braille_gesture_hold_1f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_right_op, R.string.braille_gesture_hold_1f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_up_op, R.string.braille_gesture_hold_1f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_down_op, R.string.braille_gesture_hold_1f_down_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_left_hold_op, R.string.braille_gesture_hold_1f_left_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_right_hold_op, R.string.braille_gesture_hold_1f_right_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_up_hold_op, R.string.braille_gesture_hold_1f_up_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_1f_down_hold_op, R.string.braille_gesture_hold_1f_down_hold_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_then_hold_op, R.string.braille_gesture_hold_then_hold_desc),

        GestureListItem.Header(R.string.tenkey_gesture_section_edit),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_left_op, R.string.braille_gesture_hold_2f_left_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_right_op, R.string.braille_gesture_hold_2f_right_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_up_op, R.string.braille_gesture_hold_2f_up_desc),
        GestureListItem.Entry(R.string.braille_gesture_hold_2f_down_op, R.string.braille_gesture_hold_2f_down_desc),

        GestureListItem.Header(R.string.braille_gesture_section_two_finger),
        GestureListItem.Entry(R.string.braille_gesture_2f_long_press_op, R.string.braille_gesture_2f_long_press_desc),

        GestureListItem.Header(R.string.braille_gesture_section_four_finger),
        GestureListItem.Entry(R.string.braille_gesture_4f_up_op, R.string.braille_gesture_4f_up_desc),
    )

    private class BrailleGestureListAdapter(
        private val items: List<GestureListItem>
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        companion object {
            private const val TYPE_HEADER = 0
            private const val TYPE_ENTRY = 1
        }

        class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.braille_gesture_header_title)
        }

        class EntryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val operation: TextView = view.findViewById(R.id.braille_gesture_operation)
            val description: TextView = view.findViewById(R.id.braille_gesture_description)
        }

        override fun getItemViewType(position: Int): Int {
            return when (items[position]) {
                is GestureListItem.Header -> TYPE_HEADER
                is GestureListItem.Entry -> TYPE_ENTRY
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                TYPE_HEADER -> HeaderViewHolder(
                    inflater.inflate(R.layout.item_braille_gesture_header, parent, false)
                )
                else -> EntryViewHolder(
                    inflater.inflate(R.layout.item_braille_gesture_entry, parent, false)
                )
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = items[position]) {
                is GestureListItem.Header -> {
                    (holder as HeaderViewHolder).title.setText(item.titleRes)
                }
                is GestureListItem.Entry -> {
                    val entryHolder = holder as EntryViewHolder
                    entryHolder.operation.setText(item.operationRes)
                    entryHolder.description.setText(item.descriptionRes)
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
