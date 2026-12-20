package com.kazumaproject.markdownhelperkeyboard.setting_activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavOptions
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.databinding.ActivityMainBinding
import com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting.BrailleGestureListFragment
import com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting.BrailleTableDetailFragment
import com.kazumaproject.markdownhelperkeyboard.setting_activity.ui.setting.BrailleTableMenuFragment
import com.kazumaproject.markdownhelperkeyboard.user_template.ui.UserTemplateFragment
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appPreference: AppPreference
    private lateinit var binding: ActivityMainBinding
    private lateinit var appBarConfiguration: AppBarConfiguration
    private var shouldCloseActivityOnBack: Boolean = false
    private val closeActivityBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val seedColor = appPreference.seedColor

        if (seedColor == 0x00000000) {
            DynamicColors.applyToActivityIfAvailable(this)
        } else {
            val options = DynamicColorsOptions.Builder()
                .setContentBasedSource(seedColor)
                .build()
            DynamicColors.applyToActivityIfAvailable(
                this,
                options
            )
        }
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.container) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(insets.left, insets.top, insets.right, 0)
            windowInsets
        }

        val navView: BottomNavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_setting,
                R.id.navigation_learn_dictionary,
                R.id.navigation_user_dictionary,
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
        onBackPressedDispatcher.addCallback(this, closeActivityBackCallback)
        navController.addOnDestinationChangedListener { _, destination, arguments ->
            val closeForGestureList =
                destination.id == R.id.brailleGestureListFragment &&
                    arguments?.getBoolean(BrailleGestureListFragment.ARG_CLOSE_ON_BACK, false) == true
            val closeForBrailleTableMenu =
                destination.id == R.id.brailleTableMenuFragment &&
                    arguments?.getBoolean(BrailleTableMenuFragment.ARG_CLOSE_ON_BACK, false) == true
            val hideNavForBrailleTableDetail =
                destination.id == R.id.brailleTableDetailFragment &&
                    arguments?.getBoolean(BrailleTableDetailFragment.ARG_CLOSE_ON_BACK, false) == true
            val closeForTemplateAdd =
                destination.id == R.id.userTemplateFragment &&
                    arguments?.getBoolean(UserTemplateFragment.ARG_CLOSE_ON_BACK, false) == true
            shouldCloseActivityOnBack = closeForGestureList || closeForBrailleTableMenu || closeForTemplateAdd
            closeActivityBackCallback.isEnabled = shouldCloseActivityOnBack
            if (closeForBrailleTableMenu || hideNavForBrailleTableDetail) {
                navView.visibility = android.view.View.GONE
            } else if (!closeForGestureList && !closeForTemplateAdd) {
                navView.visibility = android.view.View.VISIBLE
            }
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        val isCloseOnBack = shouldCloseActivityOnBack ||
            (navController.currentDestination?.id == R.id.brailleGestureListFragment &&
                navController.currentBackStackEntry?.arguments?.getBoolean(
                    BrailleGestureListFragment.ARG_CLOSE_ON_BACK,
                    false
                ) == true) ||
            (navController.currentDestination?.id == R.id.brailleTableMenuFragment &&
                navController.currentBackStackEntry?.arguments?.getBoolean(
                    BrailleTableMenuFragment.ARG_CLOSE_ON_BACK,
                    false
                ) == true) ||
                (navController.currentDestination?.id == R.id.userTemplateFragment &&
                    navController.currentBackStackEntry?.arguments?.getBoolean(
                        UserTemplateFragment.ARG_CLOSE_ON_BACK,
                        false
                    ) == true)
        if (isCloseOnBack) {
            finish()
            return true
        }
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    /**
     * Intentを処理して適切な画面に遷移する
     */
    private fun handleIntent(intent: Intent?) {
        val extra = intent?.getStringExtra("openSettingActivity")
        extra?.let { request ->
            val navController = findNavController(R.id.nav_host_fragment_activity_main)
            when (request) {
                "setting_fragment_request" -> {
                    navController.popBackStack()
                    navController.navigate(R.id.navigation_setting)
                }

                "dictionary_fragment_request" -> {
                    navController.navigate(R.id.navigation_learn_dictionary)
                }

                "braille_gesture_list_request" -> {
                    val args = Bundle().apply {
                        putBoolean(BrailleGestureListFragment.ARG_CLOSE_ON_BACK, true)
                        putString(
                            BrailleGestureListFragment.ARG_GESTURE_TYPE,
                            BrailleGestureListFragment.GESTURE_TYPE_BRAILLE
                        )
                    }
                    navController.popBackStack(R.id.navigation_setting, false)
                    navController.navigate(R.id.brailleGestureListFragment, args)
                }

                "braille_table_list_request" -> {
                    val args = Bundle().apply {
                        putBoolean(BrailleTableMenuFragment.ARG_CLOSE_ON_BACK, true)
                    }
                    navController.popBackStack(R.id.navigation_setting, false)
                    navController.navigate(R.id.brailleTableMenuFragment, args)
                }

                "tenkey_gesture_list_request" -> {
                    val args = Bundle().apply {
                        putBoolean(BrailleGestureListFragment.ARG_CLOSE_ON_BACK, true)
                        putString(
                            BrailleGestureListFragment.ARG_GESTURE_TYPE,
                            BrailleGestureListFragment.GESTURE_TYPE_TENKEY
                        )
                    }
                    navController.popBackStack(R.id.navigation_setting, false)
                    navController.navigate(R.id.brailleGestureListFragment, args)
                }

                "user_template_add_request" -> {
                    val args = Bundle().apply {
                        putBoolean(UserTemplateFragment.ARG_OPEN_ADD_FORM, true)
                        putBoolean(UserTemplateFragment.ARG_CLOSE_ON_BACK, true)
                    }
                    val navOptions = NavOptions.Builder()
                        .setPopUpTo(navController.graph.id, true)
                        .build()
                    navController.navigate(R.id.userTemplateFragment, args, navOptions)
                }
            }
        }
    }

}
