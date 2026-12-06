package com.sstg.aneesinstitution

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sstg.aneesinstitution.ui.screens.*
import com.sstg.aneesinstitution.ui.theme.AneesInstitutionTheme
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AneesInstitutionTheme {
                val navController = rememberNavController()
                val aneesViewModel: AneesViewModel = viewModel()
                val userRole by aneesViewModel.currentUserRole.collectAsState()

                val startDest = if (aneesViewModel.isLoggedIn()) "dashboard" else "login"

                NavHost(navController = navController, startDestination = startDest) {
                    composable("login") {
                        LoginScreen(
                            viewModel = aneesViewModel,
                            onLoginSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = aneesViewModel,
                            userRole = userRole,
                            onNavigateToStudents = { navController.navigate("students") },
                            onNavigateToAttendance = { navController.navigate("attendance") },
                            onNavigateToSubjects = { navController.navigate("subjects") },
                            onNavigateToTracker = { navController.navigate("tracker") },
                            onNavigateToReports = { navController.navigate("reports") },
                            onNavigateToFees = { navController.navigate("fees") },
                            onNavigateToFeesPaid = { navController.navigate("fees_paid") },
                            onNavigateToSettings = { navController.navigate("settings") }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            viewModel = aneesViewModel,
                            userRole = userRole,
                            onNavigateToUserManagement = { navController.navigate("user_management") },
                            onNavigateToClassFees = { navController.navigate("class_fees") },
                            onBack = { navController.popBackStack() },
                            onLogout = {
                                aneesViewModel.logout()
                                navController.navigate("login") {
                                    popUpTo("dashboard") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("students") {
                        StudentManagementScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("attendance") {
                        AttendanceScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("subjects") {
                        SubjectLessonScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("tracker") {
                        TrackerScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("reports") {
                        ReportScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("fees") {
                        FeesDueScreen(
                            viewModel = aneesViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToClassFees = { navController.navigate("class_fees") }
                        )
                    }
                    composable("class_fees") {
                        ClassFeeSettingsScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("fees_paid") {
                        FeesPaidScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                    composable("user_management") {
                        UserManagementScreen(viewModel = aneesViewModel, onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
