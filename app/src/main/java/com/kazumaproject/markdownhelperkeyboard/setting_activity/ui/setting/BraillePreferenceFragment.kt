package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.kazumaproject.markdownhelperkeyboard.BuildConfig
import com.kazumaproject.markdownhelperkeyboard.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BraillePreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_braille, rootKey)

        findPreference<SwitchPreferenceCompat>("braille_fullscreen_preference")?.isVisible = BuildConfig.DEBUG

        findPreference<Preference>("braille_gesture_list_preference")?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.action_braillePreferenceFragment_to_brailleGestureListFragment)
            true
        }

        findPreference<Preference>("braille_table_list_preference")?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.action_braillePreferenceFragment_to_brailleTableMenuFragment)
            true
        }
    }
}
