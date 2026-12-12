package com.crunchy.cero.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme

data class PaymentBrand(
    @DrawableRes val logo: Int?,
    val background: Color?,
    val foreground: Color?,
)

object PaymentBrands {
    private val White = Color.White
    private val all = mapOf(
        "venmo" to PaymentBrand(R.drawable.ic_brand_venmo, Color(0xFF008CFF), White),
        "paypal" to PaymentBrand(R.drawable.ic_brand_paypal, Color(0xFF002991), White),
        "cashapp" to PaymentBrand(R.drawable.ic_brand_cashapp, Color(0xFF00C244), White),
        "revolut" to PaymentBrand(R.drawable.ic_brand_revolut, Color(0xFF191C1F), White),
        "monzo" to PaymentBrand(R.drawable.ic_brand_monzo, Color(0xFF14233C), White),
        "bunq" to PaymentBrand(R.drawable.ic_brand_bunq, Color(0xFF3394D7), White),
        "wise" to PaymentBrand(R.drawable.ic_brand_wise, Color(0xFF9FE870), Color(0xFF163300)),
        "cash" to PaymentBrand(R.drawable.ic_pay_cash, null, null),
    )

    fun forId(id: String): PaymentBrand? = all[id]
}

@Composable
fun PaymentBadge(
    methodId: String,
    fallbackLetter: String,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val brand = PaymentBrands.forId(methodId)
    val shape = RoundedCornerShape(cornerRadius)
    val background = brand?.background
    val foreground = brand?.foreground ?: colors.textPrimary
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (background != null) {
                    Modifier
                        .background(background)
                        .then(if (colors.isDark && background.luminance() < 0.05f) Modifier.border(1.dp, colors.border, shape) else Modifier)
                } else {
                    Modifier
                        .background(colors.surface)
                        .border(1.dp, colors.border, shape)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        val logo = brand?.logo
        if (logo != null) {
            CeroIcon(icon = logo, size = size * 0.52f, tint = foreground)
        } else {
            Text(
                text = fallbackLetter,
                fontFamily = BricolageGrotesque,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.44f).sp,
                color = foreground,
            )
        }
    }
}
