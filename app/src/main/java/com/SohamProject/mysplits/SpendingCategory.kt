package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

enum class SpendingCategory(
    val displayName: String,
    val badgeText: String,
    val badgeColor: Color,
    val keywords: List<String>
) {
    FOOD_DINING(
        "Food & Dining",
        "FD",
        Color(0xFFFF7043),
        listOf("food", "restaurant", "dinner", "lunch", "breakfast", "cafe", "pizza", "burger", "meal", "eat", "dining", "coffee", "drink", "bar", "pub")
    ),
    GROCERIES(
        "Groceries",
        "GR",
        Color(0xFF66BB6A),
        listOf("grocery", "groceries", "supermarket", "market", "shopping", "vegetable", "fruit", "milk", "bread", "store", "mart", "walmart", "target", "costco", "whole foods")
    ),
    TRANSPORT(
        "Transport",
        "TP",
        Color(0xFF42A5F5),
        listOf("uber", "lyft", "taxi", "cab", "bus", "train", "metro", "subway", "fuel", "gas", "petrol", "parking", "toll", "transport", "commute", "ride", "flight", "airport", "ticket")
    ),
    RENT_HOME(
        "Rent & Home",
        "RH",
        Color(0xFF5C6BC0),
        listOf("rent", "mortgage", "home", "house", "apartment", "flat", "lease", "maintenance", "repair", "furniture", "decor", "garden", "cleaning")
    ),
    UTILITIES(
        "Utilities",
        "UT",
        Color(0xFFFFA726),
        listOf("electric", "electricity", "water", "gas bill", "internet", "wifi", "phone bill", "mobile bill", "utility", "utilities", "heating", "cooling", "trash", "garbage")
    ),
    SHOPPING(
        "Shopping",
        "SH",
        Color(0xFFEC407A),
        listOf("shopping", "clothes", "clothing", "shoes", "amazon", "ebay", "mall", "store", "purchase", "buy", "order", "package", "delivery")
    ),
    ENTERTAINMENT(
        "Entertainment",
        "EN",
        Color(0xFFAB47BC),
        listOf("movie", "cinema", "theater", "netflix", "spotify", "game", "gaming", "concert", "show", "ticket", "streaming", "subscription", "entertainment", "fun", "party")
    ),
    HEALTH(
        "Health",
        "HL",
        Color(0xFF26A69A),
        listOf("doctor", "hospital", "pharmacy", "medicine", "medical", "health", "dental", "dentist", "therapy", "gym", "fitness", "vitamin", "supplement", "insurance", "clinic")
    ),
    TRAVEL(
        "Travel",
        "TR",
        Color(0xFF29B6F6),
        listOf("hotel", "hostel", "airbnb", "booking", "vacation", "trip", "travel", "holiday", "luggage", "passport", "visa", "resort", "cruise", "tour")
    ),
    GENERAL(
        "General",
        "GN",
        Color(0xFF78909C),
        listOf()
    );

    companion object {
        fun detectCategory(title: String): SpendingCategory {
            val lower = title.lowercase()
            return values().firstOrNull { category ->
                category.keywords.any { keyword -> lower.contains(keyword) }
            } ?: GENERAL
        }

        fun getBadgeText(category: SpendingCategory): String = category.badgeText
        fun getBadgeColor(category: SpendingCategory): Color = category.badgeColor
    }
}

@Composable
fun CategoryBadge(
    category: SpendingCategory,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .background(category.badgeColor, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = category.badgeText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White
        )
    }
}

@Composable
fun CategoryBadgeFromTitle(
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 8.dp
) {
    val category = SpendingCategory.detectCategory(title)
    CategoryBadge(category, modifier, size, cornerRadius)
}