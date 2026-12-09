package com.example.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.SeedCatalogData
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexAmbientBackground
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexLogoMark
import com.example.core.designsystem.SolexWordmark
import com.example.core.designsystem.TelecomStatusBadge
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val drawableRes: Int
)

@Composable
fun OnboardingScreen(
    initialCountryIso: String,
    onComplete: (selectedCountryIso: String) -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Discover Global Virtual Numbers",
                subtitle = "Launch across the United Kingdom (+44) and expand worldwide with live carrier-backed mobile, local, and toll-free lines.",
                icon = Icons.Rounded.Public,
                drawableRes = R.drawable.img_solex_hero_globe
            ),
            OnboardingPageData(
                title = "Real Calls & Dedicated OTP Portals",
                subtitle = "Each active virtual number has its own Number Profile, country flag, webhook SMS inbox, and OTP extraction portal.",
                icon = Icons.Rounded.Call,
                drawableRes = R.drawable.img_solex_onboarding_calls
            ),
            OnboardingPageData(
                title = "Modular Carrier Security",
                subtitle = "Zero-trust account isolation, signed carrier webhooks, and transparent UK Ofcom & international compliance.",
                icon = Icons.Rounded.Security,
                drawableRes = R.drawable.img_solex_brand_logo
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var selectedCountryIso by remember { mutableStateOf(initialCountryIso) }
    val countries = remember { SeedCatalogData.defaultCountries.map { it.second }.filter { it.enabled } }

    SolexAmbientBackground {
        // Subtle blue globe horizon glow along bottom like screen 1 of theme reference
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(190.dp)
                .alpha(0.32f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_solex_hero_globe),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SolexColors.ObsidianBg, Color.Transparent)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelecomStatusBadge(connected = true, label = "UK LAUNCH • GLOBAL")
                TextButton(
                    onClick = { onComplete(selectedCountryIso) },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Sign In", color = LocalSolexColors.current.cyanAccent, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SolexLogoMark(size = 86.dp, animated = true)
            Spacer(modifier = Modifier.height(8.dp))
            SolexWordmark(showTagline = true)

            Spacer(modifier = Modifier.height(18.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { pageIndex ->
                val page = pages[pageIndex]
                SolexGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = pageIndex == 0,
                    glowAccent = SolexColors.ElectricBlue
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(id = page.drawableRes),
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            SolexColors.MidnightNavy.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(SolexColors.NeonCyan.copy(alpha = 0.35f), SolexColors.Violet.copy(alpha = 0.35f))
                                        )
                                    )
                                    .border(1.dp, SolexColors.NeonCyan.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = page.icon,
                                    contentDescription = null,
                                    tint = SolexColors.PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = page.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = SolexColors.PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (active) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Brush.horizontalGradient(listOf(SolexColors.NeonCyan, SolexColors.Violet))
                                else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline))
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Launch Market",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "100+ country architecture",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalSolexColors.current.cyanAccent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(countries) { country ->
                    val selected = country.isoCode == selectedCountryIso
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) SolexColors.CardHighlightNavy
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                brush = if (selected) {
                                    Brush.horizontalGradient(listOf(SolexColors.NeonCyan, SolexColors.Violet))
                                } else {
                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline))
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedCountryIso = country.isoCode }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = country.flagEmoji, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = country.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) SolexColors.PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = country.dialCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) SolexColors.NeonCyan else LocalSolexColors.current.cyanAccent
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SolexGlassCard(
                    modifier = Modifier.weight(1f),
                    glowAccent = SolexColors.NeonCyan
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = SolexColors.NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("HD Voice", style = MaterialTheme.typography.titleSmall)
                    Text("Dialpad & call logs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SolexGlassCard(
                    modifier = Modifier.weight(1f),
                    glowAccent = SolexColors.Violet
                ) {
                    Icon(Icons.Rounded.Message, contentDescription = null, tint = SolexColors.Violet)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("2-Way SMS", style = MaterialTheme.typography.titleSmall)
                    Text("Threaded inbox", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            val isLastPage = pagerState.currentPage == pages.lastIndex
            SolexGradientButton(
                text = if (isLastPage) "Get Started" else "Next",
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                testTag = "onboarding_next_button",
                onClick = {
                    if (isLastPage) {
                        onComplete(selectedCountryIso)
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = { onComplete(selectedCountryIso) }) {
                Text(
                    "Already have an account? Sign In",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
