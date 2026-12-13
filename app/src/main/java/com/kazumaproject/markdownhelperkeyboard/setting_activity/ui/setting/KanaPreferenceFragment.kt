package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.setting_activity.AppPreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class KanaPreferenceFragment : PreferenceFragmentCompat() {

    @Inject
    lateinit var appPreference: AppPreference

    private var pendingEnableGesture = false

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_kana, rootKey)

        val letterSizePreference =
            findPreference<Preference>("kana_keyboard_letter_size_preference")
        letterSizePreference?.apply {
            setOnPreferenceClickListener {
                findNavController().navigate(R.id.action_navigation_setting_to_tenKeyCandidateLetterSizeFragment)
                true
            }
        }

        val gesturePreference =
            findPreference<SwitchPreferenceCompat>("tenkey_use_gesture_preference")
        val gestureListPreference =
            findPreference<Preference>("tenkey_gesture_list_preference")
        gestureListPreference?.setOnPreferenceClickListener {
            val args = Bundle().apply {
                putString(
                    BrailleGestureListFragment.ARG_GESTURE_TYPE,
                    BrailleGestureListFragment.GESTURE_TYPE_TENKEY
                )
            }
            findNavController().navigate(
                R.id.action_kanaPreferenceFragment_to_brailleGestureListFragment,
                args
            )
            true
        }

        if (!GestureAccessibilityHelper.isAndroid11OrHigher()) {
            gesturePreference?.apply {
                isChecked = false
                isEnabled = false
                summary = "${getString(R.string.tenkey_use_gesture_preference_summary)}\n${getString(R.string.android_11_or_higher_required_message)}"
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
                    appPreference.updateKeyboardOrderForTenkeyGesture(enable)
                    true
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val gesturePreference = findPreference<SwitchPreferenceCompat>("tenkey_use_gesture_preference")
        val gestureListPreference = findPreference<Preference>("tenkey_gesture_list_preference")
        if (pendingEnableGesture) {
            pendingEnableGesture = false
            if (GestureAccessibilityHelper.isAyameAccessibilityServiceEnabled(requireContext())) {
                gesturePreference?.isChecked = true
                appPreference.updateKeyboardOrderForTenkeyGesture(true)
            }
        }
        gestureListPreference?.isVisible =
            GestureAccessibilityHelper.isAndroid11OrHigher() && gesturePreference?.isChecked == true
    }
}
