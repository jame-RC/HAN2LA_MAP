package com.foodmap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.foodmap.ui.screen.AddEditScreen
import com.foodmap.ui.screen.DetailScreen
import com.foodmap.ui.screen.MapScreen
import com.foodmap.ui.theme.FoodMapTheme
import com.foodmap.ui.viewmodel.FoodViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: FoodViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FoodMapTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "map"
                    ) {
                        composable("map") {
                            MapScreen(
                                viewModel = viewModel,
                                onAddClick = { navController.navigate("add") },
                                onEntryClick = { id -> navController.navigate("detail/$id") }
                            )
                        }

                        composable("add") {
                            AddEditScreen(
                                viewModel = viewModel,
                                entryId = null,
                                onNavigateBack = {
                                    navController.navigate("map") {
                                        popUpTo("map") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(
                            "detail/{entryId}",
                            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val entryId = backStackEntry.arguments?.getLong("entryId") ?: return@composable
                            DetailScreen(
                                viewModel = viewModel,
                                entryId = entryId,
                                onNavigateBack = { navController.popBackStack() },
                                onEditClick = { id -> navController.navigate("edit/$id") }
                            )
                        }

                        composable(
                            "edit/{entryId}",
                            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val entryId = backStackEntry.arguments?.getLong("entryId") ?: return@composable
                            AddEditScreen(
                                viewModel = viewModel,
                                entryId = entryId,
                                onNavigateBack = {
                                    navController.navigate("map") {
                                        popUpTo("map") { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
