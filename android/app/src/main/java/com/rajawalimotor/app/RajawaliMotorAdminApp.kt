package com.rajawalimotor.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.rajawalimotor.app.designsystem.RajawaliTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import org.json.JSONException
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.absoluteValue
import com.rajawalimotor.app.designsystem.BrandRed
import com.rajawalimotor.app.designsystem.DangerTint
import com.rajawalimotor.app.designsystem.DeepRed
import com.rajawalimotor.app.designsystem.RajawaliEmptyState
import com.rajawalimotor.app.designsystem.RajawaliErrorState
import com.rajawalimotor.app.designsystem.RajawaliLoadingState
import com.rajawalimotor.app.designsystem.RajawaliMotorTheme
import com.rajawalimotor.app.designsystem.RajawaliStatusBadge
import com.rajawalimotor.app.designsystem.Ink
import com.rajawalimotor.app.designsystem.Muted
import com.rajawalimotor.app.designsystem.Page
import com.rajawalimotor.app.designsystem.PaleRed
import com.rajawalimotor.app.designsystem.Panel
import com.rajawalimotor.app.designsystem.BlueAccent
import com.rajawalimotor.app.designsystem.BlueSecondary
import com.rajawalimotor.app.designsystem.PanelSoft
import com.rajawalimotor.app.designsystem.RajawaliFloatingHeader
import com.rajawalimotor.app.designsystem.SuccessTint
import com.rajawalimotor.app.designsystem.RajawaliLogo

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun RajawaliMotorAdminApp() {
    val scope = rememberCoroutineScope()
    val uploadSelections = LocalUploadSelections.current
    val context = LocalContext.current
    val themePreferences = remember(context) {
        context.getSharedPreferences("rajawalimotor_preferences", Context.MODE_PRIVATE)
    }
    var isDarkTheme by rememberSaveable {
        mutableStateOf(themePreferences.getBoolean("dark_theme", true))
    }
    var language by rememberSaveable {
        mutableStateOf(AppLanguage.fromCode(themePreferences.getString("admin_language", "id")))
    }
    val authStatus by SupabaseBackend.client.auth.sessionStatus.collectAsState()
    val session = (authStatus as? SessionStatus.Authenticated)?.session
    val userId = session?.user?.id
    val emailAddress = session?.user?.email.orEmpty()
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf("") }
    var role by remember { mutableStateOf<String?>(null) }
    var roleLoading by remember { mutableStateOf(false) }
    var roleChecked by remember { mutableStateOf(false) }
    var roleError by remember { mutableStateOf("") }
    var bookings by remember { mutableStateOf<List<BookingRecord>>(emptyList()) }
    var invoices by remember { mutableStateOf<List<InvoiceRecord>>(emptyList()) }
    var invoiceItems by remember { mutableStateOf<List<InvoiceItemRecord>>(emptyList()) }
    var invoicePayments by remember { mutableStateOf<List<InvoicePaymentRecord>>(emptyList()) }
    var paymentProofs by remember { mutableStateOf<List<PaymentProofRecord>>(emptyList()) }
    var billingProposals by remember { mutableStateOf<List<BillingProposalRecord>>(emptyList()) }
    var expenses by remember { mutableStateOf<List<ExpenseRecord>>(emptyList()) }
    var suppliers by remember { mutableStateOf<List<SupplierRecord>>(emptyList()) }
    var inventoryItems by remember { mutableStateOf<List<InventoryItemRecord>>(emptyList()) }
    var inventoryMovements by remember { mutableStateOf<List<InventoryMovementRecord>>(emptyList()) }
    var archivedHistory by remember { mutableStateOf<Set<String>>(emptySet()) }
    var paymentSettings by remember { mutableStateOf(PaymentSettingsRecord()) }
    var staffMembers by remember { mutableStateOf<List<StaffMemberRecord>>(emptyList()) }
    var staffProfile by remember { mutableStateOf<ProfileRecord?>(null) }
    var staffNameDraft by rememberSaveable { mutableStateOf("") }
    var staffNameDraftUserId by rememberSaveable { mutableStateOf("") }
    var staffNameDirty by rememberSaveable { mutableStateOf(false) }
    var staffAvatarUrl by remember { mutableStateOf("") }
    var staffProfileBusy by remember { mutableStateOf(false) }
    var staffProfileNotice by remember { mutableStateOf("") }
    var dataLoading by remember { mutableStateOf(false) }
    var dataError by remember { mutableStateOf("") }
    var updatingBookingId by remember { mutableStateOf("") }
    var voidingPaymentId by remember { mutableStateOf("") }
    var confirmingPaymentId by remember { mutableStateOf("") }
    var reviewingProofId by remember { mutableStateOf("") }
    var reviewingProposalId by remember { mutableStateOf("") }
    var issuingProposalId by remember { mutableStateOf("") }
    var invoiceBusy by remember { mutableStateOf(false) }
    var proposalBusy by remember { mutableStateOf(false) }
    var paymentBusy by remember { mutableStateOf(false) }
    var staffBusy by remember { mutableStateOf(false) }
    var paymentSettingsBusy by remember { mutableStateOf(false) }
    var expenseBusy by remember { mutableStateOf(false) }
    var inventoryBusy by remember { mutableStateOf(false) }

    suspend fun refreshAdminData() {
        val activeUserId = userId ?: return
        dataLoading = true
        dataError = ""
        try {
            bookings = AdminData.bookings()
            invoices = AdminData.invoices()
            invoiceItems = AdminData.invoiceItems()
            invoicePayments = AdminData.invoicePayments()
            paymentProofs = AdminData.paymentProofs()
            billingProposals = AdminData.billingProposals()
            paymentSettings = AdminData.paymentSettings()
            expenses = AdminData.expenses()
            suppliers = AdminData.suppliers()
            inventoryItems = AdminData.inventoryItems()
            inventoryMovements = AdminData.inventoryMovements()
            archivedHistory = AdminData.archivedHistory().map { it.key }.toSet()
            staffMembers = if (role == "super_admin") AdminData.staffDirectory() else emptyList()
            val loadedProfile = ProfileData.staff(activeUserId)
            val profileFromServer = loadedProfile ?: ProfileRecord(activeUserId, "")
            if (staffNameDraftUserId != activeUserId) {
                staffNameDraftUserId = activeUserId
                staffNameDraft = profileFromServer.fullName
                staffNameDirty = false
            } else if (!staffNameDirty) {
                staffNameDraft = profileFromServer.fullName
            }
            staffProfile = profileFromServer.copy(
                fullName = if (staffNameDirty) staffNameDraft else profileFromServer.fullName
            )
            val avatarPath = loadedProfile?.avatarPath
            staffAvatarUrl = if (avatarPath == null) "" else ProfileData.signedAvatarUrl(avatarPath)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorAdmin", "Could not load operational data.", error)
            dataError = error.toCustomerError()
        } finally {
            dataLoading = false
        }
    }

    LaunchedEffect(userId) {
        role = null
        roleError = ""
        roleChecked = userId == null
        if (userId == null) {
            roleLoading = false
            bookings = emptyList()
            invoices = emptyList()
            invoiceItems = emptyList()
            invoicePayments = emptyList()
            paymentProofs = emptyList()
            billingProposals = emptyList()
            expenses = emptyList()
            suppliers = emptyList()
            inventoryItems = emptyList()
            inventoryMovements = emptyList()
            archivedHistory = emptySet()
            staffMembers = emptyList()
            staffProfile = null
            staffAvatarUrl = ""
            paymentSettings = PaymentSettingsRecord()
            return@LaunchedEffect
        }
        roleLoading = true
        try {
            role = AdminData.staffRole(userId)
            roleChecked = true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorAdmin", "Could not verify staff role.", error)
            roleError = error.toCustomerError()
            roleChecked = true
        } finally {
            roleLoading = false
        }
    }

    LaunchedEffect(userId, role) {
        if (userId == null || role == null) {
            bookings = emptyList()
            return@LaunchedEffect
        }
        refreshAdminData()
    }

    LaunchedEffect(userId, role) {
        if (userId == null || role == null) return@LaunchedEffect

        val channel = SupabaseBackend.client.channel("admin-payment-proofs-$userId") {}
        val proofChanges = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "payment_proofs"
        }
        val listener = launch {
            proofChanges.collect {
                try {
                    paymentProofs = AdminData.paymentProofs()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.e("RajawaliMotorAdmin", "Could not refresh customer payment proofs.", error)
                    dataError = error.toCustomerError()
                }
            }
        }
        try {
            channel.subscribe(blockUntilSubscribed = true)
            awaitCancellation()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorAdmin", "Payment proof realtime subscription failed.", error)
            dataError = error.toCustomerError()
        } finally {
            listener.cancel()
            SupabaseBackend.client.realtime.removeChannel(channel)
        }
    }

    LaunchedEffect(isDarkTheme) {
        themePreferences.edit().putBoolean("dark_theme", isDarkTheme).apply()
    }

    LaunchedEffect(language) {
        UiLanguageState.current = language
        themePreferences.edit().putString("admin_language", language.code).apply()
    }

    RajawaliMotorTheme(isDarkTheme, language) {
        Scaffold(
            containerColor = Page,
            contentWindowInsets = WindowInsets.navigationBars
        ) { insets ->
            when {
                authStatus is SessionStatus.Initializing -> LoadingPanel(
                    message = "Memeriksa sesi admin...",
                    modifier = Modifier.padding(insets)
                )
                userId == null -> AdminLoginScreen(
                    language = language,
                    onLanguageChange = { language = it },
                    email = email,
                    password = password,
                    busy = authBusy,
                    error = authError,
                    onEmailChange = { email = it },
                    onPasswordChange = { password = it },
                    onSubmit = {
                        authBusy = true
                        authError = ""
                        scope.launch {
                            try {
                                SupabaseBackend.client.auth.signInWith(Email) {
                                    this.email = email.trim()
                                    this.password = password
                                }
                                password = ""
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                Log.e("RajawaliMotorAdmin", "Admin sign-in failed.", error)
                                authError = error.toCustomerError()
                            } finally {
                                authBusy = false
                            }
                        }
                    },
                    modifier = Modifier.padding(insets)
                )
                roleLoading -> LoadingPanel(
                    message = "Memverifikasi akses staf...",
                    modifier = Modifier.padding(insets)
                )
                roleError.isNotBlank() -> AccessPanel(
                    message = roleError,
                    onSignOut = {
                        scope.launch { SupabaseBackend.client.auth.signOut() }
                    },
                    modifier = Modifier.padding(insets)
                )
                roleChecked && role == null -> AccessPanel(
                    message = "Akun ini belum terdaftar sebagai staf NEW RAJAWALI MOTOR.",
                    onSignOut = {
                        scope.launch { SupabaseBackend.client.auth.signOut() }
                    },
                    modifier = Modifier.padding(insets)
                )
                else -> AdminDashboard(
                    darkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    language = language,
                    onLanguageChange = { language = it },
                    email = emailAddress,
                    userId = userId.orEmpty(),
                    role = role.orEmpty(),
                    profile = staffProfile,
                    avatarUrl = staffAvatarUrl,
                    profileBusy = staffProfileBusy,
                    profileNotice = staffProfileNotice,
                    bookings = bookings,
                    invoices = invoices,
                    invoiceItems = invoiceItems,
                    invoicePayments = invoicePayments,
                    paymentProofs = paymentProofs,
                    billingProposals = billingProposals,
                    paymentSettings = paymentSettings,
                    staffMembers = staffMembers,
                    expenses = expenses,
                    suppliers = suppliers,
                    inventoryItems = inventoryItems,
                    inventoryMovements = inventoryMovements,
                    archivedHistory = archivedHistory,
                    dataLoading = dataLoading,
                    onRefreshData = { scope.launch { refreshAdminData() } },
                    onArchiveHistory = {
                        dataError = ""
                        try {
                            AdminData.archiveCompletedHistory()
                            archivedHistory = AdminData.archivedHistory().map { it.key }.toSet()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not archive completed history.", error)
                            dataError = error.toCustomerError()
                            false
                        }
                    },
                    onRestoreArchivedHistory = {
                        dataError = ""
                        try {
                            AdminData.restoreArchivedHistory()
                            archivedHistory = AdminData.archivedHistory().map { it.key }.toSet()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not restore archived history.", error)
                            dataError = error.toCustomerError()
                            false
                        }
                    },
                    dataError = dataError,
                    onClearDataError = { dataError = "" },
                    updatingBookingId = updatingBookingId,
                    voidingPaymentId = voidingPaymentId,
                    confirmingPaymentId = confirmingPaymentId,
                    reviewingProofId = reviewingProofId,
                    reviewingProposalId = reviewingProposalId,
                    issuingProposalId = issuingProposalId,
                    invoiceBusy = invoiceBusy,
                    proposalBusy = proposalBusy,
                    paymentBusy = paymentBusy,
                    staffBusy = staffBusy,
                    paymentSettingsBusy = paymentSettingsBusy,
                    expenseBusy = expenseBusy,
                    inventoryBusy = inventoryBusy,
                    onProfileChange = { name ->
                        staffNameDraft = name
                        staffNameDraftUserId = userId.orEmpty()
                        staffNameDirty = true
                        staffProfile = staffProfile?.copy(fullName = name)
                            ?: ProfileRecord(userId, name)
                        staffProfileNotice = ""
                    },
                    onSaveProfile = {
                        val current = staffProfile
                        if (current != null && !staffProfileBusy) {
                            staffProfileBusy = true
                            dataError = ""
                            staffProfileNotice = ""
                            scope.launch {
                                try {
                                    val updated = current.copy(fullName = staffNameDraft.trim())
                                    ProfileData.saveStaff(updated)
                                    staffProfile = updated
                                    staffNameDraft = updated.fullName
                                    staffNameDirty = false
                                    staffProfileNotice = "Profil staf berhasil disimpan."
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    Log.e("RajawaliMotorAdmin", "Could not save staff profile.", error)
                                    staffProfileNotice = error.toCustomerError()
                                } finally {
                                    staffProfileBusy = false
                                }
                            }
                        }
                    },
                    onUploadAvatar = { uri ->
                        val current = staffProfile
                        if (current != null && !staffProfileBusy) {
                            staffProfileBusy = true
                            dataError = ""
                            staffProfileNotice = ""
                            scope.launch {
                                var uploadedPath: String? = null
                                var profileSaved = false
                                try {
                                    uploadedPath = ProfileData.uploadAvatar(context, current.userId, uri)
                                    val updated = current.copy(avatarPath = uploadedPath)
                                    ProfileData.saveStaff(updated)
                                    profileSaved = true
                                    staffProfile = updated
                                    uploadSelections.clear("admin_avatar")
                                    staffNameDraft = updated.fullName
                                    staffNameDraftUserId = updated.userId
                                    staffNameDirty = false
                                    staffAvatarUrl = try {
                                        ProfileData.signedAvatarUrl(uploadedPath)
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: Exception) {
                                        Log.e("RajawaliMotorAdmin", "Avatar saved but its preview URL could not be loaded.", error)
                                        staffProfileNotice = "Avatar tersimpan, tetapi pratinjau belum dapat dimuat."
                                        ""
                                    }
                                    if (staffAvatarUrl.isNotBlank()) {
                                        staffProfileNotice = "Avatar staf berhasil diperbarui."
                                    }
                                    current.avatarPath?.let { oldPath ->
                                        try {
                                            ProfileData.deleteAvatar(oldPath)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            Log.w("RajawaliMotorAdmin", "Could not remove previous staff avatar.", error)
                                        }
                                    }
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    if (!profileSaved) uploadedPath?.let { path ->
                                        try {
                                            ProfileData.deleteAvatar(path)
                                        } catch (cleanupError: CancellationException) {
                                            throw cleanupError
                                        } catch (cleanupError: Exception) {
                                            Log.w("RajawaliMotorAdmin", "Could not remove unused staff avatar.", cleanupError)
                                        }
                                    }
                                    Log.e("RajawaliMotorAdmin", "Could not update staff avatar.", error)
                                    staffProfileNotice = error.toCustomerError()
                                    uploadSelections.clear("admin_avatar")
                                } finally {
                                    staffProfileBusy = false
                                }
                            }
                        }
                    },
                    onVoidPayment = { payment ->
                        voidingPaymentId = payment.id
                        dataError = ""
                        try {
                            AdminData.voidInvoicePayment(payment.id)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not void invoice payment.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            voidingPaymentId = ""
                        }
                    },
                    onConfirmPayment = { payment ->
                        confirmingPaymentId = payment.id
                        dataError = ""
                        try {
                            AdminData.confirmManualPayment(payment.id)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not confirm manual payment.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            confirmingPaymentId = ""
                        }
                    },
                    onReviewPaymentProof = { proof, decision, note ->
                        reviewingProofId = proof.id
                        dataError = ""
                        try {
                            AdminData.reviewPaymentProof(proof.id, decision, note)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not review customer payment proof.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            reviewingProofId = ""
                        }
                    },
                    onReviewBillingProposalPayment = { proposal, decision, note ->
                        reviewingProposalId = proposal.id
                        dataError = ""
                        try {
                            AdminData.reviewBillingProposalPayment(proposal.id, decision, note)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not review billing proposal payment.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            reviewingProposalId = ""
                        }
                    },
                    onSetBillingProposalPaymentStatus = { proposal, decision ->
                        reviewingProposalId = proposal.id
                        dataError = ""
                        try {
                            AdminData.setBillingProposalPaymentStatus(proposal.id, decision)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not set billing proposal payment status.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            reviewingProposalId = ""
                        }
                    },
                    onOpenBillingProposalProof = { proposal ->
                        try {
                            AdminData.signedBillingProposalProofUrl(
                                requireNotNull(proposal.proofObjectPath)
                            )
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not open billing proposal proof.", error)
                            dataError = error.toCustomerError()
                            throw error
                        }
                    },
                    onCreateBillingProposal = { booking, description, items, dueDate, paymentMethod, attachmentUri ->
                        proposalBusy = true
                        dataError = ""
                        try {
                            AdminData.createBillingProposal(
                                context,
                                userId.orEmpty(),
                                booking,
                                description,
                                items,
                                dueDate,
                                paymentMethod,
                                attachmentUri
                            )
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not create billing proposal.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            proposalBusy = false
                        }
                    },
                    onIssueBillingProposalInvoice = { proposal ->
                        issuingProposalId = proposal.id
                        dataError = ""
                        try {
                            AdminData.issueInvoiceFromBillingProposal(proposal.id)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not issue invoice from billing proposal.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            issuingProposalId = ""
                        }
                    },
                    onOpenPaymentProof = { proof ->
                        try {
                            AdminData.signedPaymentProofUrl(proof.objectPath)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not open customer payment proof.", error)
                            dataError = error.toCustomerError()
                            throw error
                        }
                    },
                    onOpenInvoicePaymentReceipt = { payment ->
                        val path = requireNotNull(payment.receiptObjectPath)
                        AdminData.signedPaymentProofUrl(path)
                    },
                    onOpenBillingProposalAttachment = { attachment ->
                        try {
                            AdminData.signedBillingProposalAttachmentUrl(attachment.path)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not open billing proposal attachment.", error)
                            dataError = error.toCustomerError()
                            throw error
                        }
                    },
                    onInviteStaff = { staffEmail, staffRole ->
                        staffBusy = true
                        dataError = ""
                        try {
                            AdminData.inviteStaff(staffEmail, staffRole)
                            staffMembers = AdminData.staffDirectory()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not invite staff member.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            staffBusy = false
                        }
                    },
                    onCreateInvoice = { booking, description, items, received, dueDate, paymentMethod ->
                        invoiceBusy = true
                        dataError = ""
                        try {
                            AdminData.createInvoice(booking, description, items, received, dueDate, paymentMethod)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not create invoice.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            invoiceBusy = false
                        }
                    },
                    onUpdateInvoice = { invoiceId, description, items, dueDate, paymentMethod ->
                        invoiceBusy = true
                        dataError = ""
                        try {
                            AdminData.updateInvoiceDraft(invoiceId, description, items, dueDate, paymentMethod)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not update invoice draft.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            invoiceBusy = false
                        }
                    },
                    onCancelInvoice = { invoiceId, reason ->
                        invoiceBusy = true
                        dataError = ""
                        try {
                            AdminData.cancelInvoice(invoiceId, reason)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not cancel invoice.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            invoiceBusy = false
                        }
                    },
                    onVoidExpense = { expenseId, reason ->
                        expenseBusy = true
                        dataError = ""
                        try {
                            AdminData.voidExpense(expenseId, reason)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not void expense.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            expenseBusy = false
                        }
                    },
                    onRecordPayment = { invoiceId, amount, method, reference, receiptUri, notes ->
                        paymentBusy = true
                        dataError = ""
                        try {
                            AdminData.recordPayment(
                                context,
                                userId.orEmpty(),
                                invoiceId,
                                amount,
                                method,
                                reference,
                                receiptUri,
                                notes
                            )
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not record invoice payment.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            paymentBusy = false
                        }
                    },
                    onSavePaymentSettings = { settings ->
                        paymentSettingsBusy = true
                        dataError = ""
                        try {
                            AdminData.updatePaymentSettings(settings)
                            paymentSettings = AdminData.paymentSettings()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not update customer payment settings.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            paymentSettingsBusy = false
                        }
                    },
                    onSaveCustomerServiceWhatsapp = { number ->
                        paymentSettingsBusy = true
                        dataError = ""
                        try {
                            AdminData.updateCustomerServiceWhatsapp(number)
                            paymentSettings = AdminData.paymentSettings()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not update customer-service WhatsApp.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            paymentSettingsBusy = false
                        }
                    },
                    onUploadPaymentQris = { uri ->
                        paymentSettingsBusy = true
                        dataError = ""
                        try {
                            AdminData.uploadPaymentQris(context, uri)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not upload customer QRIS.", error)
                            dataError = error.toCustomerError()
                            null
                        } finally {
                            paymentSettingsBusy = false
                        }
                    },
                    onRecordExpense = { category, description, amount, method, reference, incurredAt, supplierId, recipient, notes, paymentStatus, attachmentUri ->
                        expenseBusy = true
                        dataError = ""
                        try {
                            val attachmentPath = attachmentUri?.let { uri ->
                                AdminData.uploadExpenseReceipt(context, userId.orEmpty(), uri)
                            }
                            try {
                                AdminData.createExpense(
                                    category, description, amount, method, reference, incurredAt,
                                    supplierId, recipient, notes, paymentStatus, attachmentPath
                                )
                            } catch (error: Exception) {
                                if (attachmentPath != null) {
                                    try {
                                        SupabaseBackend.client.storage.from("expense-receipts").delete(attachmentPath)
                                    } catch (_: Exception) {
                                    }
                                }
                                throw error
                            }
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not record expense.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            expenseBusy = false
                        }
                    },
                    onCreateSupplier = { name, phone ->
                        inventoryBusy = true
                        dataError = ""
                        try {
                            AdminData.createSupplier(name, phone)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not create supplier.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            inventoryBusy = false
                        }
                    },
                    onCreateInventoryItem = { sku, name, category, unit, reorderPoint, costPrice, salePrice, supplierId ->
                        inventoryBusy = true
                        dataError = ""
                        try {
                            AdminData.createInventoryItem(sku, name, category, unit, reorderPoint, costPrice, salePrice, supplierId)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not create inventory item.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            inventoryBusy = false
                        }
                    },
                    onRecordInventoryMovement = { itemId, type, quantity, reason, reference ->
                        inventoryBusy = true
                        dataError = ""
                        try {
                            AdminData.recordInventoryMovement(itemId, type, quantity, reason, reference)
                            refreshAdminData()
                            true
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Log.e("RajawaliMotorAdmin", "Could not record inventory movement.", error)
                            dataError = error.toCustomerError()
                            false
                        } finally {
                            inventoryBusy = false
                        }
                    },
                    onUpdateStatus = { booking, status ->
                        updatingBookingId = booking.id
                        dataError = ""
                        scope.launch {
                            try {
                                AdminData.updateBookingStatus(booking.id, status)
                                bookings = bookings.map {
                                    if (it.id == booking.id) it.copy(status = status) else it
                                }
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                Log.e("RajawaliMotorAdmin", "Could not update booking status.", error)
                                dataError = error.toCustomerError()
                            } finally {
                                updatingBookingId = ""
                            }
                        }
                    },
                    onSignOut = {
                        scope.launch { SupabaseBackend.client.auth.signOut() }
                    },
                    modifier = Modifier.padding(insets)
                )
            }
        }
    }
}

