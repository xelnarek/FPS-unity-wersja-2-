package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.MetaUpgrade
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshBone
import com.example.ui.theme.BloodGem
import com.example.ui.theme.BoneIvory
import com.example.ui.theme.InfernalEmber
import com.example.ui.theme.InfernalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface

@Composable
fun GemShopOverlay(
    gemBank: Int,
    metaUpgrades: Map<MetaUpgrade, Int>,
    onPurchaseUpgrade: (MetaUpgrade) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianSurface.copy(alpha = 0.97f))
                .border(1.dp, BloodGem.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("shop_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = BoneIvory,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.shop_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BoneIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .background(BloodGem.copy(alpha = 0.14f), RoundedCornerShape(3.dp))
                        .border(1.dp, BloodGem.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("shop_bank_balance")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Diamond,
                        contentDescription = stringResource(R.string.shop_bank),
                        tint = BloodGem,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$gemBank",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfernalGold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                MetaUpgrade.entries.forEach { upgrade ->
                    val currentLvl = (metaUpgrades[upgrade] ?: 0).coerceIn(0, upgrade.maxLevel)
                    val nextCost = upgrade.costForNextLevel(currentLvl)
                    val isMaxed = nextCost == null
                    val canAfford = nextCost != null && gemBank >= nextCost

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianElevated.copy(alpha = 0.92f), RoundedCornerShape(3.dp))
                            .border(
                                width = 1.dp,
                                color = when {
                                    isMaxed -> InfernalGold.copy(alpha = 0.7f)
                                    canAfford -> BloodGem.copy(alpha = 0.75f)
                                    else -> ObsidianBorder
                                },
                                shape = RoundedCornerShape(3.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("shop_card_${upgrade.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = upgrade.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isMaxed) InfernalGold else BoneIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stringResource(R.string.shop_level)} $currentLvl/${upgrade.maxLevel}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = InfernalEmber
                                )
                            }
                            Text(
                                text = upgrade.bonusPerLevelLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = InfernalGold.copy(alpha = 0.92f)
                            )
                            Text(
                                text = upgrade.desc,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = AshBone
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                for (i in 0 until upgrade.maxLevel) {
                                    val filled = i < currentLvl
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .height(5.dp)
                                            .background(
                                                color = if (filled) InfernalGold else ObsidianBorder,
                                                shape = RoundedCornerShape(1.dp)
                                            )
                                    )
                                }
                            }
                        }

                        if (isMaxed) {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(2.dp),
                                border = BorderStroke(1.dp, InfernalGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 104.dp)
                                    .testTag("shop_buy_${upgrade.name.lowercase()}")
                            ) {
                                Text(
                                    text = stringResource(R.string.shop_max),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = InfernalGold
                                )
                            }
                        } else {
                            Button(
                                onClick = { onPurchaseUpgrade(upgrade) },
                                enabled = canAfford,
                                shape = RoundedCornerShape(2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BloodGem,
                                    disabledContainerColor = ObsidianBorder.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 104.dp)
                                    .testTag("shop_buy_${upgrade.name.lowercase()}")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(if (canAfford) R.string.shop_buy else R.string.shop_need_gems),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (canAfford) AbyssBlack else AshBone
                                    )
                                    Text(
                                        text = "$nextCost",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (canAfford) AbyssBlack else BloodGem.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
