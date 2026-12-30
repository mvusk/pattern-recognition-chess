package com.patternrecognition.chess.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patternrecognition.chess.data.ChessPattern
import com.patternrecognition.chess.data.Difficulty
import com.patternrecognition.chess.data.PatternCategory
import com.patternrecognition.chess.data.PatternRepository
import com.patternrecognition.chess.ui.theme.BgObsidian
import com.patternrecognition.chess.ui.theme.BorderSubtle
import com.patternrecognition.chess.ui.theme.EmeraldAccent
import com.patternrecognition.chess.ui.theme.GoldPrimary
import com.patternrecognition.chess.ui.theme.SurfaceCard
import com.patternrecognition.chess.ui.theme.SurfaceElevated
import com.patternrecognition.chess.ui.theme.TextMuted
import com.patternrecognition.chess.ui.theme.TextPrimary
import com.patternrecognition.chess.ui.theme.TextSecondary

@Composable
fun PatternListScreen(
    initialCategory: PatternCategory?,
    masteredIds: Set<String>,
    bookmarkedIds: Set<String>,
    onPatternClick: (ChessPattern) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedDifficulty by remember { mutableStateOf<Difficulty?>(null) }
    var onlyBookmarked by remember { mutableStateOf(false) }

    val filtered = remember(query, selectedCategory, selectedDifficulty, onlyBookmarked, bookmarkedIds) {
        PatternRepository.search(query, selectedCategory, selectedDifficulty, onlyBookmarked, bookmarkedIds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .padding(top = 12.dp)
    ) {
        // Title + Count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedCategory?.title ?: "All Patterns",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "${filtered.size} patterns",
                color = GoldPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search forks, Lucena, Greek Gift, IQP...", color = TextMuted, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceCard,
                unfocusedContainerColor = SurfaceCard,
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null && !onlyBookmarked,
                onClick = {
                    selectedCategory = null
                    onlyBookmarked = false
                },
                label = { Text("All (${PatternRepository.totalCount})", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldPrimary,
                    selectedLabelColor = Color(0xFF1A1405),
                    containerColor = SurfaceCard,
                    labelColor = TextSecondary
                )
            )
            FilterChip(
                selected = onlyBookmarked,
                onClick = { onlyBookmarked = !onlyBookmarked },
                label = { Text("Saved (${bookmarkedIds.size})", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GoldPrimary,
                    selectedLabelColor = Color(0xFF1A1405),
                    containerColor = SurfaceCard,
                    labelColor = TextSecondary
                )
            )
            PatternCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.shortTitle, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(cat.accentHex),
                        selectedLabelColor = Color(0xFF0F1412),
                        containerColor = SurfaceCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // Difficulty chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Difficulty.entries.forEach { diff ->
                FilterChip(
                    selected = selectedDifficulty == diff,
                    onClick = { selectedDifficulty = if (selectedDifficulty == diff) null else diff },
                    label = { Text(diff.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SurfaceElevated,
                        selectedLabelColor = GoldPrimary,
                        containerColor = Color.Transparent,
                        labelColor = TextMuted
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { pattern ->
                PatternRowCard(
                    pattern = pattern,
                    mastered = pattern.id in masteredIds,
                    bookmarked = pattern.id in bookmarkedIds,
                    onClick = { onPatternClick(pattern) }
                )
            }
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No matching patterns found.", color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternRowCard(
    pattern: ChessPattern,
    mastered: Boolean,
    bookmarked: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(pattern.category.accentHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .border(1.dp, if (mastered) EmeraldAccent.copy(alpha = 0.45f) else BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pattern.name,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (bookmarked) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Bookmark,
                        contentDescription = "Saved",
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = pattern.summary,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(text = pattern.category.shortTitle, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "•", color = TextMuted, fontSize = 11.sp)
                Text(text = pattern.difficulty.label, color = TextMuted, fontSize = 11.sp)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (mastered) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Mastered",
                tint = EmeraldAccent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
