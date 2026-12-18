package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.Enrollment
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.CourseItemCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader

/**
 * Page 4: Explore Skills (Search + 7 Categories + Difficulty Filters)
 */
@Composable
fun ExploreScreen(
    selectedCategory: SkillCategory?,
    onSelectCategory: (SkillCategory?) -> Unit,
    coursesState: UiState<List<Course>>,
    enrollments: List<Enrollment>,
    favoriteIds: List<String>,
    onToggleLanguage: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf<CourseLevel?>(null) }

    val filteredCourses by remember(coursesState, searchQuery, selectedCategory, selectedLevel) {
        derivedStateOf {
            val all = (coursesState as? UiState.Success)?.data ?: emptyList()
            all.filter { course ->
                val matchesCat = selectedCategory == null || course.categoryEnum() == selectedCategory
                val matchesLevel = selectedLevel == null || course.levelEnum() == selectedLevel
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    course.titleEn.contains(q, ignoreCase = true) ||
                    course.titleHi.contains(q, ignoreCase = true) ||
                    course.descriptionEn.contains(q, ignoreCase = true) ||
                    course.instructor.contains(q, ignoreCase = true) ||
                    course.categoryEnum().titleEn.contains(q, ignoreCase = true)
                matchesCat && matchesLevel && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SkillUpTopHeader(
                title = tr("Explore Skills", "स्किल्स खोजें"),
                subtitle = tr("7 Practical Career Categories", "7 प्रैक्टिकल करियर कैटेगरी"),
                onToggleLanguage = onToggleLanguage
            )
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(tr("Search SEO, Design, AI, Freelancing...", "SEO, डिज़ाइन, AI, फ्रीलांसिंग खोजें..."))
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = tr("Search courses", "कोर्स खोजें")
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = tr("Clear search", "खोज साफ़ करें")
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("explore_search_input")
            )
        }

        // 7 Learning Category Filter Chips
        item {
            CategoryFilterRow(
                selectedCategory = selectedCategory,
                onSelectCategory = onSelectCategory
            )
        }

        // Level Filter Row
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedLevel == null,
                        onClick = { selectedLevel = null },
                        label = { Text(tr("All Levels", "सभी स्तर")) }
                    )
                }
                items(CourseLevel.entries) { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { selectedLevel = if (selectedLevel == lvl) null else lvl },
                        label = { Text(lvl.label(lang)) }
                    )
                }
            }
        }

        when (coursesState) {
            is UiState.Loading -> item { LoadingStateBox(tr("Loading catalog...", "कोर्स लोड हो रहे हैं...")) }
            is UiState.Error -> item {
                ErrorStateBanner(
                    message = coursesState.message,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            is UiState.Success -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${filteredCourses.size} ${tr("Courses Available", "कोर्स उपलब्ध")}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (filteredCourses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.SearchOff,
                            title = tr("No matching courses", "कोई कोर्स नहीं मिला"),
                            subtitle = tr("Try clearing filters or searching another skill.", "फ़िल्टर हटाएं या दूसरी स्किल खोजें।"),
                            actionLabel = tr("Reset Filters", "फ़िल्टर रीसेट करें"),
                            onAction = {
                                searchQuery = ""
                                onSelectCategory(null)
                                selectedLevel = null
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(filteredCourses, key = { it.id }) { course ->
                        CourseItemCard(
                            course = course,
                            enrollment = enrollments.firstOrNull { it.courseId == course.id },
                            isFavorite = favoriteIds.contains(course.id),
                            onOpenCourse = { onOpenCourse(course.id) },
                            onToggleFavorite = { onToggleFavorite(course.id) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
