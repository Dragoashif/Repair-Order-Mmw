package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HeaderSlateTop
import com.example.ui.theme.WorkshopBlack
import com.example.ui.theme.WorkshopOrangeAccent
import com.example.ui.theme.WorkshopRed
import com.example.ui.theme.WorkshopYellow

private val SlateStroke = Color(0xFF3A4152)
private val NeutralSteel = Color(0xFF7D8596)
private val NeutralSilver = Color(0xFFC5CCD9)
private val GlassTint = Color(0xFFE3E9F4)
private val RoadLineGray = Color(0xFF495062)
private val SuccessMint = Color(0xFF2E7D32)

private val WorkshopCarVector: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "WorkshopCarArt",
        defaultWidth = 160.dp,
        defaultHeight = 96.dp,
        viewportWidth = 160f,
        viewportHeight = 96f
    ).apply {
        // Workshop floor shadow line
        path(
            fill = null,
            stroke = SolidColor(RoadLineGray),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(10f, 80f)
            lineTo(148f, 80f)
        }
        // Sleek side-view car body
        path(
            fill = SolidColor(HeaderSlateTop),
            stroke = SolidColor(WorkshopBlack),
            strokeLineWidth = 2f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(18f, 68f)
            lineTo(14f, 62f)
            lineTo(16f, 50f)
            lineTo(28f, 46f)
            lineTo(44f, 30f)
            lineTo(94f, 30f)
            lineTo(114f, 46f)
            lineTo(132f, 50f)
            lineTo(136f, 62f)
            lineTo(130f, 68f)
            close()
        }
        // Crimson racing / repair accent stripe on door
        path(
            fill = SolidColor(WorkshopRed)
        ) {
            moveTo(22f, 56f)
            lineTo(126f, 56f)
            lineTo(124f, 61f)
            lineTo(22f, 61f)
            close()
        }
        // Front & rear cabin windows
        path(
            fill = SolidColor(GlassTint)
        ) {
            moveTo(47f, 34f)
            lineTo(68f, 34f)
            lineTo(68f, 46f)
            lineTo(35f, 46f)
            close()
            moveTo(73f, 34f)
            lineTo(92f, 34f)
            lineTo(106f, 46f)
            lineTo(73f, 46f)
            close()
        }
        // Headlight & tail lamp
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(128f, 51f)
            lineTo(134f, 52f)
            lineTo(134f, 57f)
            lineTo(128f, 57f)
            close()
        }
        path(fill = SolidColor(WorkshopOrangeAccent)) {
            moveTo(15f, 51f)
            lineTo(20f, 51f)
            lineTo(20f, 56f)
            lineTo(15f, 56f)
            close()
        }
        // Left wheel tire
        path(fill = SolidColor(WorkshopBlack)) {
            moveTo(28f, 68f)
            arcTo(11f, 11f, 0f, isMoreThanHalf = true, isPositiveArc = true, 50f, 68f)
            arcTo(11f, 11f, 0f, isMoreThanHalf = true, isPositiveArc = true, 28f, 68f)
            close()
        }
        // Left wheel rim
        path(fill = SolidColor(NeutralSilver)) {
            moveTo(34f, 68f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 44f, 68f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 34f, 68f)
            close()
        }
        // Right wheel tire
        path(fill = SolidColor(WorkshopBlack)) {
            moveTo(100f, 68f)
            arcTo(11f, 11f, 0f, isMoreThanHalf = true, isPositiveArc = true, 122f, 68f)
            arcTo(11f, 11f, 0f, isMoreThanHalf = true, isPositiveArc = true, 100f, 68f)
            close()
        }
        // Right wheel rim
        path(fill = SolidColor(NeutralSilver)) {
            moveTo(106f, 68f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 116f, 68f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 106f, 68f)
            close()
        }
        // Compact paint spray gun above hood
        path(
            fill = SolidColor(NeutralSteel),
            stroke = SolidColor(WorkshopBlack),
            strokeLineWidth = 1.4f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(126f, 20f)
            lineTo(148f, 20f)
            lineTo(148f, 26f)
            lineTo(138f, 26f)
            lineTo(142f, 38f)
            lineTo(136f, 38f)
            lineTo(131f, 26f)
            lineTo(126f, 26f)
            close()
        }
        // Spray gun cup
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(136f, 11f)
            lineTo(145f, 11f)
            lineTo(143f, 20f)
            lineTo(138f, 20f)
            close()
        }
        // Paint mist dots + amber paint drop
        path(fill = SolidColor(WorkshopOrangeAccent)) {
            moveTo(117f, 21f)
            lineTo(122f, 21f)
            lineTo(122f, 24f)
            lineTo(117f, 24f)
            close()
        }
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(110f, 16f)
            curveTo(110f, 16f, 105f, 23f, 105f, 26f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 115f, 26f)
            curveTo(115f, 23f, 110f, 16f, 110f, 16f)
            close()
        }
    }.build()
}

