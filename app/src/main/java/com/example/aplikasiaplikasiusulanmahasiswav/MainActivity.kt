package com.example.aplikasiaplikasiusulanmahasiswav

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Dialog
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.example.aplikasiaplikasiusulanmahasiswav.data.FirebaseAccount
import com.example.aplikasiaplikasiusulanmahasiswav.data.SampleDataRepository
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.ActivityMainBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogCheckAkunBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogCreateProposalBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogCropAvatarBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogPanduanBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogPhotoPickerSheetBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogPrivacyNoticeBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogProposalDetailBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogResetPasswordBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.DialogShowcaseDetailBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.ItemHomeShowcasePreviewBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.ItemProposalBinding
import com.example.aplikasiaplikasiusulanmahasiswav.databinding.ItemShowcasePamerinBinding
import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import com.example.aplikasiaplikasiusulanmahasiswav.util.AvatarManager
import com.example.aplikasiaplikasiusulanmahasiswav.util.Motion
import com.example.aplikasiaplikasiusulanmahasiswav.util.animateSuccessCheck
import com.example.aplikasiaplikasiusulanmahasiswav.util.bounceSelectedIcon
import com.example.aplikasiaplikasiusulanmahasiswav.util.pressScale
import com.example.aplikasiaplikasiusulanmahasiswav.util.setLoading
import com.example.aplikasiaplikasiusulanmahasiswav.util.shakeError
import com.example.aplikasiaplikasiusulanmahasiswav.util.showWithMotion
import com.example.aplikasiaplikasiusulanmahasiswav.util.staggerChildren
import com.example.aplikasiaplikasiusulanmahasiswav.util.startSkeletonPulse
import com.example.aplikasiaplikasiusulanmahasiswav.util.stopSkeletonPulse
import com.example.aplikasiaplikasiusulanmahasiswav.util.swapTextAnimated
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private var currentProposalFilter: Proposal.Status? = null
    private var currentProposalQuery: String = ""

    private var currentProposerFilter: String? = null // null = Semua, "Internal", "Eksternal"
    private var currentDeptFilter: String = "Semua Jurusan"
    private var currentShowcaseQuery: String = ""

    private var isPasswordVisible = false
    private var isNavigating = false
    private var currentViewId: Int = R.id.menu_home
    private var introAnimatorSet: AnimatorSet? = null
    private var introDismissStarted = false
    private val introHandler = Handler(Looper.getMainLooper())
    private val introAutoDismissRunnable = Runnable { dismissSplashIntro(animated = true) }
    private val introHardTimeoutRunnable = Runnable { dismissSplashIntro(animated = false) }

    private var pendingCameraUri: Uri? = null
    private var isPhotoUpdating = false
    private val photoExecutor = Executors.newSingleThreadExecutor()

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handleSelectedPhotoUri(uri)
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            handleSelectedPhotoUri(uri)
        }
    }

    private val heroWords = listOf("Project", "Problem", "Product")
    private var heroWordIndex = 0
    private val heroHandler = Handler(Looper.getMainLooper())
    private val heroWordRunnable = object : Runnable {
        override fun run() {
            heroWordIndex = (heroWordIndex + 1) % heroWords.size
            binding.viewHome.tvAnimatedWord.swapTextAnimated(heroWords[heroWordIndex])
            heroHandler.postDelayed(this, 2200)
        }
    }

    companion object {
        private const val VIEW_TENTANG_ID = -101
        private const val KEY_PENDING_CAMERA_URI = "pending_camera_uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState != null) {
            val savedUri = savedInstanceState.getString(KEY_PENDING_CAMERA_URI)
            if (!savedUri.isNullOrBlank()) {
                pendingCameraUri = Uri.parse(savedUri)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        SampleDataRepository.init(applicationContext)
        // Sesi lokal hanya berlaku jika sesi Firebase masih ada
        if (!FirebaseAccount.isSignedIn) SampleDataRepository.logout()

        if (SampleDataRepository.isLoggedIn) {
            FirebaseAccount.syncCurrentUserPhoto { remotePhoto ->
                if (isFinishing || isDestroyed) return@syncCurrentUserPhoto
                if (remotePhoto != SampleDataRepository.currentUser.photoBase64) {
                    SampleDataRepository.updateCurrentUserPhoto(remotePhoto)
                    refreshProfileAvatarViews()
                }
            }
        }

        setupNavigation()
        setupHomeView()
        setupTentangView()
        setupShowcaseView()
        setupLoginView()
        setupRegisterView()
        setupUsulanView()
        setupProfileView()

        updateBottomNavigationUI()

        val initialViewId = if (SampleDataRepository.isLoggedIn) {
            R.id.menu_usulan
        } else {
            R.id.menu_home
        }
        showView(initialViewId)
        heroHandler.postDelayed(heroWordRunnable, 2200)

        if (savedInstanceState == null) {
            playColdStartIntro()
        } else {
            removeSplashIntroOverlayImmediately()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentViewId != R.id.menu_home) {
                    showView(R.id.menu_home)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingCameraUri?.let { outState.putString(KEY_PENDING_CAMERA_URI, it.toString()) }
    }

    override fun onDestroy() {
        super.onDestroy()
        heroHandler.removeCallbacks(heroWordRunnable)
        introHandler.removeCallbacks(introAutoDismissRunnable)
        introHandler.removeCallbacks(introHardTimeoutRunnable)
        introAnimatorSet?.cancel()
        photoExecutor.shutdownNow()
        Motion.cancelMotion(binding.viewHome.tvAnimatedWord)
        binding.viewUsulan.skeletonProposalsContainer.stopSkeletonPulse()
        binding.viewShowcase.skeletonShowcaseContainer.stopSkeletonPulse()
    }

    private fun areSystemAnimatorsEnabled(): Boolean = Motion.areAnimationsEnabled(this)

    private fun playColdStartIntro() {
        val overlay = binding.splashIntroOverlay
        if (!areSystemAnimatorsEnabled()) {
            removeSplashIntroOverlayImmediately()
            return
        }

        val density = resources.displayMetrics.density
        overlay.visibility = View.VISIBLE
        overlay.alpha = 1f

        val logo = binding.ivIntroLogo
        val title = binding.tvIntroTitle
        val subtitle = binding.tvIntroSubtitle
        val hint = binding.tvIntroSkipHint

        logo.alpha = 0f
        logo.scaleX = 0.6f
        logo.scaleY = 0.6f
        title.alpha = 0f
        title.translationY = 20f * density
        subtitle.alpha = 0f
        subtitle.translationY = 16f * density
        hint.alpha = 0f

        overlay.setOnClickListener {
            dismissSplashIntro(animated = true, fastSkip = true)
        }

        val overshoot = OvershootInterpolator(1.35f)
        val fastOutSlowIn = FastOutSlowInInterpolator()

        val logoScaleX = ObjectAnimator.ofFloat(logo, View.SCALE_X, 0.6f, 1f).apply {
            duration = 520L
            interpolator = overshoot
        }
        val logoScaleY = ObjectAnimator.ofFloat(logo, View.SCALE_Y, 0.6f, 1f).apply {
            duration = 520L
            interpolator = overshoot
        }
        val logoAlpha = ObjectAnimator.ofFloat(logo, View.ALPHA, 0f, 1f).apply {
            duration = 360L
            interpolator = fastOutSlowIn
        }

        val titleAlpha = ObjectAnimator.ofFloat(title, View.ALPHA, 0f, 1f).apply {
            startDelay = 250L
            duration = 360L
            interpolator = fastOutSlowIn
        }
        val titleSlide = ObjectAnimator.ofFloat(title, View.TRANSLATION_Y, 20f * density, 0f).apply {
            startDelay = 250L
            duration = 360L
            interpolator = fastOutSlowIn
        }

        val subAlpha = ObjectAnimator.ofFloat(subtitle, View.ALPHA, 0f, 1f).apply {
            startDelay = 470L
            duration = 380L
            interpolator = fastOutSlowIn
        }
        val subSlide = ObjectAnimator.ofFloat(subtitle, View.TRANSLATION_Y, 16f * density, 0f).apply {
            startDelay = 470L
            duration = 380L
            interpolator = fastOutSlowIn
        }

        val hintAlpha = ObjectAnimator.ofFloat(hint, View.ALPHA, 0f, 0.7f).apply {
            startDelay = 700L
            duration = 280L
            interpolator = fastOutSlowIn
        }

        introAnimatorSet = AnimatorSet().apply {
            playTogether(logoScaleX, logoScaleY, logoAlpha, titleAlpha, titleSlide, subAlpha, subSlide, hintAlpha)
            start()
        }

        introHandler.postDelayed(introAutoDismissRunnable, 1850L)
        introHandler.postDelayed(introHardTimeoutRunnable, 2400L)
    }

    private fun dismissSplashIntro(animated: Boolean, fastSkip: Boolean = false) {
        if (introDismissStarted) return
        introDismissStarted = true
        introHandler.removeCallbacks(introAutoDismissRunnable)
        introHandler.removeCallbacks(introHardTimeoutRunnable)
        introAnimatorSet?.cancel()
        introAnimatorSet = null

        val overlay = binding.splashIntroOverlay
        if (!animated || !areSystemAnimatorsEnabled()) {
            removeSplashIntroOverlayImmediately()
            return
        }

        overlay.animate().cancel()
        overlay.animate()
            .alpha(0f)
            .setDuration(if (fastSkip) 180L else 320L)
            .setInterpolator(FastOutSlowInInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    removeSplashIntroOverlayImmediately()
                }

                override fun onAnimationCancel(animation: Animator) {
                    removeSplashIntroOverlayImmediately()
                }
            })
            .start()
    }

    private fun removeSplashIntroOverlayImmediately() {
        val overlay = binding.splashIntroOverlay
        overlay.animate().cancel()
        overlay.visibility = View.GONE
        (overlay.parent as? ViewGroup)?.removeView(overlay)
    }

    private fun setupNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (isNavigating) return@setOnItemSelectedListener true
            binding.bottomNavigation.bounceSelectedIcon(item.itemId)
            showView(item.itemId, updateBottomNav = false)
            true
        }
    }

    private fun performLogout() {
        FirebaseAccount.logout()
        SampleDataRepository.logout()
        binding.viewLogin.etLoginPassword.setText("")
        refreshHomeView()
        updateBottomNavigationUI()
        Toast.makeText(this, "Keluar dari sesi SIAP-PBL", Toast.LENGTH_SHORT).show()
        showView(R.id.menu_home)
    }

    private fun updateBottomNavigationUI() {
        val isLoggedIn = SampleDataRepository.isLoggedIn
        val menu = binding.bottomNavigation.menu

        menu.findItem(R.id.menu_login).isVisible = !isLoggedIn
        menu.findItem(R.id.menu_usulan).isVisible = isLoggedIn
        menu.findItem(R.id.menu_profile).isVisible = isLoggedIn

        if (isLoggedIn) {
            val role = SampleDataRepository.currentUser.role
            val title = when (role) {
                User.Role.MAHASISWA -> "Usulan Mhs"
                User.Role.DOSEN -> "Dashboard Dosen"
                User.Role.MITRA_INDUSTRI -> "Usulan Mitra"
                User.Role.PRAKTISI -> "Dashboard Praktisi"
                User.Role.PMM -> "Dashboard PMM"
            }
            menu.findItem(R.id.menu_usulan).title = title
        }

        // Also update Home View Navigation
        binding.viewHome.btnNavRegister.visibility = if (isLoggedIn) View.GONE else View.VISIBLE
        binding.viewHome.btnNavLogout.visibility = if (isLoggedIn) View.VISIBLE else View.GONE

        binding.viewHome.btnNavLogin.visibility = if (isLoggedIn) {
            if (binding.viewHome.root.visibility == View.VISIBLE) View.VISIBLE else View.GONE
        } else {
            View.VISIBLE
        }

        // Update "Login" text to name if logged in
        binding.viewHome.tvNavLoginLabel.text = if (isLoggedIn) {
            SampleDataRepository.currentUser.name.substringBefore(" ")
        } else {
            "Login"
        }

        // Update Tentang View
        binding.viewTentang.btnTentangLogin.text = if (isLoggedIn) {
            SampleDataRepository.currentUser.name.substringBefore(" ")
        } else {
            "Login"
        }

        // Update Showcase View
        binding.viewShowcase.btnShowcaseLogin.text = if (isLoggedIn) {
            SampleDataRepository.currentUser.name.substringBefore(" ")
        } else {
            "Login"
        }
    }

    private fun showView(viewId: Int, updateBottomNav: Boolean = true) {
        if (viewId == R.id.menu_usulan && !SampleDataRepository.isLoggedIn) {
            Toast.makeText(
                this,
                "Silakan login terlebih dahulu untuk mengakses Usulan",
                Toast.LENGTH_SHORT
            ).show()
            showView(R.id.menu_login, updateBottomNav = true)
            return
        }

        val allPageViews = listOf(
            binding.viewHome.root,
            binding.viewTentang.root,
            binding.viewShowcase.root,
            binding.viewLogin.root,
            binding.viewRegister.root,
            binding.viewUsulan.root,
            binding.viewProfile.root
        )
        val incomingView = when (viewId) {
            R.id.menu_home -> binding.viewHome.root
            VIEW_TENTANG_ID -> binding.viewTentang.root
            R.id.menu_showcase -> binding.viewShowcase.root
            R.id.menu_login -> binding.viewLogin.root
            R.id.menu_register -> binding.viewRegister.root
            R.id.menu_usulan -> binding.viewUsulan.root
            R.id.menu_profile -> binding.viewProfile.root
            else -> binding.viewHome.root
        }

        currentViewId = viewId
        Motion.switchPages(incomingView, allPageViews)

        updateBottomNavigationUI()

        if (updateBottomNav && viewId != VIEW_TENTANG_ID && binding.bottomNavigation.selectedItemId != viewId) {
            isNavigating = true
            binding.bottomNavigation.selectedItemId = viewId
            isNavigating = false
            binding.bottomNavigation.bounceSelectedIcon(viewId)
        }

        when (viewId) {
            R.id.menu_home -> refreshHomeView()
            R.id.menu_showcase -> refreshShowcaseView()
            R.id.menu_usulan -> refreshUsulanDashboard()
            R.id.menu_profile -> refreshProfileView()
        }
    }

    // ==========================================
    // 1. HOME VIEW (pbl.polibatam.ac.id layout)
    // ==========================================
    private fun setupHomeView() {
        val home = binding.viewHome

        home.btnNavHome.setOnClickListener { showView(R.id.menu_home) }
        home.btnNavTentang.setOnClickListener { showView(VIEW_TENTANG_ID) }
        home.btnNavRegister.setOnClickListener { showView(R.id.menu_register) }
        home.btnNavLogin.setOnClickListener {
            if (SampleDataRepository.isLoggedIn) {
                showView(R.id.menu_usulan)
            } else {
                showView(R.id.menu_login)
            }
        }
        home.btnNavLogout.setOnClickListener {
            performLogout()
        }

        home.btnHeroShowcase.setOnClickListener { showView(R.id.menu_showcase) }
        home.btnHeroUsulan.setOnClickListener { showView(R.id.menu_usulan) }

        home.btnAcademicLearnMore.setOnClickListener { showView(VIEW_TENTANG_ID) }
        home.btnBusinessLearnMore.setOnClickListener {
            showView(R.id.menu_register)
            binding.viewRegister.spRegRole.setSelection(1) // Pre-select Mitra Industri
        }
        home.btnOpenFullPamerin.setOnClickListener { showView(R.id.menu_showcase) }
        home.btnCtaLetsTalk.setOnClickListener {
            showView(R.id.menu_register)
            binding.viewRegister.spRegRole.setSelection(1)
        }

        // Footer links
        home.tvFooterAbout.setOnClickListener { showView(VIEW_TENTANG_ID) }
        home.tvFooterShowcase.setOnClickListener { showView(R.id.menu_showcase) }
        home.tvFooterRegister.setOnClickListener { showView(R.id.menu_register) }
        home.tvFooterPanduan.setOnClickListener { showPanduanDialog() }
        home.tvFooterPrivacy.setOnClickListener { showPrivacyNoticeDialog() }
        home.tvFooterCheckAkun.setOnClickListener { showCheckAkunDialog() }

        home.btnHeroShowcase.pressScale()
        home.btnHeroUsulan.pressScale()
        home.btnAcademicLearnMore.pressScale()
        home.btnBusinessLearnMore.pressScale()
        home.btnOpenFullPamerin.pressScale()
        home.btnCtaLetsTalk.pressScale()
        home.cardStatAccepted.pressScale()
        home.cardStatStudents.pressScale()
        home.cardStatExternal.pressScale()
        home.cardAcademicCollab.pressScale()
        home.cardAcademicTarget.pressScale()
        home.cardBusinessCollab.pressScale()
        home.cardBusinessNetwork.pressScale()

        refreshHomeView()
    }

    private fun refreshHomeView() {
        val home = binding.viewHome
        val nf = NumberFormat.getNumberInstance(Locale.US)

        home.tvStatAccepted.text = nf.format(SampleDataRepository.getTotalAcceptedProjectsCount())
        home.tvStatStudents.text = nf.format(SampleDataRepository.getTotalStudentParticipantsCount())
        home.tvStatExternal.text = nf.format(SampleDataRepository.getTotalExternalProjectsCount())

        home.tvNavLoginLabel.text = if (SampleDataRepository.isLoggedIn) {
            SampleDataRepository.currentUser.name.substringBefore(" ")
        } else {
            "Login"
        }

        // Populate horizontal Showcase preview cards
        home.containerHomeShowcasePreview.removeAllViews()
        for (item in SampleDataRepository.showcaseList) {
            val previewBinding = ItemHomeShowcasePreviewBinding.inflate(
                layoutInflater,
                home.containerHomeShowcasePreview,
                false
            )
            previewBinding.tvPreviewCategory.text = item.subType
            previewBinding.tvPreviewTitle.text = item.title
            previewBinding.tvPreviewPartner.text = item.externalPartner
            previewBinding.root.pressScale()
            previewBinding.root.setOnClickListener {
                showShowcaseDetailDialog(item)
            }
            home.containerHomeShowcasePreview.addView(previewBinding.root)
        }
        home.containerHomeStatsRow.staggerChildren(maxAnimated = 3, delayStepMs = 55L)
        home.containerHomeShowcasePreview.staggerChildren(maxAnimated = 10, delayStepMs = 50L)
    }

    // ==========================================
    // 2. TENTANG VIEW (tentang.html equivalent)
    // ==========================================
    private fun setupTentangView() {
        val tentang = binding.viewTentang

        tentang.btnTentangBack.setOnClickListener { showView(R.id.menu_home) }
        tentang.btnTentangLogin.setOnClickListener {
            if (SampleDataRepository.isLoggedIn) {
                showView(R.id.menu_usulan)
            } else {
                showView(R.id.menu_login)
            }
        }
        tentang.btnTentangJoin.setOnClickListener { showView(R.id.menu_register) }
        tentang.btnTentangPanduan.setOnClickListener { showPanduanDialog() }
        tentang.btnTentangStartRegister.setOnClickListener { showView(R.id.menu_register) }

        tentang.btnTentangJoin.pressScale()
        tentang.btnTentangPanduan.pressScale()
        tentang.btnTentangStartRegister.pressScale()
    }

    // ==========================================
    // 3. PAMER.IN SHOWCASE VIEW (pamerinNew/)
    // ==========================================
    private fun setupShowcaseView() {
        val sc = binding.viewShowcase

        sc.btnShowcaseBackHome.setOnClickListener { showView(R.id.menu_home) }
        sc.btnShowcaseLogin.setOnClickListener {
            if (SampleDataRepository.isLoggedIn) {
                showView(R.id.menu_usulan)
            } else {
                showView(R.id.menu_login)
            }
        }

        sc.etShowcaseSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentShowcaseQuery = s?.toString()?.trim() ?: ""
                renderShowcaseList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        sc.chipProposerAll.setOnClickListener {
            currentProposerFilter = null
            updateProposerChipsUI(sc.chipProposerAll)
            renderShowcaseList()
        }
        sc.chipProposerInternal.setOnClickListener {
            currentProposerFilter = "Internal"
            updateProposerChipsUI(sc.chipProposerInternal)
            renderShowcaseList()
        }
        sc.chipProposerExternal.setOnClickListener {
            currentProposerFilter = "Eksternal"
            updateProposerChipsUI(sc.chipProposerExternal)
            renderShowcaseList()
        }

        sc.chipProposerAll.pressScale()
        sc.chipProposerInternal.pressScale()
        sc.chipProposerExternal.pressScale()

        // Build department filter chips dynamically
        buildDepartmentChips()
        refreshShowcaseView()
    }

    private fun buildDepartmentChips() {
        val sc = binding.viewShowcase
        sc.containerDeptChips.removeAllViews()
        val marginEndPx = (8 * resources.displayMetrics.density).toInt()
        val padHPx = (14 * resources.displayMetrics.density).toInt()
        val padVPx = (6 * resources.displayMetrics.density).toInt()

        for (dept in SampleDataRepository.departmentClusters) {
            val chip = TextView(this).apply {
                text = dept
                textSize = 12f
                setPadding(padHPx, padVPx, padHPx, padVPx)
                val lp = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.marginEnd = marginEndPx
                layoutParams = lp
                tag = dept
                pressScale()
                setOnClickListener {
                    currentDeptFilter = dept
                    updateDepartmentChipsUI()
                    renderShowcaseList()
                }
            }
            sc.containerDeptChips.addView(chip)
        }
        updateDepartmentChipsUI()
    }

    private fun updateProposerChipsUI(selected: View) {
        val sc = binding.viewShowcase
        val chips = listOf(sc.chipProposerAll, sc.chipProposerInternal, sc.chipProposerExternal)
        for (chip in chips) {
            if (chip == selected) {
                chip.setBackgroundResource(R.drawable.btn_royal_blue_pill)
                chip.setTextColor(ContextCompat.getColor(this, R.color.white))
            } else {
                chip.setBackgroundResource(R.drawable.bg_notice_box)
                chip.setTextColor(ContextCompat.getColor(this, R.color.text_main))
            }
        }
    }

    private fun updateDepartmentChipsUI() {
        val sc = binding.viewShowcase
        for (i in 0 until sc.containerDeptChips.childCount) {
            val chip = sc.containerDeptChips.getChildAt(i) as? TextView ?: continue
            val isSelected = chip.tag == currentDeptFilter
            if (isSelected) {
                chip.setBackgroundResource(R.drawable.btn_primary)
                chip.setTextColor(ContextCompat.getColor(this, R.color.white))
            } else {
                chip.setBackgroundResource(R.drawable.bg_notice_box)
                chip.setTextColor(ContextCompat.getColor(this, R.color.text_main))
            }
        }
    }

    private fun refreshShowcaseView() {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        binding.viewShowcase.tvShowcaseTotalCounter.text =
            nf.format(SampleDataRepository.getTotalShowcasedCount())
        renderShowcaseList()
    }

    private fun renderShowcaseList() {
        val sc = binding.viewShowcase
        sc.containerShowcaseList.removeAllViews()

        val filtered = SampleDataRepository.showcaseList.filter { item ->
            val matchProposer = currentProposerFilter == null || item.proposerType == currentProposerFilter
            val matchDept = currentDeptFilter == "Semua Jurusan" || item.department == currentDeptFilter
            val q = currentShowcaseQuery.lowercase(Locale.getDefault())
            val matchQuery = q.isEmpty() ||
                    item.title.lowercase(Locale.getDefault()).contains(q) ||
                    item.abstractText.lowercase(Locale.getDefault()).contains(q) ||
                    item.category.lowercase(Locale.getDefault()).contains(q) ||
                    item.subType.lowercase(Locale.getDefault()).contains(q) ||
                    item.externalPartner.lowercase(Locale.getDefault()).contains(q) ||
                    item.teamCode.lowercase(Locale.getDefault()).contains(q)
            matchProposer && matchDept && matchQuery
        }

        sc.tvShowcaseResultCount.text = "${filtered.size} proyek ditemukan"

        if (filtered.isEmpty()) {
            sc.emptyStateShowcase.visibility = View.VISIBLE
            sc.skeletonShowcaseContainer.startSkeletonPulse()
        } else {
            sc.skeletonShowcaseContainer.stopSkeletonPulse()
            sc.emptyStateShowcase.visibility = View.GONE
            for (item in filtered) {
                val card = ItemShowcasePamerinBinding.inflate(layoutInflater, sc.containerShowcaseList, false)
                card.tvPamerinSubType.text = item.subType
                card.tvPamerinTeamCode.text = item.teamCode
                card.tvPamerinCategory.text = "${item.department} • ${item.category}"
                card.tvPamerinTitle.text = item.title
                card.tvPamerinProposer.text = item.proposerType
                card.tvPamerinSemester.text = item.semester
                card.tvPamerinPartner.text = "Pengaju: ${item.externalPartner}"
                card.tvPamerinAbstract.text = item.abstractText

                card.btnPamerinDetail.pressScale()
                card.root.pressScale()
                card.btnPamerinDetail.setOnClickListener { showShowcaseDetailDialog(item) }
                card.root.setOnClickListener { showShowcaseDetailDialog(item) }
                sc.containerShowcaseList.addView(card.root)
            }
            sc.containerShowcaseList.staggerChildren(maxAnimated = 10, delayStepMs = 50L)
        }
    }

    private fun showShowcaseDetailDialog(item: PblShowcase) {
        val dialog = Dialog(this)
        val dBinding = DialogShowcaseDetailBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        dBinding.tvDetailBreadcrumb.text = "Home > ${item.category} > Detail Proyek"
        dBinding.tvShowcaseDetailTitle.text = item.title
        dBinding.tvShowcaseDetailMeta.text = "${item.teamCode} • ${item.semester} • ${item.proposerType}"
        dBinding.tvShowcaseDetailMembers.text = item.teamMembers.joinToString("\n")
        dBinding.tvShowcaseDetailAdvisor.text = "Pembimbing / Manpro: ${item.advisor}"
        dBinding.tvShowcaseDetailPartner.text = "Pengaju / Mitra: ${item.externalPartner}"
        dBinding.tvShowcaseDetailAbstract.text = item.abstractText
        dBinding.tvShowcaseDetailOutcomes.text =
            item.outcomes.joinToString("\n") { "• $it" } + "\n• ${item.demoVideoTitle}"

        dBinding.btnCloseShowcaseDetail.pressScale()
        dBinding.btnCloseShowcaseDetail.setOnClickListener { dialog.dismiss() }
        dialog.showWithMotion()
    }

    // ==========================================
    // 4. LOGIN VIEW (apps/index.php?page=login)
    // ==========================================
    private fun setupLoginView() {
        val login = binding.viewLogin

        login.btnLoginBackHome.setOnClickListener {
            showView(R.id.menu_home)
        }

        val userTypes = arrayOf(
            "Pilih Jenis User",
            "Internal (Mahasiswa / Dosen)",
            "Eksternal (Mitra Industri)",
            "Praktisi",
            "PMM"
        )
        val adapter = ArrayAdapter(this, R.layout.item_spinner_login, userTypes)
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        login.spUserType.adapter = adapter
        login.spUserType.setSelection(0)

        login.etLoginId.setText("")
        login.etLoginPassword.setText("")

        // Toggle password visibility (fixed missing listener)
        login.ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                login.etLoginPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                login.ivTogglePassword.setImageResource(R.drawable.ic_visibility)
            } else {
                login.etLoginPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                login.ivTogglePassword.setImageResource(R.drawable.ic_visibility_off)
            }
            login.etLoginPassword.setSelection(login.etLoginPassword.text?.length ?: 0)
        }

        // Akun contoh tidak ada di Firebase, jadi tombol demo disembunyikan
        login.btnDemoMahasiswa.visibility = View.GONE
        login.btnDemoDosen.visibility = View.GONE
        login.btnDemoMitra.visibility = View.GONE

        login.btnLoginBackHome.pressScale()
        login.btnSignIn.pressScale()
        login.btnSignIn.setOnClickListener {
            val email = login.etLoginId.text.toString().trim()
            val password = login.etLoginPassword.text.toString()

            if (!SampleDataRepository.isValidEmail(email)) {
                login.etLoginId.error = "Masuk memakai alamat email yang terdaftar"
                login.etLoginId.shakeError()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                login.etLoginPassword.error = "Password wajib diisi"
                login.etLoginPassword.shakeError()
                return@setOnClickListener
            }

            login.btnSignIn.setLoading(true, "Memproses...")
            FirebaseAccount.login(email, password, onSuccess = { user ->
                login.btnSignIn.setLoading(false)
                login.etLoginPassword.setText("")
                SampleDataRepository.setActiveSession(user)
                showView(R.id.menu_usulan)
            }, onError = { message ->
                login.btnSignIn.setLoading(false)
                showMessage("Gagal Masuk", message)
            })
        }

        login.tvResetPassword.setOnClickListener { showResetPasswordDialog() }
        login.tvCheckAkun.setOnClickListener { showCheckAkunDialog() }
        login.tvPanduan.setOnClickListener { showPanduanDialog() }
        login.tvPrivacyNotice.setOnClickListener { showPrivacyNoticeDialog() }
    }

    // ==========================================
    // 5. REGISTER VIEW (apps/index.php?page=register)
    // ==========================================
    private fun setupRegisterView() {
        val reg = binding.viewRegister

        reg.btnHeaderLogin.setOnClickListener { showView(R.id.menu_login) }
        reg.ivHeaderExit.setOnClickListener { showView(R.id.menu_home) }

        val roleOptions = arrayOf(
            getString(R.string.opt_pilih_tipe),
            getString(R.string.opt_mitra_industri),
            getString(R.string.opt_mahasiswa_campus),
            getString(R.string.opt_dosen)
        )
        val roleAdapter = ArrayAdapter(this, R.layout.item_spinner_login, roleOptions)
        roleAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        reg.spRegRole.adapter = roleAdapter

        reg.spRegRole.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    0 -> {
                        reg.containerMitra.visibility = View.GONE
                        reg.containerMahasiswa.visibility = View.GONE
                        reg.containerDosen.visibility = View.GONE
                    }
                    1 -> {
                        reg.containerMitra.visibility = View.VISIBLE
                        reg.containerMahasiswa.visibility = View.GONE
                        reg.containerDosen.visibility = View.GONE
                    }
                    2 -> {
                        reg.containerMitra.visibility = View.GONE
                        reg.containerMahasiswa.visibility = View.VISIBLE
                        reg.containerDosen.visibility = View.GONE
                    }
                    3 -> {
                        reg.containerMitra.visibility = View.GONE
                        reg.containerMahasiswa.visibility = View.GONE
                        reg.containerDosen.visibility = View.VISIBLE
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Mahasiswa Form: NIM Auto-lookup + fallback prodi inference
        reg.etMhsNim.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val nim = s?.toString()?.trim() ?: ""
                val student = SampleDataRepository.findStudentByNim(nim)
                if (student != null) {
                    reg.etMhsNama.setText(student.name)
                    reg.etMhsProdi.setText(student.studyProgram)
                    if (reg.etMhsEmail.text.isNullOrEmpty()) {
                        reg.etMhsEmail.setText(student.email)
                    }
                } else if (nim.length >= 8) {
                    val (inferredProdi, _) = SampleDataRepository.inferStudyProgramFromNim(nim)
                    reg.etMhsProdi.setText(inferredProdi)
                    if (reg.etMhsNama.text.isNullOrBlank()) {
                        reg.etMhsNama.hint = "Ketik Nama Lengkap Anda"
                    }
                } else {
                    reg.etMhsNama.setText("")
                    reg.etMhsProdi.setText("")
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        reg.btnSubmitMahasiswa.pressScale()
        reg.btnSubmitMahasiswa.setOnClickListener {
            val nim = reg.etMhsNim.text.toString().trim()
            val nama = reg.etMhsNama.text.toString().trim()
            val prodi = reg.etMhsProdi.text.toString().trim()
            val email = reg.etMhsEmail.text.toString().trim()
            val pass1 = reg.etMhsPassword.text.toString()
            val pass2 = reg.etMhsPasswordRepeat.text.toString()

            if (nim.length < 8) {
                reg.etMhsNim.error = "Masukkan NIM Politani Samarinda yang valid (min. 8 karakter)"
                reg.etMhsNim.shakeError()
                return@setOnClickListener
            }
            if (nama.isEmpty()) {
                reg.etMhsNama.error = "Nama wajib diisi"
                reg.etMhsNama.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidEmail(email)) {
                reg.etMhsEmail.error = "Masukkan alamat email yang valid"
                reg.etMhsEmail.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidPassword(pass1)) {
                reg.etMhsPassword.error = "Minimal 8 karakter dengan huruf besar, huruf kecil, dan angka"
                reg.etMhsPassword.shakeError()
                return@setOnClickListener
            }
            if (pass1 != pass2) {
                reg.etMhsPasswordRepeat.error = "Konfirmasi password tidak sesuai"
                reg.etMhsPasswordRepeat.shakeError()
                return@setOnClickListener
            }

            val user = User(
                id = "",
                name = nama,
                email = email,
                role = User.Role.MAHASISWA,
                nimOrKtp = nim.uppercase(Locale.getDefault()),
                prodiOrCompany = prodi,
                jabatan = "Mahasiswa",
                password = ""
            )
            reg.btnSubmitMahasiswa.setLoading(true, "Mendaftar...")
            FirebaseAccount.register(user, pass1, onSuccess = { saved ->
                reg.btnSubmitMahasiswa.setLoading(false)
                reg.etMhsPassword.setText("")
                reg.etMhsPasswordRepeat.setText("")
                SampleDataRepository.setActiveSession(saved)
                showMessage("Registrasi Berhasil", "Akun mahasiswa $nama berhasil dibuat.")
                showView(R.id.menu_usulan)
            }, onError = { message ->
                reg.btnSubmitMahasiswa.setLoading(false)
                showMessage("Registrasi Gagal", message)
            })
        }

        reg.btnSubmitMitra.pressScale()
        reg.btnSubmitMitra.setOnClickListener {
            val nik = reg.etMitraNik.text.toString().trim()
            val nama = reg.etMitraNama.text.toString().trim()
            val instansi = reg.etMitraInstansi.text.toString().trim()
            val jabatan = reg.etMitraJabatan.text.toString().trim()
            val email = reg.etMitraEmail.text.toString().trim()
            val pass1 = reg.etMitraPassword.text.toString()
            val pass2 = reg.etMitraPasswordRepeat.text.toString()

            if (nik.length != 16 || !nik.all { it.isDigit() }) {
                reg.etMitraNik.error = "Masukkan tepat 16 digit angka KTP/NIK yang valid"
                reg.etMitraNik.shakeError()
                return@setOnClickListener
            }
            if (nama.isEmpty()) {
                reg.etMitraNama.error = "Nama wajib diisi"
                reg.etMitraNama.shakeError()
                return@setOnClickListener
            }
            if (instansi.isEmpty()) {
                reg.etMitraInstansi.error = "Instansi / Perusahaan wajib diisi"
                reg.etMitraInstansi.shakeError()
                return@setOnClickListener
            }
            if (jabatan.isEmpty()) {
                reg.etMitraJabatan.error = "Jabatan wajib diisi"
                reg.etMitraJabatan.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidEmail(email)) {
                reg.etMitraEmail.error = "Masukkan alamat email aktif yang valid"
                reg.etMitraEmail.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidPassword(pass1)) {
                reg.etMitraPassword.error = "Minimal 8 karakter dengan huruf besar, huruf kecil, dan angka"
                reg.etMitraPassword.shakeError()
                return@setOnClickListener
            }
            if (pass1 != pass2) {
                reg.etMitraPasswordRepeat.error = "Ulangi kata sandi tidak cocok"
                reg.etMitraPasswordRepeat.shakeError()
                return@setOnClickListener
            }

            val user = User(
                id = "",
                name = nama,
                email = email,
                role = User.Role.MITRA_INDUSTRI,
                nimOrKtp = nik,
                prodiOrCompany = instansi,
                jabatan = jabatan,
                password = "",
                isActive = false
            )
            reg.btnSubmitMitra.setLoading(true, "Mendaftar...")
            FirebaseAccount.register(user, pass1, onSuccess = {
                reg.btnSubmitMitra.setLoading(false)
                reg.etMitraPassword.setText("")
                reg.etMitraPasswordRepeat.setText("")
                showMessage(
                    "Registrasi Mitra Diterima",
                    "Akun menunggu persetujuan pihak Politeknik Pertanian Negeri Samarinda."
                )
                showView(R.id.menu_login)
            }, onError = { message ->
                reg.btnSubmitMitra.setLoading(false)
                showMessage("Registrasi Gagal", message)
            })
        }

        reg.btnSubmitDosen.pressScale()
        reg.btnSubmitDosen.setOnClickListener {
            val nip = reg.etDosenNip.text.toString().trim()
            val nama = reg.etDosenNama.text.toString().trim()
            val unit = reg.etDosenUnit.text.toString().trim()
            val email = reg.etDosenEmail.text.toString().trim()
            val pass1 = reg.etDosenPassword.text.toString()
            val pass2 = reg.etDosenPasswordRepeat.text.toString()

            if (nip.length !in 10..18 || !nip.all { it.isDigit() }) {
                reg.etDosenNip.error = "Masukkan NIP (18 digit) atau NIDN (10 digit) berupa angka"
                reg.etDosenNip.shakeError()
                return@setOnClickListener
            }
            if (nama.isEmpty()) {
                reg.etDosenNama.error = "Nama wajib diisi"
                reg.etDosenNama.shakeError()
                return@setOnClickListener
            }
            if (unit.isEmpty()) {
                reg.etDosenUnit.error = "Jurusan / unit wajib diisi"
                reg.etDosenUnit.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidEmail(email)) {
                reg.etDosenEmail.error = "Masukkan alamat email aktif yang valid"
                reg.etDosenEmail.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidPassword(pass1)) {
                reg.etDosenPassword.error = "Minimal 8 karakter dengan huruf besar, huruf kecil, dan angka"
                reg.etDosenPassword.shakeError()
                return@setOnClickListener
            }
            if (pass1 != pass2) {
                reg.etDosenPasswordRepeat.error = "Ulangi kata sandi tidak cocok"
                reg.etDosenPasswordRepeat.shakeError()
                return@setOnClickListener
            }

            // Akun dosen langsung aktif, bisa langsung login tanpa persetujuan admin
            val user = User(
                id = "",
                name = nama,
                email = email,
                role = User.Role.DOSEN,
                nimOrKtp = nip,
                prodiOrCompany = unit,
                jabatan = "Dosen / Manpro",
                password = "",
                isActive = true
            )
            reg.btnSubmitDosen.setLoading(true, "Mendaftar...")
            FirebaseAccount.register(user, pass1, onSuccess = { saved ->
                reg.btnSubmitDosen.setLoading(false)
                reg.etDosenPassword.setText("")
                reg.etDosenPasswordRepeat.setText("")
                SampleDataRepository.setActiveSession(saved)
                showMessage("Registrasi Berhasil", "Akun dosen $nama berhasil dibuat.")
                showView(R.id.menu_usulan)
            }, onError = { message ->
                reg.btnSubmitDosen.setLoading(false)
                showMessage("Registrasi Gagal", message)
            })
        }
    }

    private fun showMessage(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .create()
            .showWithMotion()
    }

    // ==========================================
    // 6. USULAN MAHASISWA & REVIEWER VIEW
    // ==========================================
    private fun setupUsulanView() {
        val usulan = binding.viewUsulan

        usulan.ivLogoutUsulan.setOnClickListener {
            performLogout()
        }

        usulan.btnOpenCreateProposal.setOnClickListener {
            showCreateOrEditProposalDialog(null)
        }

        usulan.etSearchUsulan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentProposalQuery = s?.toString()?.trim() ?: ""
                renderProposalsList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        usulan.chipFilterAll.setOnClickListener {
            currentProposalFilter = null
            updateFilterChipsUI(usulan.chipFilterAll)
            renderProposalsList()
        }
        usulan.chipFilterPending.setOnClickListener {
            currentProposalFilter = Proposal.Status.MENUNGGU_REVIEW
            updateFilterChipsUI(usulan.chipFilterPending)
            renderProposalsList()
        }
        usulan.chipFilterApproved.setOnClickListener {
            currentProposalFilter = Proposal.Status.DISETUJUI
            updateFilterChipsUI(usulan.chipFilterApproved)
            renderProposalsList()
        }
        usulan.chipFilterRevision.setOnClickListener {
            currentProposalFilter = Proposal.Status.PERLU_REVISI
            updateFilterChipsUI(usulan.chipFilterRevision)
            renderProposalsList()
        }

        usulan.btnOpenCreateProposal.pressScale()
        usulan.chipFilterAll.pressScale()
        usulan.chipFilterPending.pressScale()
        usulan.chipFilterApproved.pressScale()
        usulan.chipFilterRevision.pressScale()
        usulan.cardUsulanTotal.pressScale()
        usulan.cardUsulanApproved.pressScale()
        usulan.cardUsulanPending.pressScale()
        usulan.cardUsulanRevision.pressScale()

        refreshUsulanDashboard()
    }

    private fun updateFilterChipsUI(selectedView: View) {
        val usulan = binding.viewUsulan
        val chips = listOf(
            usulan.chipFilterAll,
            usulan.chipFilterPending,
            usulan.chipFilterApproved,
            usulan.chipFilterRevision
        )
        for (chip in chips) {
            if (chip == selectedView) {
                chip.setBackgroundResource(R.drawable.btn_primary)
                chip.setTextColor(ContextCompat.getColor(this, R.color.white))
            } else {
                chip.setBackgroundResource(R.drawable.bg_notice_box)
                chip.setTextColor(ContextCompat.getColor(this, R.color.text_main))
            }
        }
    }

    private fun refreshUsulanDashboard() {
        val usulan = binding.viewUsulan
        val user = SampleDataRepository.currentUser

        usulan.tvStudentName.text = user.name
        refreshProfileAvatarViews()
        val idPrefix = when (user.role) {
            User.Role.MAHASISWA -> "NIM"
            User.Role.DOSEN -> "NIP"
            else -> "ID"
        }
        usulan.tvStudentNimProdi.text = "$idPrefix: ${user.nimOrKtp} • ${user.prodiOrCompany}"

        // Dynamic account status & reviewer mode banner
        usulan.tvAccountStatus.text = if (user.isActive) {
            "Aktif (${user.role.label})"
        } else {
            "Menunggu Aktivasi"
        }
        usulan.tvAccountStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (user.isActive) R.color.status_approved else R.color.status_pending
            )
        )
        usulan.bannerReviewerMode.visibility =
            if (user.role == User.Role.DOSEN) View.VISIBLE else View.GONE

        // Dosen hanya me-review, tidak membuat usulan
        usulan.btnOpenCreateProposal.visibility =
            if (user.role == User.Role.DOSEN) View.GONE else View.VISIBLE

        val allProposals = SampleDataRepository.getProposals()
        val approvedCount = allProposals.count { it.status == Proposal.Status.DISETUJUI }
        val pendingCount = allProposals.count { it.status == Proposal.Status.MENUNGGU_REVIEW }
        val revisionCount = allProposals.count {
            it.status == Proposal.Status.PERLU_REVISI || it.status == Proposal.Status.DITOLAK
        }

        usulan.tvCountTotal.text = allProposals.size.toString()
        usulan.tvCountApproved.text = approvedCount.toString()
        usulan.tvCountPending.text = pendingCount.toString()
        usulan.tvCountRevision.text = revisionCount.toString()

        usulan.containerUsulanStatsRow.staggerChildren(maxAnimated = 4, delayStepMs = 50L)
        renderProposalsList()
    }

    private fun renderProposalsList() {
        val usulan = binding.viewUsulan
        usulan.containerProposalsList.removeAllViews()

        val allProposals = SampleDataRepository.getProposals()
        val q = currentProposalQuery.lowercase(Locale.getDefault())
        val filtered = allProposals.filter { proposal ->
            val matchStatus = currentProposalFilter == null || proposal.status == currentProposalFilter
            val matchQuery = q.isEmpty() ||
                    proposal.title.lowercase(Locale.getDefault()).contains(q) ||
                    proposal.category.lowercase(Locale.getDefault()).contains(q) ||
                    proposal.studentName.lowercase(Locale.getDefault()).contains(q) ||
                    proposal.externalPartner.lowercase(Locale.getDefault()).contains(q)
            matchStatus && matchQuery
        }

        if (filtered.isEmpty()) {
            usulan.emptyStateProposals.visibility = View.VISIBLE
            usulan.skeletonProposalsContainer.startSkeletonPulse()
        } else {
            usulan.skeletonProposalsContainer.stopSkeletonPulse()
            usulan.emptyStateProposals.visibility = View.GONE
            for (proposal in filtered) {
                val itemBinding = ItemProposalBinding.inflate(layoutInflater, usulan.containerProposalsList, false)

                itemBinding.tvProposalCategory.text = proposal.category
                itemBinding.tvProposalTitle.text = proposal.title
                itemBinding.tvProposalStudent.text = "Pengusul: ${proposal.studentName} (${proposal.studentNim})"
                itemBinding.tvProposalAdvisor.text = "Pembimbing: ${proposal.advisorName}"
                itemBinding.tvProposalSnippet.text = proposal.solutionDescription
                itemBinding.tvProposalDate.text = "Diajukan: ${proposal.submittedAt}"

                when (proposal.status) {
                    Proposal.Status.DISETUJUI -> {
                        itemBinding.tvProposalStatus.text = "Disetujui"
                        itemBinding.tvProposalStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.status_approved))
                    }
                    Proposal.Status.MENUNGGU_REVIEW -> {
                        itemBinding.tvProposalStatus.text = "Menunggu Review"
                        itemBinding.tvProposalStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.status_pending))
                    }
                    Proposal.Status.PERLU_REVISI -> {
                        itemBinding.tvProposalStatus.text = "Perlu Revisi"
                        itemBinding.tvProposalStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.status_rejected))
                    }
                    Proposal.Status.DITOLAK -> {
                        itemBinding.tvProposalStatus.text = "Ditolak"
                        itemBinding.tvProposalStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.text_muted))
                    }
                }

                itemBinding.btnViewDetail.pressScale()
                itemBinding.root.pressScale()
                itemBinding.btnViewDetail.setOnClickListener { showProposalDetailDialog(proposal) }
                itemBinding.root.setOnClickListener { showProposalDetailDialog(proposal) }

                usulan.containerProposalsList.addView(itemBinding.root)
            }
            usulan.containerProposalsList.staggerChildren(maxAnimated = 10, delayStepMs = 50L)
        }
    }

    private fun setupProfileView() {
        binding.viewProfile.avatarPickerContainer.pressScale()
        binding.viewProfile.btnCameraBadge.pressScale()
        binding.viewProfile.btnUpdateProfile.pressScale()
        binding.viewProfile.btnProfileHelpdesk.pressScale()
        binding.viewProfile.btnProfileLogout.pressScale()

        val openPhotoPicker = View.OnClickListener {
            if (!isPhotoUpdating) {
                showAvatarPickerBottomSheet()
            }
        }
        binding.viewProfile.avatarPickerContainer.setOnClickListener(openPhotoPicker)
        binding.viewProfile.btnCameraBadge.setOnClickListener(openPhotoPicker)

        binding.viewProfile.btnUpdateProfile.setOnClickListener {
            val newPass = binding.viewProfile.etProfileNewPassword.text.toString()

            if (newPass.isEmpty()) {
                binding.viewProfile.etProfileNewPassword.error = "Masukkan password baru terlebih dahulu"
                binding.viewProfile.etProfileNewPassword.shakeError()
                return@setOnClickListener
            }

            if (!SampleDataRepository.isValidPassword(newPass)) {
                binding.viewProfile.etProfileNewPassword.error = "Minimal 8 karakter dengan huruf besar, kecil, & angka"
                binding.viewProfile.etProfileNewPassword.shakeError()
                return@setOnClickListener
            }

            binding.viewProfile.btnUpdateProfile.setLoading(true, "Menyimpan...")
            FirebaseAccount.changePassword(newPass) { message ->
                if (isFinishing || isDestroyed) return@changePassword
                binding.viewProfile.btnUpdateProfile.setLoading(false)
                binding.viewProfile.etProfileNewPassword.setText("")
                if (message.contains("berhasil", ignoreCase = true)) {
                    binding.viewProfile.ivProfileSaveSuccess.animateSuccessCheck()
                }
                showMessage("Ubah Password", message)
            }
        }

        binding.viewProfile.btnProfileLogout.setOnClickListener {
            performLogout()
        }

        binding.viewProfile.btnProfileHelpdesk.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Helpdesk SIAP-PBL")
                .setMessage("Butuh bantuan? Hubungi Tim IT Politeknik Pertanian Negeri Samarinda melalui email: siap-pbl@politanisamarinda.ac.id atau kunjungi unit P3M.")
                .setPositiveButton("OK", null)
                .create()
                .showWithMotion()
        }

        binding.viewProfile.tvDeleteAccount.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Akun?")
                .setMessage("Penghapusan akun bersifat permanen sesuai regulasi PDP. Seluruh data usulan dan logbook Anda akan diarsipkan. Lanjutkan?")
                .setPositiveButton("Hapus") { _, _ ->
                    Toast.makeText(this, "Permintaan penghapusan dikirim ke Admin", Toast.LENGTH_LONG).show()
                }
                .setNegativeButton("Batal", null)
                .create()
                .showWithMotion()
        }
    }

    private fun refreshProfileView() {
        val user = SampleDataRepository.currentUser
        val p = binding.viewProfile

        p.tvProfileName.text = user.name
        p.tvProfileRole.text = user.role.label
        p.etProfileEmail.setText(user.email)

        val idLabel = when (user.role) {
            User.Role.MAHASISWA -> "Nomor Induk Mahasiswa (NIM)"
            User.Role.DOSEN -> "Nomor Induk Pegawai (NIP)"
            User.Role.MITRA_INDUSTRI -> "Nomor Induk Kependudukan (NIK)"
            else -> "ID Identitas"
        }
        p.tvProfileIdLabel.text = idLabel
        p.tvProfileIdValue.text = user.nimOrKtp
        p.etProfileNewPassword.setText("")
        refreshProfileAvatarViews()
    }

    private fun refreshProfileAvatarViews() {
        val user = SampleDataRepository.currentUser
        AvatarManager.bindAvatar(binding.viewProfile.ivProfileAvatar, user)
        AvatarManager.bindAvatar(binding.viewUsulan.ivUsulanAvatar, user)
    }

    private fun setAvatarUploading(uploading: Boolean) {
        isPhotoUpdating = uploading
        binding.viewProfile.avatarLoadingOverlay.visibility = if (uploading) View.VISIBLE else View.GONE
        binding.viewProfile.btnCameraBadge.isEnabled = !uploading
        binding.viewProfile.avatarPickerContainer.isEnabled = !uploading
    }

    private fun showAvatarPickerBottomSheet() {
        val sheet = BottomSheetDialog(this)
        val sBinding = DialogPhotoPickerSheetBinding.inflate(layoutInflater)
        sheet.setContentView(sBinding.root)

        val hasPhoto = !SampleDataRepository.currentUser.photoBase64.isNullOrBlank()
        sBinding.optRemovePhoto.visibility = if (hasPhoto) View.VISIBLE else View.GONE

        sBinding.optTakePhoto.setOnClickListener {
            sheet.dismiss()
            try {
                val uri = AvatarManager.createTempCameraUri(this)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } catch (_: Exception) {
                pendingCameraUri = null
                showMessage("Kamera Tidak Tersedia", "Tidak ditemukan aplikasi kamera pada perangkat ini.")
            }
        }

        sBinding.optPickGallery.setOnClickListener {
            sheet.dismiss()
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        sBinding.optRemovePhoto.setOnClickListener {
            sheet.dismiss()
            removeProfilePhoto()
        }

        sheet.show()
    }

    private fun handleSelectedPhotoUri(uri: Uri) {
        setAvatarUploading(true)
        photoExecutor.execute {
            val bitmap = try {
                AvatarManager.decodeWithExifCorrection(this, uri)
            } catch (_: Exception) {
                null
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                setAvatarUploading(false)
                if (bitmap == null) {
                    showMessage("Gagal Membaca Gambar", "Berkas gambar tidak dapat dibuka atau rusak.")
                    return@runOnUiThread
                }
                showCropAvatarDialog(bitmap)
            }
        }
    }

    private fun showCropAvatarDialog(sourceBitmap: Bitmap) {
        val dialog = Dialog(this)
        val cBinding = DialogCropAvatarBinding.inflate(layoutInflater)
        dialog.setContentView(cBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        cBinding.cropImageView.setImageBitmap(sourceBitmap)
        cBinding.btnCropCancel.pressScale()
        cBinding.btnCropSave.pressScale()

        cBinding.btnCropCancel.setOnClickListener {
            dialog.dismiss()
        }

        cBinding.btnCropSave.setOnClickListener {
            val cropped = cBinding.cropImageView.cropSquareBitmap(512)
            dialog.dismiss()
            if (cropped == null) {
                showMessage("Gagal Memotong Foto", "Silakan pilih gambar lain.")
                return@setOnClickListener
            }
            uploadCroppedAvatar(cropped)
        }

        dialog.showWithMotion()
    }

    private fun uploadCroppedAvatar(croppedBitmap: Bitmap) {
        setAvatarUploading(true)
        photoExecutor.execute {
            val base64 = AvatarManager.compressToBase64(croppedBitmap)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (base64.isNullOrBlank()) {
                    setAvatarUploading(false)
                    showMessage(
                        "Ukuran Foto Terlalu Besar",
                        "Foto gagal dikompres di bawah batas ukuran. Coba pilih foto lain."
                    )
                    return@runOnUiThread
                }

                val userId = SampleDataRepository.currentUser.id
                FirebaseAccount.updatePhoto(base64) { success, errorMsg ->
                    if (isFinishing || isDestroyed) return@updatePhoto
                    setAvatarUploading(false)
                    if (success) {
                        AvatarManager.cacheAndEvictOld(this, userId, base64, croppedBitmap)
                        SampleDataRepository.updateCurrentUserPhoto(base64)
                        refreshProfileAvatarViews()
                        binding.viewProfile.ivProfileSaveSuccess.animateSuccessCheck()
                        Toast.makeText(this, "Foto profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    } else {
                        showMessage(
                            "Gagal Mengunggah Foto",
                            errorMsg ?: "Terjadi kendala jaringan saat menyimpan foto profil."
                        )
                    }
                }
            }
        }
    }

    private fun removeProfilePhoto() {
        setAvatarUploading(true)
        val userId = SampleDataRepository.currentUser.id
        FirebaseAccount.removePhoto { success, errorMsg ->
            if (isFinishing || isDestroyed) return@removePhoto
            setAvatarUploading(false)
            if (success) {
                AvatarManager.cacheAndEvictOld(this, userId, null, null)
                SampleDataRepository.updateCurrentUserPhoto(null)
                refreshProfileAvatarViews()
                binding.viewProfile.ivProfileSaveSuccess.animateSuccessCheck()
                Toast.makeText(this, "Foto profil berhasil dihapus", Toast.LENGTH_SHORT).show()
            } else {
                showMessage(
                    "Gagal Menghapus Foto",
                    errorMsg ?: "Terjadi kendala jaringan saat menghapus foto profil."
                )
            }
        }
    }

    // ==========================================
    // 7. DIALOGS & ACTION HANDLERS
    // ==========================================
    private fun showCreateOrEditProposalDialog(existing: Proposal?) {
        val dialog = Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar_Fullscreen)
        val dBinding = DialogCreateProposalBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)

        val catAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, SampleDataRepository.categoriesList)
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dBinding.spNewProposalCategory.adapter = catAdapter

        val advAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, SampleDataRepository.advisorsList)
        advAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dBinding.spNewProposalAdvisor.adapter = advAdapter

        val durAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, SampleDataRepository.durationsList)
        durAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dBinding.spNewProposalDuration.adapter = durAdapter

        if (existing != null) {
            dBinding.tvFormProposalTitle.text = "Revisi Usulan Proyek PBL"
            dBinding.btnSubmitProposal.text = "Kirim Ulang Revisi"
            dBinding.etNewProposalTitle.setText(existing.title)
            dBinding.etNewProposalPartner.setText(existing.externalPartner)
            dBinding.etNewProposalMembers.setText(existing.teamMembers.joinToString(", "))
            dBinding.etNewProposalBackground.setText(existing.problemBackground)
            dBinding.etNewProposalSolution.setText(existing.solutionDescription)

            val catIdx = SampleDataRepository.categoriesList.indexOf(existing.category)
            if (catIdx >= 0) dBinding.spNewProposalCategory.setSelection(catIdx)
            val advIdx = SampleDataRepository.advisorsList.indexOf(existing.advisorName)
            if (advIdx >= 0) dBinding.spNewProposalAdvisor.setSelection(advIdx)
            val durIdx = SampleDataRepository.durationsList.indexOf(existing.duration)
            if (durIdx >= 0) dBinding.spNewProposalDuration.setSelection(durIdx)

            if (existing.scheme == "Mandiri") {
                dBinding.rbMandiri.isChecked = true
            } else {
                dBinding.rbKelompok.isChecked = true
            }
        }

        dBinding.ivCloseDialog.setOnClickListener { dialog.dismiss() }
        dBinding.btnCancelProposal.pressScale()
        dBinding.btnSubmitProposal.pressScale()
        dBinding.btnCancelProposal.setOnClickListener { dialog.dismiss() }

        dBinding.btnSubmitProposal.setOnClickListener {
            val title = dBinding.etNewProposalTitle.text.toString().trim()
            val category = dBinding.spNewProposalCategory.selectedItem.toString()
            val scheme = if (dBinding.rbKelompok.isChecked) "Kelompok" else "Mandiri"
            val partner = dBinding.etNewProposalPartner.text.toString().trim()
            val members = dBinding.etNewProposalMembers.text.toString()
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val advisor = dBinding.spNewProposalAdvisor.selectedItem.toString()
            val duration = dBinding.spNewProposalDuration.selectedItem.toString()
            val background = dBinding.etNewProposalBackground.text.toString().trim()
            val solution = dBinding.etNewProposalSolution.text.toString().trim()

            if (title.isEmpty()) {
                dBinding.etNewProposalTitle.error = "Judul usulan proyek wajib diisi"
                dBinding.etNewProposalTitle.shakeError()
                return@setOnClickListener
            }
            if (background.isEmpty()) {
                dBinding.etNewProposalBackground.error = "Latar belakang masalah wajib diisi"
                dBinding.etNewProposalBackground.shakeError()
                return@setOnClickListener
            }
            if (solution.isEmpty()) {
                dBinding.etNewProposalSolution.error = "Solusi dan rencana kerja wajib diisi"
                dBinding.etNewProposalSolution.shakeError()
                return@setOnClickListener
            }

            val outcomes = mutableListOf<String>()
            if (dBinding.cbOutcomeApp.isChecked) outcomes.add("Aplikasi / Sistem / Hardware Siap Uji")
            if (dBinding.cbOutcomeReport.isChecked) outcomes.add("Laporan Akhir & Poster Pamer.in")
            if (dBinding.cbOutcomeHki.isChecked) outcomes.add("Hak Cipta (HKI) / Publikasi")
            if (outcomes.isEmpty()) outcomes.add("Laporan Akhir Proyek PBL")

            val finalMembers = members.ifEmpty {
                listOf("${SampleDataRepository.currentUser.name} (${SampleDataRepository.currentUser.nimOrKtp})")
            }

            if (existing == null) {
                SampleDataRepository.createProposal(
                    title = title,
                    category = category,
                    scheme = scheme,
                    teamMembers = finalMembers,
                    advisor = advisor,
                    background = background,
                    solution = solution,
                    outcomes = outcomes,
                    duration = duration,
                    externalPartner = partner.ifBlank { SampleDataRepository.CAMPUS_NAME }
                )
                Toast.makeText(this, "Usulan Proyek PBL Berhasil Dikirim!", Toast.LENGTH_LONG).show()
            } else {
                val updated = existing.copy(
                    title = title,
                    category = category,
                    scheme = scheme,
                    teamMembers = finalMembers,
                    advisorName = advisor,
                    duration = duration,
                    externalPartner = partner.ifBlank { SampleDataRepository.CAMPUS_NAME },
                    problemBackground = background,
                    solutionDescription = solution,
                    expectedOutcomes = outcomes,
                    status = Proposal.Status.MENUNGGU_REVIEW,
                    timelineStep = 2,
                    reviewNotes = "Revisi telah dikirim ulang oleh pengusul. Menunggu pemeriksaan kembali oleh Dosen/Manpro.",
                    kanbanProgress = "Verifikasi Ulang Revisi"
                )
                SampleDataRepository.updateProposal(updated)
                Toast.makeText(this, "Revisi Usulan Berhasil Dikirim Ulang!", Toast.LENGTH_LONG).show()
            }

            dialog.dismiss()
            refreshUsulanDashboard()
            refreshHomeView()
        }

        dialog.showWithMotion()
    }

    private fun showProposalDetailDialog(proposal: Proposal) {
        val dialog = Dialog(this)
        val dBinding = DialogProposalDetailBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        dBinding.tvDetailCategory.text = proposal.category
        dBinding.tvDetailStatus.text = proposal.status.displayName
        val statusColor = when (proposal.status) {
            Proposal.Status.DISETUJUI -> R.color.status_approved
            Proposal.Status.MENUNGGU_REVIEW -> R.color.status_pending
            Proposal.Status.PERLU_REVISI -> R.color.status_rejected
            Proposal.Status.DITOLAK -> R.color.text_muted
        }
        dBinding.tvDetailStatus.setBackgroundColor(ContextCompat.getColor(this, statusColor))

        dBinding.tvDetailTitle.text = proposal.title
        dBinding.tvDetailCode.text = "Kode: ${proposal.id} • Tanggal: ${proposal.submittedAt}"
        dBinding.tvDetailStudent.text = "Ketua Pengusul: ${proposal.studentName} (${proposal.studentNim}) - ${proposal.studyProgram}"
        dBinding.tvDetailTeam.text = "Anggota (${proposal.scheme}): ${proposal.teamMembers.joinToString(", ")}"
        dBinding.tvDetailAdvisor.text = "Pembimbing / Manpro: ${proposal.advisorName}"
        dBinding.tvDetailPartner.text = "Mitra / Pengaju: ${proposal.externalPartner} • ${proposal.duration}"
        dBinding.tvDetailKanbanLogbook.text = "Board KANBAN: ${proposal.kanbanProgress} • Logbook: ${proposal.logbookCount} entri"
        dBinding.tvDetailBackground.text = proposal.problemBackground
        dBinding.tvDetailSolution.text = proposal.solutionDescription
        dBinding.tvDetailOutcomes.text = "Target Luaran: ${proposal.expectedOutcomes.joinToString(" • ")}"
        dBinding.tvDetailReviewNotes.text = proposal.reviewNotes.ifEmpty { "Belum ada catatan tambahan dari reviewer jurusan." }

        dBinding.tvStep1.setTextColor(ContextCompat.getColor(this, R.color.status_approved))
        dBinding.tvStep2.setTextColor(
            ContextCompat.getColor(this, if (proposal.timelineStep >= 2) R.color.status_approved else R.color.text_muted)
        )
        dBinding.tvStep3.setTextColor(
            ContextCompat.getColor(this, if (proposal.timelineStep >= 3) R.color.status_approved else R.color.text_muted)
        )
        dBinding.tvStep4.setTextColor(
            ContextCompat.getColor(this, if (proposal.timelineStep >= 4) R.color.status_approved else R.color.text_muted)
        )

        // Student actions (Revisi & Hapus) when proposal is pending or needs revision
        val canStudentModify = proposal.status == Proposal.Status.PERLU_REVISI ||
                proposal.status == Proposal.Status.MENUNGGU_REVIEW
        dBinding.containerStudentActions.visibility = if (canStudentModify) View.VISIBLE else View.GONE

        dBinding.btnEditProposal.pressScale()
        dBinding.btnDeleteProposal.pressScale()
        dBinding.btnApproveProposal.pressScale()
        dBinding.btnRequestRevisionProposal.pressScale()
        dBinding.btnCloseDetail.pressScale()

        dBinding.btnEditProposal.setOnClickListener {
            dialog.dismiss()
            showCreateOrEditProposalDialog(proposal)
        }
        dBinding.btnDeleteProposal.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Usulan?")
                .setMessage("Yakin ingin menghapus usulan '${proposal.title}'?")
                .setPositiveButton("Hapus") { _, _ ->
                    SampleDataRepository.deleteProposal(proposal.id)
                    dialog.dismiss()
                    refreshUsulanDashboard()
                    refreshHomeView()
                    Toast.makeText(this, "Usulan dihapus", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .create()
                .showWithMotion()
        }

        // Reviewer actions visible when signed in as Dosen / Manpro
        val isDosen = SampleDataRepository.currentUser.role == User.Role.DOSEN
        dBinding.containerReviewerActions.visibility = if (isDosen) View.VISIBLE else View.GONE
        dBinding.btnApproveProposal.setOnClickListener {
            val note = dBinding.etReviewerNoteInput.text.toString().trim()
                .ifEmpty { "Proposal disetujui oleh ${SampleDataRepository.currentUser.name}. Board KANBAN & Logbook aktif." }
            SampleDataRepository.reviewProposal(proposal.id, Proposal.Status.DISETUJUI, note)
            dialog.dismiss()
            refreshUsulanDashboard()
            refreshHomeView()
            Toast.makeText(this, "Usulan Disetujui!", Toast.LENGTH_SHORT).show()
        }
        dBinding.btnRequestRevisionProposal.setOnClickListener {
            val note = dBinding.etReviewerNoteInput.text.toString().trim()
            if (note.isEmpty()) {
                dBinding.etReviewerNoteInput.error = "Tuliskan alasan / poin revisi untuk mahasiswa"
                dBinding.etReviewerNoteInput.shakeError()
                return@setOnClickListener
            }
            SampleDataRepository.reviewProposal(proposal.id, Proposal.Status.PERLU_REVISI, note)
            dialog.dismiss()
            refreshUsulanDashboard()
            Toast.makeText(this, "Status diubah ke Perlu Revisi", Toast.LENGTH_SHORT).show()
        }

        dBinding.btnCloseDetail.setOnClickListener { dialog.dismiss() }
        dialog.showWithMotion()
    }

    private fun showPanduanDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogPanduanBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        dBinding.btnClosePanduan.pressScale()
        dBinding.btnClosePanduan.setOnClickListener { dialog.dismiss() }
        dialog.showWithMotion()
    }

    private fun showPrivacyNoticeDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogPrivacyNoticeBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val textIndo = """
            Pemberitahuan Privasi SIAP-PBL (Sesuai UU No. 27 Tahun 2022 tentang Pelindungan Data Pribadi)

            1. Pengelola Data:
            Sistem Informasi Aktivitas Proyek (SIAP-PBL) dikelola oleh Politeknik Pertanian Negeri Samarinda.

            2. Data yang Dikumpulkan:
            • Data identitas pengusul (NIM/NIK, nama, program studi, instansi/perusahaan, jabatan, dan email).
            • Data aktivitas PBL (usulan proyek, logbook mingguan, papan Kanban, diskusi kelompok, dan berkas luaran).

            3. Tujuan & Publikasi:
            Data digunakan untuk administrasi akademik, pembimbingan proyek, serta publikasi karya terpilih (poster, abstrak, dan demo) pada Ruang Karya Digital Pamer.in Politani Samarinda.

            4. Hak Pengguna:
            Anda berhak mengakses, memperbaiki, dan mengajukan penghapusan data pribadi melalui Helpdesk SIAP-PBL (${SampleDataRepository.CAMPUS_SHORT}) di siap-pbl@politanisamarinda.ac.id.
        """.trimIndent()

        val textEng = """
            SIAP-PBL Privacy Notice (Pursuant to Law No. 27 of 2022 on Personal Data Protection)

            1. Data Controller:
            SIAP-PBL (Project-Based Learning Activity Information System) is operated by Politeknik Pertanian Negeri Samarinda.

            2. Data Collected:
            • Identity records (Student ID/National ID, full name, study program, company/institution, role, and email).
            • PBL workspace records (project proposals, weekly logbooks, Kanban tasks, group discussions, and final outputs).

            3. Purpose & Showcase Publication:
            Data is processed for academic supervision, industry collaboration, and publishing approved project outputs (posters, abstracts, and demos) on Pamer.in Digital Showcase.

            4. Your Rights:
            You may request access, correction, or removal of your personal data via SIAP-PBL Helpdesk at siap-pbl@politanisamarinda.ac.id.
        """.trimIndent()

        fun selectLanguage(isIndo: Boolean) {
            dBinding.tvPrivacyContent.text = if (isIndo) textIndo else textEng
            if (isIndo) {
                dBinding.btnPrivacyId.setBackgroundResource(R.drawable.btn_primary)
                dBinding.btnPrivacyId.setTextColor(ContextCompat.getColor(this, R.color.white))
                dBinding.btnPrivacyEn.setBackgroundResource(R.drawable.bg_notice_box)
                dBinding.btnPrivacyEn.setTextColor(ContextCompat.getColor(this, R.color.text_main))
            } else {
                dBinding.btnPrivacyEn.setBackgroundResource(R.drawable.btn_primary)
                dBinding.btnPrivacyEn.setTextColor(ContextCompat.getColor(this, R.color.white))
                dBinding.btnPrivacyId.setBackgroundResource(R.drawable.bg_notice_box)
                dBinding.btnPrivacyId.setTextColor(ContextCompat.getColor(this, R.color.text_main))
            }
        }

        selectLanguage(true)
        dBinding.btnPrivacyId.pressScale()
        dBinding.btnPrivacyEn.pressScale()
        dBinding.btnClosePrivacy.pressScale()
        dBinding.btnPrivacyId.setOnClickListener { selectLanguage(true) }
        dBinding.btnPrivacyEn.setOnClickListener { selectLanguage(false) }
        dBinding.btnClosePrivacy.setOnClickListener { dialog.dismiss() }
        dialog.showWithMotion()
    }

    private fun showResetPasswordDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogResetPasswordBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        dBinding.btnCancelReset.pressScale()
        dBinding.btnSubmitReset.pressScale()
        dBinding.btnCancelReset.setOnClickListener { dialog.dismiss() }
        dBinding.btnSubmitReset.setOnClickListener {
            val input = dBinding.etResetEmail.text.toString().trim()
            if (input.isEmpty()) {
                dBinding.etResetEmail.error = "Masukkan Email atau NIM terdaftar"
                dBinding.etResetEmail.shakeError()
                return@setOnClickListener
            }
            if (!SampleDataRepository.isValidEmail(input)) {
                dBinding.etResetEmail.error = "Masukkan alamat email terdaftar"
                dBinding.etResetEmail.shakeError()
                return@setOnClickListener
            }
            dialog.dismiss()
            FirebaseAccount.resetPassword(input) { message ->
                showMessage("Reset Password", message)
            }
        }

        dialog.showWithMotion()
    }

    private fun showCheckAkunDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogCheckAkunBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val checkTypes = arrayOf(
            "Internal (Dokpol / Mahasiswa / Dosen)",
            "Eksternal (Mitra Industri)",
            "PMM"
        )
        val checkAdapter = ArrayAdapter(this, R.layout.item_spinner_login, checkTypes)
        checkAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        dBinding.spCheckAccountType.adapter = checkAdapter

        dBinding.btnRunCheckAccount.pressScale()
        dBinding.btnCloseCheckAccount.pressScale()
        dBinding.btnRunCheckAccount.setOnClickListener {
            val input = dBinding.etCheckAccountInput.text.toString().trim()
            if (input.isEmpty()) {
                dBinding.etCheckAccountInput.error = "Masukkan NIM, NIK, atau Email"
                dBinding.etCheckAccountInput.shakeError()
                return@setOnClickListener
            }

            val roleType = dBinding.spCheckAccountType.selectedItem.toString()

            dBinding.btnRunCheckAccount.setLoading(true, "Mencari...")
            dBinding.resultCheckContainer.visibility = View.VISIBLE
            dBinding.tvCheckAccountResult.text = "Mencari..."

            fun showResult(text: String) {
                dBinding.btnRunCheckAccount.setLoading(false)
                dBinding.tvCheckAccountResult.text = text
            }

            FirebaseAccount.checkAccount(input, onResult = { user ->
                if (user != null) {
                    val status = when {
                        user.isActive -> "AKUN AKTIF — siap digunakan untuk Sign In."
                        user.role == User.Role.MITRA_INDUSTRI ->
                            "MENUNGGU PERSETUJUAN — akun Mitra sedang ditinjau admin (1-3 hari kerja)."
                        else -> "BELUM AKTIF — hubungi Ketua Jurusan / Sekjur / Koordinator Prodi."
                    }
                    showResult(
                        "Nama: ${user.name}\nJenis: ${user.role.label}\n" +
                                "Unit/Prodi: ${user.prodiOrCompany}\nEmail: ${user.email}\n\nStatus: $status"
                    )
                } else {
                    // Tidak ada di Firebase, coba data lokal
                    showResult(SampleDataRepository.checkAccountStatus(roleType, input).detail)
                }
            }, onError = { msg ->
                showResult(
                    SampleDataRepository.checkAccountStatus(roleType, input).detail +
                            "\n\n(Pencarian online gagal: $msg)"
                )
            })
        }

        dBinding.btnCloseCheckAccount.setOnClickListener { dialog.dismiss() }
        dialog.showWithMotion()
    }
}
