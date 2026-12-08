package com.gardemanger.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gardemanger.app.catalog.CatalogProduct
import com.gardemanger.app.catalog.catalogIconRes
import com.gardemanger.app.catalog.foodEmoji

@Composable
internal fun ProductGlyph(
    product: CatalogProduct?,
    fallbackName: String,
    fallbackCategory: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val emoji = product?.emoji
        val iconName = product?.iconName
        val res = if (emoji == null && iconName != null) catalogIconRes(iconName) else 0
        when {
            emoji != null -> Text(emoji, fontSize = 26.sp)
            res != 0 -> Image(
                painter = painterResource(res),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
            )
            else -> Text(foodEmoji(fallbackName, fallbackCategory), fontSize = 26.sp)
        }
    }
}