private val WorkshopBannerVector: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "WorkshopBannerArt",
        defaultWidth = 300.dp,
        defaultHeight = 116.dp,
        viewportWidth = 300f,
        viewportHeight = 116f
    ).apply {
        // Thin road baseline
        path(
            fill = null,
            stroke = SolidColor(RoadLineGray),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(16f, 96f)
            lineTo(284f, 96f)
        }
        // Sleek car silhouette
        path(
            fill = SolidColor(HeaderSlateTop),
            stroke = SolidColor(WorkshopYellow),
            strokeLineWidth = 1.6f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(30f, 82f)
            lineTo(26f, 75f)
            lineTo(29f, 62f)
            lineTo(44f, 58f)
            lineTo(64f, 40f)
            lineTo(118f, 40f)
            lineTo(140f, 58f)
            lineTo(160f, 62f)
            lineTo(164f, 75f)
            lineTo(158f, 82f)
            close()
        }
        // Car windows
        path(fill = SolidColor(Color(0xFF424A5C))) {
            moveTo(67f, 44f)
            lineTo(90f, 44f)
            lineTo(90f, 57f)
            lineTo(52f, 57f)
            close()
            moveTo(95f, 44f)
            lineTo(116f, 44f)
            lineTo(131f, 57f)
            lineTo(95f, 57f)
            close()
        }
        // Crimson workshop trim band
        path(fill = SolidColor(WorkshopRed)) {
            moveTo(32f, 69f)
            lineTo(156f, 69f)
            lineTo(154f, 74f)
            lineTo(32f, 74f)
            close()
        }
        // Car wheels
        path(fill = SolidColor(WorkshopBlack)) {
            moveTo(43f, 82f)
            arcTo(12f, 12f, 0f, isMoreThanHalf = true, isPositiveArc = true, 67f, 82f)
            arcTo(12f, 12f, 0f, isMoreThanHalf = true, isPositiveArc = true, 43f, 82f)
            close()
            moveTo(122f, 82f)
            arcTo(12f, 12f, 0f, isMoreThanHalf = true, isPositiveArc = true, 146f, 82f)
            arcTo(12f, 12f, 0f, isMoreThanHalf = true, isPositiveArc = true, 122f, 82f)
            close()
        }
        path(fill = SolidColor(NeutralSilver)) {
            moveTo(50f, 82f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 60f, 82f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 50f, 82f)
            close()
            moveTo(129f, 82f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 139f, 82f)
            arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 129f, 82f)
            close()
        }
        // Angled workshop wrench on right
        path(
            fill = SolidColor(NeutralSilver),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 1.6f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(196f, 78f)
            lineTo(222f, 52f)
            lineTo(228f, 58f)
            lineTo(202f, 84f)
            close()
        }
        path(fill = SolidColor(NeutralSteel)) {
            moveTo(220f, 42f)
            arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 236f, 54f)
            lineTo(230f, 51f)
            lineTo(225f, 46f)
            close()
        }
        // Spray gun + mist on far right
        path(fill = SolidColor(WorkshopOrangeAccent)) {
            moveTo(244f, 44f)
            lineTo(272f, 44f)
            lineTo(272f, 52f)
            lineTo(260f, 52f)
            lineTo(265f, 68f)
            lineTo(257f, 68f)
            lineTo(252f, 52f)
            lineTo(244f, 52f)
            close()
        }
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(256f, 32f)
            lineTo(268f, 32f)
            lineTo(266f, 44f)
            lineTo(258f, 44f)
            close()
        }
        // Paint drop & spray mist
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(236f, 28f)
            curveTo(236f, 28f, 230f, 37f, 230f, 41f)
            arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 242f, 41f)
            curveTo(242f, 37f, 236f, 28f, 236f, 28f)
            close()
        }
    }.build()
}

