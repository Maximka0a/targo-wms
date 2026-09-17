package ru.targo.wms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import ru.targo.wms.core.domain.model.DocumentType
import ru.targo.wms.feature.documents.DocumentsScreen
import ru.targo.wms.feature.inventory.InventoryScreen
import ru.targo.wms.feature.receiving.ReceivingScreen
import ru.targo.wms.ui.theme.TargoWMSTheme

private const val ROUTE_DOCUMENTS = "documents"
private const val ROUTE_RECEIVING = "receiving/{documentId}"
private const val ROUTE_INVENTORY = "inventory/{documentId}"
private const val ARG_DOCUMENT_ID = "documentId"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TargoWMSTheme {
                TargoNavHost()
            }
        }
    }
}

@Composable
private fun TargoNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = ROUTE_DOCUMENTS) {
        composable(ROUTE_DOCUMENTS) {
            DocumentsScreen(
                onDocumentClick = { documentId, type ->
                    when (type) {
                        DocumentType.RECEIVING -> navController.navigate("receiving/$documentId")
                        DocumentType.INVENTORY -> navController.navigate("inventory/$documentId")
                    }
                }
            )
        }
        composable(ROUTE_RECEIVING) {
            ReceivingScreen(
                onReceivingComplete = { navController.popBackStack() }
            )
        }
        composable(ROUTE_INVENTORY) {
            InventoryScreen(
                onInventoryComplete = { navController.popBackStack() }
            )
        }
    }
}
