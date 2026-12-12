package com.crunchy.cero.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.crunchy.cero.R
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.ui.theme.AvatarColors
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

        fun resolve(stored: String?, key: String): AvatarAnimal = UserAvatar.parse(stored, key).animal
    }
}

enum class AvatarBackground(val color: Color, @StringRes val label: Int) {
    Apricot(AvatarColors.Apricot, R.string.edit_avatar_colour_apricot),
    Lilac(AvatarColors.Lilac, R.string.edit_avatar_colour_lilac),
    Sky(AvatarColors.Sky, R.string.edit_avatar_colour_sky),
    Butter(AvatarColors.Butter, R.string.edit_avatar_colour_butter),
    Pink(AvatarColors.Pink, R.string.edit_avatar_colour_pink),
    Mint(AvatarColors.Mint, R.string.edit_avatar_colour_mint),
}

data class AvatarPhoto(val userId: String, val version: Long)

data class UserAvatar(
    val animal: AvatarAnimal,
    val background: AvatarBackground? = null,
    val photo: AvatarPhoto? = null,
) {
    fun encode(): String = buildString {
        append(animal.name)
        if (background != null) append('.').append(background.name)
        if (photo != null) append(".p").append(photo.version)
    }

    companion object {
        fun forKey(key: String): UserAvatar = UserAvatar(AvatarAnimal.forKey(key))

        fun parse(stored: String?, userId: String): UserAvatar {
            val parts = stored?.trim().orEmpty().split('.').filter { it.isNotEmpty() }
            val animal = parts.firstOrNull()?.let { name -> AvatarAnimal.entries.find { it.name == name } }
                ?: return forKey(userId)
            val background = parts.drop(1).firstNotNullOfOrNull { part -> AvatarBackground.entries.find { it.name == part } }
            val version = parts.drop(1).firstOrNull { it.startsWith("p") }?.drop(1)?.toLongOrNull()
            return UserAvatar(animal, background, version?.let { AvatarPhoto(userId, it) })
        }
    }
}

val User.userAvatar: UserAvatar get() = UserAvatar.parse(avatar, id)

val User.avatarAnimal: AvatarAnimal get() = userAvatar.animal

interface AvatarPhotoSource {
    fun cached(photo: AvatarPhoto): ImageBitmap?
    suspend fun load(photo: AvatarPhoto): ImageBitmap?
}

val LocalAvatarPhotos = compositionLocalOf<AvatarPhotoSource?> { null }

@Composable
fun rememberAvatarPhoto(photo: AvatarPhoto?): ImageBitmap? {
    val source = LocalAvatarPhotos.current
    val bitmap by produceState(initialValue = photo?.let { source?.cached(it) }, photo, source) {
        value = if (photo == null || source == null) null else source.cached(photo) ?: source.load(photo)
    }
    return bitmap
}

@Composable
fun Avatar(
    animal: AvatarAnimal,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarPicker,
    ringColor: Color? = null,
) {
    Image(
        painter = painterResource(animal.drawable),
        contentDescription = null,
        modifier = avatarModifier(modifier, size, ringColor),
    )
}

@Composable
fun Avatar(
    animal: UserAvatar,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarPicker,
    ringColor: Color? = null,
) {
    val photo = rememberAvatarPhoto(animal.photo)
    val shaped = avatarModifier(modifier, size, ringColor)
    when {
        photo != null -> Image(
            bitmap = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = shaped,
        )
        animal.background != null -> Image(
            painter = painterResource(animal.animal.face),
            contentDescription = null,
            modifier = shaped.background(animal.background.color),
        )
        else -> Image(
            painter = painterResource(animal.animal.drawable),
            contentDescription = null,
            modifier = shaped,
        )
    }
}

private fun avatarModifier(modifier: Modifier, size: Dp, ringColor: Color?): Modifier =
    if (ringColor != null) {
        modifier.size(size).clip(CircleShape).border(2.dp, ringColor, CircleShape)
    } else {
        modifier.size(size).clip(CircleShape)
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
    animals: List<UserAvatar>,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.avatarList,
    overlap: Dp = 10.dp,
    keys: List<Any>? = null,
) {
    Row(modifier.animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)), horizontalArrangement = Arrangement.spacedBy(-overlap)) {
        animals.forEachIndexed { index, avatar ->
            key(keys?.getOrNull(index) ?: index) {
                val pop = remember { Animatable(if (keys == null) 1f else 0f) }
                LaunchedEffect(Unit) {
                    pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                }
                Avatar(
                    animal = avatar,
                    size = size,
                    ringColor = CeroTheme.colors.background,
                    modifier = Modifier
                        .zIndex(index.toFloat())
                        .graphicsLayer {
                            val p = pop.value
                            scaleX = 0.4f + 0.6f * p
                            scaleY = 0.4f + 0.6f * p
                            alpha = p.coerceIn(0f, 1f)
                        },
                )
            }
        }
    }
}
