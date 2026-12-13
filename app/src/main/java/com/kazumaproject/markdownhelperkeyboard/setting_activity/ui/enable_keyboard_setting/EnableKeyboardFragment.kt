package com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.enable_keyboard_setting

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat.getSystemService
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.databinding.FragmentEnableKeyboardBinding
import com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting.GestureAccessibilityHelper
import dagger.hilt.android.AndroidEntryPoint
import java.util.Calendar

@AndroidEntryPoint
class EnableKeyboardFragment : Fragment() {

    private var _binding: FragmentEnableKeyboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEnableKeyboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnEnableKeyboard.setOnClickListener {
            goToKeyboardSettingScreen()
        }

        binding.btnOpenAccessibility.setOnClickListener {
            GestureAccessibilityHelper.openAccessibilitySettings(requireContext())
        }

        binding.btnGoToAyameSettings.setOnClickListener {
            navigateToAyameSettings()
        }

        showEnableKeyboardStep()
    }

    private fun setGreetingBasedOnTime() {
        val calendar = Calendar.getInstance()
        val hourOfDay = calendar.get(Calendar.HOUR_OF_DAY) // 0〜23時の24時間形式

        // 時間帯に応じて使用するstringリソースを決定
        val greetingResId = when (hourOfDay) {
            in 4..8 -> R.string.greeting_morning    // 午前4:00〜午前8:59
            in 9..17 -> R.string.greeting_afternoon // 午前9:00〜午後5:59 (17:59)
            else -> R.string.greeting_evening      // それ以外 (午後6:00〜午前3:59)
        }

        // TextViewに挨拶を設定
        binding.textTitle.text = getString(greetingResId)
    }

    private fun showEnableKeyboardStep() {
        setGreetingBasedOnTime()
        binding.textDescription.setText(R.string.enable_keyboard_description)
        binding.btnEnableKeyboard.isVisible = true
        binding.btnOpenAccessibility.isVisible = false
        binding.btnGoToAyameSettings.isVisible = false
    }

    private fun showAccessibilityStep() {
        binding.textTitle.setText(R.string.enable_accessibility_title)
        binding.textDescription.setText(R.string.enable_accessibility_description)
        binding.btnEnableKeyboard.isVisible = false
        binding.btnOpenAccessibility.isVisible = true
        binding.btnGoToAyameSettings.isVisible = true
    }

    private fun updateUiForCurrentStep() {
        val isImeEnabled = isKeyboardBoardEnabled() == true
        if (!isImeEnabled) {
            showEnableKeyboardStep()
            return
        }

        if (GestureAccessibilityHelper.isAndroid11OrHigher() &&
            !GestureAccessibilityHelper.isAyameAccessibilityServiceEnabled(requireContext())
        ) {
            showAccessibilityStep()
        } else {
            navigateToAyameSettings()
        }
    }

    private fun navigateToAyameSettings() {
        val navController = findNavController()
        if (!navController.popBackStack(R.id.navigation_setting, false)) {
            navController.navigate(R.id.navigation_setting)
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.apply {
            title = ""
            setDisplayHomeAsUpEnabled(false)
        }

        updateUiForCurrentStep()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun isKeyboardBoardEnabled(): Boolean? {
        val imm = getSystemService(requireContext(), InputMethodManager::class.java)
        return imm?.enabledInputMethodList?.any { it.packageName == requireContext().packageName }
    }

    private fun goToKeyboardSettingScreen() {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        requireActivity().startActivity(intent)
    }
}
