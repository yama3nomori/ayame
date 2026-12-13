package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.os.Bundle
import android.view.View
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.setting_activity.AppPreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class QwertyPreferenceFragment : PreferenceFragmentCompat() {

    @Inject
    lateinit var appPreference: AppPreference

    private var pendingEnableGesture = false

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_qwerty, rootKey)

        val gesturePreference =
            findPreference<SwitchPreferenceCompat>("qwerty_use_gesture_preference")
        val gestureListPreference =
            findPreference<Preference>("qwerty_gesture_list_preference")
        gestureListPreference?.setOnPreferenceClickListener {
            val args = Bundle().apply {
                putString(
                    BrailleGestureListFragment.ARG_GESTURE_TYPE,
                    BrailleGestureListFragment.GESTURE_TYPE_TENKEY
                )
            }
            findNavController().navigate(
                R.id.action_qwertyPreferenceFragment_to_brailleGestureListFragment,
                args
            )
            true
        }

        if (!GestureAccessibilityHelper.isAndroid11OrHigher()) {
            gesturePreference?.apply {
                isChecked = false
                isEnabled = false
                summary = "${getString(R.string.qwerty_use_gesture_preference_summary)}\n${getString(R.string.android_11_or_higher_required_message)}"
            }
            gestureListPreference?.isVisible = false
        } else {
            gestureListPreference?.isVisible = gesturePreference?.isChecked == true
            gesturePreference?.setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as? Boolean ?: false
                if (enable && !GestureAccessibilityHelper.isAyameAccessibilityServiceEnabled(requireContext())) {
                    GestureAccessibilityHelper.showAccessibilityPermissionDialog(requireContext()) {
                        pendingEnableGesture = true
                    }
                    false
                } else {
                    gestureListPreference?.isVisible = enable
                    appPreference.updateKeyboardOrderForQwertyGesture(enable)
                    true
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val gesturePreference = findPreference<SwitchPreferenceCompat>("qwerty_use_gesture_preference")
        val gestureListPreference = findPreference<Preference>("qwerty_gesture_list_preference")
        if (pendingEnableGesture) {
            pendingEnableGesture = false
            if (GestureAccessibilityHelper.isAyameAccessibilityServiceEnabled(requireContext())) {
                gesturePreference?.isChecked = true
                appPreference.updateKeyboardOrderForQwertyGesture(true)
            }
        }
        gestureListPreference?.isVisible =
            GestureAccessibilityHelper.isAndroid11OrHigher() && gesturePreference?.isChecked == true
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val qwertyButtonMarginPreference =
            findPreference<Preference>("qwerty_button_size_preference")
        qwertyButtonMarginPreference?.apply {
            setOnPreferenceClickListener {
                findNavController().navigate(R.id.action_qwertyPreferenceFragment_to_qwertyMarginSettingFragment)
                true
            }
        }
    }
}
