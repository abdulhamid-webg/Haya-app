package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.HayaEmblem
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.OnboardingViewModel

@Composable
fun OnboardingWizardScreen(
    viewModel: OnboardingViewModel,
    onOnboardingComplete: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = HayaThemeTokens.extended

    BackHandler(enabled = uiState.currentStep > 1) {
        viewModel.previousStep()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.currentStep > 1) {
                        OutlinedButton(
                            onClick = viewModel::previousStep,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("onboarding_back_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(stringResource(id = R.string.action_back))
                        }
                    }

                    val primaryLabel = if (uiState.currentStep == uiState.totalSteps) {
                        stringResource(id = R.string.action_open_dashboard)
                    } else {
                        stringResource(id = R.string.action_continue)
                    }

                    Button(
                        onClick = {
                            if (uiState.currentStep == uiState.totalSteps) {
                                viewModel.completeOnboarding(onOnboardingComplete)
                            } else {
                                viewModel.nextStep()
                            }
                        },
                        enabled = uiState.canProceedFromCurrentStep,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_continue_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(primaryLabel, maxLines = 1)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HayaEmblem(size = 28.dp)
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = stringResource(
                            id = R.string.onboarding_step_format,
                            uiState.currentStep,
                            uiState.totalSteps
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { uiState.currentStep.toFloat() / uiState.totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = ext.goldAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    if (!uiState.userFeedback.isNullOrBlank()) {
                        ErrorBanner(
                            message = uiState.userFeedback!!,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                    }

                    AnimatedContent(
                        targetState = uiState.currentStep,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(180)))
                            }
                        },
                        label = "onboarding_step_transition"
                    ) { step ->
                        when (step) {
                            1 -> WelcomeStepPage()
                            2 -> ShizukuIntroStepPage()
                            3 -> CheckInstalledStepPage(
                                state = uiState.shizukuState,
                                onRefresh = viewModel::refreshShizuku
                            )
                            4 -> InstallShizukuStepPage(
                                state = uiState.shizukuState,
                                onOpenWebsite = viewModel::openShizukuWebsite,
                                onRefresh = viewModel::refreshShizuku
                            )
                            5 -> StartGuideStepPage(
                                onOpenShizuku = viewModel::openShizukuApp,
                                onOpenDeveloperOptions = viewModel::openDeveloperOptions
                            )
                            6 -> ServiceCheckStepPage(
                                state = uiState.shizukuState,
                                onRefresh = viewModel::refreshShizuku,
                                onOpenShizuku = viewModel::openShizukuApp
                            )
                            7 -> RequestAuthStepPage(
                                state = uiState.shizukuState,
                                onRequestPermission = viewModel::requestShizukuPermission,
                                onRefresh = viewModel::refreshShizuku
                            )
                            8 -> VerifyConnectionStepPage(
                                state = uiState.shizukuState,
                                onRefresh = viewModel::refreshShizuku
                            )
                            9 -> SetupCompleteStepPage(state = uiState.shizukuState)
                        }
                    }
                }
            }
        }
    }
}
