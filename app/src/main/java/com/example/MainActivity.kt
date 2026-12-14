package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.model.AppSettings
import com.example.data.model.BankQuestion
import com.example.data.model.CandidateEvaluation
import com.example.data.model.Division
import com.example.data.model.InstructorProfile
import com.example.data.model.PersonnelMember
import com.example.data.model.TimerMode
import com.example.data.repository.TaffRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EvaluationScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.RosterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.TaffViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TaffOperacionalTheme
import com.example.ui.theme.TextMain
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            TaffOperacionalTheme {
                AppRoot()
            }
        }
    }
}

private object TaffRoutes {
    const val HOME = "home"
    const val EVALUATION = "evaluation"
    const val QUESTIONS = "questions"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ROSTER = "roster"
}

@Composable
fun AppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser */ })
    } else {
        key(user.uid) {
            TaffAppContent(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty(),
            )
        }
    }
}

@Composable
fun TaffAppContent(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
) {
    val viewModel: TaffViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TaffViewModel(TaffRepository(db), currentUserId)
            }
        },
    )

    val divisionsState by viewModel.divisionsState.collectAsStateWithLifecycle()
    val instructorsState by viewModel.instructorsState.collectAsStateWithLifecycle()
    val questionsState by viewModel.questionsState.collectAsStateWithLifecycle()
    val evaluationsState by viewModel.evaluationsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val personnelState by viewModel.personnelState.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val editingEvaluation by viewModel.editingEvaluation.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val divisions: List<Division> = (divisionsState as? UiState.Success)?.data ?: emptyList()
    val instructors: List<InstructorProfile> = (instructorsState as? UiState.Success)?.data ?: emptyList()
    val questions: List<BankQuestion> = (questionsState as? UiState.Success)?.data ?: emptyList()
    val evaluations: List<CandidateEvaluation> = (evaluationsState as? UiState.Success)?.data ?: emptyList()
    val settings: AppSettings = (settingsState as? UiState.Success)?.data ?: AppSettings(userId = currentUserId)
    val personnel: List<PersonnelMember> = (personnelState as? UiState.Success)?.data ?: emptyList()

    val activeInstructor = remember(instructors, settings.activeInstructorId) {
        instructors.firstOrNull { it.id == settings.activeInstructorId }
    }

    val errorState = listOf(
        divisionsState,
        instructorsState,
        questionsState,
        evaluationsState,
        settingsState,
        personnelState,
    )
        .filterIsInstance<UiState.Error>()
        .firstOrNull()

    val isInitialLoading = divisionsState is UiState.Loading &&
        questionsState is UiState.Loading &&
        evaluationsState is UiState.Loading

    Scaffold(
        containerColor = BgMain,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    containerColor = BgCard,
                    contentColor = TextMain,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .border(1.dp, RedPrimary),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMain,
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            if (isInitialLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgMain),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = RedPrimary)
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = TaffRoutes.HOME,
                ) {
                    composable(TaffRoutes.HOME) {
                        HomeScreen(
                            activeInstructor = activeInstructor,
                            questionCount = questions.size,
                            evaluationCount = evaluations.count { !it.trashed },
                            personnelCount = personnel.size,
                            onNavigateToEvaluation = {
                                viewModel.startEditingEvaluation(null)
                                navController.navigate(TaffRoutes.EVALUATION)
                            },
                            onNavigateToQuestions = { navController.navigate(TaffRoutes.QUESTIONS) },
                            onNavigateToHistory = { navController.navigate(TaffRoutes.HISTORY) },
                            onNavigateToRoster = { navController.navigate(TaffRoutes.ROSTER) },
                            onNavigateToSettings = { navController.navigate(TaffRoutes.SETTINGS) },
                        )
                    }

                    composable(TaffRoutes.EVALUATION) {
                        EvaluationScreen(
                            divisions = divisions,
                            questions = questions,
                            personnel = personnel,
                            activeInstructor = activeInstructor,
                            fallbackEvaluatorName = userDisplayName.ifBlank { userEmail.substringBefore('@') },
                            editingEvaluation = editingEvaluation,
                            defaultTimerMode = TimerMode.fromRaw(settings.timerMode),
                            defaultTimerDurationMinutes = settings.timerDurationMinutes.toInt(),
                            onSaveEvaluation = { evalId, cName, cRank, cPassportId, cRole, div, evName, evQra, tNotes, opStatus, opNotes, qRes ->
                                viewModel.saveEvaluation(
                                    evaluationId = evalId,
                                    candidateName = cName,
                                    candidateRank = cRank,
                                    candidatePassportId = cPassportId,
                                    candidateRole = cRole,
                                    division = div,
                                    evaluatorName = evName,
                                    evaluatorQra = evQra,
                                    theoreticalNotes = tNotes,
                                    operationalStatus = opStatus,
                                    operationalNotes = opNotes,
                                    questionResults = qRes,
                                    onSuccess = {
                                        navController.navigate(TaffRoutes.HISTORY) {
                                            popUpTo(TaffRoutes.HOME)
                                        }
                                    },
                                )
                            },
                            onShowMessage = { msg -> viewModel.showFeedback(msg) },
                            onBackHome = {
                                viewModel.startEditingEvaluation(null)
                                navController.popBackStack(TaffRoutes.HOME, inclusive = false)
                            },
                        )
                    }

                    composable(TaffRoutes.QUESTIONS) {
                        QuestionBankScreen(
                            questions = questions,
                            adminUnlocked = adminUnlocked,
                            onUnlockAdmin = { pin -> viewModel.unlockAdmin(pin, settings.adminPin) },
                            onLockAdmin = { viewModel.lockAdmin() },
                            onSaveQuestion = { qId, cat, prompt, answer ->
                                viewModel.saveQuestion(qId, cat, prompt, answer)
                            },
                            onImportText = { cat, rawText ->
                                viewModel.importQuestionsFromText(cat, rawText)
                            },
                            onDeleteQuestion = { qId -> viewModel.deleteQuestion(qId) },
                            onRemoveDuplicateQuestions = { ids ->
                                viewModel.removeDuplicateQuestions(ids)
                            },
                            onBackHome = { navController.popBackStack(TaffRoutes.HOME, inclusive = false) },
                        )
                    }

                    composable(TaffRoutes.HISTORY) {
                        HistoryScreen(
                            divisions = divisions,
                            evaluations = evaluations,
                            personnel = personnel,
                            adminUnlocked = adminUnlocked,
                            onUnlockAdmin = { pin -> viewModel.unlockAdmin(pin, settings.adminPin) },
                            onLockAdmin = { viewModel.lockAdmin() },
                            onCreateDivision = { name -> viewModel.createDivision(name) },
                            onDeleteDivision = { id -> viewModel.deleteDivision(id) },
                            onEditEvaluation = { eval ->
                                viewModel.startEditingEvaluation(eval)
                                navController.navigate(TaffRoutes.EVALUATION)
                            },
                            onMoveToTrash = { id -> viewModel.moveEvaluationToTrash(id) },
                            onRestoreEvaluation = { id -> viewModel.restoreEvaluation(id) },
                            onDeletePermanently = { id, personnelIdsToRemove ->
                                viewModel.deleteEvaluationPermanently(id, personnelIdsToRemove)
                            },
                            onEmptyTrash = { evalIds, personnelIdsToRemove ->
                                viewModel.emptyTrash(evalIds, personnelIdsToRemove)
                            },
                            onShowMessage = { msg -> viewModel.showFeedback(msg) },
                            onNavigateToSettings = { navController.navigate(TaffRoutes.SETTINGS) },
                            onBackHome = { navController.popBackStack(TaffRoutes.HOME, inclusive = false) },
                        )
                    }

                    composable(TaffRoutes.SETTINGS) {
                        SettingsScreen(
                            userEmail = userEmail,
                            divisions = divisions,
                            instructors = instructors,
                            settings = settings,
                            activeInstructor = activeInstructor,
                            adminUnlocked = adminUnlocked,
                            onCreateDivision = { name -> viewModel.createDivision(name) },
                            onDeleteDivision = { id -> viewModel.deleteDivision(id) },
                            onSaveInstructor = { instId, fullName, qra, rank, div, role, pin ->
                                viewModel.saveInstructor(
                                    instructorId = instId,
                                    fullName = fullName,
                                    qra = qra,
                                    rank = rank,
                                    division = div,
                                    role = role,
                                    pinCode = pin,
                                )
                            },
                            onLoginInstructor = { inst, pin ->
                                viewModel.loginInstructor(inst, pin)
                            },
                            onLogoutInstructor = {
                                viewModel.logoutInstructor()
                            },
                            onDeleteInstructor = { instId ->
                                viewModel.deleteInstructor(instId, settings.activeInstructorId)
                            },
                            onUnlockAdmin = { pin -> viewModel.unlockAdmin(pin, settings.adminPin) },
                            onLockAdmin = { viewModel.lockAdmin() },
                            onUpdateAdminPin = { newPin ->
                                viewModel.updateAdminPin(newPin)
                            },
                            onUpdateTimerSettings = { mode, durationMinutes ->
                                viewModel.updateTimerSettings(mode, durationMinutes)
                            },
                            onNavigateToHistory = { navController.navigate(TaffRoutes.HISTORY) },
                            onGoogleSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                            onBackHome = { navController.popBackStack(TaffRoutes.HOME, inclusive = false) },
                        )
                    }

                    composable(TaffRoutes.ROSTER) {
                        RosterScreen(
                            divisions = divisions,
                            personnel = personnel,
                            departmentName = settings.departmentName,
                            adminUnlocked = adminUnlocked,
                            onUnlockAdmin = { pin -> viewModel.unlockAdmin(pin, settings.adminPin) },
                            onLockAdmin = { viewModel.lockAdmin() },
                            onSavePersonnel = { id, fullName, rank, passportId, role, status, div ->
                                viewModel.savePersonnelMember(id, fullName, rank, passportId, role, status, div)
                            },
                            onQuickUpdatePersonnel = { id, rank, role, status ->
                                viewModel.quickUpdatePersonnel(id, rank, role, status)
                            },
                            onDeletePersonnel = { id -> viewModel.deletePersonnelMember(id) },
                            onSyncFromEvaluations = { viewModel.syncPersonnelFromEvaluations() },
                            onUpdateDepartmentName = { dept -> viewModel.updateDepartmentName(dept) },
                            onShowMessage = { msg -> viewModel.showFeedback(msg) },
                            onBackHome = { navController.popBackStack(TaffRoutes.HOME, inclusive = false) },
                        )
                    }
                }
            }

            if (errorState != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .background(BgCard)
                        .border(1.dp, RedPrimary)
                        .padding(12.dp),
                ) {
                    Text(
                        text = errorState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RedPrimary,
                    )
                }
            }
        }
    }
}