@Composable
private fun AdminLoginScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    email: String,
    password: String,
    busy: Boolean,
    error: String,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
        RajawaliLogo(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(260.dp)
                .height(87.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text("Panel Operasional", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Masuk dengan akun staf yang terdaftar.", color = Muted)
        Spacer(Modifier.height(12.dp))
        AppLanguagePicker(language, onLanguageChange)
        Spacer(Modifier.height(20.dp))
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RajawaliTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text("Email staf") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) Text(error, color = DangerTint, fontSize = 13.sp)
                Button(
                    onClick = onSubmit,
                    enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text("Masuk ke admin")
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun AdminDashboard(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    email: String,
    userId: String,
    role: String,
    profile: ProfileRecord?,
    avatarUrl: String,
    profileBusy: Boolean,
    profileNotice: String,
    bookings: List<BookingRecord>,
    invoices: List<InvoiceRecord>,
    invoiceItems: List<InvoiceItemRecord>,
    invoicePayments: List<InvoicePaymentRecord>,
    paymentProofs: List<PaymentProofRecord>,
    billingProposals: List<BillingProposalRecord>,
    paymentSettings: PaymentSettingsRecord,
    staffMembers: List<StaffMemberRecord>,
    expenses: List<ExpenseRecord>,
    suppliers: List<SupplierRecord>,
    inventoryItems: List<InventoryItemRecord>,
    inventoryMovements: List<InventoryMovementRecord>,
    archivedHistory: Set<String>,
    dataLoading: Boolean,
    onRefreshData: () -> Unit,
    onArchiveHistory: suspend () -> Boolean,
    onRestoreArchivedHistory: suspend () -> Boolean,
    dataError: String,
    onClearDataError: () -> Unit,
    updatingBookingId: String,
    voidingPaymentId: String,
    confirmingPaymentId: String,
    reviewingProofId: String,
    reviewingProposalId: String,
    issuingProposalId: String,
    invoiceBusy: Boolean,
    proposalBusy: Boolean,
    paymentBusy: Boolean,
    staffBusy: Boolean,
    paymentSettingsBusy: Boolean,
    expenseBusy: Boolean,
    inventoryBusy: Boolean,
    onProfileChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onUpdateStatus: (BookingRecord, String) -> Unit,
    onVoidPayment: suspend (InvoicePaymentRecord) -> Boolean,
    onConfirmPayment: suspend (InvoicePaymentRecord) -> Boolean,
    onReviewPaymentProof: suspend (PaymentProofRecord, String, String?) -> Boolean,
    onOpenPaymentProof: suspend (PaymentProofRecord) -> String,
    onOpenInvoicePaymentReceipt: suspend (InvoicePaymentRecord) -> String,
    onReviewBillingProposalPayment: suspend (BillingProposalRecord, String, String?) -> Boolean,
    onSetBillingProposalPaymentStatus: suspend (BillingProposalRecord, String) -> Boolean,
    onOpenBillingProposalProof: suspend (BillingProposalRecord) -> String,
    onOpenBillingProposalAttachment: suspend (BillingProposalAttachment) -> String,
    onCreateBillingProposal: suspend (BookingRecord, String, List<InvoiceDraftItem>, String, String, Uri?) -> Boolean,
    onIssueBillingProposalInvoice: suspend (BillingProposalRecord) -> Boolean,
    onInviteStaff: suspend (String, String) -> Boolean,
    onCreateInvoice: suspend (BookingRecord, String, List<InvoiceDraftItem>, Double, String, String) -> Boolean,
    onUpdateInvoice: suspend (String, String, List<InvoiceDraftItem>, String, String) -> Boolean,
    onCancelInvoice: suspend (String, String) -> Boolean,
    onVoidExpense: suspend (String, String) -> Boolean,
    onRecordPayment: suspend (String, Long, String, String?, Uri?, String?) -> Boolean,
    onSavePaymentSettings: suspend (PaymentSettingsRecord) -> Boolean,
    onSaveCustomerServiceWhatsapp: suspend (String) -> Boolean,
    onUploadPaymentQris: suspend (Uri) -> String?,
    onRecordExpense: suspend (String, String, Long, String, String?, String, String?, String?, String?, String, Uri?) -> Boolean,
    onCreateSupplier: suspend (String, String?) -> Boolean,
    onCreateInventoryItem: suspend (String, String, String, String, Double, Long, Long, String?) -> Boolean,
    onRecordInventoryMovement: suspend (String, String, Double, String, String?) -> Boolean,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var profileDialogOpen by rememberSaveable { mutableStateOf(false) }
    var archiveBusy by remember { mutableStateOf(false) }
    var archiveNotice by remember { mutableStateOf("") }
    var bookingFilter by rememberSaveable { mutableStateOf("all") }
    var bookingSearch by rememberSaveable { mutableStateOf("") }
    var selectedBookingId by rememberSaveable { mutableStateOf<String?>(null) }
    var inventorySearch by rememberSaveable { mutableStateOf("") }
    var paymentSearch by rememberSaveable { mutableStateOf("") }
    var paymentFilter by rememberSaveable { mutableStateOf(AdminPaymentFilter.ALL) }
    var lowStockOnly by rememberSaveable { mutableStateOf(false) }
    // Central picker: the picked uri lands in UploadSelections
    // ("admin_avatar") via MainActivity's always-registered launcher, so
    // it survives process death and pager-page disposal. This effect
    // hands it to the existing immediate-upload path exactly once per
    // picked uri; the root clears the selection when the upload finishes
    // (success or failure). handledAdminAvatarUri resets when the
    // selection clears/changes, and being plain remember (not saveable)
    // a process-death restore re-runs the hand-off for a pending pick.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val adminAvatarUriString by uploadSelections.rememberSelection("admin_avatar")
    var handledAdminAvatarUri by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(adminAvatarUriString, profileBusy, profile?.userId) {
        val picked = adminAvatarUriString
        if (picked == null) {
            handledAdminAvatarUri = null
        } else if (picked != handledAdminAvatarUri && !profileBusy && profile != null) {
            handledAdminAvatarUri = picked
            onUploadAvatar(Uri.parse(picked))
        }
    }
    val visibleBookings = bookings.filterNot { "booking:${it.id}" in archivedHistory }
    val activeCount = visibleBookings.count { it.status !in setOf("Selesai", "Dibatalkan") }
    val waitingCount = visibleBookings.count { it.status == "Menunggu konfirmasi" }
    val completedCount = visibleBookings.count { it.status == "Selesai" }
    val bookingFilters = listOf(
        "all" to "Semua",
        "active" to "Aktif",
        "waiting" to "Menunggu",
        "completed" to "Selesai",
        "cancelled" to "Dibatalkan"
    )
    val visibleBookingFilter = when (bookingFilter) {
        "active" -> visibleBookings.filter { it.status !in setOf("Selesai", "Dibatalkan") }
        "waiting" -> visibleBookings.filter { it.status.startsWith("Menunggu", ignoreCase = true) }
        "completed" -> visibleBookings.filter { it.status == "Selesai" }
        "cancelled" -> visibleBookings.filter { it.status == "Dibatalkan" }
        else -> visibleBookings
    }
    val searchedBookings = visibleBookingFilter.filter { booking ->
        matchesAdminSearch(
            bookingSearch,
            booking.name,
            booking.phone,
            booking.brand,
            booking.model,
            booking.plate,
            booking.service,
            booking.status
        )
    }
    val visibleInventoryItems = inventoryItems.filter { item ->
        (!lowStockOnly || (item.isActive && item.stockOnHand <= item.reorderPoint)) &&
            matchesAdminSearch(
                inventorySearch,
                item.name,
                item.sku,
                item.category,
                item.unit,
                suppliers.find { it.id == item.supplierId }?.name.orEmpty()
            )
    }
    val canReadFinance = role in setOf("super_admin", "owner", "manager", "admin", "cashier")
    val canManage = role in setOf("super_admin", "owner", "manager", "admin")
    val visiblePayments = remember(invoicePayments, invoices, paymentSearch, paymentFilter, archivedHistory) {
        filterAdminPayments(invoicePayments, invoices, paymentSearch, paymentFilter)
            .filterNot { "invoice_payment:${it.id}" in archivedHistory }
    }
    val visibleProposals = billingProposals.filterNot { "billing_proposal:${it.id}" in archivedHistory }
    val visibleExpenses = expenses.filterNot { "expense:${it.id}" in archivedHistory }
    val visibleInventoryMovements = inventoryMovements.filterNot { "inventory_movement:${it.id}" in archivedHistory }
    val lowStockCount = inventoryItems.count { it.isActive && it.stockOnHand <= it.reorderPoint }
    val todayJakarta = remember { LocalDate.now(ZoneId.of("Asia/Jakarta")) }
    var reportStartDate by rememberSaveable { mutableStateOf(todayJakarta.withDayOfMonth(1).toString()) }
    var reportEndDate by rememberSaveable { mutableStateOf(todayJakarta.toString()) }
    var dailyReport by remember { mutableStateOf<List<DailyFinancialSummaryRecord>>(emptyList()) }
    var dailyReportLoading by remember { mutableStateOf(false) }
    var dailyReportError by remember { mutableStateOf("") }
    var financialDashboard by remember { mutableStateOf<FinancialDashboardRecord?>(null) }
    var financialDashboardError by remember { mutableStateOf("") }
    var editingInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    var supportConversations by remember { mutableStateOf<List<SupportConversationRecord>>(emptyList()) }
    var selectedSupportConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var supportMessages by remember { mutableStateOf<List<SupportMessageRecord>>(emptyList()) }
    var supportMessageText by rememberSaveable { mutableStateOf("") }
    var supportChatLoading by remember { mutableStateOf(false) }
    var supportChatSending by remember { mutableStateOf(false) }
    var supportAiBusy by remember { mutableStateOf(false) }
    var supportAiNotice by remember { mutableStateOf("") }
    var supportChatError by remember { mutableStateOf("") }
    val tabs = buildList {
        add("operasional" to "Booking")
        val waitingForReply = supportConversations.count {
            it.lastMessageSenderId == it.customerId
        }
        add("chat" to if (waitingForReply > 0) "Chat $waitingForReply" else "Chat")
        add("keuangan" to "Keuangan")
        add("inventaris" to "Stok")
        if (role == "super_admin") {
            add("staf" to "Staf")
            add("ai-agent" to "AI Agent")
        }
    }
    val selectedTabPreferenceKey = remember(userId) { "admin_tab_$userId" }
    val initialTabPage = remember(tabs, selectedTabPreferenceKey) {
        val savedTab = context.getSharedPreferences("rajawalimotor_preferences", Context.MODE_PRIVATE)
            .getString(selectedTabPreferenceKey, null)
        tabs.indexOfFirst { it.first == savedTab }.coerceAtLeast(0)
    }
    // Foundation 1.13's rememberPagerState already persists via
    // DefaultPagerState.Saver internally (PagerState.Saver is not public
    // API in this version), so the pager survives recreation; the
    // SharedPreferences tab restore below remains the fallback.
    val dashboardPager = rememberPagerState(initialPage = initialTabPage, pageCount = { tabs.size })
    val selectedTab = tabs.getOrNull(dashboardPager.currentPage)?.first ?: "operasional"
    var dataErrorTab by remember { mutableStateOf("operasional") }
    LaunchedEffect(selectedTabPreferenceKey, initialTabPage) {
        if (dashboardPager.currentPage != initialTabPage) {
            dashboardPager.scrollToPage(initialTabPage)
        }
    }
    LaunchedEffect(dataError) {
        if (dataError.isNotBlank()) dataErrorTab = selectedTab
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab != dataErrorTab) onClearDataError()
    }
    LaunchedEffect(selectedTabPreferenceKey, selectedTab) {
        context.getSharedPreferences("rajawalimotor_preferences", Context.MODE_PRIVATE)
            .edit()
            .putString(selectedTabPreferenceKey, selectedTab)
            .apply()
    }
    LaunchedEffect(tabs.size) {
        if (tabs.isNotEmpty() && dashboardPager.currentPage >= tabs.size) {
            dashboardPager.scrollToPage(tabs.lastIndex)
        }
    }
    BackHandler(enabled = selectedSupportConversationId != null || selectedTab != "operasional") {
        if (selectedSupportConversationId != null) {
            selectedSupportConversationId = null
            supportMessageText = ""
        } else {
            scope.launch { dashboardPager.animateScrollToPage(0) }
        }
    }

    fun applyReportPreset(kind: String) {
        val today = LocalDate.now(ZoneId.of("Asia/Jakarta"))
        val range = when (kind) {
            "yesterday" -> today.minusDays(1).let { it to it }
            "week" -> today.minusDays((today.dayOfWeek.value - 1).toLong()) to today
            "prevMonth" -> today.withDayOfMonth(1).minusMonths(1).let { it to it.withDayOfMonth(it.lengthOfMonth()) }
            "year" -> today.withDayOfYear(1) to today
            "month" -> today.withDayOfMonth(1) to today
            else -> today to today
        }
        reportStartDate = range.first.toString()
        reportEndDate = range.second.toString()
    }

    fun buildFinancialCsv(): String {
        fun esc(value: Any?): String = "\"" + value.toString().replace("\"", "\"\"") + "\""
        val lines = mutableListOf("Jenis,Tanggal,Nomor,Invoice,Kategori,Metode,Status,Nominal,Catatan")
        invoicePayments
            .filter { it.status == "paid" && ((it.paidAt ?: it.createdAt).take(10) in reportStartDate..reportEndDate) }
            .forEach { payment ->
                val invoice = invoices.firstOrNull { it.id == payment.invoiceId }
                lines += listOf("Pemasukan", payment.paidAt ?: payment.createdAt, payment.transactionNumber ?: "", invoice?.invoiceNumber ?: "", "", payment.paymentMethod, payment.status, payment.amount, payment.notes ?: payment.reference ?: "").joinToString(",") { esc(it) }
            }
        expenses
            .filter { it.status != "voided" && it.incurredAt.take(10) in reportStartDate..reportEndDate }
            .forEach { expense ->
                lines += listOf("Pengeluaran", expense.incurredAt, expense.transactionNumber ?: "", "", expense.category, expense.paymentMethod, expense.paymentStatus ?: "paid", expense.amount, expense.notes ?: expense.description).joinToString(",") { esc(it) }
            }
        return lines.joinToString("\n")
    }

    LaunchedEffect(canReadFinance, reportStartDate, reportEndDate) {
        if (!canReadFinance) return@LaunchedEffect
        val start = runCatching { LocalDate.parse(reportStartDate) }.getOrNull()
        val end = runCatching { LocalDate.parse(reportEndDate) }.getOrNull()
        dailyReportError = when {
            start == null || end == null -> "Pilih tanggal laporan yang valid."
            start.isAfter(end) -> "Tanggal awal tidak boleh melewati tanggal akhir."
            ChronoUnit.DAYS.between(start, end) > 365 -> "Rentang laporan maksimal 366 hari."
            else -> ""
        }
        if (dailyReportError.isNotBlank()) return@LaunchedEffect
        dailyReportLoading = true
        try {
            dailyReport = AdminData.dailyFinancialSummary(reportStartDate, reportEndDate)
            try {
                financialDashboard = AdminData.getFinancialDashboard(reportStartDate, reportEndDate)
                financialDashboardError = ""
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                financialDashboard = null
                financialDashboardError = "Dashboard keuangan v2 belum tersedia sampai migration keuangan diterapkan."
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorAdmin", "Could not load daily financial summary.", error)
            dailyReportError = error.toCustomerError()
        } finally {
            dailyReportLoading = false
        }
    }

    LaunchedEffect(userId, selectedTab) {
        if (selectedTab != "chat") return@LaunchedEffect
        while (true) {
            try {
                supportConversations = SupportChatData.conversations()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("RajawaliMotorAdmin", "Background refresh of customer support inbox failed.", failure)
            }
            delay(30_000)
        }
    }

    LaunchedEffect(selectedSupportConversationId) {
        val conversationId = selectedSupportConversationId ?: run {
            supportMessages = emptyList()
            return@LaunchedEffect
        }
        supportChatLoading = true
        while (true) {
            try {
                supportMessages = SupportChatData.messages(conversationId)
                supportChatError = ""
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("RajawaliMotorAdmin", "Background refresh of customer support messages failed.", failure)
            } finally {
                supportChatLoading = false
            }
            delay(15_000)
        }
    }

    val imeVisible = WindowInsets.isImeVisible
    Box(modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .widthIn(max = 1200.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        if (!imeVisible && selectedTab != "chat") {
            RajawaliFloatingHeader(
                tagline = "OPERASIONAL BENGKEL",
                isDarkTheme = darkTheme,
                onToggleThemeClick = onToggleTheme,
                avatarUrl = avatarUrl,
                avatarInitial = (profile?.fullName?.takeIf(String::isNotBlank) ?: email).ifBlank { null },
                onAvatarClick = { profileDialogOpen = true },
                // The dashboard column already pads 16dp horizontally and
                // 10dp vertically, so the header pill aligns with the content.
                // Admin header stays always visible (pager-based dashboards
                // have no single home list to hide on scroll).
                marginHorizontal = 0.dp,
                marginVertical = 0.dp,
                logoWidth = 168.dp
            )
        }
        if (selectedSupportConversationId == null && !imeVisible) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                tabs.forEach { (tab, label) ->
                    if (selectedTab == tab) {
                        Button(
                            onClick = {
                                scope.launch { dashboardPager.animateScrollToPage(tabs.indexOfFirst { it.first == tab }) }
                            },
                            modifier = Modifier.widthIn(min = 64.dp),
                            contentPadding = PaddingValues(horizontal = 3.dp, vertical = 9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BlueAccent,
                                contentColor = Color.White
                            )
                        ) { Text(label, fontSize = 11.sp) }
                    } else {
                        OutlinedButton(
                            onClick = {
                                scope.launch { dashboardPager.animateScrollToPage(tabs.indexOfFirst { it.first == tab }) }
                            },
                            modifier = Modifier.widthIn(min = 64.dp),
                            contentPadding = PaddingValues(horizontal = 3.dp, vertical = 9.dp)
                        ) { Text(label, fontSize = 11.sp) }
                    }
                }
            }
        }
        if (dataError.isNotBlank() && dataErrorTab == selectedTab && selectedTab != "staf") {
            RajawaliErrorState(
                message = dataError,
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalPager(
            state = dashboardPager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            key = { tabs[it].first }
        ) { page ->
            when (tabs[page].first) {
            "operasional" -> PullToRefreshBox(
                isRefreshing = dataLoading,
                onRefresh = onRefreshData,
                modifier = Modifier.fillMaxSize()
            ) {
                AdminBookingQueueScreen(
                bookings = searchedBookings,
                totalCount = bookings.size,
                activeCount = activeCount,
                waitingCount = waitingCount,
                completedCount = completedCount,
                search = bookingSearch,
                onSearchChange = { bookingSearch = it.take(80) },
                filters = bookingFilters,
                selectedFilter = bookingFilter,
                onFilterChange = { bookingFilter = it },
                selectedBookingId = selectedBookingId,
                onSelectBooking = { selectedBookingId = it },
                loading = dataLoading,
                dataError = dataError,
                updatingBookingId = updatingBookingId,
                onUpdateStatus = onUpdateStatus,
                onSignOut = onSignOut
                )
            }
            "chat" -> AdminSupportInbox(
                adminId = userId,
                conversations = supportConversations,
                selectedConversationId = selectedSupportConversationId,
                messages = supportMessages,
                messageText = supportMessageText,
                loading = supportChatLoading,
                sending = supportChatSending,
                error = supportChatError,
                aiBusy = supportAiBusy,
                aiNotice = supportAiNotice,
                onSelectConversation = {
                    selectedSupportConversationId = it
                    supportChatError = ""
                    supportAiNotice = ""
                },
                onMessageTextChange = { supportMessageText = it.take(2000) },
                onGenerateDraft = {
                    val conversation = supportConversations.firstOrNull {
                        it.id == selectedSupportConversationId
                    }
                    if (
                        conversation != null &&
                        supportMessages.lastOrNull()?.senderId == conversation.customerId &&
                        !supportAiBusy
                    ) {
                        supportAiBusy = true
                        supportAiNotice = ""
                        scope.launch {
                            try {
                                val turns = supportMessages.takeLast(12).map { message ->
                                    ChatTurn(
                                        role = if (message.senderId == userId) "assistant" else "user",
                                        content = message.body.take(1000)
                                    )
                                }
                                val draft = CustomerData.askAi(turns)
                                supportMessageText = draft.content.take(2000)
                                supportAiNotice = if (draft.source == "ai") {
                                    "Draf AI siap. Periksa dan edit sebelum mengirim."
                                } else {
                                    "Draf FAQ siap. Periksa dan edit sebelum mengirim."
                                }
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorAdmin", "Could not generate an AI support draft.", failure)
                                supportChatError = failure.toCustomerError()
                            } finally {
                                supportAiBusy = false
                            }
                        }
                    }
                },
                onSendMessage = {
                    val conversation = supportConversations.firstOrNull {
                        it.id == selectedSupportConversationId
                    }
                    val body = supportMessageText.trim()
                    if (conversation != null && body.isNotEmpty() && !supportChatSending) {
                        supportChatSending = true
                        scope.launch {
                            try {
                                SupportChatData.sendMessage(conversation.id, userId, body)
                                supportMessageText = ""
                                supportAiNotice = ""
                                supportMessages = SupportChatData.messages(conversation.id)
                                supportConversations = SupportChatData.conversations()
                                supportChatError = ""
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorAdmin", "Could not send customer support reply.", failure)
                                supportChatError = failure.toCustomerError()
                            } finally {
                                supportChatSending = false
                            }
                        }
                    }
                },
                onMessagesChanged = {
                    val conversationId = selectedSupportConversationId
                    if (conversationId != null) {
                        scope.launch {
                            try {
                                supportMessages = SupportChatData.messages(conversationId)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.w("RajawaliMotorAdmin", "Refresh after chat delete/undo failed.", failure)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            "keuangan" -> if (!canReadFinance) {
                AccessMessage("Role ini tidak memiliki akses ke data keuangan.")
            } else {
                var financePage by rememberSaveable { mutableStateOf(0) }
                val financePager = rememberPagerState(initialPage = financePage.coerceIn(0, 4), pageCount = { 5 })
                LaunchedEffect(financePager.currentPage) { financePage = financePager.currentPage }
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Ringkasan", "Penawaran", "Invoice", "Pembayaran", "Pengeluaran").forEachIndexed { index, label ->
                            if (financePager.currentPage == index) {
                                Button(
                                    onClick = { scope.launch { financePager.animateScrollToPage(index) } },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BlueAccent,
                                        contentColor = Color.White
                                    )
                                ) { Text(label, fontSize = 12.sp) }
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { financePager.animateScrollToPage(index) } },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) { Text(label, fontSize = 12.sp) }
                            }
                        }
                    }
                    HorizontalPager(
                        state = financePager,
                        modifier = Modifier.weight(1f),
                        key = { it }
                    ) { page ->
                        when (page) {
                            0 -> LazyColumn(
                                contentPadding = PaddingValues(bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    AdminDailyFinancialReport(
                                        startDate = reportStartDate,
                                        endDate = reportEndDate,
                                        rows = dailyReport,
                                        loading = dailyReportLoading,
                                        error = dailyReportError,
                                        onStartDateChange = { reportStartDate = it },
                                        onEndDateChange = { reportEndDate = it },
                                        dashboard = financialDashboard,
                                        dashboardError = financialDashboardError,
                                        onPreset = { applyReportPreset(it) },
                                        onExportCsv = { buildFinancialCsv() },
                                        onPrint = {
                                            printFinancialReportPdf(
                                                context = context,
                                                startDate = reportStartDate,
                                                endDate = reportEndDate,
                                                dailyRows = dailyReport,
                                                payments = invoicePayments,
                                                invoices = invoices,
                                                bookings = bookings,
                                                expenses = expenses
                                            )
                                        }
                                    )
                                }
                                if (canManage) {
                                    item {
                                        AdminPaymentSettingsForm(
                                            settings = paymentSettings,
                                            busy = paymentSettingsBusy,
                                            onSave = onSavePaymentSettings,
                                            onSaveCustomerServiceWhatsapp = onSaveCustomerServiceWhatsapp,
                                            onUpload = onUploadPaymentQris
                                        )
                                    }
                                }
                            }
                            1 -> LazyColumn(
                                contentPadding = PaddingValues(bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    AdminBillingProposalForm(
                                        bookings = bookings.filter { it.customerId != null },
                                        busy = proposalBusy,
                                        onCreate = onCreateBillingProposal
                                    )
                                }
                                item {
                                    AdminSectionTitle(
                                        "PENAWARAN TAGIHAN",
                                        "${visibleProposals.count { it.status != "invoiced" && it.status != "declined" }} aktif"
                                    )
                                }
                                if (visibleProposals.isEmpty()) {
                                    item { AdminEmptyCard("Belum ada penawaran tagihan.") }
                                }
                                items(visibleProposals, key = { "proposal-${it.id}" }) { proposal ->
                                    AdminBillingProposalCard(
                                        proposal = proposal,
                                        booking = bookings.find { it.id == proposal.bookingId },
                                        reviewing = reviewingProposalId == proposal.id,
                                        issuing = issuingProposalId == proposal.id,
                                        onOpenProof = { onOpenBillingProposalProof(proposal) },
                                        onOpenAttachment = { attachment -> onOpenBillingProposalAttachment(attachment) },
                                        onReview = { decision, note ->
                                            scope.launch { onReviewBillingProposalPayment(proposal, decision, note) }
                                        },
                                        onSetPaymentStatus = { decision ->
                                            scope.launch { onSetBillingProposalPaymentStatus(proposal, decision) }
                                        },
                                        onIssueInvoice = {
                                            scope.launch { onIssueBillingProposalInvoice(proposal) }
                                        }
                                    )
                                }
                            }
                            2 -> LazyColumn(
                                contentPadding = PaddingValues(bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    AdminInvoiceForm(
                                        bookings = bookings.filter { it.customerId != null },
                                        busy = invoiceBusy,
                                        onCreate = onCreateInvoice,
                                        editingInvoice = invoices.firstOrNull { it.id == editingInvoiceId },
                                        editingItems = invoiceItems.filter { it.invoiceId == editingInvoiceId },
                                        onUpdate = onUpdateInvoice,
                                        onClearEditing = { editingInvoiceId = null }
                                    )
                                }
                                val pendingProofs = paymentProofs.filter { it.status == "pending" }
                                item { AdminSectionTitle("BUKTI PEMBAYARAN", "${pendingProofs.size} menunggu") }
                                if (pendingProofs.isEmpty()) item { AdminEmptyCard("Tidak ada bukti pembayaran yang menunggu verifikasi.") }
                                items(pendingProofs, key = PaymentProofRecord::id) { proof ->
                                    val proofInvoice = invoices.find { it.id == proof.invoiceId }
                                    AdminPaymentProofCard(
                                        proof = proof,
                                        invoice = proofInvoice,
                                        customerName = bookings.find { it.id == proofInvoice?.bookingId }?.name,
                                        busy = reviewingProofId == proof.id,
                                        onOpen = { onOpenPaymentProof(proof) },
                                        onDownload = { destination ->
                                            writeStorageDocument(context, "payment-proofs", proof.objectPath, destination)
                                        },
                                        onReview = { decision, note ->
                                            scope.launch { onReviewPaymentProof(proof, decision, note) }
                                        }
                                    )
                                }
                                item { AdminSectionTitle("INVOICE DITERBITKAN", "${invoices.size} data") }
                                if (invoices.isEmpty()) item { AdminEmptyCard("Belum ada invoice.") }
                                items(invoices, key = { "invoice-${it.id}" }) { invoice ->
                                    AdminInvoiceCard(
                                        invoice = invoice,
                                        booking = bookings.find { it.id == invoice.bookingId },
                                        items = invoiceItems.filter { it.invoiceId == invoice.id },
                                        payments = invoicePayments.filter { it.invoiceId == invoice.id },
                                        onPrint = {
                                            printInvoicePdf(
                                                context = context,
                                                invoice = invoice,
                                                booking = bookings.find { it.id == invoice.bookingId },
                                                items = invoiceItems.filter { it.invoiceId == invoice.id },
                                                paidAmount = paidForInvoice(invoice, invoicePayments.filter { it.invoiceId == invoice.id }),
                                                payments = invoicePayments.filter { it.invoiceId == invoice.id },
                                                bankLabel = listOfNotNull(
                                                    paymentSettings.bankName.takeIf(String::isNotBlank),
                                                    paymentSettings.bankAccountNumber.takeIf(String::isNotBlank),
                                                    paymentSettings.bankAccountName.takeIf(String::isNotBlank)?.let { "a.n. $it" }
                                                ).joinToString(" "),
                                                instructions = paymentSettings.instructions,
                                                issuerName = profile?.fullName?.takeIf(String::isNotBlank) ?: email
                                            )
                                        },
                                        onEdit = { editingInvoiceId = invoice.id },
                                        onCancel = { reason -> scope.launch { onCancelInvoice(invoice.id, reason) } }
                                    )
                                }
                            }
                            3 -> LazyColumn(
                                contentPadding = PaddingValues(bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    AdminPaymentForm(
                                        invoices = invoices,
                                        payments = invoicePayments,
                                        busy = paymentBusy,
                                        onSubmit = onRecordPayment
                                    )
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RajawaliTextField(
                                            value = paymentSearch,
                                            onValueChange = { paymentSearch = it },
                                            label = { Text("Cari pembayaran") },
                                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AdminPaymentFilter.entries.forEach { filter ->
                                                FilterChip(
                                                    selected = paymentFilter == filter,
                                                    onClick = { paymentFilter = filter },
                                                    label = { Text(filter.label) }
                                                )
                                            }
                                        }
                                    }
                                }
                                item { AdminSectionTitle("RIWAYAT PEMBAYARAN", "${visiblePayments.size} transaksi") }
                                if (visiblePayments.isEmpty()) {
                                    item {
                                        AdminEmptyCard(
                                            if (paymentSearch.isBlank() && paymentFilter == AdminPaymentFilter.ALL) {
                                                "Belum ada pembayaran."
                                            } else {
                                                "Tidak ada pembayaran yang cocok."
                                            }
                                        )
                                    }
                                }
                                items(visiblePayments.take(20), key = { "payment-${it.id}" }) { payment ->
                                    AdminPaymentCard(
                                        payment = payment,
                                        invoice = invoices.find { it.id == payment.invoiceId },
                                        canVoid = canManage && payment.provider == null && payment.status == "paid",
                                        canConfirm = canManage && payment.provider == null && payment.status == "pending",
                                        busy = voidingPaymentId == payment.id || confirmingPaymentId == payment.id,
                                        onOpenReceipt = { onOpenInvoicePaymentReceipt(payment) },
                                        onVoid = { scope.launch { onVoidPayment(payment) } },
                                        onConfirm = { scope.launch { onConfirmPayment(payment) } }
                                    )
                                }
                            }
                            else -> LazyColumn(
                                contentPadding = PaddingValues(bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (canManage) {
                                    item {
                                        AdminExpenseForm(
                                            busy = expenseBusy,
                                            suppliers = suppliers,
                                            onSubmit = onRecordExpense
                                        )
                                    }
                                    item { AdminSectionTitle("PENGELUARAN", "${visibleExpenses.size} catatan") }
                                    if (visibleExpenses.isEmpty()) item { AdminEmptyCard("Belum ada pengeluaran.") }
                                    items(visibleExpenses.take(20), key = { "expense-${it.id}" }) { expense ->
                                        AdminExpenseCard(
                                            expense = expense,
                                            supplierName = suppliers.firstOrNull { it.id == expense.supplierId }?.name,
                                            canVoid = role in listOf("super_admin", "owner", "manager", "admin"),
                                            onVoid = { expenseId, reason ->
                                                scope.launch { onVoidExpense(expenseId, reason) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "staf" -> if (role != "super_admin") {
                AccessMessage("Hanya super admin yang dapat mengelola akun staf.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { AdminStaffManagementCard(staffMembers, staffBusy, onInviteStaff) }
                    item {
                        AdminHistoryArchiveCard(
                            archivedCount = archivedHistory.size,
                            busy = archiveBusy,
                            error = dataError,
                            notice = archiveNotice,
                            onArchive = {
                                scope.launch {
                                    archiveBusy = true
                                    archiveNotice = ""
                                    try {
                                        archiveNotice = if (onArchiveHistory()) {
                                            "Riwayat selesai berhasil diarsipkan. Data tetap tersimpan dan dapat dipulihkan."
                                        } else {
                                            "Arsip gagal diproses. Periksa pesan error di atas."
                                        }
                                    } finally {
                                        archiveBusy = false
                                    }
                                }
                            },
                            onRestore = {
                                scope.launch {
                                    archiveBusy = true
                                    archiveNotice = ""
                                    try {
                                        archiveNotice = if (onRestoreArchivedHistory()) {
                                            "Arsip berhasil dipulihkan."
                                        } else {
                                            "Pemulihan gagal diproses. Periksa pesan error di atas."
                                        }
                                    } finally {
                                        archiveBusy = false
                                    }
                                }
                            }
                        )
                    }
                    item { AdminDataManagementCard(role) }
                    item { AdminSignOutButton(onSignOut) }
                }
            }
            "ai-agent" -> if (role != "super_admin") {
                AccessMessage("Hanya super admin yang dapat membuka kontrol AI agent.")
            } else {
                AdminAiAgentPanel(
                    webhookUrl = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/telegram-ops",
                    onOpenInbox = {
                        val chatPage = tabs.indexOfFirst { it.first == "chat" }
                        if (chatPage >= 0) scope.launch { dashboardPager.animateScrollToPage(chatPage) }
                    }
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("INVENTARIS", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("$lowStockCount stok minimum / habis", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("${inventoryItems.size} barang", color = Muted, fontSize = 12.sp)
                    }
                }
                if (canManage) {
                    item {
                        AdminInventoryForms(
                            suppliers = suppliers,
                            items = inventoryItems,
                            busy = inventoryBusy,
                            onCreateSupplier = onCreateSupplier,
                            onCreateItem = onCreateInventoryItem,
                            onRecordMovement = onRecordInventoryMovement
                        )
                    }
                }
                item {
                    RajawaliTextField(
                        value = inventorySearch,
                        onValueChange = { inventorySearch = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(localizedUiText("Cari barang")) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                    )
                }
                item {
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text(localizedUiText("Stok rendah")) }
                    )
                }
                if (inventoryItems.isEmpty()) item { AdminEmptyCard("Belum ada barang inventaris.") }
                if (inventoryItems.isNotEmpty() && visibleInventoryItems.isEmpty()) {
                    item { AdminEmptyCard("Tidak ada barang yang sesuai dengan pencarian/filter.") }
                }
                items(visibleInventoryItems, key = { "stock-${it.id}" }) { item ->
                    AdminInventoryItemCard(item, suppliers.find { it.id == item.supplierId })
                }
                if (canManage) {
                    item { AdminSectionTitle("MUTASI STOK TERAKHIR", "${visibleInventoryMovements.size} data") }
                    if (visibleInventoryMovements.isEmpty()) item { AdminEmptyCard("Belum ada pergerakan stok.") }
                    items(visibleInventoryMovements.take(30), key = { "movement-${it.id}" }) { movement ->
                        AdminInventoryMovementCard(movement, inventoryItems.find { it.id == movement.inventoryItemId })
                    }
                }
                item { AdminSignOutButton(onSignOut) }
            }
        }
        }
        if (profileDialogOpen) {
            AdminProfileDialog(
                profile = profile,
                avatarUrl = avatarUrl,
                busy = profileBusy,
                notice = profileNotice,
                language = language,
                onLanguageChange = onLanguageChange,
                onNameChange = onProfileChange,
                onChooseAvatar = { uploadLauncher.launch("admin_avatar", arrayOf("image/jpeg", "image/png", "image/webp")) },
                onSave = onSaveProfile,
                onToggleTheme = onToggleTheme,
                darkTheme = darkTheme,
                onDismiss = { if (!profileBusy) profileDialogOpen = false }
            )
        }
        }
    }
}

private data class InvoiceLineForm(
    val itemType: String,
    val description: String,
    val quantity: String,
    val unitPrice: String,
    val category: String = "",
    val unit: String = ""
)

private val invoiceLinesSaver = listSaver<List<InvoiceLineForm>, String>(
    save = { lines ->
        lines.flatMap { line ->
            listOf(line.itemType, line.description, line.quantity, line.unitPrice, line.category, line.unit)
        }
    },
    restore = { saved ->
        if (saved.size % 6 == 0 && saved.isNotEmpty()) {
            saved.chunked(6).map { values ->
                InvoiceLineForm(values[0], values[1], values[2], values[3], values[4], values[5])
            }
        } else {
            saved.chunked(4).filter { it.size == 4 }.map { values ->
                InvoiceLineForm(values[0], values[1], values[2], values[3])
            }
        }
    }
)

@Composable
private fun AdminBillingProposalForm(
    bookings: List<BookingRecord>,
    busy: Boolean,
    onCreate: suspend (BookingRecord, String, List<InvoiceDraftItem>, String, String, Uri?) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedBookingId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedBooking = bookings.firstOrNull { it.id == selectedBookingId }
    var bookingMenuOpen by remember { mutableStateOf(false) }
    var description by rememberSaveable { mutableStateOf("") }
    var lineDescription by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var unitPrice by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf("") }
    var paymentMethod by rememberSaveable { mutableStateOf("bank_transfer") }
    var paymentMenuOpen by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf("") }
    // Central picker selection; survives process death and pager-page
    // disposal. Cleared here after a successful create or explicit remove.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val attachmentUriString by uploadSelections.rememberSelection("admin_proposal_attachment")
    val attachmentUri = attachmentUriString?.let(Uri::parse)
    LaunchedEffect(attachmentUriString) {
        if (attachmentUriString != null) validationError = ""
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("KIRIM PENAWARAN TAGIHAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Customer menyetujui dan mengirim bukti sebelum invoice resmi diterbitkan.", color = Muted, fontSize = 12.sp)
            Box {
                OutlinedButton(
                    onClick = { bookingMenuOpen = true },
                    enabled = bookings.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        selectedBooking?.let { "${it.name} · ${it.brand} ${it.model}" }
                            ?: if (bookings.isEmpty()) "Tidak ada booking pelanggan terdaftar" else "Pilih pelanggan / booking",
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Tune, contentDescription = localizedUiText("Pilih booking"), tint = BrandRed)
                }
                DropdownMenu(expanded = bookingMenuOpen, onDismissRequest = { bookingMenuOpen = false }) {
                    bookings.forEach { booking ->
                        DropdownMenuItem(
                            text = { Text("${booking.name} · ${booking.brand} ${booking.model} · ${booking.displayCode()}") },
                            onClick = {
                                selectedBookingId = booking.id
                                if (description.isBlank()) description = booking.service
                                if (lineDescription.isBlank()) lineDescription = booking.service
                                bookingMenuOpen = false
                            }
                        )
                    }
                }
            }
            RajawaliTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Judul / keterangan penawaran") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3
            )
            RajawaliTextField(
                value = lineDescription,
                onValueChange = { lineDescription = it.take(250) },
                label = { Text("Rincian jasa / suku cadang") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RajawaliTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter(Char::isDigit).take(6) },
                    label = { Text("Jumlah") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                RajawaliTextField(
                    value = unitPrice,
                    onValueChange = { unitPrice = it.filter(Char::isDigit).take(12) },
                    label = { Text("Harga satuan (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            val total = (quantity.toDoubleOrNull() ?: 0.0) * (unitPrice.toLongOrNull() ?: 0L)
            Text("Total penawaran ${formatRupiah(total)}", fontWeight = FontWeight.Bold)
            RajawaliTextField(
                value = dueDate,
                onValueChange = { dueDate = it.take(10) },
                label = { Text("Batas penawaran (YYYY-MM-DD, opsional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Box {
                OutlinedButton(onClick = { paymentMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (paymentMethod == "qris") "QRIS" else "Transfer bank",
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Tune, contentDescription = localizedUiText("Pilih metode pembayaran"), tint = BrandRed)
                }
                DropdownMenu(expanded = paymentMenuOpen, onDismissRequest = { paymentMenuOpen = false }) {
                    listOf("bank_transfer" to "Transfer bank", "qris" to "QRIS").forEach { (value, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                paymentMethod = value
                                paymentMenuOpen = false
                            }
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { uploadLauncher.launch("admin_proposal_attachment", arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    attachmentUri?.lastPathSegment?.substringAfterLast('/')?.takeIf(String::isNotBlank)
                        ?: "Lampirkan gambar atau PDF (opsional)",
                    modifier = Modifier.weight(1f)
                )
            }
            if (attachmentUri != null) {
                TextButton(onClick = { uploadSelections.clear("admin_proposal_attachment") }, enabled = !busy) {
                    Text("Hapus lampiran")
                }
            }
            if (validationError.isNotBlank()) Text(validationError, color = DeepRed, fontSize = 12.sp)
            Button(
                onClick = {
                    val parsedQuantity = quantity.toDoubleOrNull()
                    val parsedPrice = unitPrice.toLongOrNull()
                    val parsedTotal = parsedQuantity?.times(parsedPrice?.toDouble() ?: 0.0)
                    validationError = when {
                        selectedBooking == null -> "Pilih booking pelanggan terlebih dahulu."
                        description.isBlank() || lineDescription.isBlank() -> "Lengkapi judul dan rincian penawaran."
                        parsedQuantity == null || parsedQuantity <= 0 || parsedPrice == null || parsedPrice <= 0 ->
                            "Jumlah dan harga harus lebih besar dari nol."
                        parsedTotal == null || !parsedTotal.isFinite() || parsedTotal > 9_999_999_999.0 ||
                            parsedTotal != kotlin.math.round(parsedTotal) -> "Total penawaran harus berupa rupiah utuh."
                        dueDate.isNotBlank() && runCatching { LocalDate.parse(dueDate) }.isFailure ->
                            "Gunakan tanggal batas penawaran yang valid."
                        else -> ""
                    }
                    if (validationError.isBlank()) {
                        scope.launch {
                            val item = InvoiceDraftItem("service", lineDescription.trim(), parsedQuantity!!, parsedPrice!!.toDouble())
                            if (onCreate(
                                    requireNotNull(selectedBooking),
                                    description.trim(),
                                    listOf(item),
                                    dueDate,
                                    paymentMethod,
                                    attachmentUri
                                )) {
                                description = ""
                                lineDescription = ""
                                quantity = "1"
                                unitPrice = ""
                                dueDate = ""
                                selectedBookingId = null
                                uploadSelections.clear("admin_proposal_attachment")
                            }
                        }
                    }
                },
                enabled = !busy && bookings.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Kirim penawaran ke customer")
            }
        }
    }
}

@Composable
private fun AdminBillingProposalCard(
    proposal: BillingProposalRecord,
    booking: BookingRecord?,
    reviewing: Boolean,
    issuing: Boolean,
    onOpenProof: suspend () -> String,
    onOpenAttachment: suspend (BillingProposalAttachment) -> String,
    onReview: (String, String?) -> Unit,
    onSetPaymentStatus: (String) -> Unit,
    onIssueInvoice: () -> Unit
) {
    val context = LocalContext.current
    var reviewerNote by remember(proposal.id) { mutableStateOf("") }
    var confirmPaymentDecision by remember(proposal.id) { mutableStateOf<String?>(null) }
    val statusText = when (proposal.status) {
        "sent" -> "Menunggu konfirmasi customer"
        "accepted" -> "Disetujui customer"
        "declined" -> "Ditolak customer"
        "invoiced" -> "Invoice resmi diterbitkan"
        else -> proposal.status
    }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(proposal.description, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                booking?.let { "${it.name} · ${it.brand} ${it.model} · ${it.plate}" } ?: "Booking ${proposal.bookingId}",
                color = Muted,
                fontSize = 12.sp
            )
            proposal.items.forEach { item ->
                Text(
                    "${item.description} · ${item.quantity} × ${formatRupiah(item.unitPrice)} = ${formatRupiah(item.quantity * item.unitPrice)}",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            Text("Total ${formatRupiah(proposal.amount)}", fontWeight = FontWeight.Bold)
            val paymentStateText = when {
                proposal.paymentStatus == "pending" -> "Bukti menunggu verifikasi"
                proposal.paymentStatus == "verified" -> "Pembayaran terverifikasi"
                proposal.adminPaymentStatus == "paid" -> "Admin konfirmasi sudah dibayar"
                proposal.adminPaymentStatus == "unpaid" -> "Admin konfirmasi belum dibayar"
                proposal.paymentStatus == "rejected" -> "Bukti perlu dikirim ulang"
                proposal.customerPaymentStatus == "unpaid" -> "Customer konfirmasi belum dibayar"
                else -> "Belum ada konfirmasi pembayaran"
            }
            Text(
                "$statusText · ${if (proposal.paymentMethod == "qris") "QRIS" else "Transfer bank"} · $paymentStateText",
                color = if (proposal.paymentStatus == "verified" || proposal.adminPaymentStatus == "paid") {
                    SuccessTint
                } else {
                    Muted
                },
                fontSize = 12.sp
            )
            if (proposal.paymentInstructions.isNotBlank()) {
                Text(proposal.paymentInstructions, color = Muted, fontSize = 12.sp)
            }
            if (proposal.qrisImageUrl.isNotBlank()) {
                AsyncImage(
                    model = proposal.qrisImageUrl,
                    contentDescription = localizedUiText("Gambar QRIS penawaran"),
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    contentScale = ContentScale.Fit
                )
                StoredFileActions(
                    fileName = "QRIS pembayaran",
                    contentType = "image/jpeg",
                    onOpen = { proposal.qrisImageUrl },
                    onDownload = { destination ->
                        writePublicDocument(context, proposal.qrisImageUrl, destination)
                    }
                )
            }
            proposal.proofObjectPath?.let { path ->
                StoredFileActions(
                    fileName = path.substringAfterLast('/'),
                    contentType = documentMimeType(path),
                    onOpen = onOpenProof,
                    onDownload = { destination ->
                        writeStorageDocument(context, "payment-proofs", path, destination)
                    }
                )
            }
            proposal.attachments.forEach { attachment ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(attachment.fileName, color = Muted, fontSize = 12.sp)
                    StoredFileActions(
                        fileName = attachment.fileName,
                        contentType = attachment.contentType,
                        onOpen = { onOpenAttachment(attachment) },
                        onDownload = { destination ->
                            writeStorageDocument(context, "billing-attachments", attachment.path, destination)
                        }
                    )
                }
            }
            if (
                proposal.status == "accepted" &&
                proposal.paymentStatus !in setOf("pending", "verified")
            ) {
                Text("Konfirmasi status pembayaran", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { confirmPaymentDecision = "paid" },
                        enabled = !reviewing && proposal.adminPaymentStatus != "paid",
                        modifier = Modifier.weight(1f)
                    ) { Text("Sudah dibayar") }
                    OutlinedButton(
                        onClick = { confirmPaymentDecision = "unpaid" },
                        enabled = !reviewing && proposal.adminPaymentStatus != "unpaid",
                        modifier = Modifier.weight(1f)
                    ) { Text("Belum dibayar") }
                }
            }
            if (proposal.status == "accepted" && proposal.paymentStatus == "pending") {
                Text("Bukti: ${formatRupiah(proposal.paymentAmount)} · ${proposal.transactionAt?.take(10).orEmpty()}", color = Muted, fontSize = 12.sp)
                RajawaliTextField(
                    value = reviewerNote,
                    onValueChange = { reviewerNote = it.take(500) },
                    label = { Text("Catatan penolakan (wajib jika ditolak)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onReview("rejected", reviewerNote) },
                        enabled = !reviewing && reviewerNote.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Minta kirim ulang") }
                    Button(
                        onClick = { onReview("verified", null) },
                        enabled = !reviewing,
                        modifier = Modifier.weight(1f)
                    ) { Text("Konfirmasi sudah dibayar") }
                }
            }
            if (
                proposal.status == "accepted" &&
                (proposal.paymentStatus == "verified" ||
                    proposal.paymentStatus in setOf("unpaid", "rejected") &&
                    (proposal.customerPaymentStatus == "unpaid" || proposal.adminPaymentStatus in setOf("paid", "unpaid")))
            ) {
                Button(onClick = onIssueInvoice, enabled = !issuing, modifier = Modifier.fillMaxWidth()) {
                    if (issuing) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text(
                        when {
                            proposal.paymentStatus == "verified" ->
                                "Terbitkan invoice · pembayaran ${formatRupiah(proposal.paymentAmount)}"
                            proposal.adminPaymentStatus == "paid" ->
                                "Terbitkan invoice · lunas ${formatRupiah(proposal.amount)}"
                            else -> "Terbitkan invoice · belum dibayar"
                        }
                    )
                }
            } else if (
                proposal.status == "accepted" &&
                proposal.paymentStatus in setOf("unpaid", "rejected") &&
                proposal.customerPaymentStatus != "unpaid" &&
                proposal.adminPaymentStatus == "unconfirmed"
            ) {
                Text("Menunggu customer mengonfirmasi status pembayaran atau mengirim bukti.", color = Muted, fontSize = 12.sp)
            }
            if (proposal.status == "invoiced") {
                Text("Invoice ID: ${proposal.invoiceId.orEmpty()}", color = Muted, fontSize = 11.sp)
            }
        }
    }
    confirmPaymentDecision?.let { decision ->
        AlertDialog(
            onDismissRequest = { confirmPaymentDecision = null },
            title = { Text(if (decision == "paid") "Konfirmasi pembayaran lunas?" else "Konfirmasi belum dibayar?") },
            text = {
                Text(
                    if (decision == "paid") {
                        "Pembayaran ${formatRupiah(proposal.amount)} akan dicatat lunas saat invoice diterbitkan."
                    } else {
                        "Invoice akan diterbitkan tanpa pembayaran tercatat."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmPaymentDecision = null
                        onSetPaymentStatus(decision)
                    }
                ) { Text("Konfirmasi") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPaymentDecision = null }) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
}

@Composable
private fun AdminStaffManagementCard(
    staffMembers: List<StaffMemberRecord>,
    busy: Boolean,
    onInvite: suspend (String, String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("admin") }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("KELOLA AKUN STAF", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Undang staf melalui Supabase Auth. Staf akan membuat password dari email undangan.", color = Muted, fontSize = 12.sp)
            RajawaliTextField(
                value = email,
                onValueChange = { email = it.take(254) },
                label = { Text("Email staf") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            NativeDropdown(
                label = "Role staf",
                value = role,
                options = listOf(
                    "admin" to "Admin",
                    "manager" to "Manager",
                    "cashier" to "Kasir",
                    "mechanic" to "Mekanik"
                ),
                onSelect = { role = it }
            )
            Button(
                onClick = {
                    scope.launch {
                        if (onInvite(email.trim(), role)) email = ""
                    }
                },
                enabled = !busy && email.contains("@"),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Undang staf")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("AKUN TERDAFTAR · ${staffMembers.size}", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            if (staffMembers.isEmpty()) {
                Text("Belum ada akun staf.", color = Muted, fontSize = 12.sp)
            } else {
                staffMembers.forEach { member ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(member.email.ifBlank { "Email tidak tersedia" }, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(member.role, color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminHistoryArchiveCard(
    archivedCount: Int,
    busy: Boolean,
    error: String,
    notice: String,
    onArchive: () -> Unit,
    onRestore: () -> Unit
) {
    var confirmArchive by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("ARSIP RIWAYAT", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                "Sembunyikan riwayat selesai dari daftar kedua aplikasi tanpa menghapus data atau mengubah laporan keuangan. Booking aktif dan pembayaran yang menunggu tetap ditampilkan.",
                color = Muted,
                fontSize = 12.sp
            )
            Text("$archivedCount data sedang diarsipkan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Button(
                onClick = { confirmArchive = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Arsipkan riwayat selesai")
            }
            OutlinedButton(
                onClick = { confirmRestore = true },
                enabled = !busy && archivedCount > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pulihkan semua arsip")
            }
            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
            if (error.isNotBlank()) Text(error, color = DangerTint, fontSize = 12.sp)
        }
    }

    if (confirmArchive) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmArchive = false },
            title = { Text("Arsipkan riwayat selesai?") },
            text = {
                Text(
                    "Booking selesai/dibatalkan, pembayaran final, bukti yang sudah ditinjau, penawaran ditolak/dibatalkan, pengeluaran, dan mutasi stok akan disembunyikan. Data tetap tersimpan dan dapat dipulihkan."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmArchive = false
                        onArchive()
                    },
                    enabled = !busy
                ) { Text("Arsipkan") }
            },
            dismissButton = {
                TextButton(onClick = { confirmArchive = false }, enabled = !busy) { Text("Batal") }
            },
            containerColor = Panel
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmRestore = false },
            title = { Text("Pulihkan semua arsip?") },
            text = { Text("Semua riwayat yang diarsipkan akan muncul kembali di daftar aplikasi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        onRestore()
                    },
                    enabled = !busy
                ) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }, enabled = !busy) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
}

@Composable
private fun AdminDataManagementCard(role: String) {
    if (role !in setOf("super_admin", "owner")) return
    val scope = rememberCoroutineScope()
    val categories = listOf(
        "bookings" to "Booking",
        "invoices" to "Invoice",
        "payments" to "Pembayaran",
        "payment_proofs" to "Bukti pembayaran",
        "billing_proposals" to "Penawaran tagihan",
        "expenses" to "Pengeluaran",
        "inventory_movements" to "Mutasi stok",
        "support_chat" to "Chat dukungan",
        "telegram_ops" to "Operasional Telegram",
        "archives" to "Arsip"
    )
    var selected by remember { mutableStateOf<Set<String>>(setOf("bookings")) }
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var dateFrom by rememberSaveable { mutableStateOf("") }
    var dateTo by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    var restartSequences by rememberSaveable { mutableStateOf(false) }
    var confirmText by rememberSaveable { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var previewText by remember { mutableStateOf("") }
    var resultText by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf("") }

    fun loadCounts(showPreview: Boolean) {
        scope.launch {
            busy = true
            errorText = ""
            try {
                val rows = AdminData.previewOperationalCounts(dateFrom, dateTo, status)
                counts = rows.associate { it.category to it.recordCount }
                if (showPreview) {
                    previewText = if (rows.isEmpty()) {
                        "Tidak ada data untuk filter ini."
                    } else {
                        rows.joinToString("\n") { "${it.category}: ${it.recordCount}" }
                    }
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.e("RajawaliMotorAdmin", "Could not preview operational counts.", failure)
                errorText = failure.toCustomerError()
            } finally {
                busy = false
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("DATA MANAGEMENT / RESET DATA", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                "Hapus data operasional terpilih secara permanen di server. Tindakan ini tidak dapat dibatalkan; periksa pratinjau jumlah sebelum menjalankan.",
                color = Muted,
                fontSize = 12.sp
            )
            categories.forEach { (category, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = category in selected,
                        onCheckedChange = { checked ->
                            selected = if (checked) selected + category else selected - category
                        },
                        enabled = !busy
                    )
                    Text(label, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text(
                        counts[category]?.toString() ?: "—",
                        color = Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            RajawaliTextField(
                value = dateFrom,
                onValueChange = { dateFrom = it.take(10) },
                label = { Text("Tanggal dari (YYYY-MM-DD, opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = dateTo,
                onValueChange = { dateTo = it.take(10) },
                label = { Text("Tanggal sampai (YYYY-MM-DD, opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = status,
                onValueChange = { status = it.take(80) },
                label = { Text("Status (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = restartSequences,
                    onCheckedChange = { restartSequences = it },
                    enabled = !busy
                )
                Text("Restart sequence setelah reset", fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { loadCounts(false) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Muat jumlah") }
                OutlinedButton(
                    onClick = { loadCounts(true) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Pratinjau") }
            }
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Memproses...", color = Muted, fontSize = 12.sp)
                }
            }
            if (previewText.isNotBlank()) {
                Text(previewText, color = Muted, fontSize = 12.sp)
            }
            RajawaliTextField(
                value = confirmText,
                onValueChange = { confirmText = it.take(20) },
                label = { Text("Ketik RESET untuk konfirmasi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { showConfirm = true },
                enabled = !busy && selected.isNotEmpty() && confirmText == "RESET",
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Jalankan reset")
            }
            if (resultText.isNotBlank()) Text(resultText, color = SuccessTint, fontSize = 12.sp)
            if (errorText.isNotBlank()) Text(errorText, color = DangerTint, fontSize = 12.sp)
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { if (!busy) showConfirm = false },
            title = { Text("Reset data terpilih?") },
            text = {
                Text(
                    "Kategori berikut akan dihapus permanen di server: ${selected.joinToString(", ")}." +
                        " Tindakan ini tidak dapat dibatalkan."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        scope.launch {
                            busy = true
                            errorText = ""
                            resultText = ""
                            try {
                                resultText = AdminData.runDataManagement(
                                    categories = selected.toList(),
                                    dateFrom = dateFrom,
                                    dateTo = dateTo,
                                    status = status,
                                    restartSequences = restartSequences
                                )
                                confirmText = ""
                                val rows = AdminData.previewOperationalCounts(dateFrom, dateTo, status)
                                counts = rows.associate { it.category to it.recordCount }
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorAdmin", "Data management reset failed.", failure)
                                errorText = failure.toCustomerError()
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy
                ) { Text("Ya, jalankan reset") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }, enabled = !busy) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
}

@Composable
private fun AdminPaymentSettingsForm(
    settings: PaymentSettingsRecord,
    busy: Boolean,
    onSave: suspend (PaymentSettingsRecord) -> Boolean,
    onSaveCustomerServiceWhatsapp: suspend (String) -> Boolean,
    onUpload: suspend (Uri) -> String?
) {
    val scope = rememberCoroutineScope()
    var bankName by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.bankName) }
    var bankAccountNumber by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.bankAccountNumber) }
    var bankAccountName by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.bankAccountName) }
    var qrisImageUrl by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.qrisImageUrl) }
    var instructions by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.instructions) }
    var enabledMethods by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.enabledMethods) }
    var customerServiceWhatsapp by rememberSaveable(settings.updatedAt) { mutableStateOf(settings.customerServiceWhatsapp) }
    var notice by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    // Central picker: the picked uri lands in UploadSelections
    // ("qris_legacy") and this effect performs the same immediate upload
    // the old local picker callback did. The selection is cleared only
    // after a successful upload, so a process death mid-pick/mid-upload
    // re-runs the upload on restore instead of losing the file.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val qrisLegacyUriString by uploadSelections.rememberSelection("qris_legacy")
    LaunchedEffect(qrisLegacyUriString) {
        val picked = qrisLegacyUriString
        if (picked != null) {
            notice = "Mengunggah gambar QRIS..."
            val uploadedUrl = onUpload(Uri.parse(picked))
            if (uploadedUrl != null) {
                qrisImageUrl = uploadedUrl
                uploadSelections.clear("qris_legacy")
                notice = "Gambar QRIS terunggah. Tekan Simpan untuk menampilkannya ke customer."
            } else {
                notice = "Unggah gagal. Periksa pesan error lalu coba lagi."
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("KONTAK CS & PEMBAYARAN CUSTOMER", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            RajawaliTextField(
                value = customerServiceWhatsapp,
                onValueChange = { value ->
                    customerServiceWhatsapp = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(24)
                },
                label = { Text("Nomor WhatsApp CS") },
                placeholder = { Text("0812 3456 7890 atau +62 812 3456 7890") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Nomor ini dipakai tombol WhatsApp di aplikasi customer.", color = Muted, fontSize = 12.sp)
            OutlinedButton(
                onClick = {
                    val normalizedNumber = normalizeWhatsappNumber(customerServiceWhatsapp)
                    if (normalizedNumber == null) {
                        notice = "Masukkan nomor seperti 0812 3456 7890 atau +62 812 3456 7890."
                    } else {
                        scope.launch {
                            notice = "Menyimpan nomor CS..."
                            notice = if (onSaveCustomerServiceWhatsapp(normalizedNumber)) {
                                customerServiceWhatsapp = normalizedNumber
                                "Nomor CS tersimpan dan sudah dipakai tombol WhatsApp customer."
                            } else {
                                "Nomor CS gagal disimpan. Periksa pesan error di bagian atas."
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (busy) "Menyimpan nomor CS..." else "Simpan Nomor CS")
            }
            Text("Atur metode pembayaran untuk customer:", color = Muted, fontSize = 13.sp)
            listOf(
                "bank_transfer" to "Transfer bank",
                "qris" to "QRIS",
                "midtrans" to "Pembayaran online Midtrans"
            ).forEach { (method, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = method in enabledMethods,
                        onCheckedChange = { checked ->
                            enabledMethods = if (checked) enabledMethods + method else enabledMethods - method
                        },
                        enabled = !busy
                    )
                    Text(label, fontSize = 13.sp)
                }
            }
            Text("Midtrans memerlukan server key yang tersimpan di Supabase Edge Function Secrets.", color = Muted, fontSize = 11.sp)
            RajawaliTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text("Nama bank") },
                placeholder = { Text("Contoh: BCA") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = bankAccountNumber,
                onValueChange = { bankAccountNumber = it },
                label = { Text("Nomor rekening") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = bankAccountName,
                onValueChange = { bankAccountName = it },
                label = { Text("Nama pemilik rekening") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { uploadLauncher.launch("qris_legacy", arrayOf("image/jpeg", "image/png", "image/webp")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (busy) "Memproses gambar QRIS..." else "Pilih gambar QRIS (PNG/JPG/WebP, maks. 5 MB)")
            }
            if (qrisImageUrl.startsWith("https://", ignoreCase = true)) {
                AsyncImage(
                    model = qrisImageUrl,
                    contentDescription = localizedUiText("Pratinjau QRIS customer"),
                    modifier = Modifier.width(220.dp).clip(RoundedCornerShape(10.dp))
                )
                StoredFileActions(
                    fileName = "QRIS pembayaran",
                    contentType = "image/jpeg",
                    onOpen = { qrisImageUrl },
                    onDownload = { destination ->
                        writePublicDocument(context, qrisImageUrl, destination)
                    }
                )
            }
            if (qrisImageUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val oldUrl = qrisImageUrl
                            qrisImageUrl = ""
                            enabledMethods = enabledMethods - "qris"
                            try {
                                AdminData.deletePaymentQrisImage(oldUrl)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (_: Exception) {
                                // The field is cleared either way; an orphaned
                                // object can be cleaned up later.
                            }
                            notice = "Gambar QRIS dihapus. Tekan Simpan untuk memperbarui tampilan ke customer."
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hapus gambar QRIS")
                }
            }
            RajawaliTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Petunjuk pembayaran") },
                placeholder = { Text("Cantumkan nomor tagihan pada berita transfer.") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            if (notice.isNotBlank()) Text(notice, color = SuccessTint, fontSize = 12.sp)
            Button(
                onClick = {
                    val bankFields = listOf(bankName.trim(), bankAccountNumber.trim(), bankAccountName.trim())
                    val qrisUrl = qrisImageUrl.trim()
                    val normalizedNumber = normalizeWhatsappNumber(customerServiceWhatsapp)
                    when {
                        bankFields.any { it.isNotEmpty() } && bankFields.any { it.isEmpty() } ->
                            notice = "Isi nama bank, nomor rekening, dan nama pemilik secara lengkap."
                        "bank_transfer" in enabledMethods && bankFields.any { it.isEmpty() } ->
                            notice = "Lengkapi rekening sebelum mempublikasikan transfer bank."
                        "qris" in enabledMethods && qrisUrl.isEmpty() ->
                            notice = "Unggah gambar QRIS sebelum mempublikasikan metode QRIS."
                        qrisUrl.isNotEmpty() && !qrisUrl.startsWith("https://", ignoreCase = true) ->
                            notice = "Tautan QRIS harus menggunakan HTTPS."
                        normalizedNumber == null ->
                            notice = "Masukkan nomor CS seperti 0812 3456 7890 atau +62 812 3456 7890."
                        else -> scope.launch {
                            notice = if (
                                onSave(
                                    PaymentSettingsRecord(
                                        bankName = bankFields[0],
                                        bankAccountNumber = bankFields[1],
                                        bankAccountName = bankFields[2],
                                        qrisImageUrl = qrisUrl,
                                        instructions = instructions.trim(),
                                        enabledMethods = enabledMethods,
                                        customerServiceWhatsapp = normalizedNumber
                                    )
                                )
                            ) "Informasi pembayaran berhasil diperbarui." else ""
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Simpan & tampilkan ke customer")
            }
        }
    }
    AdminPaymentMethodsCard()
    }
}

@Composable
private fun PaymentMethodEditSection(
    method: PaymentMethodRecord,
    busy: Boolean,
    onOpenImagePicker: () -> Unit,
    onRemoveImage: () -> Unit,
    onSave: (PaymentMethodRecord) -> Unit,
    onCancel: () -> Unit
) {
    var label by rememberSaveable(method.id) { mutableStateOf(method.label) }
    var instructions by rememberSaveable(method.id) { mutableStateOf(method.instructions.orEmpty()) }
    var bankName by rememberSaveable(method.id) { mutableStateOf(method.bankName.orEmpty()) }
    // (length caps mirror the payment_methods CHECK constraints)
    var accountNumber by rememberSaveable(method.id) { mutableStateOf(method.accountNumber.orEmpty()) }
    var accountName by rememberSaveable(method.id) { mutableStateOf(method.accountName.orEmpty()) }
    val showBankFields = method.kind == "bank_transfer" ||
        bankName.isNotBlank() || accountNumber.isNotBlank() || accountName.isNotBlank()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RajawaliTextField(
            value = label,
            onValueChange = { label = it.take(80) },
            label = { Text("Nama metode") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        RajawaliTextField(
            value = instructions,
            onValueChange = { instructions = it.take(500) },
            label = { Text("Petunjuk pembayaran") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        if (showBankFields) {
            RajawaliTextField(
                value = bankName,
                onValueChange = { bankName = it.take(100) },
                label = { Text("Nama bank") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = accountNumber,
                onValueChange = { accountNumber = it.take(80) },
                label = { Text("Nomor rekening") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = accountName,
                onValueChange = { accountName = it.take(120) },
                label = { Text("Nama pemilik rekening") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!method.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = method.imageUrl,
                contentDescription = localizedUiText("Gambar ${method.label}"),
                modifier = Modifier.width(200.dp).clip(RoundedCornerShape(10.dp))
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenImagePicker,
                enabled = !busy,
                modifier = Modifier.weight(1f)
            ) { Text("Ganti gambar") }
            if (!method.imageUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onRemoveImage,
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Hapus gambar") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("Batal")
            }
            Button(
                onClick = {
                    onSave(
                        method.copy(
                            label = label.trim(),
                            instructions = instructions.trim().takeIf(String::isNotBlank),
                            bankName = bankName.trim().takeIf(String::isNotBlank),
                            accountNumber = accountNumber.trim().takeIf(String::isNotBlank),
                            accountName = accountName.trim().takeIf(String::isNotBlank)
                        )
                    )
                },
                enabled = !busy && label.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) { Text("Simpan") }
        }
    }
}

@Composable
private fun AdminPaymentMethodsCard() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var methods by remember { mutableStateOf<List<PaymentMethodRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var imageTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var addImageUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var refreshToken by remember { mutableStateOf(0) }

    fun reload() {
        refreshToken += 1
    }

    LaunchedEffect(refreshToken) {
        loading = true
        try {
            methods = AdminData.fetchPaymentMethods()
            notice = ""
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.e("RajawaliMotorAdmin", "Could not load payment methods.", failure)
            notice = failure.toCustomerError()
        } finally {
            loading = false
        }
    }

    // Central picker: the launch key is qris_method_<rowId> (the row being
    // edited, or "add" for a new method). The picked uri lands in
    // UploadSelections under that key and this effect performs the same
    // immediate upload the old local picker callback did, then clears the
    // selection. imageTargetId (rememberSaveable) keeps the target row so
    // the hand-off still resolves after process death / pager disposal.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val methodImageTargetKey = imageTargetId?.let { "qris_method_$it" }
    val methodImageUriString by uploadSelections.rememberSelection(methodImageTargetKey ?: "")
    LaunchedEffect(methodImageTargetKey, methodImageUriString) {
        val picked = methodImageUriString
        val target = imageTargetId
        if (picked != null && target != null) {
            busy = true
            try {
                val uploadedUrl = AdminData.uploadPaymentMethodImage(context, Uri.parse(picked))
                when {
                    target == "add" -> addImageUrl = uploadedUrl
                    else -> {
                        val method = methods.firstOrNull { it.id == target }
                        if (method != null) {
                            AdminData.savePaymentMethod(method.copy(imageUrl = uploadedUrl))
                            reload()
                        }
                    }
                }
                notice = "Gambar metode pembayaran diperbarui."
                uploadSelections.clear("qris_method_$target")
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.e("RajawaliMotorAdmin", "Could not upload payment method image.", failure)
                notice = failure.toCustomerError()
            } finally {
                busy = false
            }
        }
    }

    fun moveMethod(method: PaymentMethodRecord, direction: Int) {
        val index = methods.indexOfFirst { it.id == method.id }
        val targetIndex = index + direction
        if (index < 0 || targetIndex !in methods.indices) return
        val reordered = methods.toMutableList().apply {
            val item = removeAt(index)
            add(targetIndex, item)
        }
        scope.launch {
            busy = true
            try {
                reordered.forEachIndexed { position, item ->
                    val order = (position + 1) * 10
                    if (item.sortOrder != order) {
                        AdminData.savePaymentMethod(item.copy(sortOrder = order))
                    }
                }
                reload()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.e("RajawaliMotorAdmin", "Could not reorder payment methods.", failure)
                notice = failure.toCustomerError()
            } finally {
                busy = false
            }
        }
    }

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("METODE PEMBAYARAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                "Atur urutan, tampilkan/sembunyikan, dan gambar setiap metode. Metode sistem tidak dapat dihapus permanen; menonaktifkannya menyembunyikannya dari customer.",
                color = Muted,
                fontSize = 12.sp
            )
            if (loading && methods.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Memuat metode pembayaran...", color = Muted, fontSize = 12.sp)
                }
            } else if (methods.isEmpty()) {
                Text("Belum ada metode pembayaran tambahan. Gunakan Tambah metode untuk membuat metode kustom.", color = Muted, fontSize = 12.sp)
            }
            methods.forEachIndexed { index, method ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            editingId = if (editingId == method.id) null else method.id
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(method.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "${paymentMethodKindLabel(method.kind)} · ${if (method.isActive) "Aktif" else "Nonaktif"}${if (method.isSystem) " · Sistem" else ""}",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = method.isActive,
                            onCheckedChange = { active ->
                                scope.launch {
                                    busy = true
                                    try {
                                        AdminData.savePaymentMethod(method.copy(isActive = active))
                                        reload()
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorAdmin", "Could not toggle payment method.", failure)
                                        notice = failure.toCustomerError()
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy
                        )
                        IconButton(
                            onClick = { moveMethod(method, -1) },
                            enabled = !busy && index > 0
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = localizedUiText("Pindah ke atas"))
                        }
                        IconButton(
                            onClick = { moveMethod(method, 1) },
                            enabled = !busy && index < methods.lastIndex
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = localizedUiText("Pindah ke bawah"))
                        }
                        IconButton(
                            onClick = {
                                if (method.isSystem) {
                                    scope.launch {
                                        busy = true
                                        try {
                                            AdminData.savePaymentMethod(
                                                method.copy(isActive = false, imageUrl = null)
                                            )
                                            reload()
                                            notice = "Metode sistem dinonaktifkan dan gambarnya dibersihkan."
                                        } catch (failure: CancellationException) {
                                            throw failure
                                        } catch (failure: Exception) {
                                            Log.e("RajawaliMotorAdmin", "Could not deactivate payment method.", failure)
                                            notice = failure.toCustomerError()
                                        } finally {
                                            busy = false
                                        }
                                    }
                                } else {
                                    pendingDelete = method.id
                                }
                            },
                            enabled = !busy
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = localizedUiText("Hapus metode"), tint = DangerTint)
                        }
                    }
                    if (editingId == method.id) {
                        PaymentMethodEditSection(
                            method = method,
                            busy = busy,
                            onOpenImagePicker = {
                                imageTargetId = method.id
                                uploadLauncher.launch("qris_method_${method.id}", arrayOf("image/jpeg", "image/png", "image/webp"))
                            },
                            onRemoveImage = {
                                scope.launch {
                                    busy = true
                                    try {
                                        AdminData.savePaymentMethod(method.copy(imageUrl = null))
                                        method.imageUrl?.let { oldUrl ->
                                            try {
                                                AdminData.deletePaymentQrisImage(oldUrl)
                                            } catch (_: Exception) {
                                                // Field already cleared; object cleanup is best effort.
                                            }
                                        }
                                        uploadSelections.clear("qris_method_${method.id}")
                                        reload()
                                        notice = "Gambar metode pembayaran dihapus."
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorAdmin", "Could not remove payment method image.", failure)
                                        notice = failure.toCustomerError()
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            onSave = { updated ->
                                scope.launch {
                                    busy = true
                                    try {
                                        AdminData.savePaymentMethod(updated)
                                        editingId = null
                                        reload()
                                        notice = "Metode pembayaran disimpan."
                                    } catch (failure: CancellationException) {
                                        throw failure
                                    } catch (failure: Exception) {
                                        Log.e("RajawaliMotorAdmin", "Could not save payment method.", failure)
                                        notice = failure.toCustomerError()
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            onCancel = { editingId = null }
                        )
                    }
                }
                if (index < methods.lastIndex) HorizontalDivider()
            }
            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Memproses metode pembayaran...", color = Muted, fontSize = 12.sp)
                }
            }
            OutlinedButton(
                onClick = { showAdd = !showAdd },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showAdd) "Tutup tambah metode" else "Tambah metode")
            }
            if (showAdd) {
                AdminPaymentMethodAddSection(
                    busy = busy,
                    imageUrl = addImageUrl,
                    onPickImage = {
                        imageTargetId = "add"
                        uploadLauncher.launch("qris_method_add", arrayOf("image/jpeg", "image/png", "image/webp"))
                    },
                    onRemoveImage = {
                        val url = addImageUrl
                        addImageUrl = null
                        uploadSelections.clear("qris_method_add")
                        if (!url.isNullOrBlank()) {
                            scope.launch {
                                try {
                                    AdminData.deletePaymentQrisImage(url)
                                } catch (_: Exception) {
                                    // Best effort cleanup only.
                                }
                            }
                        }
                    },
                    onSave = { label, kind, instructions, bankName, accountNumber, accountName ->
                        scope.launch {
                            busy = true
                            try {
                                val slug = label.lowercase()
                                    .replace(Regex("[^a-z0-9]+"), "-")
                                    .trim('-')
                                    .ifBlank { "metode" }
                                val code = "$slug-${java.util.UUID.randomUUID().toString().take(6)}"
                                AdminData.savePaymentMethod(
                                    PaymentMethodRecord(
                                        code = code,
                                        label = label.trim(),
                                        kind = kind,
                                        instructions = instructions.trim().takeIf(String::isNotBlank),
                                        imageUrl = addImageUrl,
                                        bankName = bankName.trim().takeIf(String::isNotBlank),
                                        accountNumber = accountNumber.trim().takeIf(String::isNotBlank),
                                        accountName = accountName.trim().takeIf(String::isNotBlank),
                                        isActive = true,
                                        isSystem = false,
                                        sortOrder = (methods.maxOfOrNull(PaymentMethodRecord::sortOrder) ?: 0) + 1
                                    )
                                )
                                addImageUrl = null
                                showAdd = false
                                reload()
                                notice = "Metode pembayaran baru ditambahkan."
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorAdmin", "Could not add payment method.", failure)
                                notice = failure.toCustomerError()
                            } finally {
                                busy = false
                            }
                        }
                    }
                )
            }
        }
    }

    pendingDelete?.let { methodId ->
        val method = methods.firstOrNull { it.id == methodId }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus metode ini?") },
            text = { Text("${method?.label.orEmpty()} akan dihapus permanen dari daftar metode pembayaran.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            busy = true
                            try {
                                AdminData.deletePaymentMethod(methodId)
                                method?.imageUrl?.let { url ->
                                    try {
                                        AdminData.deletePaymentQrisImage(url)
                                    } catch (_: Exception) {
                                        // Best effort cleanup only.
                                    }
                                }
                                reload()
                                notice = "Metode pembayaran dihapus."
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorAdmin", "Could not delete payment method.", failure)
                                notice = failure.toCustomerError()
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, enabled = !busy) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
}

private fun paymentMethodKindLabel(kind: String): String = when (kind) {
    "bank_transfer" -> "Transfer bank"
    "qris" -> "QRIS"
    "midtrans" -> "Midtrans"
    else -> "Kustom"
}

@Composable
private fun AdminPaymentMethodAddSection(
    busy: Boolean,
    imageUrl: String?,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var label by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("custom") }
    var instructions by rememberSaveable { mutableStateOf("") }
    var bankName by rememberSaveable { mutableStateOf("") }
    var accountNumber by rememberSaveable { mutableStateOf("") }
    var accountName by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RajawaliTextField(
            value = label,
            onValueChange = { label = it.take(80) },
            label = { Text("Nama metode") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        NativeDropdown(
            "Jenis metode",
            kind,
            listOf(
                "custom" to "Kustom",
                "qris" to "QRIS",
                "bank_transfer" to "Transfer bank"
            )
        ) { kind = it }
        RajawaliTextField(
            value = instructions,
            onValueChange = { instructions = it.take(500) },
            label = { Text("Petunjuk pembayaran (opsional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        if (kind == "bank_transfer") {
            RajawaliTextField(
                value = bankName,
                onValueChange = { bankName = it.take(100) },
                label = { Text("Nama bank") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = accountNumber,
                onValueChange = { accountNumber = it.take(80) },
                label = { Text("Nomor rekening") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RajawaliTextField(
                value = accountName,
                onValueChange = { accountName = it.take(120) },
                label = { Text("Nama pemilik rekening") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = localizedUiText("Gambar metode baru"),
                modifier = Modifier.width(200.dp).clip(RoundedCornerShape(10.dp))
            )
            OutlinedButton(onClick = onRemoveImage, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text("Hapus gambar")
            }
        }
        OutlinedButton(onClick = onPickImage, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Pilih gambar (opsional)")
        }
        Button(
            onClick = {
                onSave(label, kind, instructions, bankName, accountNumber, accountName)
                label = ""
                instructions = ""
                bankName = ""
                accountNumber = ""
                accountName = ""
                kind = "custom"
            },
            enabled = !busy && label.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan metode baru") }
    }
}

@Composable
private fun AdminProfileDialog(
    profile: ProfileRecord?,
    avatarUrl: String,
    busy: Boolean,
    notice: String,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onNameChange: (String) -> Unit,
    onChooseAvatar: () -> Unit,
    onSave: () -> Unit,
    onToggleTheme: () -> Unit,
    darkTheme: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil & preferensi") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(PaleRed),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = localizedUiText("Avatar staf"),
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(profile?.fullName?.trim()?.firstOrNull()?.uppercase() ?: "S", color = BrandRed, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(onClick = onChooseAvatar, enabled = !busy && profile != null) {
                        Text(if (busy) "Memproses..." else "Ganti avatar")
                    }
                }
                RajawaliTextField(
                    value = profile?.fullName.orEmpty(),
                    onValueChange = { onNameChange(it.take(120)) },
                    label = { Text("Nama tampilan") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Bahasa aplikasi", color = Muted, fontSize = 12.sp)
                AppLanguagePicker(language, onLanguageChange)
                OutlinedButton(onClick = onToggleTheme, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (darkTheme) "Mode terang" else "Mode gelap")
                }
                if (notice.isNotBlank()) Text(notice, color = SuccessTint, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !busy && !profile?.fullName.isNullOrBlank()) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Simpan profil")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Tutup") }
        }
    )
}

@Composable
private fun AdminAiAgentPanel(
    webhookUrl: String,
    onOpenInbox: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var settings by remember {
        mutableStateOf(
            AiAgentSettingsRecord(
                enabled = false,
                model = "gpt-4o-mini",
                endpoint = "https://api.openai.com/v1/chat/completions",
                systemPrompt = "Kamu adalah asisten layanan pelanggan NEW RAJAWALI MOTOR. Jawab dalam Bahasa Indonesia dengan ramah dan singkat. Bantu pertanyaan umum tentang servis, booking, pembayaran, dan penggunaan aplikasi. Jangan mengarang harga, jam operasional, ketersediaan slot, status kendaraan, atau data transaksi; arahkan pelanggan menghubungi admin melalui WhatsApp untuk informasi spesifik. Jangan meminta kata sandi, OTP, nomor kartu, atau data sensitif. Kamu tidak memiliki akses atau izin untuk mengubah data booking, pembayaran, atau operasional.",
                temperature = 0.3,
                telegramEnabled = false,
                telegramAdminBindings = emptyMap(),
                providerApiKeyConfigured = false,
                telegramBotTokenConfigured = false,
                telegramWebhookSecretConfigured = false
            )
        )
    }
    var bindingsDraft by remember { mutableStateOf("{}") }
    var providerApiKey by remember { mutableStateOf("") }
    var telegramBotToken by remember { mutableStateOf("") }
    var telegramWebhookSecret by remember { mutableStateOf("") }
    var clearSecrets by remember { mutableStateOf(setOf<String>()) }
    var loading by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var loadAttempt by remember { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var webhookBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }

    LaunchedEffect(loadAttempt) {
        loading = true
        errorMessage = ""
        try {
            settings = AdminData.aiAgentSettings()
            bindingsDraft = JSONObject(settings.telegramAdminBindings).toString(2)
            loaded = true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("RajawaliMotorAdmin", "Could not load AI agent settings.", error)
            errorMessage = error.toCustomerError()
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("AI OPERASIONAL", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Konfigurasi AI agent", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Secret disimpan di Supabase Vault dan tidak pernah ditampilkan kembali. Token bot yang pernah dibagikan harus dirotasi sebelum digunakan.", color = Muted, fontSize = 12.sp)
                    if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Memuat konfigurasi...")
                        }
                    } else if (!loaded) {
                        if (errorMessage.isNotBlank()) Text(errorMessage, color = DangerTint, fontSize = 12.sp)
                        OutlinedButton(
                            onClick = { loadAttempt += 1 },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Coba muat ulang konfigurasi")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = settings.enabled,
                                onCheckedChange = { settings = settings.copy(enabled = it) }
                            )
                            Text("Aktifkan AI customer service dan perencana Telegram", fontSize = 12.sp)
                        }
                        RajawaliTextField(
                            value = settings.model,
                            onValueChange = { settings = settings.copy(model = it.take(120)) },
                            label = { Text("Model AI") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = settings.endpoint,
                            onValueChange = { settings = settings.copy(endpoint = it.take(2_000)) },
                            label = { Text("Endpoint OpenAI-compatible (HTTPS)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = settings.temperature.toString(),
                            onValueChange = { value ->
                                value.toDoubleOrNull()?.takeIf { it in 0.0..1.0 }?.let {
                                    settings = settings.copy(temperature = it)
                                }
                            },
                            label = { Text("Suhu jawaban customer (0–1)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = settings.systemPrompt,
                            onValueChange = { settings = settings.copy(systemPrompt = it.take(8_000)) },
                            label = { Text("Instruksi customer service") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = providerApiKey,
                            onValueChange = { providerApiKey = it.take(8_192) },
                            label = { Text("API key provider") },
                            placeholder = { Text(if (settings.providerApiKeyConfigured) "Sudah tersimpan; kosongkan untuk mempertahankan" else "Belum dikonfigurasi") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(if (settings.providerApiKeyConfigured) "API key tersimpan; nilainya tidak ditampilkan." else "API key belum tersimpan.", color = Muted, fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = settings.telegramEnabled,
                                onCheckedChange = { settings = settings.copy(telegramEnabled = it) }
                            )
                            Text("Aktifkan bot Telegram", fontSize = 12.sp)
                        }
                        RajawaliTextField(
                            value = telegramBotToken,
                            onValueChange = { telegramBotToken = it.take(8_192) },
                            label = { Text("Token bot Telegram") },
                            placeholder = { Text(if (settings.telegramBotTokenConfigured) "Sudah tersimpan; kosongkan untuk mempertahankan" else "Belum dikonfigurasi") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RajawaliTextField(
                            value = telegramWebhookSecret,
                            onValueChange = { telegramWebhookSecret = it.filter { char -> char.isLetterOrDigit() || char == '_' || char == '-' }.take(256) },
                            label = { Text("Secret webhook Telegram") },
                            placeholder = { Text(if (settings.telegramWebhookSecretConfigured) "Sudah tersimpan; kosongkan untuk mempertahankan" else "Huruf, angka, _ atau -") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Pemetaan Telegram ID ke UUID staf", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        RajawaliTextField(
                            value = bindingsDraft,
                            onValueChange = { bindingsDraft = it.take(8_000) },
                            label = { Text("Objek JSON") },
                            placeholder = { Text("{\"123456789\":\"uuid-akun-staf\"}") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Hanya akun dengan role staf aktif yang dapat menggunakan bot.", color = Muted, fontSize = 11.sp)
                        listOf(
                            "providerApiKey" to ("API key provider" to settings.providerApiKeyConfigured),
                            "telegramBotToken" to ("token bot Telegram" to settings.telegramBotTokenConfigured),
                            "telegramWebhookSecret" to ("secret webhook" to settings.telegramWebhookSecretConfigured)
                        ).forEach { (key, value) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = key in clearSecrets,
                                    enabled = value.second,
                                    onCheckedChange = { checked ->
                                        clearSecrets = if (checked) clearSecrets + key else clearSecrets - key
                                    }
                                )
                                Text("Hapus ${value.first} tersimpan", fontSize = 11.sp, color = Muted)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    errorMessage = ""
                                    notice = ""
                                    val bindings = try {
                                        val json = JSONObject(bindingsDraft)
                                        json.keys().asSequence().associateWith { key -> json.getString(key) }
                                    } catch (_: JSONException) {
                                        errorMessage = "Pemetaan Telegram harus berupa JSON object yang valid."
                                        return@Button
                                    }
                                    saving = true
                                    scope.launch {
                                        try {
                                            settings = AdminData.saveAiAgentSettings(
                                                settings.copy(telegramAdminBindings = bindings),
                                                mapOf(
                                                    "providerApiKey" to providerApiKey,
                                                    "telegramBotToken" to telegramBotToken,
                                                    "telegramWebhookSecret" to telegramWebhookSecret
                                                ),
                                                clearSecrets
                                            )
                                            bindingsDraft = JSONObject(settings.telegramAdminBindings).toString(2)
                                            providerApiKey = ""
                                            telegramBotToken = ""
                                            telegramWebhookSecret = ""
                                            clearSecrets = emptySet()
                                            notice = "Konfigurasi AI agent berhasil disimpan."
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            Log.e("RajawaliMotorAdmin", "Could not save AI agent settings.", error)
                                            errorMessage = error.toCustomerError()
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                                enabled = !saving && !loading && loaded,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                                else Text("Simpan")
                            }
                            OutlinedButton(
                                onClick = {
                                    testing = true
                                    errorMessage = ""
                                    notice = ""
                                    scope.launch {
                                        try {
                                            AdminData.testAiProvider()
                                            notice = "Koneksi provider AI berhasil."
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            Log.e("RajawaliMotorAdmin", "AI provider test failed.", error)
                                            errorMessage = error.toCustomerError()
                                        } finally {
                                            testing = false
                                        }
                                    }
                                },
                                enabled = !testing && !saving && loaded && settings.enabled &&
                                    settings.providerApiKeyConfigured && providerApiKey.isBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (testing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Uji AI")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                webhookBusy = true
                                errorMessage = ""
                                notice = ""
                                scope.launch {
                                    try {
                                        val activeWebhook = AdminData.configureTelegramWebhook()
                                        notice = "Webhook Telegram berhasil diaktifkan: $activeWebhook"
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: Exception) {
                                        Log.e("RajawaliMotorAdmin", "Telegram webhook setup failed.", error)
                                        errorMessage = error.toCustomerError()
                                    } finally {
                                        webhookBusy = false
                                    }
                                }
                            },
                            enabled = !webhookBusy && !saving && loaded && settings.telegramEnabled &&
                                settings.telegramBotTokenConfigured && settings.telegramWebhookSecretConfigured &&
                                telegramBotToken.isBlank() && telegramWebhookSecret.isBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (webhookBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Hubungkan webhook Telegram")
                        }
                        if (errorMessage.isNotBlank()) Text(errorMessage, color = DangerTint, fontSize = 12.sp)
                        if (notice.isNotBlank()) Text(notice, color = SuccessTint, fontSize = 12.sp)
                    }
                    Text("Webhook URL", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    SelectionContainer {
                        Text(webhookUrl, color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("CUSTOMER SERVICE", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Draf AI perlu ditinjau admin", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Di kotak masuk chat, AI dapat menyusun draf berdasarkan percakapan pelanggan. Draf hanya mengisi kolom balasan dan tidak dikirim otomatis; admin tetap memeriksa dan menekan Kirim.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                    Button(onClick = onOpenInbox, modifier = Modifier.fillMaxWidth()) {
                        Text("Buka kotak masuk chat")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDailyFinancialReport(
    startDate: String,
    endDate: String,
    rows: List<DailyFinancialSummaryRecord>,
    loading: Boolean,
    error: String,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onPrint: () -> Unit,
    dashboard: FinancialDashboardRecord? = null,
    dashboardError: String = "",
    onPreset: (String) -> Unit = {},
    onExportCsv: () -> String = { "" }
) {
    val reportContext = LocalContext.current
    val reportScope = rememberCoroutineScope()
    var pendingCsv by rememberSaveable { mutableStateOf<String?>(null) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val csv = pendingCsv
            reportScope.launch {
                runCatching {
                    reportContext.contentResolver.openOutputStream(uri)?.use { it.write(csv.orEmpty().toByteArray()) }
                }
            }
            pendingCsv = null
        }
    }
    val incomeTotal = rows.sumOf(DailyFinancialSummaryRecord::incomeTotal)
    val expenseTotal = rows.sumOf(DailyFinancialSummaryRecord::expenseTotal)
    val transactionCount = rows.sumOf { it.incomeCount + it.expenseCount }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("LAPORAN PENDAPATAN HARIAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Ringkasan keuangan", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                NativeDatePickerButton("Dari", startDate, onStartDateChange, Modifier.weight(1f))
                NativeDatePickerButton("Sampai", endDate, onEndDateChange, Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("today" to "Hari ini", "yesterday" to "Kemarin", "week" to "Minggu ini", "month" to "Bulan ini", "prevMonth" to "Bulan lalu", "year" to "Tahun ini").forEach { (kind, label) ->
                    FilterChip(
                        selected = false,
                        onClick = { onPreset(kind) },
                        label = { Text(label, fontSize = 10.sp) }
                    )
                }
            }
            if (!loading && error.isBlank()) {
                OutlinedButton(onClick = onPrint, modifier = Modifier.fillMaxWidth()) {
                    Text("Cetak / Simpan laporan PDF")
                }
                OutlinedButton(
                    onClick = {
                        pendingCsv = onExportCsv()
                        csvLauncher.launch("laporan-keuangan.csv")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ekspor CSV")
                }
            }
            if (error.isNotBlank()) {
                Text(error, color = DangerTint, fontSize = 12.sp)
            } else if (loading) {
                Text("Memuat laporan keuangan...", color = Muted, fontSize = 12.sp)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminReportTotal("Pemasukan", formatRupiah(incomeTotal), Modifier.weight(1f))
                    AdminReportTotal("Pengeluaran", formatRupiah(expenseTotal), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminReportTotal("Arus kas bersih", formatRupiah(incomeTotal - expenseTotal), Modifier.weight(1f))
                    AdminReportTotal("Transaksi", transactionCount.toString(), Modifier.weight(1f))
                }
                if (dashboardError.isNotBlank()) {
                    Text(dashboardError, color = DangerTint, fontSize = 12.sp)
                }
                dashboard?.let { dash ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminReportTotal("Saldo kas", formatRupiah(dash.cashBalance), Modifier.weight(1f))
                        AdminReportTotal("Saldo bank", formatRupiah(dash.bankBalance), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminReportTotal("Saldo QRIS", formatRupiah(dash.qrisBalance), Modifier.weight(1f))
                        AdminReportTotal("Saldo e-wallet", formatRupiah(dash.ewalletBalance), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminReportTotal("Piutang pelanggan", formatRupiah(dash.receivableTotal), Modifier.weight(1f))
                        AdminReportTotal("Utang supplier", formatRupiah(dash.payableTotal), Modifier.weight(1f))
                    }
                    AdminBreakdownRows("Pendapatan per kategori", dash.revenueByCategory)
                    AdminBreakdownRows("Pemasukan per metode", dash.incomeByMethod)
                    AdminBreakdownRows("Pengeluaran per kategori", dash.expenseByCategory)
                }
                if (rows.isEmpty()) {
                    Text("Tidak ada transaksi pada rentang tanggal ini.", color = Muted, fontSize = 12.sp)
                } else {
                    HorizontalDivider(color = PanelSoft)
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(formatDate(row.reportDate), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("${row.incomeCount} pemasukan · ${row.expenseCount} pengeluaran", color = Muted, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatRupiah(row.incomeTotal), fontSize = 12.sp)
                                Text("Bersih ${formatRupiah(row.netTotal)}", color = Muted, fontSize = 10.sp)
                            }
                        }
                        if (row != rows.last()) HorizontalDivider(color = PanelSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBreakdownRows(title: String, values: kotlinx.serialization.json.JsonObject) {
    val entries = values.entries
        .map { (label, value) -> label to (value.jsonPrimitive.doubleOrNull ?: 0.0) }
        .sortedByDescending { it.second }
    val max = entries.maxOfOrNull { kotlin.math.abs(it.second) } ?: 1.0
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        if (entries.isEmpty()) {
            Text("Tidak ada data.", color = Muted, fontSize = 11.sp)
        }
        entries.forEach { (label, value) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(label, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PanelSoft)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((kotlin.math.abs(value) / max).toFloat().coerceIn(0.03f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(BlueAccent)
                    )
                }
                Text(formatRupiah(value), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NativeDatePickerButton(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val date = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now(ZoneId.of("Asia/Jakarta")) }
    var showCalendar by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showCalendar = true },
        modifier = modifier
    ) {
        Text("$label: ${formatDate(value)}", fontSize = 11.sp)
    }
    if (showCalendar) {
        RajawaliMotorCalendarDialog(
            initialDate = date,
            onDateSelected = {
                onChange(it.toString())
                showCalendar = false
            },
            onDismiss = { showCalendar = false }
        )
    }
}

@Composable
private fun AdminReportTotal(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PanelSoft)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = Muted, fontSize = 10.sp)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun AdminInvoiceForm(
    bookings: List<BookingRecord>,
    busy: Boolean,
    onCreate: suspend (BookingRecord, String, List<InvoiceDraftItem>, Double, String, String) -> Boolean,
    editingInvoice: InvoiceRecord? = null,
    editingItems: List<InvoiceItemRecord> = emptyList(),
    onUpdate: (suspend (String, String, List<InvoiceDraftItem>, String, String) -> Boolean)? = null,
    onClearEditing: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    LaunchedEffect(editingInvoice?.id) {
        if (editingInvoice != null) {
            scope.launch { runCatching { bringIntoViewRequester.bringIntoView() } }
        }
    }
    var selectedBookingId by rememberSaveable(editingInvoice?.id) { mutableStateOf(editingInvoice?.bookingId) }
    val selectedBooking = bookings.firstOrNull { it.id == selectedBookingId }
    var bookingMenuOpen by remember { mutableStateOf(false) }
    var description by rememberSaveable(editingInvoice?.id) { mutableStateOf(editingInvoice?.description.orEmpty()) }
    var lines by rememberSaveable(editingInvoice?.id, stateSaver = invoiceLinesSaver) {
        mutableStateOf(
            if (editingInvoice != null && editingItems.isNotEmpty()) {
                editingItems.map { item ->
                    InvoiceLineForm(
                        itemType = item.itemType,
                        description = item.description,
                        quantity = item.quantity.toString(),
                        unitPrice = item.unitPrice.toLong().toString(),
                        category = item.category.orEmpty(),
                        unit = item.unit.orEmpty()
                    )
                }
            } else {
                listOf(InvoiceLineForm("service", "", "1", ""))
            }
        )
    }
    var receivedAmount by rememberSaveable { mutableStateOf("0") }
    var dueDate by rememberSaveable(editingInvoice?.id) { mutableStateOf(editingInvoice?.dueAt?.take(10).orEmpty()) }
    var paymentMethod by rememberSaveable { mutableStateOf("cash") }
    var paymentMethodMenuOpen by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text(if (editingInvoice != null) "EDIT DRAF INVOICE" else "BUAT INVOICE SERVIS", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Rincian tagihan diisi oleh admin.", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Box {
                OutlinedButton(onClick = { bookingMenuOpen = true }, modifier = Modifier.fillMaxWidth(), enabled = bookings.isNotEmpty()) {
                    Text(
                        selectedBooking?.let { "${it.name} · ${it.displayCode()}" }
                            ?: if (bookings.isEmpty()) "Belum ada booking terhubung ke akun pelanggan" else "Pilih booking pelanggan",
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Tune, contentDescription = localizedUiText("Pilih booking"), tint = BrandRed)
                }
                DropdownMenu(expanded = bookingMenuOpen, onDismissRequest = { bookingMenuOpen = false }) {
                    bookings.forEach { booking ->
                        DropdownMenuItem(
                            text = { Text("${booking.name} · ${booking.brand} ${booking.model} · ${booking.displayCode()}") },
                            onClick = {
                                selectedBookingId = booking.id
                                if (description.isBlank()) description = booking.service
                                if (lines.firstOrNull()?.description.isNullOrBlank()) {
                                    lines = lines.mapIndexed { index, line ->
                                        if (index == 0) line.copy(description = booking.service) else line
                                    }
                                }
                                bookingMenuOpen = false
                            }
                        )
                    }
                }
            }
            RajawaliTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Uraian servis / invoice") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3
            )
            lines.forEachIndexed { index, line ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PanelSoft)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeDropdown(
                            "Jenis rincian ${index + 1}",
                            line.itemType,
                            listOf(
                                "service" to "Jasa",
                                "labor" to "Tenaga kerja",
                                "part" to "Suku cadang",
                                "fee" to "Biaya",
                                "tax" to "Pajak",
                                "discount" to "Diskon"
                            )
                        ) { type ->
                            lines = lines.mapIndexed { lineIndex, current ->
                                if (lineIndex == index) current.copy(itemType = type) else current
                            }
                        }
                        RajawaliTextField(
                            value = line.description,
                            onValueChange = { value ->
                                lines = lines.mapIndexed { lineIndex, current ->
                                    if (lineIndex == index) current.copy(description = value.take(250)) else current
                                }
                            },
                            label = { Text("Uraian rincian") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RajawaliTextField(
                                value = line.quantity,
                                onValueChange = { value ->
                                    lines = lines.mapIndexed { lineIndex, current ->
                                        if (lineIndex == index) current.copy(quantity = value.filter { it.isDigit() || it == '.' }.take(12)) else current
                                    }
                                },
                                label = { Text("Jumlah") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            RajawaliTextField(
                                value = line.unitPrice,
                                onValueChange = { value ->
                                    lines = lines.mapIndexed { lineIndex, current ->
                                        if (lineIndex == index) current.copy(unitPrice = value.filter(Char::isDigit).take(12)) else current
                                    }
                                },
                                label = { Text("Harga satuan (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                NativeDropdown(
                                    "Kategori ${index + 1}",
                                    line.category,
                                    listOf("" to "Tanpa kategori") + INCOME_CATEGORIES.map { it to it }
                                ) { selected ->
                                    lines = lines.mapIndexed { lineIndex, current ->
                                        if (lineIndex == index) current.copy(category = selected) else current
                                    }
                                }
                            }
                            RajawaliTextField(
                                value = line.unit,
                                onValueChange = { value ->
                                    lines = lines.mapIndexed { lineIndex, current ->
                                        if (lineIndex == index) current.copy(unit = value.take(30)) else current
                                    }
                                },
                                label = { Text("Satuan") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (lines.size > 1) {
                            OutlinedButton(
                                onClick = { lines = lines.filterIndexed { lineIndex, _ -> lineIndex != index } },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Hapus rincian") }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { lines = lines + InvoiceLineForm("service", "", "1", "") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("+ Tambah rincian") }
            val total = lines.sumOf { line ->
                val quantity = line.quantity.toDoubleOrNull() ?: 0.0
                val unitPrice = line.unitPrice.toLongOrNull()?.toDouble() ?: 0.0
                val sign = if (line.itemType == "discount") -1 else 1
                sign * (kotlin.math.round(quantity * unitPrice * 100) / 100)
            }
            Text("Total invoice ${formatRupiah(total.coerceAtLeast(0.0))}", fontWeight = FontWeight.Bold)
            RajawaliTextField(
                value = receivedAmount,
                onValueChange = { receivedAmount = it.filter(Char::isDigit) },
                label = { Text("Sudah diterima (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Box {
                OutlinedButton(onClick = { paymentMethodMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        listOf("cash" to "Tunai", "bank_transfer" to "Transfer bank", "qris" to "QRIS", "e_wallet" to "E-wallet", "credit_card" to "Kartu kredit", "other" to "Lainnya")
                            .first { it.first == paymentMethod }.second,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Tune, contentDescription = localizedUiText("Pilih metode pembayaran awal"), tint = BrandRed)
                }
                DropdownMenu(expanded = paymentMethodMenuOpen, onDismissRequest = { paymentMethodMenuOpen = false }) {
                    listOf("cash" to "Tunai", "bank_transfer" to "Transfer bank", "qris" to "QRIS", "e_wallet" to "E-wallet", "credit_card" to "Kartu kredit", "other" to "Lainnya").forEach { (value, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                paymentMethod = value
                                paymentMethodMenuOpen = false
                            }
                        )
                    }
                }
            }
            Text("Nominal awal dicatat sebagai pembayaran yang sudah diterima.", color = Muted, fontSize = 11.sp)
            RajawaliTextField(
                value = dueDate,
                onValueChange = { dueDate = it.take(10) },
                label = { Text("Jatuh tempo (YYYY-MM-DD, opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (validationError.isNotBlank()) Text(validationError, color = DangerTint, fontSize = 12.sp)
            Button(
                onClick = {
                    val alreadyReceived = receivedAmount.toDoubleOrNull()
                    val parsedLines = lines.map { line ->
                        InvoiceDraftItem(
                            itemType = line.itemType,
                            description = line.description.trim(),
                            quantity = line.quantity.toDoubleOrNull() ?: Double.NaN,
                            unitPrice = line.unitPrice.toLongOrNull()?.toDouble() ?: Double.NaN,
                            category = line.category.takeIf(String::isNotBlank),
                            unit = line.unit.trim().takeIf(String::isNotBlank)
                        )
                    }
                    val totalIsValid = total.isFinite() &&
                        total > 0 &&
                        total <= 9_999_999_999.0 &&
                        total == kotlin.math.round(total)
                    validationError = when {
                        selectedBooking == null -> "Pilih booking pelanggan terlebih dahulu."
                        description.isBlank() -> "Isi uraian invoice."
                        parsedLines.isEmpty() || parsedLines.any {
                            it.description.isBlank() || it.description.length > 250 ||
                                !it.quantity.isFinite() || it.quantity <= 0 ||
                                !it.unitPrice.isFinite() || it.unitPrice < 0
                        } -> "Periksa semua rincian, jumlah, dan harga satuan."
                        !totalIsValid -> "Total invoice harus positif dan berupa rupiah utuh."
                        editingInvoice == null && (alreadyReceived == null || alreadyReceived < 0 || alreadyReceived > total) -> "Pembayaran awal tidak boleh melebihi total tagihan."
                        dueDate.isNotBlank() && !Regex("""\d{4}-\d{2}-\d{2}""").matches(dueDate) -> "Gunakan format tanggal YYYY-MM-DD."
                        else -> ""
                    }
                    if (validationError.isBlank()) {
                        scope.launch {
                            val success = if (editingInvoice != null && onUpdate != null) {
                                onUpdate(
                                    editingInvoice.id,
                                    description.trim(),
                                    parsedLines,
                                    dueDate,
                                    paymentMethod
                                )
                            } else {
                                onCreate(
                                    requireNotNull(selectedBooking),
                                    description.trim(),
                                    parsedLines,
                                    requireNotNull(alreadyReceived),
                                    dueDate,
                                    paymentMethod
                                )
                            }
                            if (success) {
                                description = ""
                                lines = listOf(InvoiceLineForm("service", "", "1", ""))
                                receivedAmount = "0"
                                dueDate = ""
                                selectedBookingId = null
                                onClearEditing()
                            }
                        }
                    }
                },
                enabled = !busy && bookings.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text(if (editingInvoice != null) "Simpan perubahan draf" else "Terbitkan invoice")
            }
            if (editingInvoice != null) {
                OutlinedButton(
                    onClick = {
                        onClearEditing()
                        selectedBookingId = null
                        description = ""
                        lines = listOf(InvoiceLineForm("service", "", "1", ""))
                        dueDate = ""
                        receivedAmount = "0"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Batal edit") }
            }
        }
    }
}

@Composable
private fun AdminInvoiceCard(
    invoice: InvoiceRecord,
    booking: BookingRecord?,
    items: List<InvoiceItemRecord>,
    payments: List<InvoicePaymentRecord>,
    onPrint: () -> Unit,
    onEdit: () -> Unit = {},
    onCancel: (String) -> Unit = {}
) {
    var showCancelDialog by rememberSaveable(invoice.id) { mutableStateOf(false) }
    var cancelReason by rememberSaveable(invoice.id) { mutableStateOf("") }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(invoice.invoiceNumber, fontWeight = FontWeight.Bold)
            if (invoice.description.isNotBlank()) Text(invoice.description, color = Muted, fontSize = 12.sp)
            Text(booking?.let { "${it.name} · ${it.brand} ${it.model}" } ?: "Pelanggan", color = Muted, fontSize = 12.sp)
            items.forEach { item ->
                Text(
                    "${item.description} · ${item.quantity} ${item.unit.orEmpty()} × ${formatRupiah(item.unitPrice)}" +
                        (item.category?.let { " · $it" } ?: ""),
                    color = Muted,
                    fontSize = 11.sp
                )
            }
            Text("Total invoice ${formatRupiah(invoice.amount)}", fontSize = 12.sp)
            val paid = paidForInvoice(invoice, payments)
            Text("Terbayar ${formatRupiah(paid)} · Sisa ${formatRupiah((invoice.amount - paid).coerceAtLeast(0.0))}", color = Muted, fontSize = 12.sp)
            Text(invoice.paymentStatus, color = BrandRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onPrint, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Print, contentDescription = null, tint = BrandRed)
                Spacer(Modifier.width(8.dp))
                Text("Cetak / Simpan PDF")
            }
            if (invoice.paymentStatus == "Draft") {
                OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                    Text("Edit draf")
                }
            }
            if (invoice.paymentStatus != "Dibatalkan") {
                OutlinedButton(onClick = { showCancelDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Batalkan invoice")
                }
            }
        }
    }
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Batalkan invoice ${invoice.invoiceNumber}") },
            text = {
                RajawaliTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it.take(500) },
                    label = { Text("Alasan pembatalan (wajib)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (cancelReason.isNotBlank()) {
                            onCancel(cancelReason.trim())
                            showCancelDialog = false
                        }
                    },
                    enabled = cancelReason.isNotBlank()
                ) { Text("Batalkan invoice") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Kembali") }
            }
        )
    }
}

@Composable
private fun AdminPaymentProofCard(
    proof: PaymentProofRecord,
    invoice: InvoiceRecord?,
    customerName: String?,
    busy: Boolean,
    onOpen: suspend () -> String,
    onDownload: suspend (Uri) -> Unit,
    onReview: (String, String?) -> Unit
) {
    var rejectionNote by rememberSaveable(proof.id) { mutableStateOf("") }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(invoice?.invoiceNumber ?: "Bukti pembayaran", fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(customerName, "${formatRupiah(proof.amount)} · ${proof.paymentMethod}").joinToString(" · "),
                color = Muted,
                fontSize = 12.sp
            )
            Text(
                "Tanggal transaksi ${formatDate(proof.transactionAt.take(10))} · Dikirim ${formatDate(proof.createdAt.take(10))}",
                color = Muted,
                fontSize = 12.sp
            )
            proof.customerNote?.takeIf(String::isNotBlank)?.let {
                Text("Catatan pelanggan: $it", color = Muted, fontSize = 12.sp)
            }
            StoredFileActions(
                fileName = proof.objectPath.substringAfterLast('/'),
                contentType = documentMimeType(proof.objectPath),
                onOpen = onOpen,
                onDownload = onDownload
            )
            RajawaliTextField(
                value = rejectionNote,
                onValueChange = { rejectionNote = it.take(500) },
                label = { Text("Catatan jika bukti ditolak") },
                maxLines = 2,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onReview("verified", null) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text("Setujui")
                }
                OutlinedButton(
                    onClick = { onReview("rejected", rejectionNote.trim()) },
                    enabled = !busy && rejectionNote.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tolak")
                }
            }
        }
    }
}

private fun paidForInvoice(invoice: InvoiceRecord, payments: List<InvoicePaymentRecord>): Double {
    val paidLedgerRows = payments.filter { it.status == "paid" }
    if (paidLedgerRows.isEmpty() && invoice.paymentStatus == "Dibayar") return invoice.amount
    return invoice.depositAmount + paidLedgerRows.sumOf(InvoicePaymentRecord::amount)
}

@Composable
private fun AdminPaymentForm(
    invoices: List<InvoiceRecord>,
    payments: List<InvoicePaymentRecord>,
    busy: Boolean,
    onSubmit: suspend (String, Long, String, String?, Uri?, String?) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val openInvoices = invoices.filter { invoice ->
        invoice.amount > paidForInvoice(invoice, payments)
    }
    var selectedInvoiceId by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var method by rememberSaveable { mutableStateOf("cash") }
    var reference by rememberSaveable { mutableStateOf("") }
    var paymentNotes by rememberSaveable { mutableStateOf("") }
    // Central picker selection; cleared after a successful submit or
    // explicit preview removal. Survives process death / pager disposal.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val receiptUriString by uploadSelections.rememberSelection("admin_receipt")
    val receiptUri = receiptUriString?.let(Uri::parse)
    var validationError by remember { mutableStateOf("") }
    val selectedInvoice = openInvoices.firstOrNull { it.id == selectedInvoiceId } ?: openInvoices.firstOrNull()
    val methods = listOf(
        "cash" to "Tunai",
        "bank_transfer" to "Transfer bank",
        "qris" to "QRIS",
        "e_wallet" to "E-wallet",
        "credit_card" to "Kartu kredit",
        "other" to "Lainnya"
    )

    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("CATAT PEMBAYARAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            if (openInvoices.isEmpty()) {
                Text("Tidak ada invoice dengan sisa tagihan.", color = Muted, fontSize = 13.sp)
            } else {
                NativeDropdown(
                    label = "Invoice",
                    value = selectedInvoice?.id.orEmpty(),
                    options = openInvoices.map { invoice ->
                        val remaining = (invoice.amount - paidForInvoice(invoice, payments)).coerceAtLeast(0.0)
                        invoice.id to "${invoice.invoiceNumber} · sisa ${formatRupiah(remaining)}"
                    },
                    onSelect = { selectedInvoiceId = it }
                )
                RajawaliTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(12) },
                    label = { Text("Nominal diterima (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                NativeDropdown("Metode pembayaran", method, methods) { method = it }
                RajawaliTextField(
                    value = reference,
                    onValueChange = { reference = it.take(160) },
                    label = { Text("Referensi (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    value = paymentNotes,
                    onValueChange = { paymentNotes = it.take(500) },
                    label = { Text("Catatan pembayaran (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { uploadLauncher.launch("admin_receipt", arrayOf("image/jpeg", "image/png", "application/pdf")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (receiptUri == null) "Pilih bukti pembayaran (opsional)" else "Bukti pembayaran dipilih")
                }
                receiptUri?.let { uri ->
                    PickedFilePreview(uri = uri, onClear = { uploadSelections.clear("admin_receipt") })
                }
                Text("Format JPG, PNG, atau PDF; maksimal 5 MB.", color = Muted, fontSize = 11.sp)
                if (validationError.isNotBlank()) Text(validationError, color = DangerTint, fontSize = 12.sp)
                Button(
                    onClick = {
                        val received = amount.toLongOrNull()
                        val remaining = selectedInvoice?.let { it.amount - paidForInvoice(it, payments) } ?: 0.0
                        validationError = when {
                            selectedInvoice == null -> "Pilih invoice yang belum lunas."
                            received == null || received <= 0 -> "Masukkan nominal pembayaran yang valid."
                            received.toDouble() > remaining -> "Nominal melebihi sisa tagihan."
                            else -> ""
                        }
                        if (validationError.isBlank()) {
                            scope.launch {
                                val ok = onSubmit(
                                    requireNotNull(selectedInvoice).id,
                                    requireNotNull(received),
                                    method,
                                    reference,
                                    receiptUri,
                                    paymentNotes.trim().ifBlank { null }
                                )
                                if (ok) {
                                    amount = ""
                                    reference = ""
                                    uploadSelections.clear("admin_receipt")
                                }
                            }
                        }
                    },
                    enabled = !busy && openInvoices.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text("Simpan pembayaran")
                }
            }
        }
    }
}

@Composable
private fun AdminPaymentCard(
    payment: InvoicePaymentRecord,
    invoice: InvoiceRecord?,
    canVoid: Boolean,
    canConfirm: Boolean,
    busy: Boolean,
    onOpenReceipt: suspend () -> String,
    onVoid: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    var confirmVoid by remember(payment.id) { mutableStateOf(false) }
    var confirmPayment by remember(payment.id) { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Row(
            Modifier.fillMaxWidth().padding(15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(invoice?.invoiceNumber ?: "Invoice", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("${payment.paymentMethod} · ${payment.status}", color = Muted, fontSize = 11.sp)
                if (!payment.reference.isNullOrBlank()) Text(payment.reference, color = Muted, fontSize = 11.sp)
                if (canConfirm) {
                    TextButton(onClick = { confirmPayment = true }, enabled = !busy) {
                        Text(if (busy) "Memproses..." else "Konfirmasi pembayaran", color = SuccessTint, fontSize = 11.sp)
                    }
                }
                if (canVoid) {
                    TextButton(onClick = { confirmVoid = true }, enabled = !busy) {
                        Text(if (busy) "Memproses..." else "Hapus dari riwayat", color = DangerTint, fontSize = 11.sp)
                    }
                }
                payment.receiptObjectPath?.let { path ->
                    StoredFileActions(
                        fileName = path.substringAfterLast('/'),
                        contentType = documentMimeType(path),
                        onOpen = onOpenReceipt,
                        onDownload = { destination ->
                            writeStorageDocument(context, "payment-proofs", path, destination)
                        }
                    )
                }
            }
            Text(formatRupiah(payment.amount), fontWeight = FontWeight.Bold, color = BrandRed, fontSize = 13.sp)
        }
    }
    if (confirmVoid) {
        AlertDialog(
            onDismissRequest = { confirmVoid = false },
            title = { Text("Hapus transaksi dari riwayat?") },
            text = {
                Text("Transaksi manual ini akan ditandai dibatalkan dan tidak lagi dihitung pada invoice. Jejaknya tetap disimpan untuk audit.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmVoid = false
                        onVoid()
                    },
                    enabled = !busy
                ) { Text("Ya, hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmVoid = false }) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
    if (confirmPayment) {
        AlertDialog(
            onDismissRequest = { confirmPayment = false },
            title = { Text("Konfirmasi pembayaran manual?") },
            text = {
                Text("Pastikan dana untuk ${formatRupiah(payment.amount)} sudah benar-benar diterima sebelum menandai pembayaran ini lunas.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmPayment = false
                        onConfirm()
                    },
                    enabled = !busy
                ) { Text("Dana sudah diterima") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPayment = false }) { Text("Batal") }
            },
            containerColor = Panel
        )
    }
}

@Composable
private fun AdminExpenseForm(
    busy: Boolean,
    suppliers: List<SupplierRecord>,
    onSubmit: suspend (String, String, Long, String, String?, String, String?, String?, String?, String, Uri?) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var category by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var method by rememberSaveable { mutableStateOf("cash") }
    var reference by rememberSaveable { mutableStateOf("") }
    var supplierId by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var paymentStatus by rememberSaveable { mutableStateOf("paid") }
    var notes by rememberSaveable { mutableStateOf("") }
    // Central picker selection; cleared after a successful submit or
    // explicit preview removal. Survives process death / pager disposal.
    val uploadSelections = LocalUploadSelections.current
    val uploadLauncher = LocalUploadLauncher.current
    val attachmentUriString by uploadSelections.rememberSelection("admin_expense_attachment")
    val attachmentUri = attachmentUriString?.let(Uri::parse)
    var validationError by remember { mutableStateOf("") }
    val methods = listOf(
        "cash" to "Tunai",
        "bank_transfer" to "Transfer bank",
        "qris" to "QRIS",
        "e_wallet" to "E-wallet",
        "credit_card" to "Kartu kredit",
        "other" to "Lainnya"
    )
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("CATAT PENGELUARAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            NativeDropdown("Kategori", category, EXPENSE_CATEGORIES.map { it to it }) { category = it }
            RajawaliTextField(description, { description = it.take(500) }, label = { Text("Uraian") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
            RajawaliTextField(
                amount,
                { amount = it.filter(Char::isDigit).take(12) },
                label = { Text("Nominal (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            NativeDropdown("Metode pembayaran", method, methods) { method = it }
            RajawaliTextField(reference, { reference = it.take(160) }, label = { Text("Referensi (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            NativeDropdown(
                "Pemasok",
                supplierId,
                listOf("" to "Tanpa supplier") + suppliers.map { it.id to it.name }
            ) { supplierId = it }
            RajawaliTextField(recipient, { recipient = it.take(160) }, label = { Text("Penerima (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            NativeDropdown(
                "Status pembayaran",
                paymentStatus,
                listOf("paid" to "Sudah dibayar", "unpaid" to "Belum dibayar")
            ) { paymentStatus = it }
            RajawaliTextField(notes, { notes = it.take(500) }, label = { Text("Catatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = { uploadLauncher.launch("admin_expense_attachment", arrayOf("image/jpeg", "image/png", "application/pdf")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (attachmentUri == null) "Pilih bukti pengeluaran (opsional)" else "Bukti pengeluaran dipilih")
            }
            attachmentUri?.let { uri ->
                PickedFilePreview(uri = uri, onClear = { uploadSelections.clear("admin_expense_attachment") })
            }
            if (validationError.isNotBlank()) Text(validationError, color = DangerTint, fontSize = 12.sp)
            Button(
                onClick = {
                    val parsedAmount = amount.toLongOrNull()
                    validationError = when {
                        category.isBlank() -> "Isi kategori pengeluaran."
                        description.isBlank() -> "Isi uraian pengeluaran."
                        parsedAmount == null || parsedAmount <= 0 -> "Masukkan nominal yang valid."
                        else -> ""
                    }
                    if (validationError.isBlank()) {
                        scope.launch {
                            if (onSubmit(
                                    category.trim(),
                                    description.trim(),
                                    requireNotNull(parsedAmount),
                                    method,
                                    reference.trim().ifBlank { null },
                                    java.time.Instant.now().toString(),
                                    supplierId.ifBlank { null },
                                    recipient.trim().ifBlank { null },
                                    notes.trim().ifBlank { null },
                                    paymentStatus,
                                    attachmentUri
                                )) {
                                category = ""
                                description = ""
                                amount = ""
                                reference = ""
                                supplierId = ""
                                recipient = ""
                                notes = ""
                                paymentStatus = "paid"
                                uploadSelections.clear("admin_expense_attachment")
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                else Text("Simpan pengeluaran")
            }
        }
    }
}

@Composable
private fun AdminExpenseCard(
    expense: ExpenseRecord,
    supplierName: String? = null,
    canVoid: Boolean = false,
    onVoid: (String, String) -> Unit = { _, _ -> }
) {
    var showVoidDialog by rememberSaveable(expense.id) { mutableStateOf(false) }
    var voidReason by rememberSaveable(expense.id) { mutableStateOf("") }
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Row(
            Modifier.fillMaxWidth().padding(15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(expense.category, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(expense.description, color = Muted, fontSize = 11.sp)
                Text(
                    listOfNotNull(
                        expense.transactionNumber,
                        expense.recipientName ?: supplierName,
                        "${expense.paymentMethod} · ${expense.incurredAt.take(10)}",
                        when {
                            expense.status == "voided" -> "Void: ${expense.voidReason.orEmpty()}"
                            expense.paymentStatus == "unpaid" -> "Belum dibayar"
                            else -> "Lunas"
                        }
                    ).joinToString(" · "),
                    color = Muted, fontSize = 11.sp
                )
                if (canVoid && expense.status != "voided") {
                    OutlinedButton(onClick = { showVoidDialog = true }) { Text("Void") }
                }
            }
            Text(formatRupiah(expense.amount), fontWeight = FontWeight.Bold, color = BrandRed, fontSize = 13.sp)
        }
    }
    if (showVoidDialog) {
        AlertDialog(
            onDismissRequest = { showVoidDialog = false },
            title = { Text("Void pengeluaran") },
            text = {
                RajawaliTextField(
                    value = voidReason,
                    onValueChange = { voidReason = it.take(500) },
                    label = { Text("Alasan void (wajib)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (voidReason.isNotBlank()) {
                            onVoid(expense.id, voidReason.trim())
                            showVoidDialog = false
                        }
                    },
                    enabled = voidReason.isNotBlank()
                ) { Text("Voidkan") }
            },
            dismissButton = {
                TextButton(onClick = { showVoidDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun AdminInventoryForms(
    suppliers: List<SupplierRecord>,
    items: List<InventoryItemRecord>,
    busy: Boolean,
    onCreateSupplier: suspend (String, String?) -> Boolean,
    onCreateItem: suspend (String, String, String, String, Double, Long, Long, String?) -> Boolean,
    onRecordMovement: suspend (String, String, Double, String, String?) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var supplierName by rememberSaveable { mutableStateOf("") }
    var supplierPhone by rememberSaveable { mutableStateOf("") }
    var sku by rememberSaveable { mutableStateOf("") }
    var itemName by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf("pcs") }
    var reorderPoint by rememberSaveable { mutableStateOf("0") }
    var costPrice by rememberSaveable { mutableStateOf("0") }
    var salePrice by rememberSaveable { mutableStateOf("0") }
    var supplierId by rememberSaveable { mutableStateOf("") }
    var itemId by rememberSaveable { mutableStateOf("") }
    var movementType by rememberSaveable { mutableStateOf("receipt") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var reference by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf("") }
    val activeItems = items.filter(InventoryItemRecord::isActive)
    val movementTypes = listOf(
        "receipt" to "Stok masuk",
        "consumption" to "Pemakaian",
        "return" to "Retur masuk",
        "adjustment" to "Penyesuaian (+/-)"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("TAMBAH PEMASOK", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                RajawaliTextField(supplierName, { supplierName = it.take(160) }, label = { Text("Nama pemasok") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RajawaliTextField(supplierPhone, { supplierPhone = it.take(40) }, label = { Text("Telepon (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        validationError = if (supplierName.isBlank()) "Isi nama pemasok." else ""
                        if (validationError.isBlank()) scope.launch {
                            if (onCreateSupplier(supplierName.trim(), supplierPhone.trim().ifBlank { null })) {
                                supplierName = ""
                                supplierPhone = ""
                            }
                        }
                    },
                    enabled = !busy && supplierName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp) else Text("Simpan pemasok") }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("TAMBAH BARANG", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                RajawaliTextField(sku, { sku = it.take(80) }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RajawaliTextField(itemName, { itemName = it.take(180) }, label = { Text("Nama barang") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RajawaliTextField(category, { category = it.take(100) }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RajawaliTextField(unit, { unit = it.take(32) }, label = { Text("Satuan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                RajawaliTextField(
                    reorderPoint,
                    { reorderPoint = it.filter { char -> char.isDigit() || char == '.' }.take(12) },
                    label = { Text("Batas stok minimum") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    costPrice,
                    { costPrice = it.filter(Char::isDigit).take(12) },
                    label = { Text("Harga pokok (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RajawaliTextField(
                    salePrice,
                    { salePrice = it.filter(Char::isDigit).take(12) },
                    label = { Text("Harga jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                NativeDropdown(
                    "Pemasok (opsional)",
                    supplierId,
                    listOf("" to "Belum ditentukan") + suppliers.map { it.id to it.name }
                ) { supplierId = it }
                if (validationError.isNotBlank()) Text(validationError, color = DangerTint, fontSize = 12.sp)
                Button(
                    onClick = {
                        val minimum = reorderPoint.toDoubleOrNull()
                        val cost = costPrice.toLongOrNull()
                        val sale = salePrice.toLongOrNull()
                        validationError = when {
                            sku.isBlank() || itemName.isBlank() || category.isBlank() || unit.isBlank() -> "Lengkapi SKU, nama, kategori, dan satuan."
                            minimum == null || !minimum.isFinite() || minimum < 0 -> "Batas minimum stok tidak valid."
                            cost == null || cost < 0 || sale == null || sale < 0 -> "Harga harus berupa nominal rupiah yang valid."
                            else -> ""
                        }
                        if (validationError.isBlank()) scope.launch {
                            if (onCreateItem(
                                    sku.trim(),
                                    itemName.trim(),
                                    category.trim(),
                                    unit.trim(),
                                    requireNotNull(minimum),
                                    requireNotNull(cost),
                                    requireNotNull(sale),
                                    supplierId.ifBlank { null }
                                )) {
                                sku = ""
                                itemName = ""
                                category = ""
                                supplierId = ""
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp) else Text("Simpan barang") }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("CATAT MUTASI STOK", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                if (activeItems.isEmpty()) {
                    Text("Tambahkan barang aktif sebelum mencatat mutasi.", color = Muted, fontSize = 12.sp)
                } else {
                    NativeDropdown(
                        "Barang",
                        itemId.takeIf { selected -> activeItems.any { it.id == selected } }.orEmpty(),
                        activeItems.map { it.id to "${it.sku} · ${it.name} (${it.stockOnHand} ${it.unit})" }
                    ) { itemId = it }
                    NativeDropdown("Jenis mutasi", movementType, movementTypes) { movementType = it }
                    RajawaliTextField(
                        quantity,
                        { quantity = it.filter { char -> char.isDigit() || char == '.' || char == '-' }.take(14) },
                        label = { Text(if (movementType == "adjustment") "Jumlah (+/-)" else "Jumlah") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RajawaliTextField(reason, { reason = it.take(300) }, label = { Text("Alasan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    RajawaliTextField(reference, { reference = it.take(160) }, label = { Text("Referensi (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (validationError.isNotBlank()) Text(validationError, color = DangerTint, fontSize = 12.sp)
                    Button(
                        onClick = {
                            val parsed = quantity.toDoubleOrNull()
                            validationError = when {
                                itemId.isBlank() -> "Pilih barang."
                                parsed == null || !parsed.isFinite() || parsed == 0.0 -> "Masukkan jumlah yang valid."
                                reason.isBlank() -> "Isi alasan mutasi."
                                movementType != "adjustment" && parsed < 0 -> "Jumlah masuk/pemakaian harus berupa angka positif."
                                else -> ""
                            }
                            val delta = when (movementType) {
                                "consumption" -> -(parsed ?: 0.0).absoluteValue
                                "adjustment" -> parsed ?: 0.0
                                else -> (parsed ?: 0.0).absoluteValue
                            }
                            if (validationError.isBlank()) scope.launch {
                                if (onRecordMovement(itemId, movementType, delta, reason.trim(), reference.trim().ifBlank { null })) {
                                    quantity = ""
                                    reason = ""
                                    reference = ""
                                }
                            }
                        },
                        enabled = !busy && activeItems.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp) else Text("Catat stok") }
                }
            }
        }
    }
}

@Composable
private fun AdminInventoryItemCard(item: InventoryItemRecord, supplier: SupplierRecord?) {
    val lowStock = item.isActive && item.stockOnHand <= item.reorderPoint
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${item.sku} · ${item.category}", color = Muted, fontSize = 11.sp)
                }
                Text(if (!item.isActive) "Nonaktif" else if (lowStock) "Stok rendah" else "Tersedia", color = if (lowStock) BrandRed else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("Stok ${item.stockOnHand} ${item.unit} · Minimum ${item.reorderPoint}", fontSize = 12.sp)
            Text("Biaya ${formatRupiah(item.costPrice)} · Jual ${formatRupiah(item.salePrice)}", color = Muted, fontSize = 11.sp)
            if (supplier != null) Text("Pemasok: ${supplier.name}", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AdminInventoryMovementCard(movement: InventoryMovementRecord, item: InventoryItemRecord?) {
    val type = when (movement.movementType) {
        "receipt" -> "Stok masuk"
        "consumption" -> "Pemakaian"
        "return" -> "Retur"
        else -> "Penyesuaian"
    }
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${item?.name ?: "Barang"} · $type", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                "Perubahan ${if (movement.quantityDelta > 0) "+" else ""}${movement.quantityDelta} ${item?.unit.orEmpty()} · Saldo ${movement.stockAfter}",
                color = BrandRed,
                fontSize = 12.sp
            )
            Text(movement.reason, color = Muted, fontSize = 11.sp)
            if (!movement.reference.isNullOrBlank()) Text("Ref: ${movement.reference}", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun NativeDropdown(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember(label) { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == value }?.second ?: "Pilih $label"
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = options.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(selectedLabel, modifier = Modifier.weight(1f), fontSize = 12.sp)
            Icon(Icons.Filled.Tune, contentDescription = localizedUiText("Pilih $label"), tint = BrandRed)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (optionValue, optionLabel) ->
                DropdownMenuItem(
                    text = { Text(optionLabel, fontSize = 12.sp) },
                    onClick = {
                        onSelect(optionValue)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminSectionTitle(title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
        Text(detail, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun AdminEmptyCard(message: String) {
    RajawaliEmptyState(title = message, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun AccessMessage(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Text(message, color = Muted, modifier = Modifier.padding(18.dp), fontSize = 13.sp)
    }
}

@Composable
private fun AdminSignOutButton(onSignOut: () -> Unit) {
    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Tune, contentDescription = null, tint = BrandRed)
        Spacer(Modifier.width(8.dp))
        Text("Keluar dari panel admin", color = BrandRed)
    }
}

@Composable
private fun AdminStat(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(title, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
            Text(value, color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun AdminBookingQueueScreen(
    bookings: List<BookingRecord>,
    totalCount: Int,
    activeCount: Int,
    waitingCount: Int,
    completedCount: Int,
    search: String,
    onSearchChange: (String) -> Unit,
    filters: List<Pair<String, String>>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    selectedBookingId: String?,
    onSelectBooking: (String) -> Unit,
    loading: Boolean,
    dataError: String,
    updatingBookingId: String,
    onUpdateStatus: (BookingRecord, String) -> Unit,
    onSignOut: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 1000.dp
        val selectedBooking = bookings.firstOrNull { it.id == selectedBookingId } ?: bookings.firstOrNull()

        if (wideLayout) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(.42f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { BookingQueueHeader(totalCount, activeCount, waitingCount, completedCount) }
                    item { BookingQueueSearch(search, onSearchChange) }
                    item { BookingQueueFilters(filters, selectedFilter, onFilterChange) }
                    item { BookingQueueEmptyState(bookings, totalCount, loading, dataError) }
                    items(bookings, key = BookingRecord::id) { booking ->
                        val selected = booking.id == selectedBooking?.id
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectBooking(booking.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (selected) PanelSoft else Panel)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(booking.name, fontWeight = FontWeight.Bold)
                                Text("${booking.brand} ${booking.model} · ${booking.plate}", color = Muted, fontSize = 12.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${formatDate(booking.date)} · ${booking.time.take(5)}", color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                    RajawaliStatusBadge(booking.status)
                                }
                            }
                        }
                    }
                    item { AdminSignOutButton(onSignOut) }
                }
                Column(
                    Modifier.weight(.58f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedBooking == null) {
                        RajawaliEmptyState(
                            title = "Pilih booking",
                            detail = "Pilih booking di daftar untuk melihat detail dan mengubah status.",
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        AdminBookingDetail(
                            booking = selectedBooking,
                            busy = updatingBookingId == selectedBooking.id,
                            onUpdateStatus = { status -> onUpdateStatus(selectedBooking, status) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { BookingQueueHeader(totalCount, activeCount, waitingCount, completedCount) }
                item { BookingQueueSearch(search, onSearchChange) }
                item { BookingQueueFilters(filters, selectedFilter, onFilterChange) }
                item { BookingQueueEmptyState(bookings, totalCount, loading, dataError) }
                items(bookings, key = BookingRecord::id) { booking ->
                    AdminBookingCard(
                        booking = booking,
                        busy = updatingBookingId == booking.id,
                        onUpdateStatus = { status -> onUpdateStatus(booking, status) }
                    )
                }
                item { AdminSignOutButton(onSignOut) }
            }
        }
    }
}

@Composable
private fun BookingQueueHeader(totalCount: Int, activeCount: Int, waitingCount: Int, completedCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ANTRIAN SERVIS", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Booking pelanggan", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Text("$totalCount total", color = Muted, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AdminStat("AKTIF", activeCount.toString(), Modifier.weight(1f))
            AdminStat("MENUNGGU", waitingCount.toString(), Modifier.weight(1f))
            AdminStat("SELESAI", completedCount.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun BookingQueueSearch(search: String, onSearchChange: (String) -> Unit) {
    RajawaliTextField(
        value = search,
        onValueChange = onSearchChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(localizedUiText("Cari booking")) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
    )
}

@Composable
private fun BookingQueueFilters(
    filters: List<Pair<String, String>>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
    ) {
        filters.forEach { (filter, label) ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterChange(filter) },
                label = { Text(localizedUiText(label)) }
            )
        }
    }
}

@Composable
private fun BookingQueueEmptyState(
    bookings: List<BookingRecord>,
    totalCount: Int,
    loading: Boolean,
    dataError: String
) {
    when {
        loading && totalCount == 0 -> Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Panel)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("Memuat booking dan data operasional...")
            }
        }
        totalCount == 0 && !loading && dataError.isBlank() -> RajawaliEmptyState(
            title = "Belum ada booking",
            detail = "Booking pelanggan baru akan muncul di sini.",
            modifier = Modifier.fillMaxWidth()
        )
        bookings.isEmpty() && totalCount > 0 -> RajawaliEmptyState(
            title = "Tidak ada booking di filter ini",
            detail = "Pilih filter lain untuk melihat booking.",
            modifier = Modifier.fillMaxWidth()
        )
        else -> Unit
    }
}

@Composable
private fun AdminBookingDetail(
    booking: BookingRecord,
    busy: Boolean,
    onUpdateStatus: (String) -> Unit
) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("DETAIL BOOKING", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(booking.name, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.weight(1f))
                RajawaliStatusBadge(booking.status)
            }
            Text("${booking.phone} · ${booking.displayCode()}", color = Muted, fontSize = 13.sp)
            HorizontalDivider()
            Text("${booking.brand} ${booking.model} · ${booking.plate}", fontWeight = FontWeight.SemiBold)
            Text("${booking.vehicleType}${booking.year?.let { " · $it" }.orEmpty()}", color = Muted, fontSize = 13.sp)
            Text(booking.service, fontWeight = FontWeight.Medium)
            Text(booking.complaint.ifBlank { "Tidak ada catatan keluhan." }, color = Muted, fontSize = 13.sp)
            Text("${formatDate(booking.date)} · ${booking.time.take(5)}", color = Muted, fontSize = 13.sp)
            BookingStatusControl(booking, busy, onUpdateStatus)
        }
    }
}

@Composable
private fun AdminBookingCard(
    booking: BookingRecord,
    busy: Boolean,
    onUpdateStatus: (String) -> Unit
) {
    BoxWithConstraints {
        val wideLayout = maxWidth >= 640.dp
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            if (wideLayout) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(booking.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${booking.phone} · ${booking.displayCode()}", color = Muted, fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = BrandRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("${booking.brand} ${booking.model} · ${booking.plate}", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                        Text(booking.service, color = Ink, fontSize = 13.sp)
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("${formatDate(booking.date)} · ${booking.time.take(5)}", color = Muted, fontSize = 12.sp)
                        BookingStatusControl(booking, busy, onUpdateStatus)
                        RajawaliStatusBadge(booking.status)
                    }
                }
            } else {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(booking.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${booking.phone} · ${booking.displayCode()}", color = Muted, fontSize = 11.sp)
                        }
                        BookingStatusControl(booking, busy, onUpdateStatus)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = BrandRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("${booking.brand} ${booking.model} · ${booking.plate}", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    }
                    Text(booking.service, color = Ink, fontSize = 13.sp)
                    Text("${formatDate(booking.date)} · ${booking.time.take(5)}", color = Muted, fontSize = 12.sp)
                    RajawaliStatusBadge(booking.status)
                }
            }
        }
    }
}

@Composable
private fun BookingStatusControl(
    booking: BookingRecord,
    busy: Boolean,
    onUpdateStatus: (String) -> Unit
) {
    var menuOpen by remember(booking.id) { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { menuOpen = true }, enabled = !busy) {
            if (busy) CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
            else {
                Text("Status", fontSize = 11.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
            }
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = Panel
        ) {
            bookingStatuses.forEach { status ->
                DropdownMenuItem(
                    text = { Text(status) },
                    onClick = {
                        menuOpen = false
                        if (status != booking.status) onUpdateStatus(status)
                    }
                )
            }
        }
    }
}

@Composable
private fun AccessPanel(
    message: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(58.dp).clip(CircleShape).background(PaleRed).padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Tune, contentDescription = null, tint = BrandRed, modifier = Modifier.size(28.dp))
        }
        Text("Akses admin dibatasi", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(message, color = Muted, modifier = Modifier.padding(vertical = 10.dp))
        OutlinedButton(onClick = onSignOut) { Text("Keluar") }
    }
}

@Composable
private fun LoadingPanel(message: String, modifier: Modifier = Modifier) {
    RajawaliLoadingState(message, modifier)
}
