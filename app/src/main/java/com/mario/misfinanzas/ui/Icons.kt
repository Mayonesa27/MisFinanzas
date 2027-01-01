package com.mario.misfinanzas.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

// Iconos planos disponibles para las categorías.
val CATEGORY_ICON_KEYS = listOf(
    "restaurant", "groceries", "fastfood", "coffee", "transport", "car", "travel",
    "leisure", "music", "game", "sports", "shopping", "clothes", "gift", "home",
    "bills", "phone", "health", "education", "pets", "kids", "work", "business",
    "payments", "savings", "card", "money", "trending", "star", "tools", "shield",
    "swap", "tune", "other",
)

private val ICONS: Map<String, ImageVector> = mapOf(
    "restaurant" to Icons.Default.Restaurant,
    "groceries" to Icons.Default.LocalGroceryStore,
    "fastfood" to Icons.Default.Fastfood,
    "coffee" to Icons.Default.LocalCafe,
    "transport" to Icons.Default.DirectionsBus,
    "car" to Icons.Default.DirectionsCar,
    "travel" to Icons.Default.Flight,
    "leisure" to Icons.Default.Movie,
    "music" to Icons.Default.MusicNote,
    "game" to Icons.Default.SportsEsports,
    "sports" to Icons.Default.FitnessCenter,
    "shopping" to Icons.Default.ShoppingBag,
    "clothes" to Icons.Default.Checkroom,
    "gift" to Icons.Default.CardGiftcard,
    "home" to Icons.Default.Home,
    "bills" to Icons.Default.Receipt,
    "phone" to Icons.Default.PhoneAndroid,
    "health" to Icons.Default.MedicalServices,
    "education" to Icons.Default.School,
    "pets" to Icons.Default.Pets,
    "kids" to Icons.Default.ChildCare,
    "work" to Icons.Default.Work,
    "business" to Icons.Default.Business,
    "payments" to Icons.Default.Payments,
    "savings" to Icons.Default.Savings,
    "card" to Icons.Default.CreditCard,
    "money" to Icons.Default.AttachMoney,
    "trending" to Icons.Default.TrendingUp,
    "star" to Icons.Default.Star,
    "tools" to Icons.Default.Build,
    "shield" to Icons.Default.Shield,
    "swap" to Icons.Default.SwapHoriz,
    "tune" to Icons.Default.Tune,
    "other" to Icons.Default.Category,
)

// Devuelve el icono de una categoría. Acepta las claves nuevas y los emojis o
// símbolos antiguos, para que los datos ya guardados se sigan viendo bien.
fun categoryIcon(value: String): ImageVector = ICONS[value] ?: when (value.trim()) {
    "🍽️", "🍽", "◉" -> Icons.Default.Restaurant
    "🚌", "→" -> Icons.Default.DirectionsBus
    "🎬", "♪" -> Icons.Default.Movie
    "🛍️", "🛍", "◆" -> Icons.Default.ShoppingBag
    "🏠", "⌂" -> Icons.Default.Home
    "💊", "＋", "➕" -> Icons.Default.MedicalServices
    "📦", "●" -> Icons.Default.Category
    "💼", "★" -> Icons.Default.Work
    "💰", "€" -> Icons.Default.Payments
    "⚖️", "⚖", "±" -> Icons.Default.Tune
    "🔄", "⇄" -> Icons.Default.SwapHoriz
    "🏷️", "🏷" -> Icons.Default.Label
    else -> Icons.Default.Category
}

fun accountIcon(section: String): ImageVector = when (section) {
    "Efectivo" -> Icons.Default.Payments
    "Bancos" -> Icons.Default.AccountBalance
    "Inversiones" -> Icons.Default.TrendingUp
    else -> Icons.Default.AccountBalanceWallet
}
