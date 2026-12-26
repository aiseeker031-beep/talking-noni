package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameCatalog
import com.example.model.GameUiState
import com.example.model.ShopCategory
import com.example.model.ShopItem
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MiloCoral
import com.example.ui.theme.MintFresh
import com.example.ui.theme.SunnyCream
import com.example.ui.theme.SunnyGold

@Composable
fun ShopDrawerPanel(
    state: GameUiState,
    onSelectCategory: (ShopCategory) -> Unit,
    onItemAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf(
        ShopCategory.HATS to Pair("🧢", stringResource(R.string.shop_tab_hats)),
        ShopCategory.GLASSES to Pair("🕶️", stringResource(R.string.shop_tab_glasses)),
        ShopCategory.CLOTHES to Pair("👕", stringResource(R.string.shop_tab_clothes)),
        ShopCategory.ACCESSORIES to Pair("🎀", stringResource(R.string.shop_tab_accessories)),
        ShopCategory.TOYS to Pair("⚽", stringResource(R.string.shop_tab_toys)),
        ShopCategory.FURNITURE to Pair("🛋️", stringResource(R.string.shop_tab_furniture)),
        ShopCategory.THEMES to Pair("🌈", stringResource(R.string.shop_tab_themes)),
        ShopCategory.FOOD to Pair("🍕", stringResource(R.string.shop_tab_food))
    )

    val items = GameCatalog.itemsByCategory(state.selectedShopCategory)

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            // Category pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { (category, pair) ->
                    val selected = category == state.selectedShopCategory
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MiloCoral else Color(0xFFF6EDE4),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectCategory(category) }
                            .testTag("shop_cat_${category.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(text = pair.first, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = pair.second,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else InkDark
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal item cards (keeps Milo fully visible above for instant live dress-up preview!)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    ShopItemCard(
                        item = item,
                        state = state,
                        onAction = { onItemAction(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    item: ShopItem,
    state: GameUiState,
    onAction: () -> Unit
) {
    val isFood = item.category == ShopCategory.FOOD
    val isOwned = !isFood && item.id in state.ownedItemIds
    val isEquipped = when (item.category) {
        ShopCategory.HATS -> state.equippedHat == item.id
        ShopCategory.GLASSES -> state.equippedGlasses == item.id
        ShopCategory.CLOTHES -> state.equippedClothes == item.id
        ShopCategory.ACCESSORIES -> state.equippedAccessory == item.id
        ShopCategory.TOYS -> state.equippedToy == item.id
        ShopCategory.FURNITURE -> state.equippedFurniture == item.id
        ShopCategory.THEMES -> state.activeRoomTheme == item.id
        ShopCategory.FOOD -> false
    }
    val lockedByLevel = !isOwned && !isFood && state.level < item.unlockLevel
    val qty = state.foodInventory[item.id] ?: 0
    val accent = Color(item.accentHex)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isEquipped) SunnyCream else Color(0xFFFFFCF8),
        border = BorderStroke(
            width = if (isEquipped) 2.dp else 1.dp,
            color = if (isEquipped) MiloCoral else Color(0xFFEDE2D5)
        ),
        shadowElevation = if (isEquipped) 4.dp else 1.dp,
        modifier = Modifier
            .width(136.dp)
            .testTag("shop_item_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Text(text = item.emoji, fontSize = 26.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isFood) stringResource(R.string.shop_owned_qty, qty) else item.description,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))

            val btnColor = when {
                lockedByLevel -> Color(0xFFB8B0C2)
                isEquipped -> MintFresh
                isOwned -> Color(0xFF2FA8FF)
                state.coins >= item.price -> SunnyGold
                else -> Color(0xFFE0D6CC)
            }
            val btnTextColor = if (isEquipped || isOwned || lockedByLevel) Color.White else InkDark
            val label = when {
                lockedByLevel -> "Lv.${item.unlockLevel}"
                isFood -> "🪙 ${item.price}"
                isEquipped -> {
                    val removable = item.category in listOf(
                        ShopCategory.HATS, ShopCategory.GLASSES, ShopCategory.ACCESSORIES
                    )
                    if (removable) stringResource(R.string.shop_remove) else stringResource(R.string.shop_active)
                }
                isOwned -> stringResource(R.string.shop_equip)
                else -> "🪙 ${item.price}"
            }

            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnColor,
                    contentColor = btnTextColor
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("shop_btn_${item.id}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
