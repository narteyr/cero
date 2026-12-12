package com.crunchy.cero.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.crunchy.cero.R
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes

enum class AvatarAnimal(@DrawableRes val drawable: Int, @DrawableRes val face: Int) {
    Fox(R.drawable.avatar_fox, R.drawable.avatar_face_fox),
    Cat(R.drawable.avatar_cat, R.drawable.avatar_face_cat),
    Bear(R.drawable.avatar_bear, R.drawable.avatar_face_bear),
    Frog(R.drawable.avatar_frog, R.drawable.avatar_face_frog),
    Owl(R.drawable.avatar_owl, R.drawable.avatar_face_owl),
    Rabbit(R.drawable.avatar_rabbit, R.drawable.avatar_face_rabbit);

    companion object {
        fun forKey(key: String): AvatarAnimal = entries[Math.floorMod(key.hashCode(), entries.size)]

        fun resolve(stored: String?, key: String): AvatarAnimal = entries.find { it.name == stored } ?: forKey(key)
    }
}

val User.avatarAnimal: AvatarAnimal get() = AvatarAnimal.resolve(avatar, id)

@Composable
fun Avatar(
    animal: AvatarAnimal,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarPicker,
    ringColor: Color? = null,
) {
    val ringed = if (ringColor != null) {
        modifier.size(size).clip(CircleShape).border(2.dp, ringColor, CircleShape)
    } else {
        modifier.size(size).clip(CircleShape)
    }
    Image(
        painter = painterResource(animal.drawable),
        contentDescription = null,
        modifier = ringed,
    )
}

@Composable
fun AvatarFace(
    animal: AvatarAnimal,
    background: Color,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarPicker,
) {
    Image(
        painter = painterResource(animal.face),
        contentDescription = null,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
    )
}

@Composable
fun AvatarStack(
    animals: List<AvatarAnimal>,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarList,
    overlap: Dp = 10.dp,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-overlap)) {
        animals.forEachIndexed { index, animal ->
            Avatar(
                animal = animal,
                size = size,
                ringColor = CeroTheme.colors.background,
                modifier = Modifier.zIndex(index.toFloat()),
            )
        }
    }
}