private val AllCaughtUpVector: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "AllCaughtUpArt",
        defaultWidth = 104.dp,
        defaultHeight = 96.dp,
        viewportWidth = 104f,
        viewportHeight = 96f
    ).apply {
        // Wrench angled underneath badge
        path(
            fill = SolidColor(NeutralSilver),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 1.6f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(22f, 70f)
            lineTo(44f, 48f)
            lineTo(50f, 54f)
            lineTo(28f, 76f)
            close()
        }
        // Cheerful golden medallion backing
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(28f, 46f)
            arcTo(26f, 26f, 0f, isMoreThanHalf = true, isPositiveArc = true, 80f, 46f)
            arcTo(26f, 26f, 0f, isMoreThanHalf = true, isPositiveArc = true, 28f, 46f)
            close()
        }
        // Inner dark ring
        path(fill = SolidColor(SuccessMint)) {
            moveTo(34f, 46f)
            arcTo(20f, 20f, 0f, isMoreThanHalf = true, isPositiveArc = true, 74f, 46f)
            arcTo(20f, 20f, 0f, isMoreThanHalf = true, isPositiveArc = true, 34f, 46f)
            close()
        }
        // Crisp checkmark
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 4.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(44f, 46f)
            lineTo(51f, 54f)
            lineTo(65f, 38f)
        }
    }.build()
}

private val EmptyBoxVector: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "EmptyBoxArt",
        defaultWidth = 96.dp,
        defaultHeight = 96.dp,
        viewportWidth = 96f,
        viewportHeight = 96f
    ).apply {
        // Open cardboard/parts box front face
        path(
            fill = SolidColor(Color(0xFFE7ECF4)),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 2f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 40f)
            lineTo(48f, 52f)
            lineTo(48f, 80f)
            lineTo(20f, 68f)
            close()
        }
        // Right side face
        path(
            fill = SolidColor(NeutralSilver),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 2f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(48f, 52f)
            lineTo(76f, 40f)
            lineTo(76f, 68f)
            lineTo(48f, 80f)
            close()
        }
        // Open top flaps
        path(
            fill = SolidColor(WorkshopYellow),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 1.8f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 40f)
            lineTo(48f, 28f)
            lineTo(76f, 40f)
            lineTo(48f, 52f)
            close()
        }
        // Left open flap
        path(
            fill = SolidColor(Color(0xFFF3F6FB)),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 1.8f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 40f)
            lineTo(12f, 30f)
            lineTo(40f, 18f)
            lineTo(48f, 28f)
            close()
        }
        // Right open flap
        path(
            fill = SolidColor(Color(0xFFD5DCE8)),
            stroke = SolidColor(SlateStroke),
            strokeLineWidth = 1.8f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(48f, 28f)
            lineTo(56f, 18f)
            lineTo(84f, 30f)
            lineTo(76f, 40f)
            close()
        }
    }.build()
}

private val HeaderMarkVector: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(
        name = "HeaderMark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Sleek wrench handle
        path(
            fill = SolidColor(NeutralSilver),
            stroke = SolidColor(WorkshopBlack),
            strokeLineWidth = 1f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 18f)
            lineTo(14f, 8f)
            lineTo(16.5f, 10.5f)
            lineTo(6.5f, 20.5f)
            close()
        }
        // Wrench jaw
        path(fill = SolidColor(NeutralSilver)) {
            moveTo(13f, 5f)
            arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 9.5f)
            lineTo(17.5f, 8.2f)
            lineTo(15.8f, 6.5f)
            close()
        }
        // Golden paint drop accent
        path(fill = SolidColor(WorkshopYellow)) {
            moveTo(18f, 12f)
            curveTo(18f, 12f, 14.2f, 16.4f, 14.2f, 18.8f)
            arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 21.8f, 18.8f)
            curveTo(21.8f, 16.4f, 18f, 12f, 18f, 12f)
            close()
        }
    }.build()
}

@Composable
fun WorkshopCarArt(modifier: Modifier = Modifier) {
    Image(
        imageVector = WorkshopCarVector,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .width(160.dp)
            .height(96.dp)
    )
}

@Composable
fun WorkshopBannerArt(modifier: Modifier = Modifier) {
    Image(
        imageVector = WorkshopBannerVector,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.height(116.dp)
    )
}

@Composable
fun AllCaughtUpArt(modifier: Modifier = Modifier) {
    Image(
        imageVector = AllCaughtUpVector,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(96.dp)
    )
}

@Composable
fun EmptyBoxArt(modifier: Modifier = Modifier) {
    Image(
        imageVector = EmptyBoxVector,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(96.dp)
    )
}

@Composable
fun HeaderMark(modifier: Modifier = Modifier) {
    Image(
        imageVector = HeaderMarkVector,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(24.dp)
    )
}
